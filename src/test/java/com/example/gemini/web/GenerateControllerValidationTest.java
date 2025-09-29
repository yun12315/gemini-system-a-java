package com.example.gemini.web;

import com.example.gemini.exception.GlobalExceptionHandler;
import com.example.gemini.service.GeminiService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = GenerateController.class)
@Import(GlobalExceptionHandler.class)
class GenerateControllerValidationTest {

    private static final String ENDPOINT = "/api/generate";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GeminiService geminiService;

    @Test
    void rejectsTemperatureAboveUpperBound() throws Exception {
        String payload = """
            {
              "prompt": "test prompt",
              "temperature": 2.5
            }
            """;

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details.temperature").exists());

        verifyNoInteractions(geminiService);
    }

    @Test
    void rejectsTopPAboveOne() throws Exception {
        String payload = """
            {
              "prompt": "test prompt",
              "topP": 1.5
            }
            """;

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details.topP").exists());

        verifyNoInteractions(geminiService);
    }
}