package com.example.gemini.service;

import com.example.gemini.dto.GenerateRequest;
import com.example.gemini.dto.GenerateResponse;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public interface GeminiService {
    GenerateResponse generate(GenerateRequest request);
    CompletableFuture<GenerateResponse> generateAsync(GenerateRequest request);
    Map<String, Object> checkHealth();
}