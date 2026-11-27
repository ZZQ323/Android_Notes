package com.example.bmi_mvi;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * SQLite database helper for BMI history records.
 * Table: bmi_records (id, date, bmi, weight, height, age, gender, category)
 * Constraint: one record per day (latest wins via INSERT OR REPLACE on unique date).
 */
public class BmiHistoryDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "bmi_history.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "bmi_records";

    public BmiHistoryDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
            "CREATE TABLE " + TABLE + " (" +
            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "  date TEXT NOT NULL UNIQUE," +
            "  bmi REAL NOT NULL," +
            "  weight REAL NOT NULL," +
            "  height REAL NOT NULL," +
            "  age INTEGER NOT NULL," +
            "  gender TEXT NOT NULL," +
            "  category TEXT NOT NULL" +
            ")"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    /**
     * Insert or replace a BMI record for today.
     * If a record already exists for today, it is replaced (latest wins).
     */
    public void saveRecord(double bmi, double weight, double height,
                           int age, Gender gender, WeightCategory category) {
        SQLiteDatabase db = getWritableDatabase();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        ContentValues values = new ContentValues();
        values.put("date", today);
        values.put("bmi", bmi);
        values.put("weight", weight);
        values.put("height", height);
        values.put("age", age);
        values.put("gender", gender != null ? gender.name() : "MALE");
        values.put("category", category != null ? category.name() : "NORMAL");

        // INSERT OR REPLACE: if date already exists, replace it
        db.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /**
     * Get all records ordered by date ascending (for chart).
     */
    public List<BmiRecord> getAllRecords() {
        List<BmiRecord> records = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE, null, null, null, null, null, "date ASC");

        while (cursor.moveToNext()) {
            long id = cursor.getLong(cursor.getColumnIndexOrThrow("id"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            double bmi = cursor.getDouble(cursor.getColumnIndexOrThrow("bmi"));
            double weight = cursor.getDouble(cursor.getColumnIndexOrThrow("weight"));
            double height = cursor.getDouble(cursor.getColumnIndexOrThrow("height"));
            int age = cursor.getInt(cursor.getColumnIndexOrThrow("age"));
            String genderStr = cursor.getString(cursor.getColumnIndexOrThrow("gender"));
            String categoryStr = cursor.getString(cursor.getColumnIndexOrThrow("category"));

            Gender gender;
            try { gender = Gender.valueOf(genderStr); } catch (Exception e) { gender = Gender.MALE; }

            WeightCategory category;
            try { category = WeightCategory.valueOf(categoryStr); } catch (Exception e) { category = WeightCategory.NORMAL; }

            records.add(new BmiRecord(id, date, bmi, weight, height, age, gender, category));
        }
        cursor.close();
        return records;
    }

    /**
     * Delete a record by ID.
     */
    public void deleteRecord(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE, "id = ?", new String[]{String.valueOf(id)});
    }

    /**
     * Get record count.
     */
    public int getRecordCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE, null);
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    /**
     * Insert test data for the past N days (for demo/screenshot purposes).
     * Simulates a weight loss journey: BMI gradually decreases from ~28 to ~23.
     */
    public void insertTestData(int days) {
        SQLiteDatabase db = getWritableDatabase();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        java.util.Calendar cal = java.util.Calendar.getInstance();

        double startBmi = 28.5;
        double endBmi = 23.2;
        double height = 175.0;
        int age = 25;
        Gender gender = Gender.MALE;

        for (int i = days - 1; i >= 0; i--) {
            cal.setTime(new java.util.Date());
            cal.add(java.util.Calendar.DAY_OF_YEAR, -i);
            String date = sdf.format(cal.getTime());

            // Linear interpolation with slight randomness
            double progress = (double) (days - 1 - i) / (days - 1);
            double bmi = startBmi + (endBmi - startBmi) * progress;
            // Add slight variation (±0.3)
            bmi += (Math.sin(i * 1.7) * 0.3);
            bmi = Math.round(bmi * 10.0) / 10.0;

            double weight = bmi * (height / 100.0) * (height / 100.0);
            weight = Math.round(weight * 10.0) / 10.0;

            WeightCategory category = BmiModel.classifyAdult(bmi);

            ContentValues values = new ContentValues();
            values.put("date", date);
            values.put("bmi", bmi);
            values.put("weight", weight);
            values.put("height", height);
            values.put("age", age);
            values.put("gender", gender.name());
            values.put("category", category.name());

            db.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }
}
