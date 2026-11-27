package com.example.gradecalc;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 历史记录页：SQLite 读数据 → RecyclerView 列表 + 自定义 View 柱状图。
 *
 * RecyclerView 三件套（考场必背）：
 *   1) 布局里放 <androidx.recyclerview.widget.RecyclerView/>
 *   2) 写一个 Adapter（含 ViewHolder），重写 onCreateViewHolder / onBindViewHolder / getItemCount
 *   3) Activity 里 setLayoutManager(...) + setAdapter(...)
 * 少了 setLayoutManager，列表会什么都不显示（这是最常见的坑）。
 *
 * 想换九宫格：recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
 */
public class HistoryActivity extends AppCompatActivity
        implements GradeAdapter.OnItemClickListener {

    private static final String TAG = "GradeCalcLifeCycle";

    private GradeDbHelper dbHelper;
    private GradeAdapter adapter;
    private GradeBarChartView chartView;
    private TextView textRecordCount;
    private TextView textEmpty;
    private final List<GradeRecord> records = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "HistoryActivity onCreate()");
        setContentView(R.layout.activity_history);

        dbHelper = new GradeDbHelper(this);
        chartView = findViewById(R.id.chartGrades);
        textRecordCount = findViewById(R.id.textRecordCount);
        textEmpty = findViewById(R.id.textEmpty);

        RecyclerView recyclerView = findViewById(R.id.recyclerHistory);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GradeAdapter(records, this);
        recyclerView.setAdapter(adapter);

        Button btnClearAll = findViewById(R.id.btnClearAll);
        btnClearAll.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_clear_title)
                .setMessage(R.string.dialog_clear_msg)
                .setPositiveButton(R.string.dialog_ok, (dialog, which) -> {
                    dbHelper.deleteAll();
                    reload();
                    Toast.makeText(this, R.string.toast_cleared_all, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show());

        findViewById(R.id.btnBackMain).setOnClickListener(v -> finish());
    }

    /** 每次回到这一屏都重新查库，保证从结果页返回后能看到新记录。 */
    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }

    private void reload() {
        List<GradeRecord> latest = dbHelper.getAllRecords();
        records.clear();
        records.addAll(latest);
        adapter.setData(records);
        chartView.setRecords(records);

        textRecordCount.setText(getString(R.string.format_record_count,
                records.size(), dbHelper.getAverageTotal()));
        textEmpty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnClearAll).setEnabled(!records.isEmpty());
    }

    /** 单击条目：弹详情对话框，可以直接删掉这条。 */
    @Override
    public void onItemClick(GradeRecord record, int position) {
        String detail = String.format(Locale.US,
                "%s\n%s\n\n%s\n%s\n%s\n%s\n%s",
                record.getTimestamp(),
                record.getCourse(),
                getString(R.string.format_detail_coursework,
                        record.getCoursework(), record.getCoursework() * 0.30),
                getString(R.string.format_detail_midterm,
                        record.getMidterm(), record.getMidterm() * 0.30),
                getString(R.string.format_detail_final,
                        record.getFinalExam(), record.getFinalExam() * 0.40),
                getString(R.string.format_detail_bonus, record.isBonus() ? 5.0 : 0.0),
                getString(R.string.format_total, record.getTotal()));

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_record_title, record.getStudentName()))
                .setMessage(detail)
                .setPositiveButton(R.string.dialog_delete, (dialog, which) -> {
                    dbHelper.deleteRecord(record.getId());
                    reload();
                    Toast.makeText(this, R.string.toast_deleted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    /** 长按条目：只给个提示，说明 onLongClick 返回 true 会吃掉这次事件。 */
    @Override
    public void onItemLongClick(GradeRecord record, int position) {
        Toast.makeText(this,
                getString(R.string.toast_long_press_item, record.getGradeLabel()),
                Toast.LENGTH_SHORT).show();
    }
}
