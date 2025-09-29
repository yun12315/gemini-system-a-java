package com.example.gemini.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "生成响应结果")
public class GenerateResponse {
    
    @Schema(description = "生成的文本内容")
    private String text;
    
    @Schema(description = "是否成功")
    private boolean success = true;
    
    @Schema(description = "错误信息")
    private String error;
    
    @Schema(description = "使用的模型")
    private String model;
    
    @Schema(description = "请求ID")
    private String requestId;
    
    @Schema(description = "元数据信息")
    private Map<String, Object> meta = new LinkedHashMap<>();
}