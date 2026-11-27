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

    private MainState(Builder builder) {
        this.height = builder.height;
        this.weight = builder.weight;
        this.age = builder.age;
        this.gender = builder.gender;
        this.result = builder.result;
        this.showAdultResult = builder.showAdultResult;
        this.showChildResult = builder.showChildResult;
        this.errorMessage = builder.errorMessage;
    }

    public double getHeight() { return height; }
    public double getWeight() { return weight; }
    public int getAge() { return age; }
    public Gender getGender() { return gender; }
    public BmiResult getResult() { return result; }
    public boolean isShowAdultResult() { return showAdultResult; }
    public boolean isShowChildResult() { return showChildResult; }
    public String getErrorMessage() { return errorMessage; }

    public static class Builder {
        private double height = 0;
        private double weight = 0;
        private int age = 0;
        private Gender gender = null;
        private BmiResult result = null;
        private boolean showAdultResult = false;
        private boolean showChildResult = false;
        private String errorMessage = null;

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
        }

        public Builder height(double height) { this.height = height; return this; }
        public Builder weight(double weight) { this.weight = weight; return this; }
        public Builder age(int age) { this.age = age; return this; }
        public Builder gender(Gender gender) { this.gender = gender; return this; }
        public Builder result(BmiResult result) { this.result = result; return this; }
        public Builder showAdultResult(boolean show) { this.showAdultResult = show; return this; }
        public Builder showChildResult(boolean show) { this.showChildResult = show; return this; }
        public Builder errorMessage(String message) { this.errorMessage = message; return this; }

        public MainState build() {
            return new MainState(this);
        }
    }
}
