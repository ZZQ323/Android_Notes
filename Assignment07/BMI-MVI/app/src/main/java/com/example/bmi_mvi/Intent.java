package com.example.bmi_mvi;

/**
 * MVI Pattern - Intent definitions
 * Represents all possible user actions/intents
 */
public sealed interface Intent {
    record SetHeight(double height) implements Intent {}
    record SetWeight(double weight) implements Intent {}
    record SetAge(int age) implements Intent {}
    record SetGender(Gender gender) implements Intent {}
    record CalculateBmi() implements Intent {}
    record Reset() implements Intent {}
    
    // LLM-related intents
    record FetchHealthSuggestion() implements Intent {}
    record SetLlmSuggestion(String suggestion) implements Intent {}
    record SetLlmLoading(boolean isLoading) implements Intent {}
    record SetLlmError(String error) implements Intent {}
}
