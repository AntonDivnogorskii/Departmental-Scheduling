package com.andi.SchedulePlanning.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.time.Instant;
import java.util.List;

/**
 * Тело любого ответа с ошибкой.
 *
 * @param message текст для пользователя (по-русски)
 * @param details подробности, например список невалидных полей; всегда массив, возможно пустой
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details) {

    public static ApiError of(HttpStatusCode status, String message, String path, List<String> details) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        String reason = resolved != null ? resolved.getReasonPhrase() : String.valueOf(status.value());
        return new ApiError(Instant.now(), status.value(), reason, message, path, details);
    }
}