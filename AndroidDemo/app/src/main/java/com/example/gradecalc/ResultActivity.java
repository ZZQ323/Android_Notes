package com.example.gradecalc;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 结果页：接收 Intent 传来的数据 → 显示 → 写入 SQLite → 可分享 / 看历史。
 *
 * 这一屏集中演示四件事：
 *  1) getIntent().getXxxExtra()  取上一页的参数（≈ 小程序 onLoad(options) / Vue route.query）
 *  2) SQLite 落库（GradeDbHelper）
 *  3) 隐式 Intent 分享（ACTION_SEND，让系统挑一个能分享的 App）
 *  4) AlertDialog 确认 + View 属性动画
 */
public class ResultActivity extends AppCompatActivity {

    public static final String EXTRA_NAME = "extra_name";
    public static final String EXTRA_COURSE = "extra_course";
    public static final String EXTRA_COURSEWORK = "extra_coursework";
    public static final String EXTRA_MIDTERM = "extra_midterm";
    public static final String EXTRA_FINAL = "extra_final";
    public static final String EXTRA_BONUS = "extra_bonus";
    public static final String EXTRA_TOTAL = "extra_total";
    public static final String EXTRA_GRADE = "extra_grade";
    public static final String EXTRA_SHOW_DETAIL = "extra_show_detail";

    private static final String TAG = "GradeCalcLifeCycle";
    private static final String STATE_SAVED = "state_saved";

    private GradeDbHelper dbHelper;
    private GradeRecord record;
    private boolean savedToDb = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "ResultActivity onCreate()");
        setContentView(R.layout.activity_result);

        dbHelper = new GradeDbHelper(this);

        // 1) 取参数：第二个参数是「取不到时的默认值」，一定要给，否则拆箱会 NPE
        Intent intent = getIntent();
        String name = intent.getStringExtra(EXTRA_NAME);
        String course = intent.getStringExtra(EXTRA_COURSE);
        double coursework = intent.getDoubleExtra(EXTRA_COURSEWORK, 0);
        double midterm = intent.getDoubleExtra(EXTRA_MIDTERM, 0);
        double finalExam = intent.getDoubleExtra(EXTRA_FINAL, 0);
        boolean bonus = intent.getBooleanExtra(EXTRA_BONUS, false);
        double total = intent.getDoubleExtra(EXTRA_TOTAL, 0);
        String gradeLabel = intent.getStringExtra(EXTRA_GRADE);
        boolean showDetail = intent.getBooleanExtra(EXTRA_SHOW_DETAIL, true);

        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
        record = new GradeRecord(timestamp,
                name == null ? getString(R.string.demo_name) : name,
                course == null ? "" : course,
                coursework, midterm, finalExam, bonus, total,
                gradeLabel == null ? "-" : gradeLabel,
                GradeRecord.isPass(total));

        renderResult(showDetail);

        // 旋转屏幕会重新走 onCreate，用一个 flag 防止同一条记录被重复写库
        if (savedInstanceState != null) {
            savedToDb = savedInstanceState.getBoolean(STATE_SAVED, false);
        }
        if (!savedToDb) {
            dbHelper.insertRecord(record);
            savedToDb = true;
            Snackbar.make(findViewById(R.id.resultRoot), R.string.msg_saved,
                    Snackbar.LENGTH_SHORT).show();
        }

        setupButtons();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_SAVED, savedToDb);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "ResultActivity onDestroy()");
        if (dbHelper != null) {
            dbHelper.close();
        }
    }

    private void renderResult(boolean showDetail) {
        TextView textNameCourse = findViewById(R.id.textResultNameCourse);
        TextView textTotal = findViewById(R.id.textTotal);
        TextView textGrade = findViewById(R.id.textGrade);
        LinearLayout layoutDetail = findViewById(R.id.layoutResultDetail);
        ImageView badge = findViewById(R.id.imageBadge);

        textNameCourse.setText(getString(R.string.format_name_course,
                record.getStudentName(), record.getCourse()));
        textTotal.setText(getString(R.string.format_total, record.getTotal()));
        textGrade.setText(getString(R.string.format_grade, record.getGradeLabel()));
        textGrade.setBackgroundResource(record.isPass()
                ? R.drawable.bg_grade_pass : R.drawable.bg_grade_fail);

        // 属性动画：View.animate() 链式调用，相当于 CSS transition/animation
        badge.animate().scaleX(1.25f).scaleY(1.25f).setDuration(600).start();

        if (showDetail) {
            layoutDetail.setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.textDetailCoursework)).setText(
                    getString(R.string.format_detail_coursework,
                            record.getCoursework(), record.getCoursework() * 0.30));
            ((TextView) findViewById(R.id.textDetailMidterm)).setText(
                    getString(R.string.format_detail_midterm,
                            record.getMidterm(), record.getMidterm() * 0.30));
            ((TextView) findViewById(R.id.textDetailFinal)).setText(
                    getString(R.string.format_detail_final,
                            record.getFinalExam(), record.getFinalExam() * 0.40));
            ((TextView) findViewById(R.id.textDetailBonus)).setText(
                    getString(R.string.format_detail_bonus, record.isBonus() ? 5.0 : 0.0));
        } else {
            layoutDetail.setVisibility(View.GONE);
        }
    }

    private void setupButtons() {
        Button btnShare = findViewById(R.id.btnShare);
        Button btnHistory = findViewById(R.id.btnHistory);
        Button btnBack = findViewById(R.id.btnBack);

        // 隐式 Intent：只声明「我要发一段文本」，由系统挑出微信/邮件/短信…
        btnShare.setOnClickListener(v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_subject));
            share.putExtra(Intent.EXTRA_TEXT, getString(R.string.format_share_text,
                    record.getStudentName(), record.getCourse(),
                    record.getTotal(), record.getGradeLabel()));
            startActivity(Intent.createChooser(share, getString(R.string.share_chooser_title)));
        });

        btnHistory.setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        btnBack.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_back_title)
                .setMessage(R.string.dialog_back_msg)
                .setPositiveButton(R.string.dialog_ok, (dialog, which) -> finish())
                .setNegativeButton(R.string.dialog_cancel, null)
                .show());
    }
}
