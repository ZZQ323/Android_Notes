package com.example.bmi_mvvm;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

/**
 * MVVM Pattern - ViewModel Layer
 * Holds UI state and exposes LiveData for the View to observe.
 */
public class MainViewModel extends ViewModel {

    private double height = 0;
    private double weight = 0;
    private int age = 0;
    private Gender gender = null;

    private final MutableLiveData<Boolean> showAdultResult = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> showChildResult = new MutableLiveData<>(false);
    private final MutableLiveData<BmiResult> resultLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();

    public void setHeight(double height) {
        this.height = height;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public LiveData<Boolean> getShowAdultResult() {
        return showAdultResult;
    }

    public LiveData<Boolean> getShowChildResult() {
        return showChildResult;
    }

    public LiveData<BmiResult> getResultLiveData() {
        return resultLiveData;
    }

    public LiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public void calculateBmi() {
        // Validate inputs
        if (height <= 0) {
            errorLiveData.setValue("Please enter a valid height");
            return;
        }
        if (weight <= 0) {
            errorLiveData.setValue("Please enter a valid weight");
            return;
        }
        if (age < BmiModel.CHILD_MIN_AGE || age > BmiModel.MAX_AGE) {
            errorLiveData.setValue("Please enter a valid age (6–120)");
            return;
        }
        if (gender == null) {
            errorLiveData.setValue("Please select a gender");
            return;
        }

        try {
            BmiResult result = BmiModel.assess(weight, height, age, gender);
            resultLiveData.setValue(result);
            
            if (result.isChild()) {
                showChildResult.setValue(true);
                showAdultResult.setValue(false);
            } else {
                showAdultResult.setValue(true);
                showChildResult.setValue(false);
            }
        } catch (IllegalArgumentException e) {
            errorLiveData.setValue(e.getMessage());
        }
    }

    public void reset() {
        height = 0;
        weight = 0;
        age = 0;
        gender = null;
        showAdultResult.setValue(false);
        showChildResult.setValue(false);
        resultLiveData.setValue(null);
        errorLiveData.setValue(null);
    }
}
