package com.claimit.photo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Keeps photos in a folder. The database stores only the file name. */
@Service
public class PhotoService {

    private static final Logger log = LoggerFactory.getLogger(PhotoService.class);

    private final Path folder;

    public PhotoService(@Value("${claimit.photo-dir}") String folder) throws IOException {
        this.folder = Files.createDirectories(Path.of(folder).toAbsolutePath().normalize());
    }

    /** Returns the new file name, or null when no photo was added. */
    public String store(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            return null;
        }
        try {
            byte[] jpeg = PhotoProcessor.toSmallJpeg(upload.getBytes());
            // A random name: the name chosen by the user is never used.
            String name = UUID.randomUUID() + ".jpg";
            Files.write(folder.resolve(name), jpeg);
            return name;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the photo", e);
        }
    }

    public Resource load(String name) {
        return new FileSystemResource(folder.resolve(name));
    }

    public void delete(String name) {
        if (name == null) {
            return;
        }
        try {
            Files.deleteIfExists(folder.resolve(name));
        } catch (IOException e) {
            log.warn("Could not delete photo {}", name, e);
        }
    }
}
