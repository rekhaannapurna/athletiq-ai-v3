package com.athletiq.controller;

import com.athletiq.service.VideoService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/videos")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "consentAccepted", defaultValue = "false") boolean consentAccepted
    ) {
        return ResponseEntity.status(201).body(videoService.uploadVideo(file, consentAccepted));
    }

    @PostMapping("/{videoId}/precheck")
    public ResponseEntity<Map<String, Object>> precheck(@PathVariable Long videoId) {
        return ResponseEntity.ok(videoService.runCameraPrecheck(videoId));
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listVideos(@RequestParam(required = false) Long athleteId) {
        return ResponseEntity.ok(videoService.listMyVideos(athleteId));
    }

    @GetMapping("/{videoId}")
    public ResponseEntity<Map<String, Object>> getVideo(@PathVariable Long videoId) {
        return ResponseEntity.ok(videoService.getVideoDetails(videoId));
    }

    @GetMapping("/{videoId}/playback-url")
    public ResponseEntity<Map<String, Object>> playbackUrl(
            @PathVariable Long videoId,
            @RequestParam(defaultValue = "false") boolean annotated
    ) {
        Optional<String> presigned = videoService.getPresignedPlaybackUrl(videoId, annotated);
        return presigned
                .<ResponseEntity<Map<String, Object>>>map(url -> ResponseEntity.ok(Map.of(
                        "url", url,
                        "storageProvider", "S3",
                        "expiresInSeconds", 300
                )))
                .orElseGet(() -> ResponseEntity.ok(Map.of(
                        "url", "/api/videos/" + videoId + "/stream?annotated=" + annotated,
                        "storageProvider", "LOCAL",
                        "expiresInSeconds", 0
                )));
    }

    @GetMapping("/{videoId}/stream")
    public ResponseEntity<Resource> streamVideo(
            @PathVariable Long videoId,
            @RequestParam(defaultValue = "false") boolean annotated
    ) {
        Optional<String> presigned = videoService.getPresignedPlaybackUrl(videoId, annotated);
        if (presigned.isPresent()) {
            return ResponseEntity.status(302)
                    .header(HttpHeaders.LOCATION, presigned.get())
                    .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                    .build();
        }
        Resource res = videoService.loadVideoResource(videoId, annotated);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "video/mp4")
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .body(res);
    }

    @DeleteMapping("/{videoId}")
    public ResponseEntity<Map<String, Object>> deleteVideo(@PathVariable Long videoId) {
        return ResponseEntity.ok(videoService.deleteVideo(videoId));
    }
}
