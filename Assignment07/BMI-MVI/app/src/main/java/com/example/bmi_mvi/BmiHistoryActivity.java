package com.example.bmi_mvi;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;
import java.util.Locale;

/**
 * Activity showing BMI history: line chart + record list.
 * Data is loaded from SQLite on resume (so it refreshes when returning from main).
 */
public class BmiHistoryActivity extends AppCompatActivity {

    private BmiLineChartView chartView;
    private LinearLayout containerHistoryList;
    private TextView textRecordCount;
    private android.widget.Button btnInsertTestData;
    private BmiHistoryDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_bmi_history);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        chartView = findViewById(R.id.chartBmiTrend);
        containerHistoryList = findViewById(R.id.containerHistoryList);
        textRecordCount = findViewById(R.id.textRecordCount);
        btnInsertTestData = findViewById(R.id.btnInsertTestData);
        dbHelper = new BmiHistoryDbHelper(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnInsertTestData.setOnClickListener(v -> {
            dbHelper.insertTestData(30);
            loadAndDisplay();
            android.widget.Toast.makeText(this, "30 days of test data inserted", android.widget.Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data every time this activity is shown
        loadAndDisplay();
    }

    private void loadAndDisplay() {
        List<BmiRecord> records = dbHelper.getAllRecords();

        // Update chart
        chartView.setRecords(records);

        // Update record count
        String countText = getString(R.string.format_record_count, records.size());
        textRecordCount.setText(countText);

        // Show test data button if fewer than 4 records
        btnInsertTestData.setVisibility(records.size() < 4 ? View.VISIBLE : View.GONE);

        // Build history list (newest first)
        containerHistoryList.removeAllViews();
        for (int i = records.size() - 1; i >= 0; i--) {
            BmiRecord record = records.get(i);
            containerHistoryList.addView(createRecordRow(record));
        }

        if (records.isEmpty()) {
            TextView emptyText = new TextView(this);
            emptyText.setText(R.string.history_empty);
            emptyText.setTextSize(14f);
            emptyText.setTextColor(Color.GRAY);
            emptyText.setGravity(Gravity.CENTER);
            emptyText.setPadding(16, 32, 16, 32);
            containerHistoryList.addView(emptyText);
        }
    }

    private View createRecordRow(BmiRecord record) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(16, 12, 16, 12);
        row.setBackgroundResource(R.drawable.bg_card);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.setMargins(0, 0, 0, 8);
        row.setLayoutParams(rowParams);

        // Date column
        TextView dateView = new TextView(this);
        dateView.setText(record.getDate());
        dateView.setTextSize(14f);
        dateView.setTextColor(Color.parseColor("#424242"));
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f);
        dateView.setLayoutParams(dateParams);
        row.addView(dateView);

        // BMI column
        TextView bmiView = new TextView(this);
        bmiView.setText(String.format(Locale.US, "%.1f", record.getBmi()));
        bmiView.setTextSize(16f);
        bmiView.setTextColor(getColorForCategory(record.getCategory()));
        bmiView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bmiParams = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0.8f);
        bmiView.setLayoutParams(bmiParams);
        row.addView(bmiView);

        // Category column
        TextView categoryView = new TextView(this);
        categoryView.setText(categoryLabel(record.getCategory()));
        categoryView.setTextSize(13f);
        categoryView.setTextColor(getColorForCategory(record.getCategory()));
        categoryView.setGravity(Gravity.END);
        LinearLayout.LayoutParams catParams = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        categoryView.setLayoutParams(catParams);
        row.addView(categoryView);

        return row;
    }

    private String categoryLabel(WeightCategory category) {
        switch (category) {
            case SEVERELY_UNDERWEIGHT: return getString(R.string.cat_severely_underweight);
            case UNDERWEIGHT: return getString(R.string.cat_underweight);
            case NORMAL: return getString(R.string.cat_normal);
            case OVERWEIGHT: return getString(R.string.cat_overweight);
            case OBESE: return getString(R.string.cat_obese);
            case SEVERELY_OVERWEIGHT:
            default: return getString(R.string.cat_severely_overweight);
        }
    }

    private int getColorForCategory(WeightCategory category) {
        switch (category) {
            case SEVERELY_UNDERWEIGHT: return getColor(R.color.status_severe_underweight);
            case UNDERWEIGHT: return getColor(R.color.status_underweight);
            case NORMAL: return getColor(R.color.status_normal);
            case OVERWEIGHT: return getColor(R.color.status_overweight);
            case OBESE: return getColor(R.color.status_obese);
            case SEVERELY_OVERWEIGHT:
            default: return getColor(R.color.status_severe_overweight);
        }
    }
}
