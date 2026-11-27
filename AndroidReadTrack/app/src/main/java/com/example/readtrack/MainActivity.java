package com.example.readtrack;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * 主页：录入表单 + 校验 + 旋转保存 + 落库 + 继续阅读 + 菜单 + 跳转。
 *
 * 这份代码里最值得看懂的几件事：
 *   1) onSaveInstanceState 要重写「一个参数」的那个版本（见该方法上的注释）
 *   2) 校验抽成 validateForm()，它只负责「判断」，不负责「显示」；显示交给 showFeedback()
 *   3) 所有界面上的字都来自 R.string，Java 里一个字面量句子都没有
 *   4) 「填表 → Book 对象 → 交给 SQLiteHelper」这条链路：
 *      Activity 不写 SQL，SQL 全在 SQLiteHelper 里；
 *      表单怎么读成对象在 buildBookFromForm() 里，只有这一处
 *   5) 需要跟着数据库刷新的界面（继续阅读区）放在 onResume，不是 onCreate
 */
public class MainActivity extends AppCompatActivity {

    // Bundle 的 key 写成常量，理由跟 AdviceActivity 的 EXTRA_* 一样：
    // 存的时候写 "totoalPage"、取的时候写 "totalPage"，编译不报错，运行时静默拿不到值。
    private static final String KEY_TITLE = "key_title";
    private static final String KEY_TOTAL_PAGES = "key_total_pages";
    private static final String KEY_READ_PAGES = "key_read_pages";
    private static final String KEY_NOTE = "key_note";
    private static final String KEY_RATING = "key_rating";
    private static final String KEY_FINISHED = "key_finished";
    private static final String KEY_CATEGORY = "key_category";
    private static final String KEY_SAVED_COUNT = "key_saved_count";
    private static final String KEY_LAST_ADVICE_TITLE = "key_last_advice_title";

    /** B4-4：「继续阅读」最多显示 5 条。写进 SQL 的 LIMIT，不在 Java 里截取 */
    private static final int CONTINUE_READING_LIMIT = 5;

    private EditText bookNameInput;
    private EditText totalPagesInput;
    private EditText readPagesInput;
    private EditText notesInput;
    private RatingBar bookRatingBar;
    private RadioGroup bookCategoryRadioGroup;
    private CheckBox finishedCheck;

    private Button btnSaveBook;
    private Button btnShelf;
    private Button btnAdvice;

    private TextView sessionCountText;
    private TextView lastAdviceText;
    private TextView continueReadingEmpty;
    private LinearLayout continueReadingContainer;

    /** B1 数据层。Activity 只调它的方法，自己不碰 SQLiteDatabase、不写 SQL */
    private SQLiteHelper helper;

    /** A4 要求的「非输入类」状态：只活在内存里，不入库。框架不会帮你保存它。 */
    private int savedCount = 0;

    /**
     * A5-6：上一次查看建议的书名。
     * 为什么用成员变量而不是 registerForActivityResult 回传？
     * 因为跳到 AdviceActivity 时 MainActivity 只是 onStop，并没有被销毁，成员变量还在；
     * 而它万一被系统回收重建，这个值也已经跟着 onSaveInstanceState 存进 Bundle 了。
     * 正式项目里更规范的做法是 Activity Result API，这里为了少一个概念先用变量。
     */
    private String lastAdviceTitle = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 这里**没有** EdgeToEdge.enable(this) 和手动 insets 监听。
        // Android Studio 新建工程默认会生成那两段，但它的前提是「无 ActionBar 的全屏主题」：
        // 内容要自己避开状态栏，所以手动把 systemBars 的高度设成 padding。
        // 本工程为了让 OptionsMenu 有地方显示，用的是带 ActionBar 的主题（见 values/themes.xml），
        // ActionBar 已经把状态栏那一截占掉了，再手动加一次 padding 就会多出一条空白。
        // 结论：主题换了，模板给的那两段就要跟着删 —— 它们不是「必须保留的仪式代码」。

        helper = new SQLiteHelper(this);

        bindViews();

        // A4-2：这个判空就是「区分首次启动和旋转回来」。
        // 首次启动 savedInstanceState 是 null，旋转回来它是你上次塞进去的那个 Bundle。
        if (savedInstanceState != null) {
            restoreState(savedInstanceState);
        }

        updateSessionCountText();
        updateLastAdviceText();
        setupClicks();
    }

    /**
     * 「继续阅读」区放在 onResume 刷新，理由和书架列表页一样：
     * 从书架页删了一本书再回到主页，onCreate 不会重跑，onResume 一定会。
     */
    @Override
    protected void onResume() {
        super.onResume();
        refreshContinueReading();
    }

    @Override
    protected void onDestroy() {
        if (helper != null) {
            helper.close();
        }
        super.onDestroy();
    }

    private void bindViews() {
        bookNameInput = findViewById(R.id.BookNameSearchInput);
        totalPagesInput = findViewById(R.id.BookPageTotalInput);
        readPagesInput = findViewById(R.id.BookPageFinishInput);
        notesInput = findViewById(R.id.BookPageNotesInput);
        bookRatingBar = findViewById(R.id.BookPageRating);
        bookCategoryRadioGroup = findViewById(R.id.bookCategory);
        finishedCheck = findViewById(R.id.BookPageFinished);

        btnSaveBook = findViewById(R.id.btn_save);
        btnShelf = findViewById(R.id.btn_shelf);
        btnAdvice = findViewById(R.id.btn_advices);

        sessionCountText = findViewById(R.id.session_count_text);
        lastAdviceText = findViewById(R.id.last_advice_text);
        continueReadingEmpty = findViewById(R.id.continue_reading_empty);
        continueReadingContainer = findViewById(R.id.continue_reading_container);
    }

    // ==================== A4 旋转保存 ====================

    /**
     * 注意方法签名：**只有一个 Bundle 参数**。
     *
     * 两参数的 onSaveInstanceState(Bundle, PersistableBundle) 只有在 Manifest 里声明了
     * 「重启手机后还要恢复」时才会被调用。普通旋转屏幕走的是这一个参数的版本。
     * 重写错版本的话，保存代码一次都不会执行，而且编译期完全不报错。
     *
     * 另外：这个方法是在 Activity 被拆除的过程中调用的，
     * 里面绝对不能做校验、不能弹 Dialog（窗口已经在销毁，会崩），只能往 Bundle 里塞值。
     */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // 页数存成 String 而不是 int：这样「用户还没填」这个状态能原样保留。
        // 在这里 parseInt 的话，字段一空就抛异常，旋转直接崩。
        outState.putString(KEY_TITLE, textOf(bookNameInput));
        outState.putString(KEY_TOTAL_PAGES, textOf(totalPagesInput));
        outState.putString(KEY_READ_PAGES, textOf(readPagesInput));
        outState.putString(KEY_NOTE, textOf(notesInput));
        outState.putFloat(KEY_RATING, bookRatingBar.getRating());
        outState.putBoolean(KEY_FINISHED, finishedCheck.isChecked());
        outState.putString(KEY_CATEGORY, selectedCategory().name());
        outState.putInt(KEY_SAVED_COUNT, savedCount);
        outState.putString(KEY_LAST_ADVICE_TITLE, lastAdviceTitle);
    }

    private void restoreState(@NonNull Bundle state) {
        bookNameInput.setText(state.getString(KEY_TITLE, ""));
        totalPagesInput.setText(state.getString(KEY_TOTAL_PAGES, ""));
        readPagesInput.setText(state.getString(KEY_READ_PAGES, ""));
        notesInput.setText(state.getString(KEY_NOTE, ""));
        bookRatingBar.setRating(state.getFloat(KEY_RATING, 0f));
        finishedCheck.setChecked(state.getBoolean(KEY_FINISHED, false));
        checkCategory(BookTypeEnum.fromName(state.getString(KEY_CATEGORY)));
        savedCount = state.getInt(KEY_SAVED_COUNT, 0);
        lastAdviceTitle = state.getString(KEY_LAST_ADVICE_TITLE);
    }

    // ==================== A2/A3 点击与校验 ====================

    private void setupClicks() {
        btnSaveBook.setOnClickListener(v -> onSaveClicked());
        btnShelf.setOnClickListener(v -> onShelfClicked());
        btnAdvice.setOnClickListener(v -> onAdviceClicked());
    }

    /**
     * 保存 = 校验 → 表单读成 Book → 写库 → 界面反馈。
     * 四步各在一个方法里，出问题时能立刻定位是哪一步。
     */
    private void onSaveClicked() {
        FormError error = validateForm();
        if (error != null) {
            showFeedback(error);
            return;
        }

        Book book = buildBookFromForm();
        long newId = helper.insertBook(book);
        if (newId < 0) {
            // insert 失败返回 -1（比如磁盘满、唯一约束冲突）。不判这一下的话
            // 后面撤销会拿 -1 去删，什么都删不掉，用户却以为保存成功了。
            Toast.makeText(this, R.string.error_save_failed, Toast.LENGTH_LONG).show();
            return;
        }

        savedCount++;
        updateSessionCountText();
        refreshContinueReading();

        // Snackbar 第二个参数是「文字」，可以是字符串，也可以是字符串资源 id。
        // 绝对不能传控件 id —— 系统会拿它当字符串资源去查，结果是乱码或者直接崩。
        Snackbar.make(findViewById(R.id.main),
                        getString(R.string.msg_saved, book.getTitle(), book.getProgress()),
                        Snackbar.LENGTH_LONG)
                // setAction 的第二个参数必须是真正的监听器。传 null 的话，
                // 按钮画得出来，一点就 NullPointerException。
                .setAction(R.string.action_undo, v -> {
                    // 撤销 = 把刚才写进库的那条删掉，表单清空，计数退回。
                    // newId 是 insert 返回的自增主键，靠它精确删掉「这一条」。
                    helper.deleteBookById(newId);
                    clearForm();
                    savedCount--;
                    updateSessionCountText();
                    refreshContinueReading();
                })
                .show();
    }

    /**
     * 把表单当前内容读成一个 Book 对象。**只有这一处**做这件事。
     *
     * 为什么要抽出对象：数据库层认 Book，界面层认 EditText，
     * 中间必须有一次明确的转换，否则 EditText 会被一路传进 SQL 相关代码里。
     */
    private Book buildBookFromForm() {
        Book book = new Book();
        book.setTitle(textOf(bookNameInput).trim());

        // 走到这里说明 validateForm 已经通过，两个值必然非 null。
        // 仍然写三目运算，是因为 Integer 拆箱成 int 时 null 会抛 NPE，
        // 而这个方法将来可能被别处调用 —— 编译期看不出问题，运行期才炸。
        Integer totalPages = parsePages(totalPagesInput);
        Integer readPages = parsePages(readPagesInput);
        book.setTotalPages(totalPages == null ? 0 : totalPages);
        book.setReadPages(readPages == null ? 0 : readPages);

        // RatingBar 给的是 float，库里存整数星数（题目 §1.1），四舍五入。
        book.setRating(Math.round(bookRatingBar.getRating()));
        book.setCategory(selectedCategory());
        book.setFinished(finishedCheck.isChecked());
        book.setNote(textOf(notesInput).trim());
        book.setCreatedAt(System.currentTimeMillis());
        return book;
    }

    /**
     * A3 的核心：按顺序校验，命中一条就立刻返回，后面的不再判断。
     *
     * 这个方法只做「判断」，一个 Toast / Dialog 都不弹 —— 这样它可以被任何地方复用，
     * 也不会出现「校验方法里偷偷改了界面」这种难查的行为。
     *
     * 题目原话是「返回一个错误信息字符串或 null」。这里返回的是 FormError（消息 + 用哪种反馈），
     * 因为规则 1、5 要 Toast，规则 2、3、4 要 AlertDialog，光一个字符串区分不出来。
     * 形状还是「对象或 null」，判断和显示依然是分开的。
     */
    private FormError validateForm() {
        // 规则 1：书名为空或全是空格 → Toast
        String title = textOf(bookNameInput);
        if (TextUtils.isEmpty(title.trim())) {
            return new FormError(getString(R.string.error_title_empty), false);
        }

        // 规则 2：总页数为空 / 不是数字 / <= 0 → AlertDialog
        Integer totalPages = parsePages(totalPagesInput);
        if (totalPages == null || totalPages <= 0) {
            return new FormError(getString(R.string.error_total_pages), true);
        }

        // 规则 3：已读页数为空 / 不是数字 → AlertDialog
        Integer readPages = parsePages(readPagesInput);
        if (readPages == null) {
            return new FormError(getString(R.string.error_read_pages), true);
        }

        // 规则 4：已读 > 总页数 → AlertDialog，并且额外把「已读完」勾上，让用户看见 App 有反应
        if (readPages > totalPages) {
            finishedCheck.setChecked(true);
            return new FormError(getString(R.string.error_read_exceeds), true);
        }

        // 规则 5：0 星 → Toast
        // 注意是 getRating()（用户打了几分，float），不是 getNumStars()（一共几颗星，恒为 5）。
        // 用 getNumStars() 的话这条规则永远不会触发。
        if (bookRatingBar.getRating() <= 0f) {
            return new FormError(getString(R.string.error_rating_zero), false);
        }

        return null; // 全部通过
    }

    /** 判断归判断，显示归显示。两种反馈方式集中在这一个方法里。 */
    private void showFeedback(@NonNull FormError error) {
        if (error.asDialog) {
            // AlertDialog 必须 .show()，只 create() 不 show() 是机考最常见的丢分点。
            new AlertDialog.Builder(this)
                    .setTitle(R.string.dialog_title_invalid)
                    .setMessage(error.message)
                    .setPositiveButton(R.string.dialog_btn_ok, null)
                    .show();
        } else {
            Toast.makeText(this, error.message, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 清空表单。保存成功后的「撤销」和以后要做的「重置」都复用它 ——
     * 这就是题目要求把清空抽成独立方法的原因。
     *
     * 「不清空就一定不会清空」：EditText 是活着的 View，用户敲进去的字就是它当前的状态，
     * 没有任何机制会因为「你点了保存」就自动把它清掉。存数据是数据层的事，跟界面无关。
     * 清空后 EditText 会重新显示 hint —— 这正是「已清空」该有的样子。
     */
    private void clearForm() {
        bookNameInput.setText("");
        totalPagesInput.setText("");
        readPagesInput.setText("");
        notesInput.setText("");
        bookRatingBar.setRating(0f);
        finishedCheck.setChecked(false);
        bookCategoryRadioGroup.check(R.id.radio_TECH);
        bookNameInput.requestFocus();
    }

    // ==================== B4-4 继续阅读 ====================

    /**
     * 从库里查「还没读完、按进度从高到低、最多 5 条」，逐行 inflate 出来塞进容器。
     *
     * 为什么先 removeAllViews：这个方法会被反复调用（每次 onResume、每次保存），
     * 不先清空就会一行行往上叠，界面上出现重复条目。
     * 动态添加 View 的通用三步：清空容器 → inflate 出子 View → addView。
     * inflate 的第三个参数传 container 但 attachToRoot 传 false，
     * 这样LayoutParams（比如 match_parent 宽度）能按容器的规则解析，又不会自动加进去，
     * 由我们自己控制加入顺序。
     */
    private void refreshContinueReading() {
        continueReadingContainer.removeAllViews();
        List<Book> books = helper.queryUnfinishedOrderByProgress(CONTINUE_READING_LIMIT);

        if (books.isEmpty()) {
            continueReadingEmpty.setVisibility(View.VISIBLE);
            return;
        }
        continueReadingEmpty.setVisibility(View.GONE);

        for (Book book : books) {
            View row = getLayoutInflater()
                    .inflate(R.layout.item_continue_reading, continueReadingContainer, false);
            TextView text = row.findViewById(R.id.continue_item_text);
            text.setText(getString(R.string.continue_reading_item,
                    book.getTitle(), book.getProgress()));
            row.setOnClickListener(v -> startAdvice(book.getTitle(), book.getProgress(),
                    book.getCategory(), book.isFinished()));
            continueReadingContainer.addView(row);
        }
    }

    // ==================== A5 / B2 页面跳转 ====================

    private void onShelfClicked() {
        // B2：显式 Intent 跳书架页。显式 = 直接点名要启动哪个类，
        // 系统不用去猜；隐式 Intent（ACTION_VIEW 那种）才需要 intent-filter 匹配。
        Intent intent = new Intent(this, BookListActivity.class);
        startActivity(intent);
    }

    /** A5：从当前表单取值跳建议页。书名没填就不许跳，且当前页面不能被关掉。 */
    private void onAdviceClicked() {
        String title = textOf(bookNameInput).trim();
        if (TextUtils.isEmpty(title)) {
            // 只 Toast + return，绝对不在这里写 finish()：
            // finish() 关掉的是当前页，用户会因为「点了个按钮结果 App 退到桌面」而莫名其妙。
            Toast.makeText(this, R.string.error_title_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        // 建议页只要求书名非空，页数没填也允许跳，所以这里用 0 兜底而不是拦下来。
        BookTypeEnum category = selectedCategory();
        boolean finished = finishedCheck.isChecked();
        startAdvice(title, computeProgress(), category, finished);
    }

    /**
     * 跳建议页的唯一出口。表单入口（onAdviceClicked）和「继续阅读」列表入口
     * （refreshContinueReading）都走它，避免两处各写一遍 putExtra 而漏掉某个字段。
     */
    private void startAdvice(String title, int progress, BookTypeEnum category, boolean finished) {
        Intent intent = new Intent(this, AdviceActivity.class);
        intent.putExtra(AdviceActivity.EXTRA_TITLE, title);
        intent.putExtra(AdviceActivity.EXTRA_PROGRESS, progress);
        intent.putExtra(AdviceActivity.EXTRA_CATEGORY, category.name());
        intent.putExtra(AdviceActivity.EXTRA_FINISHED, finished);
        startActivity(intent);

        lastAdviceTitle = title;
        updateLastAdviceText();
    }

    // ==================== B5-1 选项菜单 ====================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // 用 MenuInflater 把 res/menu/menu_main.xml 变成菜单对象。
        // 返回 true = 菜单准备好了，显示它。
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        // AGP 8+ 默认 android.nonFinalResIds=true，R.id.xxx 不是编译期常量，
        // switch (item.getItemId()) 直接编译不过，所以菜单分支一律 if/else。
        if (id == R.id.menu_shelf) {
            onShelfClicked();
            return true;
        }
        if (id == R.id.menu_about) {
            showAboutDialog();
            return true;
        }
        if (id == R.id.menu_sync || id == R.id.menu_export) {
            // C2（假同步与线程）和 C5（导出与读回）的入口先占着，点了说明未实现。
            Toast.makeText(this, R.string.not_implemented, Toast.LENGTH_SHORT).show();
            return true;
        }
        // 不认识的项交给父类。这里不能 return true，
        // 否则系统自己的菜单项会被你「吃掉」而失灵。
        return super.onOptionsItemSelected(item);
    }

    /**
     * B5-2：关于对话框。
     *
     * 版本号写在 strings.xml 而不是 BuildConfig.VERSION_NAME：
     * AGP 8 之后 BuildConfig 默认**不生成**，要在 build.gradle 里显式打开
     * buildFeatures { buildConfig true } 才有，机考现场很容易忘了这一步而编译不过。
     */
    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_about_title)
                .setMessage(getString(R.string.dialog_about_message,
                        getString(R.string.app_name),
                        getString(R.string.about_version),
                        getString(R.string.about_practice_minutes)))
                .setPositiveButton(R.string.dialog_btn_ok, null)
                .show();
    }

    // ==================== 小工具 ====================

    /** 进度百分比是「派生量」，不入库，每次现算。 */
    private int computeProgress() {
        Integer totalPages = parsePages(totalPagesInput);
        Integer readPages = parsePages(readPagesInput);
        if (totalPages == null || totalPages <= 0 || readPages == null) {
            return 0;
        }
        return readPages * 100 / totalPages;
    }

    /**
     * 解析输入框里的整数，空或非数字返回 null。实现放在 InputUtils 里，
     * 因为书架页的「更新进度」对话框要做完全一样的事，两份实现迟早会走偏。
     */
    private Integer parsePages(@NonNull EditText input) {
        return InputUtils.parsePages(input);
    }

    private String textOf(@NonNull EditText input) {
        return input.getText().toString();
    }

    private void updateSessionCountText() {
        sessionCountText.setText(getString(R.string.session_saved_count, savedCount));
    }

    private void updateLastAdviceText() {
        if (TextUtils.isEmpty(lastAdviceTitle)) {
            lastAdviceText.setText(R.string.last_advice_none);
        } else {
            lastAdviceText.setText(getString(R.string.last_advice_title, lastAdviceTitle));
        }
    }

    /**
     * 选中的分类。getCheckedRadioButtonId() 在没有任何选中项时返回 -1，
     * 拿 -1 去 findViewById 会得到 null，所以必须先处理这个分支。
     *
     * 这里用 if/else 而不是 switch：AGP 8+ 默认 android.nonFinalResIds=true，
     * R.id.xxx 不再是编译期常量，switch (checkedId) 直接编译不过。
     */
    private BookTypeEnum selectedCategory() {
        int checkedId = bookCategoryRadioGroup.getCheckedRadioButtonId();
        if (checkedId == R.id.radio_NOVEL) {
            return BookTypeEnum.NOVEL;
        }
        if (checkedId == R.id.radio_ART) {
            return BookTypeEnum.ART;
        }
        if (checkedId == R.id.radio_PROGRAMMING) {
            return BookTypeEnum.PROGRAMMING;
        }
        return BookTypeEnum.TECH;
    }

    /** 反向：枚举 → 勾选对应的 RadioButton。同样只能用 if/else。 */
    private void checkCategory(@NonNull BookTypeEnum category) {
        switch (category) {
            case NOVEL:
                bookCategoryRadioGroup.check(R.id.radio_NOVEL);
                break;
            case ART:
                bookCategoryRadioGroup.check(R.id.radio_ART);
                break;
            case PROGRAMMING:
                bookCategoryRadioGroup.check(R.id.radio_PROGRAMMING);
                break;
            case TECH:
            default:
                bookCategoryRadioGroup.check(R.id.radio_TECH);
                break;
        }
    }

    /**
     * 校验结果：错误消息 + 该用哪种反馈方式。
     * asDialog = true 走 AlertDialog，false 走 Toast。
     */
    private static final class FormError {
        final String message;
        final boolean asDialog;

        FormError(String message, boolean asDialog) {
            this.message = message;
            this.asDialog = asDialog;
        }
    }
}
