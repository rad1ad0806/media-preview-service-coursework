package ru.mirea.bakhtyar.preview.web;

import java.io.IOException;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import ru.mirea.bakhtyar.preview.model.MediaException;

@RestControllerAdvice
public class ErrorHandler {
    @ExceptionHandler(MediaException.class)
    public ResponseEntity<Map<String, String>> media(MediaException exc) {
        return ResponseEntity.status(exc.status()).body(Map.of("detail", exc.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> tooLarge() {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body(Map.of("detail", "Файл превышает лимит 50 МиБ"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalid(IllegalArgumentException exc) {
        return ResponseEntity.unprocessableEntity().body(Map.of("detail", exc.getMessage()));
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<Map<String, String>> io() {
        return ResponseEntity.internalServerError().body(Map.of("detail", "Ошибка хранения или обработки файла"));
    }
}
