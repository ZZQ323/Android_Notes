package com.example.gradecalc;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.snackbar.Snackbar;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 主界面：表单输入 → 校验 → 后台计算 → 显式 Intent 跳到结果页。
 *
 * 前端类比（一张表看懂）：
 *  Activity          ≈ 小程序的一个「页面」/ Vue Router 的一个 route 组件
 *  setContentView()  ≈ 把 template 渲染到页面上
 *  XML 布局          ≈ HTML 模板 + CSS（写在另一个文件里）
 *  findViewById()    ≈ document.querySelector() / this.$refs.xxx
 *  setOnClickListener≈ addEventListener('click') / @click
 *  Intent            ≈ router.push({ path, query })，putExtra 就是带 query 参数
 *  SharedPreferences ≈ localStorage（键值对、只能存基本类型）
 *  onCreate()        ≈ mounted()（但只在 Activity 实例第一次创建时跑）
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "GradeCalcLifeCycle";

    private static final String PREFS_FILE = "gradecalc_prefs";
    private static final String PREF_NAME = "student_name";
    private static final String PREF_COURSE_INDEX = "course_index";
    private static final String PREF_SCALE_MODE = "scale_mode";

    private static final String STATE_NAME = "state_name";
    private static final String STATE_MIDTERM = "state_midterm";
    private static final String STATE_FINAL = "state_final";
    private static final String STATE_COURSEWORK = "state_coursework";

    private EditText editName;
    private EditText editMidterm;
    private EditText editFinal;
    private Spinner spinnerCourse;
    private SeekBar seekCoursework;
    private TextView textCourseworkValue;
    private RadioGroup radioScale;
    private CheckBox checkBonus;
    private SwitchCompat switchDetail;
    private LinearLayout layoutDetail;
    private Button btnCalc;
    private ProgressBar progressCalc;

    private SharedPreferences prefs;
    private int scaleMode = GradeScale.SCALE_100;

    // L09 线程：耗时活儿丢给 Executor，更新 UI 必须用 Handler post 回主线程
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // ---------------------------------------------------------------- 生命周期

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "MainActivity onCreate()");
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_FILE, MODE_PRIVATE);

        bindViews();
        setupListeners();
        restoreFromPreferences();
        restoreFromBundle(savedInstanceState);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "MainActivity onStart()   —— 从不可见变可见");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "MainActivity onResume()  —— 拿到焦点，可以交互");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "MainActivity onPause()   —— 失去焦点（弹窗/来电/锁屏）");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "MainActivity onStop()    —— 完全不可见");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "MainActivity onRestart() —— 从 stop 回来（第一次不会走这里）");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "MainActivity onDestroy() —— 清理线程资源，避免内存泄漏");
        uiHandler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }

    /**
     * 屏幕旋转 / 切语言时 Activity 会被销毁重建，输入框内容默认全丢。
     * 想留住就要在 onSaveInstanceState 里塞进 Bundle，再在 onCreate 里取出来。
     * （ Bundle 只适合放少量状态，大数据请放 SharedPreferences 或 SQLite）
     */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_NAME, editName.getText().toString());
        outState.putString(STATE_MIDTERM, editMidterm.getText().toString());
        outState.putString(STATE_FINAL, editFinal.getText().toString());
        outState.putInt(STATE_COURSEWORK, seekCoursework.getProgress());
    }

    // ---------------------------------------------------------------- 初始化

    /** findViewById：把 XML 里的控件拿到 Java 里来操作。类型必须和 XML 里写的一致。 */
    private void bindViews() {
        editName = findViewById(R.id.editName);
        editMidterm = findViewById(R.id.editMidterm);
        editFinal = findViewById(R.id.editFinal);
        spinnerCourse = findViewById(R.id.spinnerCourse);
        seekCoursework = findViewById(R.id.seekCoursework);
        textCourseworkValue = findViewById(R.id.textCourseworkValue);
        radioScale = findViewById(R.id.radioScale);
        checkBonus = findViewById(R.id.checkBonus);
        switchDetail = findViewById(R.id.switchDetail);
        layoutDetail = findViewById(R.id.layoutDetail);
        btnCalc = findViewById(R.id.btnCalc);
        progressCalc = findViewById(R.id.progressCalc);

        // Spinner 的数据来自 res/values/arrays.xml，用系统自带的行布局渲染
        ArrayAdapter<CharSequence> courseAdapter = ArrayAdapter.createFromResource(
                this, R.array.course_list, android.R.layout.simple_spinner_item);
        courseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCourse.setAdapter(courseAdapter);
    }

    /** 所有事件监听集中在这里写，onCreate 就只剩三行，结构清楚。 */
    private void setupListeners() {
        btnCalc.setOnClickListener(v -> startCalculate());

        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        findViewById(R.id.btnAbout).setOnClickListener(v -> showAboutFragment());

        seekCoursework.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                textCourseworkValue.setText(getString(R.string.format_coursework_value, progress));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        radioScale.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioScale4) {
                scaleMode = GradeScale.SCALE_4;
            } else if (checkedId == R.id.radioScale5) {
                scaleMode = GradeScale.SCALE_5;
            } else {
                scaleMode = GradeScale.SCALE_100;
            }
            prefs.edit().putInt(PREF_SCALE_MODE, scaleMode).apply();
        });

        switchDetail.setOnCheckedChangeListener((buttonView, isChecked) ->
                layoutDetail.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        checkBonus.setOnCheckedChangeListener((buttonView, isChecked) ->
                Log.d(TAG, "bonus checked = " + isChecked));

        spinnerCourse.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                prefs.edit().putInt(PREF_COURSE_INDEX, position).apply();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // 长按弹出 Context Menu（T04 实验内容）：先注册，再重写两个回调
        registerForContextMenu(findViewById(R.id.textTip));
    }

    /** 读 localStorage 式的偏好：下次打开 App 自动回填。 */
    private void restoreFromPreferences() {
        editName.setText(prefs.getString(PREF_NAME, ""));
        spinnerCourse.setSelection(prefs.getInt(PREF_COURSE_INDEX, 0));
        scaleMode = prefs.getInt(PREF_SCALE_MODE, GradeScale.SCALE_100);
        if (scaleMode == GradeScale.SCALE_4) {
            radioScale.check(R.id.radioScale4);
        } else if (scaleMode == GradeScale.SCALE_5) {
            radioScale.check(R.id.radioScale5);
        } else {
            radioScale.check(R.id.radioScale100);
        }
        textCourseworkValue.setText(getString(R.string.format_coursework_value,
                seekCoursework.getProgress()));
    }

    private void restoreFromBundle(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return;
        }
        editName.setText(savedInstanceState.getString(STATE_NAME, ""));
        editMidterm.setText(savedInstanceState.getString(STATE_MIDTERM, ""));
        editFinal.setText(savedInstanceState.getString(STATE_FINAL, ""));
        seekCoursework.setProgress(savedInstanceState.getInt(STATE_COURSEWORK, 80));
        textCourseworkValue.setText(getString(R.string.format_coursework_value,
                seekCoursework.getProgress()));
    }

    // ---------------------------------------------------------------- 业务

    private void startCalculate() {
        // 1) 输入校验：Android 不会像浏览器那样自动拦，必须自己判空判范围，否则直接崩
        String name = editName.getText().toString().trim();
        if (TextUtils.isEmpty(name)) {
            editName.setError(getString(R.string.err_name));
            Toast.makeText(this, R.string.err_name, Toast.LENGTH_SHORT).show();
            return;
        }
        double midterm = readScore(editMidterm);
        double finalExam = readScore(editFinal);
        if (midterm < 0 || finalExam < 0) {
            return;
        }

        int coursework = seekCoursework.getProgress();
        String course = spinnerCourse.getSelectedItem().toString();
        boolean bonus = checkBonus.isChecked();
        boolean showDetail = switchDetail.isChecked();

        // 2) 存偏好（下次自动回填姓名与课程）
        prefs.edit()
                .putString(PREF_NAME, name)
                .putInt(PREF_COURSE_INDEX, spinnerCourse.getSelectedItemPosition())
                .putInt(PREF_SCALE_MODE, scaleMode)
                .apply();

        // 3) 耗时计算放后台线程，UI 更新用 Handler 回主线程
        btnCalc.setEnabled(false);
        progressCalc.setVisibility(View.VISIBLE);
        executor.execute(() -> {
            double total = GradeRecord.computeTotal(coursework, midterm, finalExam, bonus);
            String gradeLabel = GradeRecord.computeGradeLabel(total, scaleMode);
            try {
                Thread.sleep(500);   // 模拟一次网络/数据库耗时
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            uiHandler.post(() -> {
                progressCalc.setVisibility(View.GONE);
                btnCalc.setEnabled(true);
                openResult(name, course, coursework, midterm, finalExam,
                        bonus, total, gradeLabel, showDetail);
            });
        });
    }

    /** 读一个 0-100 的分数，失败返回 -1 并把错误提示挂在输入框上。 */
    private double readScore(EditText input) {
        String text = input.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            input.setError(getString(R.string.err_empty));
            return -1;
        }
        try {
            double value = Double.parseDouble(text);
            if (value < 0 || value > 100) {
                input.setError(getString(R.string.err_range));
                return -1;
            }
            return value;
        } catch (NumberFormatException e) {
            input.setError(getString(R.string.err_number));
            return -1;
        }
    }

    /**
     * 显式 Intent：明确点名要打开哪个 Activity（≈ router.push('/result')）。
     * putExtra 就是带参数过去，对面用 getIntent().getXxxExtra() 取。
     */
    private void openResult(String name, String course, double coursework, double midterm,
                            double finalExam, boolean bonus, double total, String gradeLabel,
                            boolean showDetail) {
        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra(ResultActivity.EXTRA_NAME, name);
        intent.putExtra(ResultActivity.EXTRA_COURSE, course);
        intent.putExtra(ResultActivity.EXTRA_COURSEWORK, coursework);
        intent.putExtra(ResultActivity.EXTRA_MIDTERM, midterm);
        intent.putExtra(ResultActivity.EXTRA_FINAL, finalExam);
        intent.putExtra(ResultActivity.EXTRA_BONUS, bonus);
        intent.putExtra(ResultActivity.EXTRA_TOTAL, total);
        intent.putExtra(ResultActivity.EXTRA_GRADE, gradeLabel);
        intent.putExtra(ResultActivity.EXTRA_SHOW_DETAIL, showDetail);
        startActivity(intent);
    }

    /**
     * Fragment 动态挂载：把 AboutFragment 塞进布局里的 FrameLayout 容器。
     * addToBackStack(null) 之后，按返回键 / popBackStack() 就能退回来（≈ router.back()）。
     */
    private void showAboutFragment() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer,
                        AboutFragment.newInstance(getString(R.string.about_title)),
                        AboutFragment.TAG)
                .addToBackStack(null)
                .commit();
    }

    private void fillDemoValues() {
        editName.setText(R.string.demo_name);
        editMidterm.setText("78");
        editFinal.setText("86");
        seekCoursework.setProgress(92);
        checkBonus.setChecked(true);
        textCourseworkValue.setText(getString(R.string.format_coursework_value,
                seekCoursework.getProgress()));
        Snackbar.make(findViewById(R.id.scrollRoot), R.string.toast_fill_demo,
                Snackbar.LENGTH_SHORT).show();
    }

    private void clearInputs() {
        editName.setText("");
        editMidterm.setText("");
        editFinal.setText("");
        seekCoursework.setProgress(80);
        checkBonus.setChecked(false);
        textCourseworkValue.setText(getString(R.string.format_coursework_value, 80));
        Toast.makeText(this, R.string.toast_cleared_input, Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- 菜单

    /** Options Menu：右上角 ActionBar 的三个点。inflate res/menu/menu_main.xml。 */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_history) {
            startActivity(new Intent(this, HistoryActivity.class));
            return true;
        }
        if (id == R.id.action_about) {
            showAboutFragment();
            return true;
        }
        if (id == R.id.action_api_doc) {
            // 隐式 Intent：不点名 App，让系统挑一个能处理 https 链接的（浏览器）
            Intent intent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://developer.android.com/reference"));
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** Context Menu：长按 textTip 弹出的浮动菜单。 */
    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        getMenuInflater().inflate(R.menu.menu_context, menu);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.ctx_fill_demo) {
            fillDemoValues();
            return true;
        }
        if (id == R.id.ctx_clear_input) {
            clearInputs();
            return true;
        }
        return super.onContextItemSelected(item);
    }

    /** 只为了给 Logcat 演示一下格式化输出，也顺便说明 String.format 的 Locale 习惯写法。 */
    @SuppressWarnings("unused")
    private String formatScore(double value) {
        return String.format(Locale.US, "%.1f", value);
    }
}
