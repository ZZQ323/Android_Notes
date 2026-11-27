package com.example.readtrack;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * B2 书架列表的 Adapter。
 *
 * RecyclerView 的设计是「三权分立」，这也是它和 ListView 最大的区别：
 *   RecyclerView   只负责回收和摆放 View（省内存、能滑动）
 *   Adapter        负责「有几条数据」「怎么造一个空壳 View」「怎么把数据填进空壳」
 *   ViewHolder     负责「记住这一行里各个控件的引用」
 * 前端类比：RecyclerView ≈ 虚拟滚动容器，Adapter ≈ v-for 的渲染函数，
 * ViewHolder ≈ 组件实例里缓存下来的 $refs（避免每帧重新 querySelector）。
 *
 * 三个必须重写的方法（B2-1 就是查这三个）：
 *   onCreateViewHolder  造一个空壳。只在「屏幕放不下、需要新的行」时才调用，次数很少。
 *   onBindViewHolder    把第 position 条数据填进空壳。滑动时反复调用，**必须很轻**。
 *   getItemCount        一共几条。返回 0 的话 RecyclerView 什么都不画。
 */
public class BookAdapter extends RecyclerView.Adapter<BookAdapter.BookViewHolder> {

    /**
     * Adapter 不直接持有 Activity，只认这个接口 —— 这样 Adapter 可以被任何页面复用，
     * 也不会因为持有 Activity 引用而内存泄漏。
     *
     * 为什么 extends View.OnCreateContextMenuListener：
     * RecyclerView **不是** AdapterView，长按它不会给你 AdapterContextMenuInfo，
     * 也就是说系统没法告诉你「用户长按的是第几行」。
     * 解决办法：把每个 item 自己注册成上下文菜单的来源，
     * 于是 onCreateContextMenu 收到的 v 就是那一行的 itemView，
     * Activity 再用 getChildAdapterPosition(v) 反查出行号。
     */
    public interface Listener extends View.OnCreateContextMenuListener {
        void onBookClick(Book book);
    }

    private final LayoutInflater inflater;
    private final Listener listener;

    /**
     * Adapter 自己持有的数据副本。
     * 用 final + clear/addAll 而不是直接换引用（this.books = newBooks），
     * 是为了让外部拿不到内部列表的引用，避免有人在外面偷偷改。
     */
    private final List<Book> books = new ArrayList<>();

    public BookAdapter(@NonNull Context context, @NonNull Listener listener) {
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    /**
     * B2-4 要求的方法：外部塞一个新 List 进来就刷新。
     *
     * 这一步不能省，而且是 RecyclerView 最反直觉的地方：
     * 改了 List 之后界面**不会**自己变。Android 不是响应式的，
     * 没有 Vue 那种「数据变了视图自动更新」。必须显式调 notify 系列方法告诉它。
     *   notifyDataSetChanged()      整个列表重画（简单，但没有动画）
     *   notifyItemChanged(position) 只重画一行（局部刷新，有动画，性能好）
     *   notifyItemRemoved(position) 删一行
     * 这里数据是整批重新查库查出来的，用 notifyDataSetChanged() 最直接。
     */
    public void setData(@NonNull List<Book> newBooks) {
        books.clear();
        books.addAll(newBooks);
        notifyDataSetChanged();
    }

    /** 给 Activity 反查某一行对应哪本书（上下文菜单、点击都靠它）。 */
    public Book getItemAt(int position) {
        if (position < 0 || position >= books.size()) {
            return null;
        }
        return books.get(position);
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // 第三个参数必须是 false：让 RecyclerView 自己按 LayoutParams 摆放这一行。
        // 传 true 会把 item 直接 attach 到 parent 上，导致行重复、位置错乱。
        View itemView = inflater.inflate(R.layout.item_book, parent, false);
        return new BookViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull BookViewHolder holder, int position) {
        Book book = books.get(position);
        holder.bind(book);

        // 点击：B3-1 要求单击弹详情对话框
        holder.itemView.setOnClickListener(v -> listener.onBookClick(book));

        // 长按：B3-2 要求弹上下文菜单。
        // setLongClickable(true) 不能省 —— 系统只在 View「可长按」时才会去触发长按回调，
        // 光设 listener 不设 longClickable，长按完全没反应。
        // Activity 里的 registerForContextMenu(view) 干的正是这两件事。
        holder.itemView.setLongClickable(true);
        holder.itemView.setOnCreateContextMenuListener(listener);
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    /**
     * ViewHolder：把 findViewById 的结果**缓存**起来。
     *
     * 这是 B2 的坑点：findViewById 是要遍历 View 树的，有成本。
     * 一行在滑动过程中会被 bind 几十次，如果每次都 findViewById 就会明显卡顿。
     * 所以控件引用在**构造时拿一次**，之后 bind 只管 setText。
     */
    class BookViewHolder extends RecyclerView.ViewHolder {

        private final TextView titleText;
        private final TextView categoryText;
        private final TextView ratingText;
        private final TextView progressText;
        private final ProgressBar progressBar;

        BookViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.item_title);
            categoryText = itemView.findViewById(R.id.item_category);
            ratingText = itemView.findViewById(R.id.item_rating);
            progressText = itemView.findViewById(R.id.item_progress_text);
            progressBar = itemView.findViewById(R.id.item_progress_bar);
        }

        void bind(Book book) {
            titleText.setText(book.getTitle());

            // 分类走字符串资源，所以切系统语言时这里自动变成中文（B5 本地化）
            categoryText.setText(book.getCategory().labelRes());

            ratingText.setText(itemView.getContext()
                    .getString(R.string.item_rating_format, book.getRating()));
            progressText.setText(itemView.getContext()
                    .getString(R.string.item_progress_format, book.getProgress()));

            progressBar.setProgress(book.getProgress());
            applyProgressColor(book.getProgress());
        }

        /**
         * B2-6：进度条颜色随 progress 变化。
         * < 30% 红、< 80% 黄、>= 80% 绿 —— 一眼看出哪几本快读完了。
         *
         * setProgressTintList 是 API 21+ 的方法，本工程 minSdk 24，可以直接调。
         * 用 ContextCompat.getColor 而不是 getResources().getColor(int)：
         * 后者在 API 23 以下拿不到主题里的颜色，且已被标记 deprecated。
         */
        private void applyProgressColor(int progress) {
            int colorRes;
            if (progress < 30) {
                colorRes = R.color.progress_low;
            } else if (progress < 80) {
                colorRes = R.color.progress_mid;
            } else {
                colorRes = R.color.progress_high;
            }
            int color = ContextCompat.getColor(itemView.getContext(), colorRes);
            progressBar.setProgressTintList(ColorStateList.valueOf(color));
        }
    }
}
