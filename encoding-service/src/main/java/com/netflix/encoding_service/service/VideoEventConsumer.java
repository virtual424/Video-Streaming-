package com.netflix.encoding_service.service;

import com.netflix.encoding_service.event.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class VideoEventConsumer {

    private final EncodingService encodingService;


    @KafkaListener(topics = "video_uploaded",groupId = "encoding-service-group")
    public void consumeVideoUploadedEvent(VideoUploadedEvent videoUploadedEvent){
        try{
            encodingService.encodeVideo(videoUploadedEvent);
        }catch (Exception e){
            log.error("Failed to process encoding for movie: {} - {}", videoUploadedEvent.getMovieId(), e.getMessage());
        }
    }
}
