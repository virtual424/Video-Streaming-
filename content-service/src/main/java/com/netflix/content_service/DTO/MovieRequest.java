package com.netflix.content_service.DTO;

import com.netflix.content_service.Enums.Genre;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovieRequest {

    @NotNull(message = "Title cannot be null")
    private String title;

    private String description;

    @NotNull(message = "Genre is required")
    private Genre genre;
    private String director;
    private String movieCast;
    private int releaseYear;
    private double rating;
    private String thumbnailUrl;
    private int durationMinutes;
}
