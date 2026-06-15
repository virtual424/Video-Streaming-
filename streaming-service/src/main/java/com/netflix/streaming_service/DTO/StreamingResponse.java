package com.netflix.streaming_service.DTO;


import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class StreamingResponse {
    private String movieId;
    private String streamingURL;
    private String quality;
    private Long expiredInMinutes;
}
