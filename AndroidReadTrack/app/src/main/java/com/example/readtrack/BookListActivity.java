package com.example.readtrack;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * B2 / B3 / B4 书架列表页。
 *
 * 这一页同时承担四件事，对应四组考点：
 *   B2 用 RecyclerView 显示全部记录，onResume 重新查库
 *   B3 单击弹详情、长按弹上下文菜单、更新进度、删除 + 撤销
 *   B4 顶部统计（总数 / 平均分 / 分类分组）+ 搜索（LIKE）
 *   B5 自己的 OptionsMenu
 *
 * 结构上刻意分成三层，读代码时按这个顺序看：
 *   数据层  helper（SQLiteHelper）—— 只跟数据库打交道
 *   列表层  adapter（BookAdapter）—— 只跟 RecyclerView 打交道
 *   界面层  本类的 reload() / refreshStats() —— 把数据层的结果推给列表层和 TextView
 * 每层只认下一层的接口，所以以后换成 Room 只动 SQLiteHelper，换成别的列表控件只动 Adapter。
 */
public class BookListActivity extends AppCompatActivity implements BookAdapter.Listener {

    /** Bundle 的 key 写成常量，理由见 MainActivity 顶部那段注释 */
    private static final String KEY_SEARCH_KEYWORD = "key_search_keyword";

    private SQLiteHelper helper;

    private RecyclerView bookRecyclerView;
    private BookAdapter adapter;

    private TextView statsSummaryText;
    private TextView statsCategoryText;
    private TextView searchStateText;
    private TextView shelfEmptyText;

    /**
     * 当前搜索关键词。null 表示「没有在搜索，显示全部」。
     * 为什么不每次都弹框问？因为「显示全部」这个菜单项要靠它判断当前状态。
     */
    private String searchKeyword = null;

    /**
     * 用户长按的是第几行。
     * RecyclerView 不是 AdapterView，系统不会通过 ContextMenuInfo 告诉你行号，
     * 所以在 onCreateContextMenu 里自己用 getChildAdapterPosition 反查并存下来，
     * 等 onContextItemSelected 被调用时再用。
     */
    private int contextMenuPosition = RecyclerView.NO_POSITION;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_list);

        helper = new SQLiteHelper(this);

        statsSummaryText = findViewById(R.id.stats_summary_text);
        statsCategoryText = findViewById(R.id.stats_category_text);
        searchStateText = findViewById(R.id.search_state_text);
        shelfEmptyText = findViewById(R.id.shelf_empty_text);
        bookRecyclerView = findViewById(R.id.book_recycler_view);

        // B2-5：RecyclerView 不会自己决定「竖着排还是网格排」，必须显式给一个 LayoutManager。
        // 忘了这一句，列表一片空白且不报错 —— 这是 RecyclerView 第一号坑。
        bookRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new BookAdapter(this, this);
        bookRecyclerView.setAdapter(adapter);

        // B3-1 上下文菜单三件套之一：注册。
        // 另外两件是下面的 onCreateContextMenu（决定菜单里有什么）
        // 和 onContextItemSelected（决定点了之后干什么）。
        // 少任何一件都不会报错，只是长按没反应或者点了没反应。
        registerForContextMenu(bookRecyclerView);

        // 旋转回来时把搜索关键词找回来，否则「正在筛选」的状态会在旋转后悄悄丢失：
        // searchKeyword 是成员变量，Activity 重建后归零，界面却还以为在显示全部。
        // 注意这里只是把值读回来，真正重新查库交给 onResume 里的 reload()，
        // 顺序是 onCreate（读回状态）→ onResume（按状态查库刷新）。
        if (savedInstanceState != null) {
            searchKeyword = savedInstanceState.getString(KEY_SEARCH_KEYWORD);
        }
    }

    /**
     * 和 MainActivity 一样，重写的是**一个 Bundle 参数**的版本。
     * 需要自己保存的只有 searchKeyword 这一个：
     * 列表内容本身来自数据库，旋转后 onResume 会重新查，不需要塞进 Bundle
     * （Bundle 也不适合装大对象，塞多了会抛 TransactionTooLargeException）。
     */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_SEARCH_KEYWORD, searchKeyword);
    }

    /**
     * B2-4 的核心：为什么是 onResume 而不是 onCreate？
     *
     * 从本页跳到别的页面再回来，onCreate **不会**再执行（Activity 没被销毁），
     * 但 onResume 一定会。所以「每次页面变得可见就重新查库」只能放在 onResume。
     * 放在 onCreate 的话：主页存了一本新书 → 回到本页 → 列表还是旧的。
     * 前端类比：相当于 Vue 的 activated 钩子，而不是 mounted。
     */
    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    @Override
    protected void onDestroy() {
        // 关掉数据库连接。SQLiteOpenHelper 持有 native 资源，
        // 页面销毁了不关就是泄漏（和 Cursor 必须 close 是同一个道理）。
        if (helper != null) {
            helper.close();
        }
        super.onDestroy();
    }

    // ==================== 数据 → 界面 ====================

    /** 唯一的「刷新」入口：重新查库、推给 Adapter、更新统计和空状态。 */
    private void reload() {
        List<Book> books;
        if (TextUtils.isEmpty(searchKeyword)) {
            books = helper.queryAll();
            searchStateText.setVisibility(View.GONE);
        } else {
            books = helper.searchByTitle(searchKeyword);
            searchStateText.setText(getString(R.string.search_state, searchKeyword));
            searchStateText.setVisibility(View.VISIBLE);
        }

        adapter.setData(books);

        // 空列表提示。用 GONE 而不是 INVISIBLE：
        // INVISIBLE 只是看不见，仍然占着 layout_weight 分到的空间，
        // 于是空列表时 RecyclerView 只有一半高度；GONE 完全不参与布局。
        boolean empty = books.isEmpty();
        shelfEmptyText.setVisibility(empty ? View.VISIBLE : View.GONE);
        bookRecyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);

        refreshStats();
    }

    /** B4-1 / B4-2 / B4-3：三个数字全部来自 SQL 聚合，不在 Java 里遍历 List 自己算。 */
    private void refreshStats() {
        int total = helper.countAll();
        double average = helper.averageRating();
        statsSummaryText.setText(getString(R.string.stats_summary, total, average));
        statsCategoryText.setText(buildCategoryStats());
    }

    /**
     * GROUP BY 的结果只包含「有数据的分类」，而界面要求四个分类各一行，
     * 所以这里用 EnumMap 把查询结果装起来，再按 BookTypeEnum.values() 的顺序补 0。
     *
     * 注意补 0 是在**界面层**做的，不是改 SQL —— SQL 只负责如实汇报数据库里有什么。
     * TextUtils.join 只是把若干行用换行符连起来，每一行本身仍然来自字符串资源，
     * 所以中文界面下不会残留英文。
     */
    private String buildCategoryStats() {
        Map<BookTypeEnum, Integer> counts = new EnumMap<>(BookTypeEnum.class);
        for (CategoryCount item : helper.countByCategory()) {
            counts.put(item.getCategory(), item.getCount());
        }
        List<String> lines = new ArrayList<>();
        for (BookTypeEnum category : BookTypeEnum.values()) {
            Integer count = counts.get(category);
            lines.add(getString(R.string.stats_category_line,
                    getString(category.labelRes()), count == null ? 0 : count));
        }
        return TextUtils.join("\n", lines);
    }

    // ==================== B3-1 单击：详情对话框 ====================

    @Override
    public void onBookClick(Book book) {
        showBookDetail(book);
    }

    private void showBookDetail(Book book) {
        String note = TextUtils.isEmpty(book.getNote())
                ? getString(R.string.detail_note_empty)
                : book.getNote();

        // 七条信息一次性交给字符串资源（占位符 %1$s ~ %7$s）。
        // 不在 Java 里用 + 拼句子：拼出来的句子没法翻译，语序也写死成英文的了。
        String message = getString(R.string.book_detail_body,
                getString(book.getCategory().labelRes()),
                book.getReadPages(),
                book.getTotalPages(),
                book.getProgress(),
                book.getRating(),
                getString(book.isFinished() ? R.string.detail_yes : R.string.detail_no),
                note);

        new AlertDialog.Builder(this)
                .setTitle(book.getTitle())
                .setMessage(message)
                .setPositiveButton(R.string.action_mark_finished,
                        (dialog, which) -> markAsFinished(book))
                // 第二个参数传 null 表示「点了就关掉对话框，不用做别的事」。
                // 这是允许的；但 Snackbar.setAction 传 null 不行，那个会 NPE。
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    private void markAsFinished(Book book) {
        // 标记读完时把已读页数一并补到总页数，
        // 否则数据库里会出现「finished=1 但进度 42%」这种自相矛盾的记录。
        helper.updateProgress(book.getId(), book.getTotalPages(), true);
        reload();
        Snackbar.make(findViewById(R.id.book_list_root),
                        getString(R.string.msg_marked_finished, book.getTitle()),
                        Snackbar.LENGTH_LONG)
                .show();
    }

    // ==================== B3-2 长按：上下文菜单 ====================

    /**
     * 三件套之二：决定菜单里有什么。
     *
     * 这里的 v 是「被长按的那个 View」。因为 BookAdapter 给每个 itemView 都设了
     * setOnCreateContextMenuListener，所以 v 就是那一行，可以直接反查行号。
     * 如果 v 恰好是 RecyclerView 本身（长按了列表下方的空白区），
     * getChildAdapterPosition 会返回 NO_POSITION，下面用 getItemAt 的判空兜住。
     */
    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        contextMenuPosition = bookRecyclerView.getChildAdapterPosition(v);
        // B3-5：菜单项必须来自 res/menu 下的 xml，不许在 Java 里 menu.add("删除") 硬写文字
        getMenuInflater().inflate(R.menu.menu_book_context, menu);
    }

    /**
     * 三件套之三：决定点了菜单项之后干什么。
     *
     * 返回值含义（和 onEditorAction / onLongClick 是同一套约定）：
     *   true  = 我处理掉了，别再往下传
     *   false = 我不处理，交给默认逻辑（通常是 super）
     */
    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        Book book = adapter.getItemAt(contextMenuPosition);
        if (book == null) {
            return super.onContextItemSelected(item);
        }

        int id = item.getItemId();
        // B3-5：AGP 8+ 默认 android.nonFinalResIds=true，R.id.xxx 不再是编译期常量，
        // switch (item.getItemId()) 会直接编译不过。菜单分支一律写 if/else。
        if (id == R.id.ctx_update_progress) {
            showUpdateProgressDialog(book);
            return true;
        }
        if (id == R.id.ctx_delete) {
            confirmDelete(book);
            return true;
        }
        if (id == R.id.ctx_cancel) {
            return true;
        }
        return super.onContextItemSelected(item);
    }

    // ==================== B3-3 更新进度（带输入框的对话框） ====================

    private void showUpdateProgressDialog(Book book) {
        // AlertDialog 自带标题、正文、按钮，但**没有输入框**。
        // 要输入就得自己做一个布局，用 setView 塞进去（B3-4 查的就是 setView）。
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_update_progress, null);
        TextView totalText = dialogView.findViewById(R.id.dialog_update_total_text);
        EditText input = dialogView.findViewById(R.id.dialog_progress_input);

        totalText.setText(getString(R.string.dialog_update_total, book.getTotalPages()));
        // 预填当前值并全选，用户直接敲数字就能覆盖，比让他先删掉旧值友好
        input.setText(String.valueOf(book.getReadPages()));
        input.selectAll();

        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_update_title)
                .setView(dialogView)
                .setPositiveButton(R.string.dialog_btn_ok,
                        (dialog, which) -> applyProgressUpdate(book, input))
                .setNegativeButton(R.string.ctx_cancel, null)
                .show();
    }

    /**
     * 校验并写库。
     *
     * 为什么校验放在按钮回调里而不是点按钮前：输入框的内容只有用户点了确定才拿得到。
     * 代价是校验失败时对话框已经关掉了（AlertDialog 的按钮点完必然 dismiss），
     * 只能用 Toast 提示。想「校验不过就不关对话框」得自己 create() 再重写按钮，
     * 机考时间不够做这个，Toast 提示是可接受的折中。
     */
    private void applyProgressUpdate(Book book, EditText input) {
        Integer pages = InputUtils.parsePages(input);
        if (pages == null || pages < 0 || pages > book.getTotalPages()) {
            Toast.makeText(this, R.string.error_pages_invalid, Toast.LENGTH_LONG).show();
            return;
        }

        // 保留用户原来的手工标记：如果本来就勾着「已读完」，把页数往回调也不取消它。
        boolean finished = book.isFinished() || pages >= book.getTotalPages();

        helper.updateProgress(book.getId(), pages, finished);

        // 同步更新内存里这个 Book，否则下面 getProgress() 拿到的还是旧页数。
        // 数据库和内存对象是两份独立的数据，改了一边不会自动改另一边。
        book.setReadPages(pages);
        book.setFinished(finished);

        reload();
        Snackbar.make(findViewById(R.id.book_list_root),
                        getString(R.string.msg_updated, book.getTitle(), book.getProgress()),
                        Snackbar.LENGTH_LONG)
                .show();
    }

    // ==================== B3-4 删除 + 二次确认 + 撤销 ====================

    private void confirmDelete(Book book) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, book.getTitle()))
                .setPositiveButton(R.string.ctx_delete, (dialog, which) -> deleteNow(book))
                .setNegativeButton(R.string.ctx_cancel, null)
                .show();
    }

    /**
     * 真删 + Snackbar 撤销。
     *
     * 撤销能把记录**原样写回**，靠的是：删除前 book 这个对象还在内存里，
     * 它带着原来的 id。restoreBook 会把 id 一起写回去，所以不是「新增一条一样的」，
     * 而是「原来那条回来了」。如果只在 SQL 里删、不留对象，撤销就无从谈起。
     */
    private void deleteNow(Book book) {
        helper.deleteBookById(book.getId());
        reload();

        Snackbar.make(findViewById(R.id.book_list_root),
                        getString(R.string.msg_deleted, book.getTitle()),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.action_undo, v -> {
                    helper.restoreBook(book);
                    reload();
                    // msg_restored 带 %1$s 占位符，必须用 getString(id, args) 填。
                    // 直接 Toast.makeText(this, R.string.msg_restored, ...) 不会报错，
                    // 但屏幕上会原样显示 "Restored %1$s" —— 占位符漏填是静默错误。
                    Toast.makeText(this, getString(R.string.msg_restored, book.getTitle()),
                            Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    // ==================== B4-5 搜索 / B5-3 选项菜单 ====================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // B5-1：用 MenuInflater 把 res/menu 下的 xml 变成菜单对象。
        // 返回 true 表示「菜单我准备好了，显示它」；返回 false 菜单就不出现。
        getMenuInflater().inflate(R.menu.menu_book_list, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        // 同 B3-5：不能 switch (item.getItemId())，AGP 8+ 编译不过
        if (id == R.id.menu_search) {
            showSearchDialog();
            return true;
        }
        if (id == R.id.menu_show_all) {
            showAll();
            return true;
        }
        if (id == R.id.menu_clear_all) {
            confirmClearAll();
            return true;
        }
        // 不认识的菜单项交给父类。这里必须 return super 而不是 return true，
        // 否则系统菜单项（比如返回键对应的项）会失灵。
        return super.onOptionsItemSelected(item);
    }

    private void showSearchDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_search, null);
        EditText input = dialogView.findViewById(R.id.dialog_search_input);
        if (searchKeyword != null) {
            input.setText(searchKeyword);
            input.selectAll();
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_search_title)
                .setView(dialogView)
                .setPositiveButton(R.string.dialog_btn_ok, (dialog, which) -> {
                    String keyword = input.getText().toString().trim();
                    // 空关键词当成「不搜索」，否则 LIKE '%%' 会把全表都查出来，
                    // 虽然结果一样，但界面上会一直挂着「当前筛选：」这条没意义的提示。
                    searchKeyword = TextUtils.isEmpty(keyword) ? null : keyword;
                    reload();
                })
                .setNegativeButton(R.string.ctx_cancel, null)
                .show();
    }

    private void showAll() {
        if (searchKeyword == null) {
            Toast.makeText(this, R.string.msg_already_showing_all, Toast.LENGTH_SHORT).show();
            return;
        }
        searchKeyword = null;
        reload();
    }

    private void confirmClearAll() {
        int total = helper.countAll();
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_clear_title)
                .setMessage(getString(R.string.dialog_clear_message, total))
                .setPositiveButton(R.string.menu_clear_all, (dialog, which) -> {
                    int deleted = helper.deleteAll();
                    searchKeyword = null;
                    reload();
                    // 清空全部不提供撤销：要撤销就得先把整张表读进内存留着，
                    // 数据量一大就撑爆内存。题目也只要求「二次确认」。
                    Snackbar.make(findViewById(R.id.book_list_root),
                                    getString(R.string.msg_cleared_all, deleted),
                                    Snackbar.LENGTH_LONG)
                            .show();
                })
                .setNegativeButton(R.string.ctx_cancel, null)
                .show();
    }
}
