package com.example.bmi_mvi;

import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * TDD: Tests for LLM service integration
 * RED phase - these tests will fail until we implement LlmService
 */
public class LlmServiceTest {

    private LlmService llmService;

    @Before
    public void setUp() {
        // Will use mock API key for testing
        llmService = new LlmService("test-api-key", "https://test.api.com/v1", "qwen-plus");
    }

    @Test
    public void testBuildPrompt_English_Adult() {
        // Given
        double bmi = 26.5;
        int age = 30;
        Gender gender = Gender.MALE;
        String language = "en";
        String category = "Overweight";

        // When
        String prompt = llmService.buildPrompt(bmi, age, gender, language, category, false);

        // Then
        assertTrue(prompt.contains("BMI"));
        assertTrue(prompt.contains("26.5"));
        assertTrue(prompt.contains("English"));
        assertTrue(prompt.contains("30"));
        assertTrue(prompt.contains("Male"));
    }

    @Test
    public void testBuildPrompt_Chinese_Child() {
        // Given
        double bmi = 29.5;
        int age = 14;
        Gender gender = Gender.FEMALE;
        String language = "zh";
        String category = "Severely Overweight";

        // When
        String prompt = llmService.buildPrompt(bmi, age, gender, language, category, true);

        // Then
        assertTrue(prompt.contains("中文"));
        assertTrue(prompt.contains("29.5"));
        assertTrue(prompt.contains("14"));
        assertTrue(prompt.contains("Female"));
    }

    @Test
    public void testParseResponse_ValidJson() {
        // Given
        String jsonResponse = "{\n" +
            "  \"choices\": [\n" +
            "    {\n" +
            "      \"message\": {\n" +
            "        \"content\": \"Your BMI indicates you are overweight. Consider moderate exercise and balanced diet.\"\n" +
            "      }\n" +
            "    }\n" +
            "  ]\n" +
            "}";

        // When
        String result = llmService.parseResponse(jsonResponse);

        // Then
        assertEquals("Your BMI indicates you are overweight. Consider moderate exercise and balanced diet.", result);
    }

    @Test
    public void testParseResponse_InvalidJson() {
        // Given
        String invalidJson = "not a json";

        // When
        String result = llmService.parseResponse(invalidJson);

        // Then
        assertNull(result);
    }
}
