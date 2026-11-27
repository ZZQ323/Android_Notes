package com.example.bmi_mvp;

/**
 * MVP Pattern - Contract Interface
 * Defines communication contract between View and Presenter.
 */
public interface MainContract {

    interface View {
        void showAdultResult(BmiResult result);
        void showChildResult(BmiResult result, int age, Gender gender);
        void showError(String field, String message);
        void resetFields();
    }
}
