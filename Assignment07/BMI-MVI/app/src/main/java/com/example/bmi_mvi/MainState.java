package com.example.bmi_mvi;

/**
 * MVI Pattern - State definition
 * Immutable state object representing the UI state
 */
public final class MainState {
    private final double height;
    private final double weight;
    private final int age;
    private final Gender gender;
    private final BmiResult result;
    private final boolean showAdultResult;
    private final boolean showChildResult;
    private final String errorMessage;
    private final String llmSuggestion;
    private final boolean isLoadingSuggestion;
    private final String llmError;

    private MainState(Builder builder) {
        this.height = builder.height;
        this.weight = builder.weight;
        this.age = builder.age;
        this.gender = builder.gender;
        this.result = builder.result;
        this.showAdultResult = builder.showAdultResult;
        this.showChildResult = builder.showChildResult;
        this.errorMessage = builder.errorMessage;
        this.llmSuggestion = builder.llmSuggestion;
        this.isLoadingSuggestion = builder.isLoadingSuggestion;
        this.llmError = builder.llmError;
    }

    public double getHeight() { return height; }
    public double getWeight() { return weight; }
    public int getAge() { return age; }
    public Gender getGender() { return gender; }
    public BmiResult getResult() { return result; }
    public boolean isShowAdultResult() { return showAdultResult; }
    public boolean isShowChildResult() { return showChildResult; }
    public String getErrorMessage() { return errorMessage; }
    public String getLlmSuggestion() { return llmSuggestion; }
    public boolean isLoadingSuggestion() { return isLoadingSuggestion; }
    public String getLlmError() { return llmError; }

    public static class Builder {
        private double height = 0;
        private double weight = 0;
        private int age = 0;
        private Gender gender = null;
        private BmiResult result = null;
        private boolean showAdultResult = false;
        private boolean showChildResult = false;
        private String errorMessage = null;
        private String llmSuggestion = null;
        private boolean isLoadingSuggestion = false;
        private String llmError = null;

        public Builder() {}

        public Builder(MainState state) {
            this.height = state.height;
            this.weight = state.weight;
            this.age = state.age;
            this.gender = state.gender;
            this.result = state.result;
            this.showAdultResult = state.showAdultResult;
            this.showChildResult = state.showChildResult;
            this.errorMessage = state.errorMessage;
            this.llmSuggestion = state.llmSuggestion;
            this.isLoadingSuggestion = state.isLoadingSuggestion;
            this.llmError = state.llmError;
        }

        public Builder height(double height) { this.height = height; return this; }
        public Builder weight(double weight) { this.weight = weight; return this; }
        public Builder age(int age) { this.age = age; return this; }
        public Builder gender(Gender gender) { this.gender = gender; return this; }
        public Builder result(BmiResult result) { this.result = result; return this; }
        public Builder showAdultResult(boolean show) { this.showAdultResult = show; return this; }
        public Builder showChildResult(boolean show) { this.showChildResult = show; return this; }
        public Builder errorMessage(String message) { this.errorMessage = message; return this; }
        public Builder llmSuggestion(String suggestion) { this.llmSuggestion = suggestion; return this; }
        public Builder isLoadingSuggestion(boolean loading) { this.isLoadingSuggestion = loading; return this; }
        public Builder llmError(String error) { this.llmError = error; return this; }

        public MainState build() {
            return new MainState(this);
        }
    }
}
