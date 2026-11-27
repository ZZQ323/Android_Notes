package com.example.bmi_mvi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;
import java.util.Locale;

/**
 * Custom View that draws a BMI trend line chart.
 * Pure Canvas drawing — no external dependencies.
 */
public class BmiLineChartView extends View {

    private List<BmiRecord> records;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint normalRangePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dateLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static final float PADDING_LEFT = 60f;
    private static final float PADDING_RIGHT = 20f;
    private static final float PADDING_TOP = 30f;
    private static final float PADDING_BOTTOM = 50f;

    public BmiLineChartView(Context context) {
        super(context);
        init();
    }

    public BmiLineChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BmiLineChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        linePaint.setColor(0xFF1976D2);
        linePaint.setStrokeWidth(3f);
        linePaint.setStyle(Paint.Style.STROKE);

        pointPaint.setColor(0xFF1976D2);
        pointPaint.setStyle(Paint.Style.FILL);

        axisPaint.setColor(0xFF757575);
        axisPaint.setStrokeWidth(1.5f);
        axisPaint.setStyle(Paint.Style.STROKE);

        gridPaint.setColor(0xFFE0E0E0);
        gridPaint.setStrokeWidth(0.5f);
        gridPaint.setStyle(Paint.Style.STROKE);

        labelPaint.setColor(0xFF424242);
        labelPaint.setTextSize(24f);
        labelPaint.setTextAlign(Paint.Align.RIGHT);

        dateLabelPaint.setColor(0xFF424242);
        dateLabelPaint.setTextSize(18f);
        dateLabelPaint.setTextAlign(Paint.Align.CENTER);

        normalRangePaint.setColor(0x224CAF50);
        normalRangePaint.setStyle(Paint.Style.FILL);
    }

    /**
     * Set data and trigger redraw.
     */
    public void setRecords(List<BmiRecord> records) {
        this.records = records;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (records == null || records.isEmpty()) {
            Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            emptyPaint.setColor(0xFF9E9E9E);
            emptyPaint.setTextSize(28f);
            emptyPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("No data yet", getWidth() / 2f, getHeight() / 2f, emptyPaint);
            return;
        }

        float chartLeft = PADDING_LEFT;
        float chartRight = getWidth() - PADDING_RIGHT;
        float chartTop = PADDING_TOP;
        float chartBottom = getHeight() - PADDING_BOTTOM;
        float chartWidth = chartRight - chartLeft;
        float chartHeight = chartBottom - chartTop;

        // Determine Y-axis range
        double minBmi = Double.MAX_VALUE;
        double maxBmi = Double.MIN_VALUE;
        for (BmiRecord r : records) {
            if (r.getBmi() < minBmi) minBmi = r.getBmi();
            if (r.getBmi() > maxBmi) maxBmi = r.getBmi();
        }
        // Ensure normal range (18.5-23) is always visible
        minBmi = Math.min(minBmi, 16.0);
        maxBmi = Math.max(maxBmi, 30.0);
        // Add padding
        double range = maxBmi - minBmi;
        minBmi -= range * 0.1;
        maxBmi += range * 0.1;
        if (maxBmi - minBmi < 5) {
            minBmi = 15;
            maxBmi = 35;
        }

        // Draw normal BMI range background (18.5 - 23.0)
        float normalTop = valueToY(23.0, chartTop, chartBottom, minBmi, maxBmi);
        float normalBottom = valueToY(18.5, chartTop, chartBottom, minBmi, maxBmi);
        canvas.drawRect(chartLeft, normalTop, chartRight, normalBottom, normalRangePaint);

        // Draw grid lines and Y-axis labels
        double step = 5.0;
        if (maxBmi - minBmi < 10) step = 2.0;
        for (double v = Math.ceil(minBmi / step) * step; v <= maxBmi; v += step) {
            float y = valueToY(v, chartTop, chartBottom, minBmi, maxBmi);
            canvas.drawLine(chartLeft, y, chartRight, y, gridPaint);
            canvas.drawText(String.format(Locale.US, "%.0f", v), chartLeft - 8, y + 8, labelPaint);
        }

        // Draw axes
        canvas.drawLine(chartLeft, chartTop, chartLeft, chartBottom, axisPaint);
        canvas.drawLine(chartLeft, chartBottom, chartRight, chartBottom, axisPaint);

        int n = records.size();
        if (n == 1) {
            // Single point
            float x = chartLeft + chartWidth / 2f;
            float y = valueToY(records.get(0).getBmi(), chartTop, chartBottom, minBmi, maxBmi);
            canvas.drawCircle(x, y, 8f, pointPaint);
            drawDateLabel(canvas, records.get(0).getDate(), x, chartBottom);
            return;
        }

        // Draw line and points
        Path path = new Path();
        float[] xs = new float[n];
        float[] ys = new float[n];

        for (int i = 0; i < n; i++) {
            xs[i] = chartLeft + (chartWidth * i) / (n - 1);
            ys[i] = valueToY(records.get(i).getBmi(), chartTop, chartBottom, minBmi, maxBmi);

            if (i == 0) {
                path.moveTo(xs[i], ys[i]);
            } else {
                path.lineTo(xs[i], ys[i]);
            }
        }
        canvas.drawPath(path, linePaint);

        // Draw points and date labels
        for (int i = 0; i < n; i++) {
            canvas.drawCircle(xs[i], ys[i], 6f, pointPaint);

            // Show BMI value above point
            Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            valuePaint.setColor(0xFF1976D2);
            valuePaint.setTextSize(20f);
            valuePaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(String.format(Locale.US, "%.1f", records.get(i).getBmi()),
                    xs[i], ys[i] - 12, valuePaint);

            // Show date labels (show all if <= 7, else show first/last/middle)
            if (n <= 7 || i == 0 || i == n - 1 || i == n / 2) {
                drawDateLabel(canvas, records.get(i).getDate(), xs[i], chartBottom);
            }
        }
    }

    private float valueToY(double value, float chartTop, float chartBottom,
                           double minBmi, double maxBmi) {
        float chartHeight = chartBottom - chartTop;
        float ratio = (float) ((value - minBmi) / (maxBmi - minBmi));
        return chartBottom - ratio * chartHeight;
    }

    private void drawDateLabel(Canvas canvas, String date, float x, float chartBottom) {
        // Show MM-DD from yyyy-MM-dd
        String label = date.length() >= 10 ? date.substring(5) : date;
        canvas.save();
        canvas.rotate(-30, x, chartBottom + 10);
        canvas.drawText(label, x, chartBottom + 25, dateLabelPaint);
        canvas.restore();
    }
}
