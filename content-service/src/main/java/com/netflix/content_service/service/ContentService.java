package com.netflix.content_service.service;

import com.netflix.content_service.DTO.MovieRequest;
import com.netflix.content_service.DTO.MovieResponse;
import com.netflix.content_service.Entity.Movie;
import com.netflix.content_service.Enums.Genre;
import com.netflix.content_service.Enums.VideoStatus;
import com.netflix.content_service.Exceptions.ResourceNotFoundException;
import com.netflix.content_service.repository.MovieRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ContentService {

    private final MovieRepository movieRepository;
    private final ModelMapper modelMapper;

    public MovieResponse addMovie(@Valid MovieRequest movieRequest) {
        Movie movie = modelMapper.map(movieRequest, Movie.class);
        movie.setVideoStatus(VideoStatus.PENDING);
        Movie savedMovie = movieRepository.save(movie);
        return modelMapper.map(savedMovie, MovieResponse.class);
    }

    public List<MovieResponse> getAllMovies() {
       return movieRepository.findAll().stream()
                .map(movie->modelMapper.map(movie, MovieResponse.class))
               .toList();
    }

    public List<MovieResponse> getMoviesByGenre(Genre genre) {
        return movieRepository.findByGenre(genre).stream()
                .map(movie->modelMapper.map(movie, MovieResponse.class))
                .toList();
    }

    public MovieResponse getMoviesById(String movieId) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(()->new ResourceNotFoundException("Movie not found"));
        return modelMapper.map(movie, MovieResponse.class);
    }

    public List<MovieResponse> searchMovies(String title) {
        return movieRepository.findByTitleContainingIgnoreCase(title).stream()
                .map(movie->modelMapper.map(movie, MovieResponse.class))
                .toList();
    }

    public void updateVideoKey(String movieId, String videoKey){
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(()->new ResourceNotFoundException("Movie not found"));
        movie.setVideoKey(videoKey);
        movie.setVideoStatus(VideoStatus.UPLOADED);
        movieRepository.save(movie);
    }

    public void updateHLSURL(String movieId, String hlsURL){
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(()->new ResourceNotFoundException("Movie not found"));
        movie.setHslUrl(hlsURL);
        movie.setVideoStatus(VideoStatus.READY);
        movieRepository.save(movie);
    }

    public void uploadVideoStatus(String movieId, VideoStatus videoStatus){
        Movie movie  = movieRepository.findById(movieId)
                .orElseThrow(()->new ResourceNotFoundException("Movie not found: "+movieId));
        movie.setVideoStatus(videoStatus);
        movieRepository.save(movie);
    }
}
