package ru.mirea.bakhtyar.preview.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.annotation.PostConstruct;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.mirea.bakhtyar.preview.model.MediaRecord;

@Repository
public class MediaRepository {
    private final JdbcTemplate jdbc;

    public MediaRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @PostConstruct
    public void initialize() {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS media (
                id VARCHAR(36) PRIMARY KEY,
                sha256 VARCHAR(64) NOT NULL UNIQUE,
                original_name VARCHAR(200) NOT NULL,
                kind VARCHAR(10) NOT NULL,
                bytes BIGINT NOT NULL,
                width INT NOT NULL,
                height INT NOT NULL,
                created_at TIMESTAMP WITH TIME ZONE NOT NULL
            )
            """);
    }

    private static final RowMapper<MediaRecord> MAPPER = (rs, row) -> map(rs);

    private static MediaRecord map(ResultSet rs) throws SQLException {
        return new MediaRecord(rs.getString("id"), rs.getString("sha256"),
                rs.getString("original_name"), rs.getString("kind"),
                rs.getLong("bytes"), rs.getInt("width"), rs.getInt("height"),
                rs.getObject("created_at", java.time.OffsetDateTime.class).toInstant());
    }

    public Optional<MediaRecord> find(String id) {
        return jdbc.query("SELECT * FROM media WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    public Optional<MediaRecord> byHash(String sha256) {
        return jdbc.query("SELECT * FROM media WHERE sha256 = ?", MAPPER, sha256).stream().findFirst();
    }

    public List<MediaRecord> list(int limit) {
        return jdbc.query("SELECT * FROM media ORDER BY created_at DESC LIMIT ?", MAPPER, limit);
    }

    public void add(MediaRecord media) throws DuplicateKeyException {
        jdbc.update("""
            INSERT INTO media (id, sha256, original_name, kind, bytes, width, height, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """, media.id(), media.sha256(), media.originalName(), media.kind(),
                media.bytes(), media.width(), media.height(), media.createdAt());
    }

    public void delete(String id) { jdbc.update("DELETE FROM media WHERE id = ?", id); }
}
