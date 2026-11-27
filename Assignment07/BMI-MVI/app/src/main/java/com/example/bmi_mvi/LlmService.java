package com.example.bmi_mvi;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * LLM Service for fetching health suggestions from Alibaba Qwen API
 * OpenAI-compatible format
 */
public class LlmService {
    
    private final String apiKey;
    private final String baseUrl;
    private final String model;
    
    public LlmService(String apiKey, String baseUrl, String model) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
    }
    
    /**
     * Build prompt for LLM based on BMI result
     */
    public String buildPrompt(double bmi, int age, Gender gender, String language, 
                              String category, boolean isChild) {
        StringBuilder prompt = new StringBuilder();
        
        // Language instruction
        if ("zh".equals(language)) {
            prompt.append("请用中文回答。\n\n");
        } else {
            prompt.append("Please respond in English.\n\n");
        }
        
        // Context
        prompt.append("You are a health advisor. A user has calculated their BMI and needs personalized health suggestions.\n\n");
        prompt.append("User Information:\n");
        prompt.append("- Age: ").append(age).append(" years old\n");
        prompt.append("- Gender: ").append(gender == Gender.MALE ? "Male" : "Female").append("\n");
        prompt.append("- BMI: ").append(String.format("%.1f", bmi)).append(" kg/m²\n");
        prompt.append("- Category: ").append(category).append("\n");
        
        if (isChild) {
            prompt.append("- Note: This is a child/teenager (age 6-18), use age-appropriate advice\n");
        }
        
        prompt.append("\nPlease provide:\n");
        prompt.append("1. Brief explanation of their BMI category\n");
        prompt.append("2. 2-3 specific, actionable health suggestions\n");
        prompt.append("3. Encouragement and positive tone\n");
        prompt.append("\nKeep response concise (100-150 words).");
        
        return prompt.toString();
    }
    
    /**
     * Fetch health suggestion from LLM API
     * @return suggestion text or null on error
     */
    public String fetchSuggestion(double bmi, int age, Gender gender, String language, 
                                  String category, boolean isChild) {
        try {
            String prompt = buildPrompt(bmi, age, gender, language, category, isChild);
            
            URL url = new URL(baseUrl + "/chat/completions");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(60000);
            
            // Build request body
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", model);
            
            JSONObject systemMessage = new JSONObject();
            systemMessage.put("role", "system");
            systemMessage.put("content", "You are a helpful health advisor providing personalized BMI-based suggestions.");
            
            JSONObject userMessage = new JSONObject();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);
            
            org.json.JSONArray messages = new org.json.JSONArray();
            messages.put(systemMessage);
            messages.put(userMessage);
            requestBody.put("messages", messages);
            
            // Send request
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = requestBody.toString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }
            
            // Read response
            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                // Read error response
                StringBuilder errorResponse = new StringBuilder();
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        errorResponse.append(responseLine.trim());
                    }
                }
                System.err.println("LLM API Error " + responseCode + ": " + errorResponse.toString());
                return null;
            }
            
            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }
            }
            
            return parseResponse(response.toString());
            
        } catch (Exception e) {
            System.err.println("LLM API Exception: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Parse LLM API response to extract content
     */
    public String parseResponse(String jsonResponse) {
        try {
            JSONObject json = new JSONObject(jsonResponse);
            return json.getJSONArray("choices")
                       .getJSONObject(0)
                       .getJSONObject("message")
                       .getString("content");
        } catch (Exception e) {
            return null;
        }
    }
}
