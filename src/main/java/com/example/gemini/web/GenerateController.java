package com.example.gemini.web;

import com.example.gemini.dto.*;
import com.example.gemini.service.GeminiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Gemini API", description = "Google Gemini AI生成接口")
@Validated
@CrossOrigin(origins = "*", maxAge = 3600)
public class GenerateController {

    private final GeminiService geminiService;
    
    @PostMapping(value = "/generate",
                 consumes = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8",
                 produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @Operation(
        summary = "生成文本",
        description = "使用Gemini模型生成文本内容，支持自定义参数",
        responses = {
            @ApiResponse(responseCode = "200", description = "生成成功"),
            @ApiResponse(responseCode = "400", description = "请求参数错误"),
            @ApiResponse(responseCode = "500", description = "服务器内部错误"),
            @ApiResponse(responseCode = "503", description = "服务暂时不可用")
        }
    )
    public ResponseEntity<GenerateResponse> generate(
            @Valid @RequestBody GenerateRequest request,
            @RequestHeader(value = "X-Request-ID", required = false) String requestId) {
        
        log.info("收到生成请求 - RequestID: {}, Model: {}", requestId, request.getModel());
        
        try {
            GenerateResponse response = geminiService.generate(request);
            
            // 添加请求ID到响应头
            return ResponseEntity.ok()
                    .header("X-Request-ID", response.getRequestId())
                    .body(response);
                    
        } catch (Exception e) {
            log.error("生成请求失败", e);
            
            GenerateResponse errorResponse = new GenerateResponse();
            errorResponse.setSuccess(false);
            errorResponse.setError(e.getMessage());
            errorResponse.getMeta().put("errorType", e.getClass().getSimpleName());
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse);
        }
    }
    
    @PostMapping("/generate/async")
    @Operation(
        summary = "异步生成文本",
        description = "异步调用Gemini模型生成文本，适合长时间处理"
    )
    public CompletableFuture<ResponseEntity<GenerateResponse>> generateAsync(
            @Valid @RequestBody GenerateRequest request) {
        
        return geminiService.generateAsync(request)
                .thenApply(response -> ResponseEntity.ok()
                        .header("X-Request-ID", response.getRequestId())
                        .body(response))
                .exceptionally(e -> {
                    log.error("异步生成失败", e);
                    
                    GenerateResponse errorResponse = new GenerateResponse();
                    errorResponse.setSuccess(false);
                    errorResponse.setError("异步处理失败");
                    
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(errorResponse);
                });
    }
    
    @GetMapping("/health")
    @Operation(summary = "健康检查", description = "检查服务及其依赖项的健康状态")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = new LinkedHashMap<>();
        
        // 基础信息
        health.put("service", "gemini-api");
        health.put("status", "UP");
        health.put("timestamp", System.currentTimeMillis());
        
        // Gemini服务状态
        Map<String, Object> geminiHealth = geminiService.checkHealth();
        health.put("gemini", geminiHealth);
        
        // 根据组件状态调整整体状态
        if ("unhealthy".equals(geminiHealth.get("status"))) {
            health.put("status", "DOWN");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(health);
        }
        
        // JVM信息
        health.put("jvm", getJvmInfo());
        
        return ResponseEntity.ok(health);
    }
    
    @GetMapping("/models")
    @Operation(summary = "获取可用模型列表", description = "返回所有可用的Gemini模型")
    public ResponseEntity<Map<String, Object>> getModels() {
        Map<String, Object> models = new LinkedHashMap<>();
        
        models.put("default", "gemini-2.5-flash");
        models.put("available", List.of(
            Map.of(
                "id", "gemini-2.5-flash",
                "name", "Gemini 2.5 Flash",
                "description", "快速响应，适合一般任务",
                "maxTokens", 8192
            ),
            Map.of(
                "id", "gemini-2.5-pro",
                "name", "Gemini 2.5 Pro",
                "description", "高级模型，适合复杂任务",
                "maxTokens", 32768
            ),
            Map.of(
                "id", "gemini-2.0-flash-lite",
                "name", "Gemini 2.0 Flash Lite",
                "description", "轻量级模型，最快响应",
                "maxTokens", 4096
            )
        ));
        
        return ResponseEntity.ok(models);
    }
    
    @GetMapping("/info")
    @Operation(summary = "获取API信息", description = "返回API的基本信息")
    public ResponseEntity<Map<String, Object>> getInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("version", "1.0.0");
        info.put("description", "Google Gemini AI 生成服务");
        info.put("contact", "https://example.com/contact");
        return ResponseEntity.ok(info);
    }
    
    private Map<String, Object> getJvmInfo() {
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory() / 1024 / 1024;
        long totalMemory = runtime.totalMemory() / 1024 / 1024;
        long freeMemory = runtime.freeMemory() / 1024 / 1024;
        long usedMemory = totalMemory - freeMemory;
        
        return Map.of(
            "maxMemory", maxMemory + "MB",
            "totalMemory", totalMemory + "MB",
            "usedMemory", usedMemory + "MB",
            "freeMemory", freeMemory + "MB",
            "processors", runtime.availableProcessors(),
            "usage", String.format("%.2f%%", (double) usedMemory / maxMemory * 100)
        );
    }
}