package com.netflix.content_service.service;

import com.netflix.content_service.Enums.VideoStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class VideoUploadedEncodedEventConsumer {

    private final ContentService contentService;

    @KafkaListener(topics = "video_uploaded")
    public void consumerVideoUploadedEvent(@Payload Map<String, Object> payload) {
        String movieId = payload.get("movieId").toString();
        String videoKey = payload.get("videoKey").toString();

        contentService.updateVideoKey(movieId, videoKey);
    }


    @KafkaListener(topics = "video_encoded")
    public void consumeVideoEncodedEvent(@Payload Map<String, Object> payload) {
        String movieId = payload.get("movieId").toString();
        String hlsUrl = payload.get("hlsUrl").toString();
        boolean success  = (Boolean) payload.get("success");

        if(success){
            contentService.updateHLSURL(movieId, hlsUrl);
        }else{
            String errorMessage = payload.get("errorMessage").toString();
            contentService.uploadVideoStatus(movieId, VideoStatus.FAILED);
        }
    }

}
