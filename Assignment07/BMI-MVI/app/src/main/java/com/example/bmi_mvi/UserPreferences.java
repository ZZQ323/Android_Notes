package com.example.bmi_mvi;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Wrapper for SharedPreferences to persist user input (height, age, gender).
 * These values don't change often, so we save them for auto-fill on next launch.
 */
public class UserPreferences {

    private static final String PREFS_NAME = "bmi_user_prefs";
    private static final String KEY_HEIGHT = "height";
    private static final String KEY_AGE = "age";
    private static final String KEY_GENDER = "gender";

    private final SharedPreferences prefs;

    public UserPreferences(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Save user input values.
     */
    public void save(double height, int age, Gender gender) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putFloat(KEY_HEIGHT, (float) height);
        editor.putInt(KEY_AGE, age);
        if (gender != null) {
            editor.putString(KEY_GENDER, gender.name());
        }
        editor.apply();
    }

    /**
     * Get saved height, or 0 if not saved.
     */
    public double getHeight() {
        return prefs.getFloat(KEY_HEIGHT, 0f);
    }

    /**
     * Get saved age, or 0 if not saved.
     */
    public int getAge() {
        return prefs.getInt(KEY_AGE, 0);
    }

    /**
     * Get saved gender, or null if not saved.
     */
    public Gender getGender() {
        String genderStr = prefs.getString(KEY_GENDER, null);
        if (genderStr == null) return null;
        try {
            return Gender.valueOf(genderStr);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Check if any preferences have been saved.
     */
    public boolean hasSavedData() {
        return prefs.contains(KEY_HEIGHT) || prefs.contains(KEY_AGE) || prefs.contains(KEY_GENDER);
    }

    /**
     * Clear all saved preferences.
     */
    public void clear() {
        prefs.edit().clear().apply();
    }
}
