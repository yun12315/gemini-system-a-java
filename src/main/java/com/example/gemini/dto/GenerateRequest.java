package com.example.gemini.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.*;

@Data
@Schema(description = "Generation request payload")
public class GenerateRequest {
    
    @Schema(description = "Model identifier", example = "gemini-2.5-flash")
    @Size(max = 100, message = "Model name must not exceed 100 characters")
    private String model;
    
    @Schema(description = "Prompt text", example = "Describe the history of artificial intelligence")
    @NotBlank(message = "Prompt must not be blank")
    @Size(min = 1, max = 10000, message = "Prompt length must be between 1 and 10000 characters")
    private String prompt;
    
    @Schema(description = "Temperature parameter controlling creativity (0-2)", example = "0.7")
    @DecimalMin(value = "0.0", inclusive = true, message = "Temperature must be greater than or equal to 0")
    @DecimalMax(value = "2.0", message = "Temperature must be less than or equal to 2")
    private Double temperature;
    
    @Schema(description = "Maximum output tokens", example = "512")
    @Min(value = 1, message = "maxTokens must be at least 1")
    @Max(value = 8192, message = "maxTokens must be no more than 8192")
    private Integer maxTokens;
    
    @Schema(description = "Top-P nucleus sampling parameter (0-1)", example = "0.95")
    @DecimalMin(value = "0.0", inclusive = true, message = "topP must be greater than or equal to 0")
    @DecimalMax(value = "1.0", message = "topP must be less than or equal to 1")
    private Double topP;
    
    @Schema(description = "Top-K sampling parameter", example = "40")
    @Min(value = 1, message = "topK must be at least 1")
    private Integer topK;
}
