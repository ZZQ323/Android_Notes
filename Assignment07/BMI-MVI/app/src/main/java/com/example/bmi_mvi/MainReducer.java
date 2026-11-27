package com.example.bmi_mvi;

/**
 * MVI Pattern - Reducer
 * Pure function that takes current state and intent, returns new state
 */
public class MainReducer {

    public MainState reduce(MainState currentState, Intent intent) {
        MainState.Builder builder = new MainState.Builder(currentState);

        if (intent instanceof Intent.SetHeight) {
            builder.height(((Intent.SetHeight) intent).height());
            builder.errorMessage(null);
        } else if (intent instanceof Intent.SetWeight) {
            builder.weight(((Intent.SetWeight) intent).weight());
            builder.errorMessage(null);
        } else if (intent instanceof Intent.SetAge) {
            builder.age(((Intent.SetAge) intent).age());
            builder.errorMessage(null);
        } else if (intent instanceof Intent.SetGender) {
            builder.gender(((Intent.SetGender) intent).gender());
            builder.errorMessage(null);
        } else if (intent instanceof Intent.CalculateBmi) {
            builder = handleCalculate(builder, currentState);
        } else if (intent instanceof Intent.Reset) {
            builder = new MainState.Builder();
        } else if (intent instanceof Intent.SetLlmSuggestion) {
            builder.llmSuggestion(((Intent.SetLlmSuggestion) intent).suggestion());
            builder.isLoadingSuggestion(false);
            builder.llmError(null);
        } else if (intent instanceof Intent.SetLlmLoading) {
            builder.isLoadingSuggestion(((Intent.SetLlmLoading) intent).isLoading());
            if (((Intent.SetLlmLoading) intent).isLoading()) {
                builder.llmSuggestion(null);
                builder.llmError(null);
            }
        } else if (intent instanceof Intent.SetLlmError) {
            builder.llmError(((Intent.SetLlmError) intent).error());
            builder.isLoadingSuggestion(false);
            builder.llmSuggestion(null);
        }

        return builder.build();
    }

    private MainState.Builder handleCalculate(MainState.Builder builder, MainState currentState) {
        double height = currentState.getHeight();
        double weight = currentState.getWeight();
        int age = currentState.getAge();
        Gender gender = currentState.getGender();

        // Validate inputs
        if (height <= 0) {
            return builder.errorMessage("Please enter a valid height");
        }
        if (weight <= 0) {
            return builder.errorMessage("Please enter a valid weight");
        }
        if (age < BmiModel.CHILD_MIN_AGE || age > BmiModel.MAX_AGE) {
            return builder.errorMessage("Please enter a valid age (6–120)");
        }
        if (gender == null) {
            return builder.errorMessage("Please select a gender");
        }

        try {
            BmiResult result = BmiModel.assess(weight, height, age, gender);
            builder.result(result);
            builder.errorMessage(null);
            
            if (result.isChild()) {
                builder.showChildResult(true);
                builder.showAdultResult(false);
            } else {
                builder.showAdultResult(true);
                builder.showChildResult(false);
            }
        } catch (IllegalArgumentException e) {
            builder.errorMessage(e.getMessage());
        }

        return builder;
    }
}
