package ru.mirea.bakhtyar.preview.web;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.bakhtyar.preview.model.MediaResponse;
import ru.mirea.bakhtyar.preview.service.MediaService;

@RestController
public class MediaController {
    private final MediaService service;

    public MediaController(MediaService service) { this.service = service; }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "ok"); }

    @PostMapping(path = "/api/v1/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MediaResponse> upload(@RequestPart("file") MultipartFile file) throws IOException {
        MediaService.UploadResult result = service.create(file);
        return ResponseEntity.status(201).body(MediaResponse.from(result.item(), result.deduplicated()));
    }

    @GetMapping("/api/v1/media")
    public List<MediaResponse> list(@RequestParam(defaultValue = "100") int limit) {
        if (limit < 1 || limit > 100) throw new IllegalArgumentException("limit должен быть от 1 до 100");
        return service.list(limit).stream().map(item -> MediaResponse.from(item, false)).toList();
    }

    @GetMapping("/api/v1/media/{id}")
    public MediaResponse get(@PathVariable String id) {
        return MediaResponse.from(service.get(id), false);
    }

    @GetMapping("/api/v1/media/{id}/{variant}")
    public ResponseEntity<FileSystemResource> variant(@PathVariable String id, @PathVariable String variant) {
        Path file = service.variant(id, variant);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofHours(1)))
                .body(new FileSystemResource(file));
    }

    @DeleteMapping("/api/v1/media/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) throws IOException {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}

