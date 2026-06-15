package com.netflix.content_service.DTO;

import com.netflix.content_service.Enums.Genre;
import com.netflix.content_service.Enums.VideoStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovieResponse {
    private String id;
    private String title;
    private String description;
    private Genre genre;
    private String director;
    private String movieCast;
    private int releaseYear;
    private double rating;
    private String thumbnailUrl;
    private int durationInMinutes;
    private String videoKey;
    private String hslUrl;
    private VideoStatus videoStatus;
    private LocalDateTime createdAt;
}
