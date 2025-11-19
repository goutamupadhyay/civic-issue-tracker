package com.civicissue.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class FileStorageService {

    @Value("${file.upload.path:src/main/resources/static/uploads/}")
    private String uploadPath;

    /**
     * Store a single image file
     * @param file MultipartFile to store
     * @return Relative path to the stored file (for serving via static resources)
     */
    public String storeImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty or null");
        }

        // Validate file type
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("File must be an image");
        }

        // Create upload directory if it doesn't exist
        Path uploadDir = Paths.get(uploadPath);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String uniqueFilename = UUID.randomUUID().toString() + extension;

        // Save file
        Path filePath = uploadDir.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Return relative path for serving via static resources
        return "/uploads/" + uniqueFilename;
    }

    /**
     * Store multiple image files
     * @param files List of MultipartFiles to store
     * @return List of relative paths to stored files
     */
    public List<String> storeImages(List<MultipartFile> files) throws IOException {
        List<String> imagePaths = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                String path = storeImage(file);
                imagePaths.add(path);
            }
        }
        return imagePaths;
    }

    /**
     * Delete an image file
     * @param imagePath Relative path to the image
     */
    public void deleteImage(String imagePath) throws IOException {
        if (imagePath == null || imagePath.isEmpty()) {
            return;
        }

        // Remove leading slash if present
        String cleanPath = imagePath.startsWith("/") ? imagePath.substring(1) : imagePath;
        
        // Construct full path
        Path filePath = Paths.get("src/main/resources/static", cleanPath);
        
        if (Files.exists(filePath)) {
            Files.delete(filePath);
        }
    }

    /**
     * Delete multiple image files
     * @param imagePaths List of relative paths to images
     */
    public void deleteImages(List<String> imagePaths) throws IOException {
        for (String imagePath : imagePaths) {
            deleteImage(imagePath);
        }
    }

    /**
     * Get the full path for a relative image path
     * @param relativePath Relative path (e.g., /uploads/image.jpg)
     * @return Full path to the file
     */
    public Path getFullPath(String relativePath) {
        String cleanPath = relativePath.startsWith("/") ? relativePath.substring(1) : relativePath;
        return Paths.get("src/main/resources/static", cleanPath);
    }
}

