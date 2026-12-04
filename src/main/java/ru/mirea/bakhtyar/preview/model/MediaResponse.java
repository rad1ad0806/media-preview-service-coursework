package ru.mirea.bakhtyar.preview.model;

import java.time.Instant;

public record MediaResponse(String id, String name, String kind, long bytes, int width,
                            int height, Instant createdAt, boolean deduplicated,
                            String previewUrl, String thumbnailUrl) {
    public static MediaResponse from(MediaRecord record, boolean deduplicated) {
        String base = "/api/v1/media/" + record.id();
        return new MediaResponse(record.id(), record.originalName(), record.kind(),
                record.bytes(), record.width(), record.height(), record.createdAt(),
                deduplicated, base + "/preview", base + "/thumbnail");
    }
}

