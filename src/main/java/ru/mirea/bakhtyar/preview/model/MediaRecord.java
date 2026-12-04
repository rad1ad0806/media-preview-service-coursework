package ru.mirea.bakhtyar.preview.model;

import java.time.Instant;

public record MediaRecord(String id, String sha256, String originalName, String kind,
                          long bytes, int width, int height, Instant createdAt) { }

