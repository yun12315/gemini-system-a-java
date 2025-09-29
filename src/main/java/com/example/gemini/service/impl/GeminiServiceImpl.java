package com.example.gemini.service.impl;

import com.example.gemini.dto.GenerateRequest;
import com.example.gemini.dto.GenerateResponse;
import com.example.gemini.exception.GeminiApiException;
import com.example.gemini.service.GeminiService;
import com.example.gemini.util.RequestIdGenerator;
import com.google.genai.Client;
import com.google.genai.types.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiServiceImpl implements GeminiService {

    private final Client genAiClient;
    private final RequestIdGenerator requestIdGenerator;
    
    @Value("${gemini.model.default:gemini-2.5-flash}")
    private String defaultModel;
    
    @Value("${gemini.system.prompt:你是一个乐于助人的AI助手。默认使用简体中文回答。}")
    private String systemPrompt;
    
    @Value("${gemini.temperature:0.7}")
    private double defaultTemperature;
    
    @Value("${gemini.max-tokens:512}")
    private int defaultMaxTokens;
    
    // 健康检查缓存
    private final Map<String, Object> healthCache = new ConcurrentHashMap<>();
    private volatile long lastHealthCheck = 0;
    private static final long HEALTH_CHECK_CACHE_MS = 30000;

    @Override
    @Retryable(
        value = {Exception.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public GenerateResponse generate(GenerateRequest request) {
        String requestId = requestIdGenerator.generate();
        long startTime = System.currentTimeMillis();
        
        log.info("[{}] 开始处理生成请求 - 模型: {}, Prompt长度: {}", 
                requestId, getModel(request), request.getPrompt().length());
        
        try {
            // 构建配置
            GenerateContentConfig config = buildConfig(request);
            log.debug("[{}] 构建配置完成 - temperature: {}, maxTokens: {}",
                    requestId, config.temperature(), config.maxOutputTokens());

            // 构建内容
            Content content = buildContents(request);
            log.debug("[{}] 构建内容完成 - 内容长度: {}",
                    requestId, request.getPrompt().length());

            // 调用API
            log.info("[{}] 开始调用Gemini API - 模型: {}", requestId, getModel(request));
            GenerateContentResponse response = genAiClient.models
                    .generateContent(getModel(request), content, config);
            log.info("[{}] Gemini API调用完成", requestId);
            
            // 解析响应
            GenerateResponse result = parseResponse(response, request, requestId);
            
            // 记录性能指标
            long duration = System.currentTimeMillis() - startTime;
            result.getMeta().put("duration", duration + "ms");
            result.getMeta().put("requestId", requestId);
            
            log.info("[{}] 请求处理完成 - 耗时: {}ms, 响应长度: {}", 
                    requestId, duration, result.getText().length());
            
            return result;
            
        } catch (Exception e) {
            log.error("[{}] 生成内容失败: {}", requestId, e.getMessage(), e);
            throw new GeminiApiException("生成内容失败: " + e.getMessage(), requestId, e);
        }
    }
    
    @Override
    @Async
    public CompletableFuture<GenerateResponse> generateAsync(GenerateRequest request) {
        return CompletableFuture.supplyAsync(() -> generate(request));
    }
    
    @Override
    @Cacheable(value = "healthCheck", unless = "#result['status'] == 'unhealthy'")
    public Map<String, Object> checkHealth() {
        // 使用缓存避免频繁检查
        if (!healthCache.isEmpty() && 
            (System.currentTimeMillis() - lastHealthCheck) < HEALTH_CHECK_CACHE_MS) {
            return healthCache;
        }
        
        Map<String, Object> health = new LinkedHashMap<>();
        
        try {
            // 执行轻量级验证
            performHealthCheck();
            
            health.put("status", "healthy");
            health.put("message", "API连接正常");
            health.put("lastCheck", new Date());
            
            healthCache.clear();
            healthCache.putAll(health);
            lastHealthCheck = System.currentTimeMillis();
            
            log.debug("健康检查通过");
            
        } catch (Exception e) {
            health.put("status", "unhealthy");
            health.put("error", e.getMessage());
            health.put("errorType", e.getClass().getSimpleName());
            health.put("lastCheck", new Date());
            
            log.warn("健康检查失败: {}", e.getMessage());
        }
        
        return health;
    }
    
    private void performHealthCheck() throws Exception {
        GenerateContentConfig testConfig = GenerateContentConfig.builder()
                .temperature(0.1f)
                .maxOutputTokens(1)
                .build();
        
        Content testContent = Content.fromParts(Part.fromText("ping"));
        
        GenerateContentResponse response = genAiClient.models
                .generateContent("gemini-2.0-flash-lite", testContent, testConfig);
        
        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            throw new IllegalStateException("健康检查响应无效");
        }
    }
    
    private GenerateContentConfig buildConfig(GenerateRequest request) {
        // 根据模型调整默认最大令牌数
        int maxTokens = Objects.requireNonNullElse(request.getMaxTokens(), getDefaultMaxTokensForModel(getModel(request)));

        return GenerateContentConfig.builder()
                .temperature(request.getTemperature() != null ? request.getTemperature().floatValue() : (float)defaultTemperature)
                .maxOutputTokens(maxTokens)
                .topP(request.getTopP() != null ? request.getTopP().floatValue() : 0.95f)
                .topK(request.getTopK() != null ? request.getTopK().floatValue() : 40.0f)
                .build();
    }

    private int getDefaultMaxTokensForModel(String model) {
        return switch (model) {
            case "gemini-2.5-pro" -> 4096;  // 进一步增加Pro模型的默认令牌数
            case "gemini-2.0-flash-lite" -> 1024;
            default -> defaultMaxTokens; // gemini-2.5-flash 使用默认值
        };
    }
    
    private Content buildContents(GenerateRequest request) {
        // 处理UTF-8编码问题，确保中文文本正确处理
        String userPrompt = request.getPrompt();
        try {
            // 确保文本使用UTF-8编码
            userPrompt = new String(userPrompt.getBytes("UTF-8"), "UTF-8");
        } catch (Exception e) {
            log.warn("UTF-8编码处理警告: {}", e.getMessage());
        }

        // 构建系统提示词和用户提示词
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            String combinedPrompt = "System: " + systemPrompt + "\n\nUser: " + userPrompt;
            return Content.fromParts(Part.fromText(combinedPrompt));
        } else {
            return Content.fromParts(Part.fromText(userPrompt));
        }
    }
    
    private GenerateResponse parseResponse(GenerateContentResponse response,
                                          GenerateRequest request,
                                          String requestId) {
        GenerateResponse result = new GenerateResponse();
        result.setModel(getModel(request));
        result.setRequestId(requestId);
        result.setSuccess(true);

        try {
            // 增强的响应解析
            String text = "";

            // 调试信息
            log.debug("[{}] 原始响应对象: {}", requestId, response);
            log.debug("[{}] 候选者数量: {}", requestId,
                     response.candidates().map(List::size).orElse(0));

            // 尝试多种方式提取文本
            if (response.text() != null && !response.text().isBlank()) {
                text = response.text();
                log.info("[{}] 通过response.text()获取到内容，长度: {}", requestId, text.length());
            } else if (response.candidates().isPresent() && !response.candidates().get().isEmpty()) {
                // 尝试从候选者中提取文本
                var firstCandidate = response.candidates().get().get(0);
                log.debug("[{}] 第一个候选者: {}", requestId, firstCandidate);

                if (firstCandidate.content().isPresent() && firstCandidate.content().get().parts().isPresent()) {
                    StringBuilder sb = new StringBuilder();
                    for (var part : firstCandidate.content().get().parts().get()) {
                        if (part.text() != null) {
                            sb.append(part.text());
                        }
                    }
                    text = sb.toString();
                    log.info("[{}] 通过候选者内容获取到文本，长度: {}", requestId, text.length());
                }
            }

            // 如果仍然是空的，记录更多信息
            if (text.isBlank()) {
                log.warn("[{}] 响应文本为空 - 响应对象: {}", requestId, response);
                if (response.candidates().isPresent()) {
                    for (int i = 0; i < response.candidates().get().size(); i++) {
                        var candidate = response.candidates().get().get(i);
                        log.warn("[{}] 候选者[{}]: {}", requestId, i, candidate);
                    }
                }

                // 提供一个有用的错误信息
                text = "抱歉，Gemini API 返回了空响应。这可能是由于内容过滤、网络问题或模型限制导致的。请尝试简化您的问题或稍后重试。";
            }

            result.setText(text);

        } catch (Exception e) {
            log.error("[{}] 解析响应时发生错误: {}", requestId, e.getMessage(), e);
            result.setText("解析响应时发生错误: " + e.getMessage());
            result.setSuccess(false);
        }

        // 添加基本元数据
        result.getMeta().put("responseTime", System.currentTimeMillis());

        return result;
    }
    
    
    private String getModel(GenerateRequest request) {
        return (request.getModel() == null || request.getModel().isBlank()) 
                ? defaultModel 
                : request.getModel();
    }
}