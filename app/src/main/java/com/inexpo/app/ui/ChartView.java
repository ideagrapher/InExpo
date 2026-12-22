package com.inexpo.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import com.google.android.material.color.MaterialColors;
import com.inexpo.app.util.Format;

/** Draws either month bars or a category donut. No chart library needed. */
public class ChartView extends View {
    public static final int[] COLORS = {0xFF7C52E0, 0xFFE0803A, 0xFF2F9E8F, 0xFFD6487E,
            0xFF4A7FD4, 0xFFA3A032, 0xFF8B8699};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long[] values = new long[0];
    private String[] labels;       // null means donut
    private int barColor;          // 0 = theme primary

    public ChartView(Context c, AttributeSet a) { super(c, a); }

    /** Colour of the bars; 0 goes back to the theme colour. */
    public void barColor(int color) {
        barColor = color;
        invalidate();
    }

    public void bars(long[] v, String[] l) {
        values = v;
        labels = l;
        invalidate();
    }

    /** One value per category, in the same order as COLORS. */
    public void donut(long[] v) {
        values = v;
        labels = null;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        if (labels == null) drawDonut(canvas, d);
        else drawBars(canvas, d);
    }

    private void drawBars(Canvas canvas, float d) {
        long max = 1;
        for (long v : values) max = Math.max(max, v);
        float slot = (float) getWidth() / Math.max(1, values.length);
        float bottom = getHeight() - 20 * d;
        int text = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface);
        int bar = barColor != 0 ? barColor : MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary);
        paint.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < values.length; i++) {
            float x = slot * i + slot / 2;
            float top = bottom - (bottom - 22 * d) * values[i] / max;
            paint.setColor(bar);
            canvas.drawRoundRect(x - slot * 0.3f, top, x + slot * 0.3f, bottom, 6 * d, 6 * d, paint);
            paint.setColor(text);
            paint.setTextSize(11 * d);
            canvas.drawText(labels[i], x, getHeight() - 4 * d, paint);
            if (values[i] > 0) {
                paint.setTextSize(9 * d);
                canvas.drawText(Format.money(values[i]), x, top - 4 * d, paint);
            }
        }
    }

    private void drawDonut(Canvas canvas, float d) {
        long total = 0;
        for (long v : values) total += v;
        if (total == 0) return;
        float stroke = 34 * d;
        float size = Math.min(getWidth(), getHeight()) - stroke;
        RectF box = new RectF((getWidth() - size) / 2, (getHeight() - size) / 2,
                (getWidth() + size) / 2, (getHeight() + size) / 2);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        float start = -90;
        for (int i = 0; i < values.length; i++) {
            float sweep = 360f * values[i] / total;
            paint.setColor(COLORS[i % COLORS.length]);
            canvas.drawArc(box, start, sweep, false, paint);
            start += sweep;
        }
        paint.setStyle(Paint.Style.FILL);
    }
}
