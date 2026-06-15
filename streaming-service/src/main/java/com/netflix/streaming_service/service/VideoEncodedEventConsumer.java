package com.netflix.streaming_service.service;

import com.netflix.streaming_service.event.VideoEncodedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class VideoEncodedEventConsumer {
    private final RedisTemplate<String,String> redisTemplate;
    private static final String MASTER_PLAYLIST_KEY_PREFIX = "streaming:playlist:";


    @KafkaListener(topics = "video_encoded",groupId = "streaming-service-group")
    public void consumeVideoEncodedEvent(VideoEncodedEvent videoEncodedEvent){
        if(videoEncodedEvent.isSuccess()){
            String cacheKey = MASTER_PLAYLIST_KEY_PREFIX+videoEncodedEvent.getMovieId();
            redisTemplate.opsForValue().set(cacheKey,videoEncodedEvent.getMasterPlaylistKey());
        }else{
            log.error("Encoding failed for movie: {} - {}", videoEncodedEvent.getMovieId(), videoEncodedEvent.getErrorMessage());
        }
    }
}
