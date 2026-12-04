package ru.mirea.bakhtyar.preview.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.bakhtyar.preview.model.MediaException;
import ru.mirea.bakhtyar.preview.model.MediaRecord;
import ru.mirea.bakhtyar.preview.repository.MediaRepository;

@Service
public class MediaService {
    public record UploadResult(MediaRecord item, boolean deduplicated) { }

    private final MediaRepository repository;
    private final MediaProcessor processor;
    private final Path items;
    private final Path staging;
    private final long maxBytes;

    public MediaService(MediaRepository repository, MediaProcessor processor,
                        @Value("${media.data-dir:data}") String dataDir,
                        @Value("${media.max-bytes:52428800}") long maxBytes) throws IOException {
        this.repository = repository;
        this.processor = processor;
        Path root = Path.of(dataDir).toAbsolutePath().normalize();
        this.items = Files.createDirectories(root.resolve("items"));
        this.staging = Files.createDirectories(root.resolve("staging"));
        this.maxBytes = maxBytes;
    }

    public UploadResult create(MultipartFile upload) throws IOException {
        String rawName = upload.getOriginalFilename() == null ? "" : upload.getOriginalFilename();
        String cleanName = rawName.replace('\\', '/');
        cleanName = cleanName.substring(cleanName.lastIndexOf('/') + 1);
        if (cleanName.isBlank()) throw new MediaException("Имя файла обязательно", HttpStatus.UNPROCESSABLE_ENTITY);
        String originalName = cleanName.substring(0, Math.min(cleanName.length(), 200));
        Path staged = Files.createTempFile(staging, "upload-", ".tmp");
        Path itemDir = null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long total = 0;
            try (InputStream input = upload.getInputStream(); var output = Files.newOutputStream(staged)) {
                byte[] buffer = new byte[1024 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > maxBytes) throw new MediaException("Файл превышает лимит 50 МиБ", HttpStatus.CONTENT_TOO_LARGE);
                    digest.update(buffer, 0, count);
                    output.write(buffer, 0, count);
                }
            }
            if (total == 0) throw new MediaException("Пустой файл", HttpStatus.UNPROCESSABLE_ENTITY);
            MediaProcessor.Type type = processor.detect(staged, originalName);
            String hash = HexFormat.of().formatHex(digest.digest());
            var existing = repository.byHash(hash);
            if (existing.isPresent()) return new UploadResult(existing.get(), true);

            String id = UUID.randomUUID().toString();
            itemDir = Files.createDirectories(items.resolve(id));
            Path original = itemDir.resolve("original." + type.extension());
            Files.move(staged, original);
            MediaProcessor.Dimensions dimensions = processor.process(original, itemDir, type.kind());
            MediaRecord media = new MediaRecord(id, hash, originalName, type.kind(), total,
                    dimensions.width(), dimensions.height(), Instant.now());
            try {
                repository.add(media);
            } catch (DuplicateKeyException duplicate) {
                deleteDirectory(itemDir);
                return new UploadResult(repository.byHash(hash).orElseThrow(), true);
            }
            return new UploadResult(media, false);
        } catch (NoSuchAlgorithmException exc) {
            throw new IllegalStateException("SHA-256 unavailable", exc);
        } catch (IOException | RuntimeException exc) {
            if (itemDir != null) deleteDirectory(itemDir);
            throw exc;
        } finally {
            Files.deleteIfExists(staged);
        }
    }

    public List<MediaRecord> list(int limit) { return repository.list(limit); }

    public MediaRecord get(String id) {
        return repository.find(id).orElseThrow(() ->
                new MediaException("Медиафайл не найден", HttpStatus.NOT_FOUND));
    }

    public Path variant(String id, String variant) {
        get(id);
        if (!variant.equals("preview") && !variant.equals("thumbnail")) {
            throw new MediaException("Вариант не найден", HttpStatus.NOT_FOUND);
        }
        Path file = items.resolve(id).resolve(variant + ".jpg");
        if (!Files.isRegularFile(file)) throw new MediaException("Файл варианта не найден", HttpStatus.NOT_FOUND);
        return file;
    }

    public void delete(String id) throws IOException {
        get(id);
        repository.delete(id);
        deleteDirectory(items.resolve(id));
    }

    private void deleteDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var files = Files.list(dir)) {
            for (Path file : files.toList()) Files.deleteIfExists(file);
        }
        Files.deleteIfExists(dir);
    }
}

