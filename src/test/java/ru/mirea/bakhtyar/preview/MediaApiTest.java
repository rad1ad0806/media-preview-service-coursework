package ru.mirea.bakhtyar.preview;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:previewtest;DB_CLOSE_DELAY=-1",
        "media.data-dir=build/test-media"
})
@AutoConfigureMockMvc
class MediaApiTest {
    @Autowired MockMvc mvc;

    private byte[] imageBytes(Color color) throws Exception {
        BufferedImage image = new BufferedImage(640, 320, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        graphics.setColor(color);
        graphics.fillRect(0, 0, 640, 320);
        graphics.dispose();
        var output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private MockMultipartFile file(String name, byte[] bytes) {
        return new MockMultipartFile("file", name, "application/octet-stream", bytes);
    }

    private String id(String json) { return json.split("\\\"id\\\":\\\"")[1].split("\\\"")[0]; }

    @Test
    void uploadCreatesAspectPreservingPreviewAndDeduplicates() throws Exception {
        byte[] source = imageBytes(Color.ORANGE);
        String first = mvc.perform(multipart("/api/v1/media").file(file("photo.png", source)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.width").value(640))
                .andExpect(jsonPath("$.height").value(320))
                .andExpect(jsonPath("$.deduplicated").value(false))
                .andReturn().getResponse().getContentAsString();
        String mediaId = id(first);
        byte[] thumbnail = mvc.perform(get("/api/v1/media/{id}/thumbnail", mediaId))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andReturn().getResponse().getContentAsByteArray();
        BufferedImage thumb = ImageIO.read(new ByteArrayInputStream(thumbnail));
        assertThat(thumb.getWidth()).isEqualTo(256);
        assertThat(thumb.getHeight()).isEqualTo(128);
        mvc.perform(multipart("/api/v1/media").file(file("same-photo.png", source)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(mediaId))
                .andExpect(jsonPath("$.deduplicated").value(true));
        mvc.perform(get("/api/v1/media/{id}", mediaId)).andExpect(status().isOk());
    }

    @Test
    void rejectsSpoofedAndEmptyFiles() throws Exception {
        mvc.perform(multipart("/api/v1/media").file(file("false.png", "not an image".getBytes())))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(multipart("/api/v1/media").file(file("false.jpg", imageBytes(Color.RED))))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(multipart("/api/v1/media").file(file("empty.png", new byte[0])))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(multipart("/api/v1/media").file(file("note.txt", "hello".getBytes())))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void deleteRemovesMetadataAndVariant() throws Exception {
        String created = mvc.perform(multipart("/api/v1/media").file(file("blue.png", imageBytes(Color.BLUE))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String mediaId = id(created);
        mvc.perform(delete("/api/v1/media/{id}", mediaId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/media/{id}", mediaId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/media/{id}/preview", mediaId)).andExpect(status().isNotFound());
    }

    @Test
    void validatesListLimit() throws Exception {
        mvc.perform(get("/api/v1/media?limit=0")).andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/v1/media?limit=101")).andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/health")).andExpect(status().isOk());
    }
}
