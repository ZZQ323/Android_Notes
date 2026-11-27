package com.example.readtrack;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * A5 阅读建议页。
 *
 * 这一页演示的是「显式 Intent 传值 → getIntent 取值 → 按值决定显示什么 → finish 关自己」。
 * 四个 EXTRA_* 常量写成 public static final，让调用方（MainActivity）引用常量而不是
 * 手写字符串。原因：key 拼错一个字母，getStringExtra 会静默返回 null，不报错、极难查。
 */
public class AdviceActivity extends AppCompatActivity {

    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_PROGRESS = "extra_progress";
    public static final String EXTRA_CATEGORY = "extra_category";
    public static final String EXTRA_FINISHED = "extra_finished";

    private TextView adviceMetaText;
    private TextView adviceBodyText;
    private Button btnDone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_advice);

        adviceMetaText = findViewById(R.id.advice_meta_text);
        adviceBodyText = findViewById(R.id.advice_body_text);
        btnDone = findViewById(R.id.btn_done);

        // 取 Intent。注意：Activity 里 getIntent() 拿到的就是启动它的那个 Intent。
        Intent intent = getIntent();
        String title = intent.getStringExtra(EXTRA_TITLE);
        int progress = intent.getIntExtra(EXTRA_PROGRESS, 0);
        boolean finished = intent.getBooleanExtra(EXTRA_FINISHED, false);
        String categoryName = intent.getStringExtra(EXTRA_CATEGORY);

        // 防御：这个页面是 exported=false，正常只有 MainActivity 能启动它，
        // 但万一 key 拼错或者被人从 adb 启动，title 会是 null，直接拼进句子会显示 "null"。
        if (TextUtils.isEmpty(title)) {
            title = getString(R.string.unknown_book);
        }

        BookTypeEnum category = parseCategory(categoryName);

        // getString(resId, args...) 会把 %1$s / %2$d 替换掉。
        // 这就是 A5-4 要求的「不许在 Java 里用 + 拼中文句子」：文案改一个字只动 strings.xml，
        // 而且 B5 加 values-zh/strings.xml 之后，同一行 Java 代码自动变中文。
        adviceMetaText.setText(getString(R.string.advice_meta, title, progress));
        adviceBodyText.setText(getString(pickAdviceRes(category, finished), title, progress));

        // A5-5：finish() 关掉的是「自己」，于是回到 MainActivity。
        // 千万别写成 startActivity(new Intent(this, MainActivity.class)) ——
        // 那样会在返回栈里再压一个 MainActivity，用户按返回键会看到两个主页。
        btnDone.setOnClickListener(v -> finish());
    }

    /** 字符串 → 枚举。用 valueOf 会因为非法值抛异常，所以自己遍历一遍更稳。 */
    private BookTypeEnum parseCategory(String categoryName) {
        if (categoryName != null) {
            for (BookTypeEnum value : BookTypeEnum.values()) {
                if (value.name().equals(categoryName)) {
                    return value;
                }
            }
        }
        return BookTypeEnum.TECH;
    }

    /**
     * 4 个分类 x（读完 / 没读完）= 8 条不同文案。
     *
     * 这里用 switch 是安全的：switch 的对象是「枚举」，枚举常量是编译期常量。
     * 但 switch (R.id.xxx) 或 switch (item.getItemId()) 不行 ——
     * AGP 8+ 默认 android.nonFinalResIds=true，R 里的字段不再是编译期常量，会直接编译不过。
     * 这是机考很容易踩的坑，记这一句就够。
     */
    private int pickAdviceRes(BookTypeEnum category, boolean finished) {
        switch (category) {
            case NOVEL:
                return finished ? R.string.advice_novel_finished : R.string.advice_novel_reading;
            case ART:
                return finished ? R.string.advice_art_finished : R.string.advice_art_reading;
            case PROGRAMMING:
                return finished ? R.string.advice_programming_finished : R.string.advice_programming_reading;
            case TECH:
            default:
                return finished ? R.string.advice_tech_finished : R.string.advice_tech_reading;
        }
    }
}
