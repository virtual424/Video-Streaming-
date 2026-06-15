package com.netflix.video_service.service;

import com.netflix.video_service.event.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VideoService {

    private final S3Client s3Client;
    private final KafkaTemplate<String, VideoUploadedEvent> kafkaTemplate;

    @Value("${aws.s3.bucket-name}")
    private String s3BucketName;

    private static final String VIDEO_UPLOADED_TOPIC = "video_uploaded";

    public String uploadVideo(String movieId, MultipartFile file) throws IOException {
        String videoKey = "raw/"+movieId+"/"+ UUID.randomUUID() +"_"+file.getOriginalFilename();

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(s3BucketName)
                .key(videoKey)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .build();

        s3Client.putObject(putObjectRequest,
                RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

        VideoUploadedEvent videoUploadedEvent = VideoUploadedEvent.builder()
                .videoKey(videoKey)
                .movieId(movieId)
                .bucketName(s3BucketName)
                .originalFilename(file.getOriginalFilename())
                .fileSizeBytes(file.getSize())
                .build();

        kafkaTemplate.send(VIDEO_UPLOADED_TOPIC,movieId, videoUploadedEvent);
        return videoKey;
    }
}
