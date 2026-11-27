package com.example.bmi_mvp;

/**
 * MVP Pattern - Presenter Layer
 * Handles all business logic and communicates with View through interface.
 */
public class MainPresenter {

    private MainContract.View view;

    public MainPresenter(MainContract.View view) {
        this.view = view;
    }

    public void onCalculateClicked(double height, double weight, int age, Gender gender) {
        // Validate inputs
        if (height <= 0) {
            view.showError("height", "Please enter a valid height");
            return;
        }
        if (weight <= 0) {
            view.showError("weight", "Please enter a valid weight");
            return;
        }
        if (age < BmiModel.CHILD_MIN_AGE || age > BmiModel.MAX_AGE) {
            view.showError("age", "Please enter a valid age (6–120)");
            return;
        }
        if (gender == null) {
            view.showError("gender", "Please select a gender");
            return;
        }

        try {
            BmiResult result = BmiModel.assess(weight, height, age, gender);
            if (result.isChild()) {
                view.showChildResult(result, age, gender);
            } else {
                view.showAdultResult(result);
            }
        } catch (IllegalArgumentException e) {
            view.showError(null, e.getMessage());
        }
    }

    public void onResetClicked() {
        view.resetFields();
    }
}
