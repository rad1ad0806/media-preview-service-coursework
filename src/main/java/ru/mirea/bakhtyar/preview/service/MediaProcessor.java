package ru.mirea.bakhtyar.preview.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ru.mirea.bakhtyar.preview.model.MediaException;

@Component
public class MediaProcessor {
    private static final Set<String> IMAGES = Set.of("jpg", "jpeg", "png", "gif");
    private static final Set<String> VIDEOS = Set.of("mp4", "mov", "webm");
    private static final long MAX_PIXELS = 40_000_000L;

    public record Type(String kind, String extension) { }
    public record Dimensions(int width, int height) { }

    public Type detect(Path file, String filename) throws IOException {
        int dot = filename.lastIndexOf('.');
        String extension = dot < 0 ? "" : filename.substring(dot + 1).toLowerCase();
        if (IMAGES.contains(extension)) {
            try (ImageInputStream stream = ImageIO.createImageInputStream(file.toFile())) {
                if (stream == null) throw new MediaException("Недопустимое изображение", HttpStatus.UNPROCESSABLE_ENTITY);
                Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
                if (!readers.hasNext()) throw new MediaException("Недопустимое изображение", HttpStatus.UNPROCESSABLE_ENTITY);
                ImageReader reader = readers.next();
                try {
                    reader.setInput(stream);
                    String expected = extension.equals("jpg") ? "jpeg" : extension;
                    if (!reader.getFormatName().equalsIgnoreCase(expected)) {
                        throw new MediaException("Содержимое изображения не соответствует расширению", HttpStatus.UNPROCESSABLE_ENTITY);
                    }
                    if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                        throw new MediaException("Изображение превышает 40 мегапикселей", HttpStatus.UNPROCESSABLE_ENTITY);
                    }
                } finally { reader.dispose(); }
            }
            return new Type("image", extension);
        }
        if (VIDEOS.contains(extension)) {
            byte[] header;
            try (var input = Files.newInputStream(file)) { header = input.readNBytes(32); }
            boolean iso = (extension.equals("mp4") || extension.equals("mov"))
                    && header.length >= 12 && header[4] == 'f' && header[5] == 't'
                    && header[6] == 'y' && header[7] == 'p';
            boolean webm = extension.equals("webm") && header.length >= 4
                    && (header[0] & 0xff) == 0x1a && (header[1] & 0xff) == 0x45
                    && (header[2] & 0xff) == 0xdf && (header[3] & 0xff) == 0xa3;
            if (!iso && !webm) {
                throw new MediaException("Содержимое видео не соответствует расширению", HttpStatus.UNPROCESSABLE_ENTITY);
            }
            return new Type("video", extension);
        }
        throw new MediaException("Допустимы JPEG, PNG, GIF, MP4, MOV и WebM", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    public Dimensions process(Path source, Path directory, String kind) throws IOException {
        Path frame = directory.resolve("frame.png");
        Path imagePath = source;
        if (kind.equals("video")) {
            extractFrame(source, frame);
            imagePath = frame;
        }
        try {
            BufferedImage image = ImageIO.read(imagePath.toFile());
            if (image == null || (long) image.getWidth() * image.getHeight() > MAX_PIXELS) {
                throw new MediaException("Не удалось декодировать кадр", HttpStatus.UNPROCESSABLE_ENTITY);
            }
            writeVariant(image, directory.resolve("preview.jpg"), 1024);
            writeVariant(image, directory.resolve("thumbnail.jpg"), 256);
            return new Dimensions(image.getWidth(), image.getHeight());
        } finally {
            Files.deleteIfExists(frame);
        }
    }

    private void writeVariant(BufferedImage source, Path output, int maxSide) throws IOException {
        double ratio = Math.min(1.0, Math.min((double) maxSide / source.getWidth(),
                (double) maxSide / source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * ratio));
        int height = Math.max(1, (int) Math.round(source.getHeight() * ratio));
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally { graphics.dispose(); }
        if (!ImageIO.write(result, "jpg", output.toFile())) {
            throw new IOException("JPEG encoder unavailable");
        }
    }

    private void extractFrame(Path source, Path target) throws IOException {
        String ffmpeg = System.getenv().getOrDefault("FFMPEG_PATH", "ffmpeg");
        for (int second : new int[]{1, 0}) {
            Process process = new ProcessBuilder(ffmpeg, "-nostdin", "-hide_banner",
                    "-loglevel", "error", "-ss", Integer.toString(second), "-i",
                    source.toString(), "-frames:v", "1", "-y", target.toString())
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            try {
                if (!process.waitFor(20, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    throw new MediaException("Превышено время обработки видео", HttpStatus.UNPROCESSABLE_ENTITY);
                }
            } catch (InterruptedException exc) {
                Thread.currentThread().interrupt();
                throw new IOException("Обработка прервана", exc);
            }
            if (process.exitValue() == 0 && Files.exists(target) && Files.size(target) > 0) return;
        }
        throw new MediaException("Не удалось извлечь кадр из видео", HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
