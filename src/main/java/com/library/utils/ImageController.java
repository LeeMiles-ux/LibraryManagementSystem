package com.library.utils;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.UUID;

public class ImageController {
    private static final Logger logger = LogManager.getLogger(ImageController.class);

    // For development (when running from IDE) – fallback only
    private static final String DEV_IMAGE_DIR = "src/main/resources/images/";
    private static final String COVERS_DIR = "images/covers/";

    static {
        try {
            // Create covers directory in the user's home/.libraryapp for runtime storage
            String userHome = System.getProperty("user.home");
            Path appDir = Paths.get(userHome, ".libraryapp", "covers");
            Files.createDirectories(appDir);
            logger.info("Image storage directory: " + appDir.toAbsolutePath());
        } catch (IOException e) {
            logger.error("Could not create image directories: " + e.getMessage());
        }
    }

    /**
     * Load an image from resources (works in IDE and from JAR).
     * First tries classpath resource, then falls back to file system (dev mode).
     */
    public static Image loadImage(String imageName) {
        // Try loading from classpath (works in JAR)
        InputStream is = ImageController.class.getResourceAsStream("/images/" + imageName);
        if (is != null) {
            return new Image(is);
        }

        // Fallback: try loading from file system (development mode)
        try {
            File file = new File(DEV_IMAGE_DIR + imageName);
            if (file.exists()) {
                return new Image(file.toURI().toString());
            }
        } catch (Exception e) {
            logger.warn("Could not load image from file system: " + imageName);
        }

        // Final fallback: use empty bookshelf placeholder
        InputStream placeholder = ImageController.class.getResourceAsStream("/images/empty_bookshelf.png");
        if (placeholder != null) {
            return new Image(placeholder);
        }

        logger.warn("Image not found and no placeholder: " + imageName);
        return null;
    }

    /**
     * Set image for general use (e.g., book covers) with default 150x200 sizing.
     */
    public static void setImageViewImage(ImageView imageView, String imageName) {
        Image image = loadImage(imageName);
        if (image != null) {
            imageView.setImage(image);
            imageView.setPreserveRatio(true);
            imageView.setFitWidth(150);
            imageView.setFitHeight(200);
        }
    }

    /**
     * Set image specifically for logo (different sizing).
     */
    public static void setLogoImage(ImageView imageView, String imageName) {
        Image image = loadImage(imageName);
        if (image != null) {
            imageView.setImage(image);
            imageView.setPreserveRatio(true);
            imageView.setFitWidth(120);
            imageView.setFitHeight(120);
        }
    }

    /**
     * Save a book cover image from a temporary file.
     * @param sourceFile The temporary file selected by user
     * @param isbn The book's ISBN (used for naming)
     * @return Relative path to the saved image (e.g., "covers/9781234567890_uuid.png")
     */
    public static String saveBookCover(File sourceFile, String isbn) throws IOException {
        String extension = getFileExtension(sourceFile);
        String filename = isbn + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;

        // Save to user's home directory under .libraryapp/covers
        String userHome = System.getProperty("user.home");
        Path destination = Paths.get(userHome, ".libraryapp", "covers", filename);
        Files.copy(sourceFile.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);
        logger.info("Book cover saved to: " + destination.toAbsolutePath());

        // Return relative path (to be stored in DB)
        return "covers/" + filename;
    }

    /**
     * Delete a book cover image.
     * @param imagePath The relative path stored in DB (e.g., "covers/filename.png")
     * @return true if deleted or non-existent, false if deletion failed
     */
    public static boolean deleteBookCover(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return true;
        }
        try {
            String userHome = System.getProperty("user.home");
            Path filePath = Paths.get(userHome, ".libraryapp", imagePath);
            return Files.deleteIfExists(filePath);
        } catch (IOException e) {
            logger.error("Could not delete image: " + e.getMessage());
            return false;
        }
    }

    private static String getFileExtension(File file) {
        String name = file.getName();
        int lastDot = name.lastIndexOf('.');
        if (lastDot > 0) {
            return name.substring(lastDot + 1).toLowerCase();
        }
        return "png";
    }
}