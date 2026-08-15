package com.videostreaming.controller;

import com.videostreaming.service.ContentService;
import com.videostreaming.service.FileStorageService;
import com.videostreaming.service.UserActivityService;
import com.videostreaming.entity.Video;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/media")
public class MediaController {

    private final FileStorageService fileStorageService;
    private final ContentService contentService;
    private final UserActivityService activityService;

    public MediaController(FileStorageService fileStorageService, ContentService contentService,
                           UserActivityService activityService) {
        this.fileStorageService = fileStorageService;
        this.contentService = contentService;
        this.activityService = activityService;
    }

    @GetMapping("/{fileName:.+}")
    public ResponseEntity<Resource> stream(@PathVariable String fileName,
                                           @RequestHeader("X-Profile-Id") Integer profileId,
                                           @RequestHeader("X-Streaming-Session-Id") Integer sessionId,
                                           Authentication authentication)
            throws IOException {
        Video video = contentService.requireAccessiblePublishedMedia(fileName, profileId, authentication);
        activityService.requireActiveMediaSession(sessionId, profileId, video.getVideoId(), authentication);
        Path file = fileStorageService.resolve(fileName);
        String contentType = Files.probeContentType(file);
        return ResponseEntity.ok()
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentType(contentType == null
                        ? MediaType.APPLICATION_OCTET_STREAM
                        : MediaType.parseMediaType(contentType))
                .contentLength(Files.size(file))
                .body(new FileSystemResource(file));
    }

    @GetMapping("/images/{kind}/{fileName:.+}")
    public ResponseEntity<Resource> image(@PathVariable String kind, @PathVariable String fileName)
            throws IOException {
        Path file = fileStorageService.resolveImage(kind, fileName);
        String contentType = Files.probeContentType(file);
        return ResponseEntity.ok()
                .contentType(contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType))
                .contentLength(Files.size(file))
                .body(new FileSystemResource(file));
    }
}
