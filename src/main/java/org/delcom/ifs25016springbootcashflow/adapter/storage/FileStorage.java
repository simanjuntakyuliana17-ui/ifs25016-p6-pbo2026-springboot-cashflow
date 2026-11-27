package org.delcom.ifs25016springbootcashflow.adapter.storage;

import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.ValidationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Menyimpan upload ke UPLOAD_DIR dengan nama UUID + ekstensi; mengembalikan nama file relatif. */
public class FileStorage {

    private static final Set<String> ALLOWED = Set.of("png", "jpg", "jpeg", "gif", "webp");

    private final Path directory;

    public FileStorage(String uploadDir) {
        this.directory = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public Path directory() {
        return directory;
    }

    public String store(String originalName, byte[] content) throws DomainException {
        if (content == null || content.length == 0) {
            throw new ValidationException("File kosong");
        }
        String ext = extensionOf(originalName);
        if (!ALLOWED.contains(ext)) {
            throw new ValidationException("Format file harus salah satu dari: " + String.join(", ", ALLOWED));
        }
        String name = UUID.randomUUID() + "." + ext;
        try {
            Files.createDirectories(directory);
            Files.write(directory.resolve(name), content);
            return name;
        } catch (IOException e) {
            throw new DomainException("Gagal menyimpan file", e);
        }
    }

    private static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
