package com.andi.SchedulePlanning.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.util.List;

/**
 * Единое место обработки ошибок REST-контроллеров.
 * Ограничен пакетом controller, чтобы не перехватывать ошибки Swagger UI.
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.andi.SchedulePlanning.controller")
public class GlobalExceptionHandler {

    // ---------- Наши исключения ----------

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, List.of());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiError> handleBusinessRule(BusinessRuleException ex, HttpServletRequest request) {
        return build(ex.getStatus(), ex.getMessage(), request, List.of());
    }

    // ---------- Ошибки запроса ----------

    /** Не прошла валидация тела запроса (@Valid на DTO). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleBodyValidation(MethodArgumentNotValidException ex,
                                                         HttpServletRequest request) {
        List<String> details = ex.getBindingResult().getAllErrors().stream()
                .map(GlobalExceptionHandler::describe)
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Некорректные данные запроса", request, details);
    }

    /** Битый JSON, неверная дата или значение enum. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException ex,
                                                     HttpServletRequest request) {
        String cause = NestedExceptionUtils.getMostSpecificCause(ex).getMessage();
        List<String> details = cause == null ? List.of() : List.of(firstLine(cause));
        return build(HttpStatus.BAD_REQUEST,
                "Не удалось прочитать тело запроса: проверьте формат JSON и значения полей", request, details);
    }

    /** Например, /api/teachers/abc или неверная дата в параметре. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                       HttpServletRequest request) {
        String message = "Параметр '" + ex.getName() + "' имеет неверное значение: " + ex.getValue();
        return build(HttpStatus.BAD_REQUEST, message, request, List.of());
    }

    // ---------- Ограничения БД ----------

    /** Сработало ограничение БД: FK, уникальность, NOT NULL, CHECK. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleIntegrity(DataIntegrityViolationException ex,
                                                    HttpServletRequest request) {
        log.warn("Нарушение целостности данных: {}", NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
        return build(HttpStatus.CONFLICT, integrityMessage(sqlState(ex), request.getMethod()), request, List.of());
    }

    // ---------- Всё остальное ----------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleOther(Exception ex, HttpServletRequest request) {
        // Стандартные ошибки Spring MVC (нет обязательного параметра и т.п.) несут свой статус
        if (ex instanceof ErrorResponse errorResponse) {
            HttpStatusCode status = errorResponse.getStatusCode();
            String detail = errorResponse.getBody().getDetail();
            ApiError body = ApiError.of(status, detail != null ? detail : "Ошибка запроса",
                    request.getRequestURI(), List.of());
            return ResponseEntity.status(status).headers(errorResponse.getHeaders()).body(body);
        }
        log.error("Необработанная ошибка: {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера", request, List.of());
    }

    // ---------- Вспомогательное ----------

    private static ResponseEntity<ApiError> build(HttpStatus status, String message,
                                                  HttpServletRequest request, List<String> details) {
        return ResponseEntity.status(status)
                .body(ApiError.of(status, message, request.getRequestURI(), details));
    }

    private static String describe(ObjectError error) {
        if (error instanceof FieldError fieldError) {
            return fieldError.getField() + ": " + fieldError.getDefaultMessage();
        }
        return error.getDefaultMessage();
    }

    private static String firstLine(String text) {
        int end = text.indexOf('\n');
        return end < 0 ? text : text.substring(0, end);
    }

    /** SQLSTATE из цепочки причин (23xxx: нарушения ограничений). */
    private static String sqlState(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && sql.getSQLState() != null) {
                return sql.getSQLState();
            }
        }
        return null;
    }

    private static String integrityMessage(String sqlState, String httpMethod) {
        if (sqlState == null) {
            return "Данные нарушают ограничения целостности базы данных";
        }
        return switch (sqlState) {
            case "23503" -> "DELETE".equals(httpMethod)
                    ? "Нельзя удалить запись: на неё ссылаются другие данные"
                    : "Запись ссылается на несуществующие данные";
            case "23505" -> "Такая запись уже существует";
            case "23502" -> "Не заполнено обязательное поле";
            case "23514" -> "Значения не проходят проверку ограничений базы данных";
            default -> "Данные нарушают ограничения целостности базы данных";
        };
    }
}