package com.example.gradecalc;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;
import java.util.Locale;

/**
 * 自定义 View：把最近若干条总评分数画成柱状图。
 *
 * 前端类比：
 *  - 这就是 Android 版的 <canvas>。你不写 HTML/CSS，而是继承 View 并在 onDraw(Canvas) 里
 *    用「画笔」一笔一笔画（≈ canvas.getContext('2d') 之后的 fillRect / fillText）。
 *  - Paint ≈ ctx 上的样式状态（fillStyle / lineWidth / font / textAlign）。
 *  - invalidate() ≈ requestAnimationFrame / 手动重绘：告诉系统「数据变了，请再调一次 onDraw」。
 *  - 三个构造函数必须都写：XML 里用 <com.example.gradecalc.GradeBarChartView/> 时，
 *    系统走的是 (Context, AttributeSet) 那个；只写一个构造函数会导致 inflate 直接崩。
 */
public class GradeBarChartView extends View {

    private static final float PAD_LEFT = 70f;
    private static final float PAD_RIGHT = 24f;
    private static final float PAD_TOP = 28f;
    private static final float PAD_BOTTOM = 56f;
    private static final int MAX_BARS = 10;

    private List<GradeRecord> records;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint failBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public GradeBarChartView(Context context) {
        super(context);
        init();
    }

    public GradeBarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public GradeBarChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        barPaint.setColor(0xFF3F51B5);
        barPaint.setStyle(Paint.Style.FILL);

        failBarPaint.setColor(0xFFC62828);
        failBarPaint.setStyle(Paint.Style.FILL);

        axisPaint.setColor(0xFF757575);
        axisPaint.setStrokeWidth(2f);
        axisPaint.setStyle(Paint.Style.STROKE);

        gridPaint.setColor(0xFFE0E0E0);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setStyle(Paint.Style.STROKE);

        labelPaint.setColor(0xFF424242);
        labelPaint.setTextSize(22f);
        labelPaint.setTextAlign(Paint.Align.RIGHT);

        valuePaint.setColor(0xFF212121);
        valuePaint.setTextSize(20f);
        valuePaint.setTextAlign(Paint.Align.CENTER);

        emptyPaint.setColor(0xFF9E9E9E);
        emptyPaint.setTextSize(28f);
        emptyPaint.setTextAlign(Paint.Align.CENTER);
    }

    /** 换数据 → invalidate() → 系统回调 onDraw()。 */
    public void setRecords(List<GradeRecord> records) {
        this.records = records;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (records == null || records.isEmpty()) {
            canvas.drawText(getContext().getString(R.string.chart_empty),
                    getWidth() / 2f, getHeight() / 2f, emptyPaint);
            return;
        }

        // 只画最近 MAX_BARS 条（records 是倒序，取前 N 条后再反转成正序）
        int n = Math.min(records.size(), MAX_BARS);
        double[] values = new double[n];
        String[] labels = new String[n];
        boolean[] pass = new boolean[n];
        for (int i = 0; i < n; i++) {
            GradeRecord r = records.get(n - 1 - i);   // 反转成时间正序
            values[i] = r.getTotal();
            labels[i] = r.getGradeLabel();
            pass[i] = r.isPass();
        }

        float left = PAD_LEFT;
        float right = getWidth() - PAD_RIGHT;
        float top = PAD_TOP;
        float bottom = getHeight() - PAD_BOTTOM;
        float chartWidth = right - left;
        float chartHeight = bottom - top;

        // Y 轴网格与刻度（0 / 25 / 50 / 75 / 100）
        for (int v = 0; v <= 100; v += 25) {
            float y = bottom - chartHeight * v / 100f;
            canvas.drawLine(left, y, right, y, gridPaint);
            canvas.drawText(String.valueOf(v), left - 10f, y + 8f, labelPaint);
        }
        // 坐标轴
        canvas.drawLine(left, top, left, bottom, axisPaint);
        canvas.drawLine(left, bottom, right, bottom, axisPaint);

        float slot = chartWidth / n;
        float barWidth = slot * 0.55f;
        for (int i = 0; i < n; i++) {
            float cx = left + slot * i + slot / 2f;
            float barTop = bottom - chartHeight * (float) values[i] / 100f;
            canvas.drawRect(cx - barWidth / 2f, barTop, cx + barWidth / 2f, bottom,
                    pass[i] ? barPaint : failBarPaint);
            canvas.drawText(String.format(Locale.US, "%.1f", values[i]), cx, barTop - 8f, valuePaint);
            canvas.drawText(labels[i], cx, bottom + 34f, valuePaint);
        }
    }
}
