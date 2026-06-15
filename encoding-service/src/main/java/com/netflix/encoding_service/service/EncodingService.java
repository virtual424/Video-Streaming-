package com.netflix.encoding_service.service;


import com.netflix.encoding_service.event.VideoEncodedEvent;
import com.netflix.encoding_service.event.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
@Slf4j
@Service
public class EncodingService {

    private final S3Client s3Client;
    private final KafkaTemplate<String, VideoEncodedEvent> kafkaTemplate;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${ffmpeg.path}")
    private String ffmpegPath;

    @Value("${encoding.base-path}")
    private String basePath;

    private static final String VIDEO_ENCODED_TOPIC="video_encoded";

    private static final List<int[]> VIDEO_QUALITIES = Arrays.asList(
            new int[]{1920,5000,1080},
            new int[]{1280,2800,720},
            new int[]{854,1200,480},
            new int[]{640,800,360}
    );

    public void encodeVideo(VideoUploadedEvent videoUploadedEvent) {

        String jobPath = basePath + "/" + videoUploadedEvent.getMovieId();

        try{
            Files.createDirectories(Paths.get(jobPath));
            Files.createDirectories(Paths.get(jobPath+"/encoded"));

            String localVideoPath = jobPath+"/raw_video.mp4";

            downloadFromS3(videoUploadedEvent.getVideoKey(),localVideoPath);


            for(int [] qualities : VIDEO_QUALITIES){
                int width = qualities[0];
                int bitrate = qualities[1];
                int height = qualities[2];

                String qualityDir = jobPath + "/encoded/" + height + "p";
                Files.createDirectories(Paths.get(qualityDir));

                encodeToHls(localVideoPath,qualityDir,width, height, bitrate);

                log.info("Contents of {}", qualityDir);

                Files.walk(Paths.get(qualityDir))
                        .forEach(path -> log.info(path.toString()));
            }

            String masterPlaylistPath = jobPath+"/encoded/master.m3u8";
            generateMasterPlaylist(masterPlaylistPath);

            String encodedPrefix = "encoded/"+ videoUploadedEvent.getMovieId() + "/";
            uploadEncodedFilesToS3(jobPath+"/encoded",encodedPrefix);


            String masterPlayListKey = encodedPrefix + "master.m3u8";
            String hlsUrl = "https://"+bucketName+".s3.amazonaws.com/"+masterPlayListKey;

            VideoEncodedEvent videoEncodedEvent = VideoEncodedEvent.builder()
                    .hlsUrl(hlsUrl)
                    .movieId(videoUploadedEvent.getMovieId())
                    .masterPlaylistKey(masterPlayListKey)
                    .success(true)
                    .errorMessage(null)
                    .build();


            kafkaTemplate.send(VIDEO_ENCODED_TOPIC,videoEncodedEvent.getMovieId(),videoEncodedEvent);


        }catch (Exception e){
            log.error("Error failed for movie: {} - {}", videoUploadedEvent.getMovieId(),e.getMessage());
            VideoEncodedEvent failureEvent = VideoEncodedEvent.builder()
                    .hlsUrl(null)
                    .masterPlaylistKey(null)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .movieId(videoUploadedEvent.getMovieId())
                    .build();

            kafkaTemplate.send(VIDEO_ENCODED_TOPIC,failureEvent.getMovieId(),failureEvent);
        }finally {
            cleanupTempFiles(jobPath);
        }
    }

    private void downloadFromS3(String s3Key, String localVideoPath){
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build();

        s3Client.getObject(getObjectRequest,Paths.get(localVideoPath));
    }

    private void encodeToHls(String inputPath, String outputDir, int width, int height, int bitrate)
            throws IOException,InterruptedException {
        String playlistPath = outputDir+"/playlist.m3u8";
        String segmentPattern = outputDir+"/segment_%03d.ts";

        List<String> command = Arrays.asList(
                ffmpegPath,
                "-i", inputPath,
                "-vf", "scale="+width+":"+height,
                "-c:v","libx264",
                "-b:v",bitrate+"k",
                "-c:a","aac",
                "-b:a","128k",
                "-hls_time","10",
                "-hls_list_size","0",
                "-hls_segment_filename",segmentPattern,
                "-f","hls",
                playlistPath
        );

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        processBuilder.inheritIO();
        Process process = processBuilder.start();

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("FFmpeg encoding failed with exit code: " + exitCode);
        }
    }

    private void generateMasterPlaylist(String masterPlaylistPath) throws IOException {
        StringBuilder master = new StringBuilder();
        master.append("#EXTM3U\n");
        master.append("#EXT-X-VERSION: 3\n\n");

        for(int [] q:VIDEO_QUALITIES){
            int width = q[0];
            int bitrate = q[1];
            int height = q[2];

            master.append("#EXT-X-STREAM-INF:BANDWIDTH=")
                    .append(bitrate*1000)
                    .append(", RESOLUTION=")
                    .append(width)
                    .append("x")
                    .append(height)
                    .append(",CODECS=\"avc1.42e01e,mp4a.40.2\"\n");
            master.append(height).append("p/playlist.m3u8\n\n");
        }

        Files.writeString(Paths.get(masterPlaylistPath), master.toString());
    }

    private void uploadEncodedFilesToS3(String localDir, String s3Prefix) throws IOException {
        File directory = new File(localDir);
        uploadDirectoryToS3(directory,localDir,s3Prefix);
    }

    private void uploadDirectoryToS3(File directory, String baseDir, String s3Prefix) throws IOException {
        for(File file: Objects.requireNonNull(directory.listFiles())){
            if(file.isDirectory()){
                uploadDirectoryToS3(file,baseDir,s3Prefix);
            }else{
                String relativePath = file.getAbsolutePath().substring(baseDir.length()+1).replace("\\","/");
                String s3key = s3Prefix+relativePath;

                String contentType = file.getName().endsWith(".m3u8") ? "application/x-mpegURL" :"video/MP2T";

                PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(s3key)
                        .contentType(contentType)
                        .build();

                s3Client.putObject(putObjectRequest, RequestBody.fromFile(file));
            }
        }
    }


    private void cleanupTempFiles(String jobPath){
        try{
            Path dirPath = Paths.get(jobPath);
            if(Files.exists(dirPath)){
                Files.walk(dirPath).sorted(java.util.Comparator.reverseOrder())
                        .map(Path::toFile).
                        forEach(File::delete);
            }
        }catch (Exception e){
            log.warn("Failed to cleanup temp files: {}",e.getMessage());
        }
    }


}
