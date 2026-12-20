package com.andi.SchedulePlanning.exception;

import org.springframework.http.HttpStatus;

/**
 * Нарушено правило предметной области: дубликат, конфликт в расписании, недопустимое сочетание полей.
 * 409 CONFLICT по умолчанию; для неверных входных данных используй BAD_REQUEST.
 */
public class BusinessRuleException extends RuntimeException {

    private final HttpStatus status;

    public BusinessRuleException(String message) {
        this(message, HttpStatus.CONFLICT);
    }

    public BusinessRuleException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}