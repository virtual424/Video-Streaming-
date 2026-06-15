package com.netflix.streaming_service.service;

import com.netflix.streaming_service.DTO.StreamingResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
public class StreamingService {

    private final S3Presigner s3Presigner;
    private final RedisTemplate<String,String> redisTemplate;
    private final S3Client s3Client;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${aws.s3.presigned-url-expiry}")
    private long presignedUrlExpiry;

    private final static String STREAMING_URL_CACHE_PREFIX = "streaming:url:";

    public StreamingResponse getStreamingURL(String movieId, String playlistKey) {
        String cacheKey = STREAMING_URL_CACHE_PREFIX + movieId;

        String cachedURL = redisTemplate.opsForValue().get(cacheKey);

        if(cachedURL != null){
            return StreamingResponse.builder()
                    .movieId(movieId)
                    .streamingURL(cachedURL)
                    .quality("1080p, 720p, 480p, 360p")
                    .expiredInMinutes(presignedUrlExpiry)
                    .build();
        }

        String presignedUrl = generatePresignedURL(playlistKey);

        redisTemplate.opsForValue().set(cacheKey,presignedUrl,55, TimeUnit.MINUTES);

        return StreamingResponse.builder()
                .movieId(movieId)
                .streamingURL(presignedUrl)
                .quality("1080p, 720p, 480p, 360p")
                .expiredInMinutes(presignedUrlExpiry)
                .build();
    }

    private String generatePresignedURL(String playlistKey){
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(playlistKey)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(presignedUrlExpiry))
                .getObjectRequest(getObjectRequest)
                .build();

        return s3Presigner.presignGetObject(presignRequest)
                .url()
                .toString();
    }

    public void invalidateCache(String movieId){
        String cacheKey = STREAMING_URL_CACHE_PREFIX + movieId;
        redisTemplate.delete(cacheKey);
    }

    public String getSignedPlaylist(String movieId, String path) {
        String basePath = path.substring(0,path.lastIndexOf('/')+1);
        String m3u8Content = readFromS3(path);
        return rewriteM3U8SignedUrls(m3u8Content,basePath);
    }

    private String rewriteM3U8SignedUrls(String m3u8Content,String basePath){
        StringBuilder rewritten = new StringBuilder();

        for(String line: m3u8Content.split("\n")){
            String trimmed = line.trim();

            if(trimmed.isEmpty() || trimmed.startsWith("#")){
                rewritten.append(line).append("\n");
                continue;
            }

            String fullKey = basePath.endsWith("/")
                    ? basePath + trimmed
                    : basePath + "/" + trimmed;
            String signedURL = generatePresignedURL(fullKey);

            rewritten.append(signedURL).append("\n");
        }

        return rewritten.toString();
    }

    private String readFromS3(String s3Key){
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build();

        ResponseInputStream<GetObjectResponse> response = s3Client.getObject(request);

        return new BufferedReader(new InputStreamReader(response)).lines().collect(Collectors.joining("\n"));
    }
}
