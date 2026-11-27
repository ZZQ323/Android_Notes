package com.example.gradecalc;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

/**
 * RecyclerView 适配器：把 List<GradeRecord> 渲染成一屏屏可滚动的卡片。
 *
 * 前端类比（最直白的一套）：
 *  - RecyclerView      ≈ 小程序的 <scroll-view> + v-for 长列表，但它会「回收」滑出屏幕的 DOM
 *  - item_grade.xml    ≈ v-for 里那个 <template> 单条模板
 *  - ViewHolder        ≈ 被复用的那个 DOM 节点的引用缓存（省掉重复 querySelector）
 *  - Adapter           ≈ 你写的渲染函数：onCreateViewHolder 负责 clone 模板，
 *                        onBindViewHolder 负责把第 position 条数据塞进去（≈ :key + 数据绑定）
 *  - notifyDataSetChanged() ≈ Vue 里改数组后视图不更新时手动 $forceUpdate()
 *
 * 必须重写的三个方法：onCreateViewHolder / onBindViewHolder / getItemCount。
 */
public class GradeAdapter extends RecyclerView.Adapter<GradeAdapter.GradeViewHolder> {

    /** 条目点击回调。Android 没有 @click 语法糖，只能自己定义接口往外抛事件。 */
    public interface OnItemClickListener {
        void onItemClick(GradeRecord record, int position);

        void onItemLongClick(GradeRecord record, int position);
    }

    private List<GradeRecord> data;
    private final OnItemClickListener listener;

    public GradeAdapter(List<GradeRecord> data, OnItemClickListener listener) {
        this.data = data;
        this.listener = listener;
    }

    /** 数据换了就调它，然后 notifyDataSetChanged()。 */
    public void setData(List<GradeRecord> data) {
        this.data = data;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GradeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // inflate 相当于把一个 XML 模板变成真正的 View 对象（≈ 把 template 编译成 DOM）
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_grade, parent, false);
        return new GradeViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull GradeViewHolder holder, int position) {
        GradeRecord r = data.get(position);
        holder.textIndex.setText(String.valueOf(position + 1));
        holder.textName.setText(r.getStudentName());
        holder.textCourse.setText(r.getCourse());
        holder.textTotal.setText(String.format(Locale.US, "%.1f", r.getTotal()));
        holder.textGrade.setText(r.getGradeLabel());
        holder.textTime.setText(r.getTimestamp());
        holder.itemView.setBackgroundResource(
                r.isPass() ? R.drawable.bg_grade_pass : R.drawable.bg_grade_fail);

        // 事件写在 bind 里：因为 ViewHolder 会被复用，不能只绑一次
        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onItemClick(data.get(pos), pos);
            }
        });
        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onItemLongClick(data.get(pos), pos);
            }
            return true;   // 返回 true 表示「长按我处理了」，不再往下传
        });
    }

    @Override
    public int getItemCount() {
        return data == null ? 0 : data.size();
    }

    /** ViewHolder：只 findViewById 一次，之后反复复用，避免每滚一格就重新遍历 View 树。 */
    static class GradeViewHolder extends RecyclerView.ViewHolder {
        final TextView textIndex;
        final TextView textName;
        final TextView textCourse;
        final TextView textTotal;
        final TextView textGrade;
        final TextView textTime;

        GradeViewHolder(@NonNull View itemView) {
            super(itemView);
            textIndex = itemView.findViewById(R.id.textItemIndex);
            textName = itemView.findViewById(R.id.textItemName);
            textCourse = itemView.findViewById(R.id.textItemCourse);
            textTotal = itemView.findViewById(R.id.textItemTotal);
            textGrade = itemView.findViewById(R.id.textItemGrade);
            textTime = itemView.findViewById(R.id.textItemTime);
        }
    }
}
