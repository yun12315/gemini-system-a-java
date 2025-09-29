package com.example.gemini;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableCaching
@EnableRetry
@EnableAsync
public class GeminiApplication {

    private static final Logger log = LoggerFactory.getLogger(GeminiApplication.class);
    
    public static void main(String[] args) {
        SpringApplication.run(GeminiApplication.class, args);
        log.info("✨ Gemini API Service启动成功！");
        log.info("📚 API文档：http://localhost:8080/swagger-ui.html");
        log.info("💓 健康检查：http://localhost:8080/actuator/health");
    }
}