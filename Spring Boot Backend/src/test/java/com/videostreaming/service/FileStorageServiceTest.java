package com.videostreaming.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.videostreaming.exception.ApiException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class FileStorageServiceTest {

    @TempDir
    Path uploadDirectory;

    @Test
    void storesFileBehindProtectedMediaUrl() {
        FileStorageService storageService = new FileStorageService();
        ReflectionTestUtils.setField(storageService, "uploadDir", uploadDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "demo video.mp4", "video/mp4", "video-content".getBytes());

        String url = storageService.store(file);
        String fileName = url.substring(url.lastIndexOf('/') + 1);

        assertThat(url).startsWith("/api/user/media/");
        assertThat(storageService.resolve(fileName)).exists();
    }

    @Test
    void storesValidatedProfilePhoto() {
        FileStorageService storageService = new FileStorageService();
        ReflectionTestUtils.setField(storageService, "profilePhotoDir", uploadDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "my photo.png", "image/png", "image-content".getBytes());

        String fileName = storageService.storeProfilePhoto(7, file);

        assertThat(fileName).startsWith("profile-7-").endsWith(".png");
        assertThat(storageService.resolveProfilePhoto(fileName)).exists();
    }

    @Test
    void rejectsNonImageProfilePhoto() {
        FileStorageService storageService = new FileStorageService();
        ReflectionTestUtils.setField(storageService, "profilePhotoDir", uploadDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "not-an-image".getBytes());

        ApiException exception = assertThrows(ApiException.class,
                () -> storageService.storeProfilePhoto(7, file));

        assertEquals("Only JPG, PNG and WEBP profile photos are allowed", exception.getMessage());
    }

    @Test
    void storesValidatedVideoThumbnail() {
        FileStorageService storageService = new FileStorageService();
        ReflectionTestUtils.setField(storageService, "thumbnailDir", uploadDirectory.resolve("thumbnails").toString());
        byte[] png = new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0};
        MockMultipartFile file = new MockMultipartFile("file", "poster.png", "image/png", png);

        String url = storageService.storeImage("thumbnail", file);
        String fileName = url.substring(url.lastIndexOf('/') + 1);

        assertThat(url).startsWith("/api/user/media/images/thumbnail/");
        assertThat(storageService.resolveImage("thumbnail", fileName)).exists();
    }

    @Test
    void rejectsSpoofedVideoImage() {
        FileStorageService storageService = new FileStorageService();
        ReflectionTestUtils.setField(storageService, "bannerDir", uploadDirectory.resolve("banners").toString());
        MockMultipartFile file = new MockMultipartFile("file", "fake.png", "image/png", "not-an-image".getBytes());

        ApiException exception = assertThrows(ApiException.class, () -> storageService.storeImage("banner", file));

        assertEquals("File content is not a valid image", exception.getMessage());
    }
}
