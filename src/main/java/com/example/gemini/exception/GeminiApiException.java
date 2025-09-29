package com.example.gemini.exception;

import lombok.Getter;

@Getter
public class GeminiApiException extends RuntimeException {

    private final String requestId;

    public GeminiApiException(String message, String requestId) {
        super(message);
        this.requestId = requestId;
    }

    public GeminiApiException(String message, String requestId, Throwable cause) {
        super(message, cause);
        this.requestId = requestId;
    }
}