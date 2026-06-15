package com.netflix.video_service.Config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic VideoUploadedTopic(){
        return TopicBuilder.name("video_uploaded").partitions(3).replicas(1).build();
    };

    @Bean
    public NewTopic VideoEncodedTopic(){
        return TopicBuilder.name("video_encoded").partitions(3).replicas(1).build();
    }

}
