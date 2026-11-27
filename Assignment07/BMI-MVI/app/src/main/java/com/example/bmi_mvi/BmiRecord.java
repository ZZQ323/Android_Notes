package com.example.bmi_mvi;

/**
 * Data class representing a single BMI history record.
 */
public class BmiRecord {
    private final long id;
    private final String date;       // yyyy-MM-dd
    private final double bmi;
    private final double weight;
    private final double height;
    private final int age;
    private final Gender gender;
    private final WeightCategory category;

    public BmiRecord(long id, String date, double bmi, double weight, double height,
                     int age, Gender gender, WeightCategory category) {
        this.id = id;
        this.date = date;
        this.bmi = bmi;
        this.weight = weight;
        this.height = height;
        this.age = age;
        this.gender = gender;
        this.category = category;
    }

    public long getId() { return id; }
    public String getDate() { return date; }
    public double getBmi() { return bmi; }
    public double getWeight() { return weight; }
    public double getHeight() { return height; }
    public int getAge() { return age; }
    public Gender getGender() { return gender; }
    public WeightCategory getCategory() { return category; }
}
