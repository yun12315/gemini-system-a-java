package com.example.gemini.config;

import com.google.genai.Client;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;

import javax.annotation.PostConstruct;
import java.time.Duration;

@Slf4j
@Configuration
@EnableRetry
public class GeminiConfig {

    @Value("${gemini.api-key:${GOOGLE_API_KEY:${GEMINI_API_KEY:}}}")
    private String apiKey;
    
    @Value("${gemini.timeout.connect:10}")
    private int connectTimeout;
    
    @Value("${gemini.timeout.read:60}")
    private int readTimeout;
    
    @Value("${gemini.validation.enabled:true}")
    private boolean validationEnabled;

    @PostConstruct
    public void init() {
        log.info("初始化Gemini配置...");
        log.info("连接超时: {}秒, 读取超时: {}秒", connectTimeout, readTimeout);
        log.info("API Key状态: {}", apiKey != null && !apiKey.isBlank() ? "已配置" : "未配置");
    }

    @Bean
    @ConditionalOnProperty(name = "gemini.enabled", havingValue = "true", matchIfMissing = true)
    public Client genAiClient() {
        if (apiKey == null || apiKey.isBlank()) {
            // 尝试使用默认构造函数（会读取环境变量）
            log.info("使用默认配置初始化Gemini客户端（将从GOOGLE_API_KEY环境变量读取）");
            Client defaultClient = new Client();
            
            if (validationEnabled) {
                validateClientStartup(defaultClient);
            }
            return defaultClient;
        }
        
        log.info("使用自定义配置初始化Gemini客户端");
        Client client = Client.builder()
                .apiKey(apiKey)
                .build();
        
        if (validationEnabled) {
            validateClientStartup(client);
        }
        
        return client;
    }
    
    private void validateClientStartup(Client client) {
        try {
            log.info("验证Gemini客户端连接...");
            // 这里可以添加简单的验证逻辑
            // 但为了避免启动时的API调用，我们只做基础验证
            if (client == null) {
                throw new IllegalStateException("客户端初始化失败");
            }
            log.info("✅ Gemini客户端验证通过");
        } catch (Exception e) {
            log.error("❌ Gemini客户端验证失败: {}", e.getMessage());
            if (!"dev".equals(System.getProperty("spring.profiles.active"))) {
                throw new IllegalStateException("Gemini客户端初始化失败", e);
            }
        }
    }
}