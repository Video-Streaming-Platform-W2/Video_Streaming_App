package com.videostreaming.service;

import com.videostreaming.exception.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.system.ApplicationHome;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final long MAX_PROFILE_PHOTO_SIZE = 5 * 1024 * 1024;
    private static final long MAX_VIDEO_IMAGE_SIZE = 10 * 1024 * 1024;
    private static final Map<String, String> PROFILE_PHOTO_EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Value("${app.profile-photo.dir}")
    private String profilePhotoDir;

    @Value("${app.thumbnail.dir}")
    private String thumbnailDir;

    @Value("${app.banner.dir}")
    private String bannerDir;

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("File is required");
        }
        try {
            Path uploadPath = configuredDirectory(uploadDir);
            Files.createDirectories(uploadPath);
            String originalName = file.getOriginalFilename() == null ? "video" : file.getOriginalFilename();
            String safeName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
            String fileName = UUID.randomUUID() + "_" + safeName;
            Files.copy(file.getInputStream(), uploadPath.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            return "/api/user/media/" + fileName;
        } catch (IOException ex) {
            throw new ApiException("Could not upload file");
        }
    }

    public Path resolve(String fileName) {
        Path uploadPath = configuredDirectory(uploadDir);
        Path file = uploadPath.resolve(fileName).normalize();
        if (!file.startsWith(uploadPath) || !Files.isRegularFile(file)) {
            throw new ApiException("Media file not found");
        }
        return file;
    }

    public String storeImage(String kind, MultipartFile file) {
        Path directory = imageDirectory(kind);
        if (file == null || file.isEmpty()) throw new ApiException("Image file is required");
        if (file.getSize() > MAX_VIDEO_IMAGE_SIZE) throw new ApiException("Image must be 10 MB or smaller");
        String extension = PROFILE_PHOTO_EXTENSIONS.get(file.getContentType());
        if (extension == null) throw new ApiException("Only JPG, PNG and WEBP images are allowed");
        if (!hasValidImageSignature(file, file.getContentType())) throw new ApiException("File content is not a valid image");
        try {
            Files.createDirectories(directory);
            String fileName = kind + "-" + UUID.randomUUID() + extension;
            Path target = directory.resolve(fileName).normalize();
            if (!target.startsWith(directory)) throw new ApiException("Invalid image path");
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return "/api/user/media/images/" + kind + "/" + fileName;
        } catch (IOException ex) {
            throw new ApiException("Could not upload image");
        }
    }

    public Path resolveImage(String kind, String fileName) {
        Path directory = imageDirectory(kind);
        Path file = directory.resolve(fileName).normalize();
        if (!file.startsWith(directory) || !Files.isRegularFile(file)) throw new ApiException("Image not found");
        return file;
    }

    private Path imageDirectory(String kind) {
        String configured = switch (kind == null ? "" : kind.toLowerCase()) {
            case "thumbnail" -> thumbnailDir;
            case "banner" -> bannerDir;
            default -> throw new ApiException("Image kind must be thumbnail or banner");
        };
        return configuredDirectory(configured);
    }

    private boolean hasValidImageSignature(MultipartFile file, String contentType) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            if ("image/jpeg".equals(contentType)) return header.length >= 3 && (header[0] & 0xff) == 0xff && (header[1] & 0xff) == 0xd8 && (header[2] & 0xff) == 0xff;
            if ("image/png".equals(contentType)) return header.length >= 8 && (header[0] & 0xff) == 0x89 && header[1] == 0x50 && header[2] == 0x4e && header[3] == 0x47 && header[4] == 0x0d && header[5] == 0x0a && header[6] == 0x1a && header[7] == 0x0a;
            return header.length >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F' && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
        } catch (IOException ex) {
            return false;
        }
    }

    public String storeProfilePhoto(Integer profileId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("Profile photo is required");
        }
        if (file.getSize() > MAX_PROFILE_PHOTO_SIZE) {
            throw new ApiException("Profile photo must be 5 MB or smaller");
        }
        String extension = PROFILE_PHOTO_EXTENSIONS.get(file.getContentType());
        if (extension == null) {
            throw new ApiException("Only JPG, PNG and WEBP profile photos are allowed");
        }
        try {
            Path photoPath = configuredDirectory(profilePhotoDir);
            Files.createDirectories(photoPath);
            String fileName = "profile-" + profileId + "-" + UUID.randomUUID() + extension;
            Files.copy(file.getInputStream(), photoPath.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            return fileName;
        } catch (IOException ex) {
            throw new ApiException("Could not upload profile photo");
        }
    }

    public Path resolveProfilePhoto(String fileName) {
        Path photoPath = configuredDirectory(profilePhotoDir);
        Path file = photoPath.resolve(fileName).normalize();
        if (!file.startsWith(photoPath) || !Files.isRegularFile(file)) {
            throw new ApiException("Profile photo not found");
        }
        return file;
    }

    public void deleteProfilePhoto(String fileName) {
        if (fileName == null || fileName.isBlank()) return;
        Path photoPath = configuredDirectory(profilePhotoDir);
        Path file = photoPath.resolve(fileName).normalize();
        if (!file.startsWith(photoPath)) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // A stale old photo should not fail an otherwise successful profile update.
        }
    }

    private Path configuredDirectory(String configuredPath) {
        Path configured = Paths.get(configuredPath);
        if (configured.isAbsolute()) {
            return configured.normalize();
        }

        Path workingDirectory = Paths.get("").toAbsolutePath().normalize();
        Path applicationDirectory = new ApplicationHome(FileStorageService.class)
                .getDir().toPath().toAbsolutePath().normalize();

        Path existing = findExistingDirectory(workingDirectory, configured);
        if (existing != null) {
            return existing;
        }

        existing = findExistingDirectory(applicationDirectory, configured);
        if (existing != null) {
            return existing;
        }

        Path projectDirectory = findProjectDirectory(applicationDirectory);
        return (projectDirectory == null ? applicationDirectory : projectDirectory)
                .resolve(configured).normalize();
    }

    private Path findExistingDirectory(Path start, Path configured) {
        Path current = start;
        for (int depth = 0; current != null && depth < 5; depth++) {
            Path candidate = current.resolve(configured).normalize();
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            current = current.getParent();
        }
        return null;
    }

    private Path findProjectDirectory(Path start) {
        Path current = start;
        for (int depth = 0; current != null && depth < 5; depth++) {
            if (Files.isRegularFile(current.resolve("pom.xml"))) {
                return current;
            }
            current = current.getParent();
        }
        return null;
    }
}
