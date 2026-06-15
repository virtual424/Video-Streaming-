package com.netflix.video_service.controller;


import com.netflix.video_service.service.VideoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/videos")
@Slf4j
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;


    @PostMapping("/upload/{movieId}")
    public ResponseEntity<String> uploadVideo(@PathVariable String movieId,
                                              @RequestParam("file") MultipartFile file) throws IOException {
        log.info("Upload video file size {} MB", file.getSize()/(1024*1024));

        if(file.isEmpty()){
            return  ResponseEntity.badRequest().body("File is Empty");
        }

        String videoKey  = videoService.uploadVideo(movieId,file);
        return  ResponseEntity.ok("Video Uploaded Successfully! Key: " + videoKey + "- Encoding started automatically via kafka");

    }
}
