package com.example.gemini.config;

import com.example.gemini.dto.GenerateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

@Slf4j
@ControllerAdvice
public class EncodingRequestAdvice extends RequestBodyAdviceAdapter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean supports(MethodParameter methodParameter, Type targetType,
                          Class<? extends HttpMessageConverter<?>> converterType) {
        return GenerateRequest.class.equals(targetType);
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage inputMessage, MethodParameter parameter,
                                         Type targetType, Class<? extends HttpMessageConverter<?>> converterType)
            throws IOException {

        try {
            // 读取原始字节
            byte[] bytes = StreamUtils.copyToByteArray(inputMessage.getBody());
            String originalContent = new String(bytes, StandardCharsets.UTF_8);

            log.debug("原始请求内容: {}", originalContent);

            return new HttpInputMessage() {
                @Override
                public InputStream getBody() throws IOException {
                    return new ByteArrayInputStream(originalContent.getBytes(StandardCharsets.UTF_8));
                }

                @Override
                public org.springframework.http.HttpHeaders getHeaders() {
                    return inputMessage.getHeaders();
                }
            };

        } catch (Exception e) {
            log.warn("编码转换失败，尝试其他编码方式: {}", e.getMessage());

            try {
                // 尝试读取为GBK编码然后转换为UTF-8
                byte[] bytes = StreamUtils.copyToByteArray(inputMessage.getBody());
                String gbkContent = new String(bytes, Charset.forName("GBK"));
                String utf8Content = new String(gbkContent.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);

                log.debug("GBK转UTF-8后内容: {}", utf8Content);

                return new HttpInputMessage() {
                    @Override
                    public InputStream getBody() throws IOException {
                        return new ByteArrayInputStream(utf8Content.getBytes(StandardCharsets.UTF_8));
                    }

                    @Override
                    public org.springframework.http.HttpHeaders getHeaders() {
                        return inputMessage.getHeaders();
                    }
                };

            } catch (Exception ex) {
                log.error("所有编码转换方式都失败: {}", ex.getMessage());
                return inputMessage;
            }
        }
    }

    @Override
    public Object afterBodyRead(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
                              Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {

        if (body instanceof GenerateRequest request) {
            // 确保prompt字段的编码正确
            String prompt = request.getPrompt();
            if (prompt != null) {
                try {
                    // 尝试修复编码问题
                    String fixedPrompt = fixEncodingIssues(prompt);
                    request.setPrompt(fixedPrompt);
                    log.debug("修复后的prompt: {}", fixedPrompt);
                } catch (Exception e) {
                    log.warn("修复编码失败: {}", e.getMessage());
                }
            }
        }

        return body;
    }

    private String fixEncodingIssues(String text) {
        if (text == null) return null;

        try {
            // 简单检查和修复常见编码问题
            if (text.contains("\\u")) {
                // 移除简单的Unicode转义序列处理，避免复杂性
                log.debug("检测到Unicode转义序列，跳过处理");
            }

            // 尝试修复编码问题
            byte[] bytes = text.getBytes(StandardCharsets.ISO_8859_1);
            String fixed = new String(bytes, StandardCharsets.UTF_8);

            // 如果修复后的文本看起来更合理，则使用修复后的版本
            if (fixed.length() > 0 && !fixed.contains("?")) {
                return fixed;
            }

            return text;

        } catch (Exception e) {
            log.warn("无法修复编码问题，返回原始文本: {}", e.getMessage());
            return text;
        }
    }
}