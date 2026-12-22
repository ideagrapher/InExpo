package com.inexpo.app.export;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.TextPaint;
import android.text.TextUtils;
import com.inexpo.app.util.Format;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;

/**
 * A4 report drawn with Android's PdfDocument. Pages are laid out twice: the first pass only counts them,
 * so every page can say "Page 2 of 5". Plain canvas drawing, so the rupee sign comes from the system font.
 */
public final class PdfReport {
    private PdfReport() { }

    private static final int W = 595, H = 842, M = 36, BOTTOM = 46;
    private static final int PURPLE = 0xFF6A3FD1, SOFT = 0xFFEEE8FD, ZEBRA = 0xFFF7F4FD, LINE = 0xFFE6E1F2,
            INK = 0xFF1C1730, MUTED = 0xFF6C6684, GREEN = 0xFF177A45, RED = 0xFFC2333F, WHITE = 0xFFFFFFFF;

    public static void write(OutputStream out, ExportData d) throws IOException {
        int pages = new Layout(d, null, 0).run();
        PdfDocument doc = new PdfDocument();
        try {
            new Layout(d, doc, pages).run();
            doc.writeTo(out);
            out.flush();
        } finally {
            doc.close();
        }
    }

    private static final class Layout {
        private final ExportData d;
        private final PdfDocument doc;     // null on the counting pass
        private final int total;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint ink = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private PdfDocument.Page page;
        private Canvas canvas;
        private int pageNo;
        private float y;

        Layout(ExportData d, PdfDocument doc, int total) {
            this.d = d;
            this.doc = doc;
            this.total = total;
        }

        int run() {
            newPage();
            cards();
            categories();
            homeTable();
            folders();
            if (doc != null && page != null) doc.finishPage(page);
            return pageNo;
        }

        // ---------- pages ----------

        private void newPage() {
            if (doc != null && page != null) doc.finishPage(page);
            pageNo++;
            if (doc != null) {
                page = doc.startPage(new PdfDocument.PageInfo.Builder(W, H, pageNo).create());
                canvas = page.getCanvas();
            }
            if (pageNo == 1) {
                rect(0, 0, W, 98, PURPLE, 0);
                text("InExpo Report", M, 46, 24, WHITE, true, Paint.Align.LEFT);
                text(d.period + "  ·  " + d.include + "  ·  Generated " + Format.date(d.generated),
                        M, 70, 10, 0xE6FFFFFF, false, Paint.Align.LEFT);
                y = 98 + 20;
            } else {
                rect(0, 0, W, 30, PURPLE, 0);
                text("InExpo Report", M, 20, 11, WHITE, true, Paint.Align.LEFT);
                text(d.period + "  ·  " + d.include, W - M, 20, 9, 0xE6FFFFFF, false, Paint.Align.RIGHT);
                y = 30 + 18;
            }
            rect(M, H - 36, W - 2 * M, 0.7f, LINE, 0);
            text("InExpo", M, H - 22, 9, MUTED, false, Paint.Align.LEFT);
            text("Page " + pageNo + (total > 0 ? " of " + total : ""), W - M, H - 22, 9, MUTED, false, Paint.Align.RIGHT);
        }

        private void ensure(float h) {
            if (y + h > H - BOTTOM) newPage();
        }

        // ---------- sections ----------

        private void cards() {
            float gap = 10, w = (W - 2 * M - 2 * gap) / 3, h = 56;
            long inc = d.income(), exp = d.expense();
            String[] label = {"Income", "Expense", "Balance"};
            String[] value = {Format.money(inc), Format.money(exp), Format.money(inc - exp)};
            int[] color = {GREEN, RED, INK};
            for (int i = 0; i < 3; i++) {
                float x = M + i * (w + gap);
                rect(x, y, w, h, 0xFFFFFFFF, 10);
                outline(x, y, w, h, 10);
                text(label[i], x + 12, y + 20, 10, MUTED, false, Paint.Align.LEFT);
                text(value[i], x + 12, y + 43, 16, color[i], true, Paint.Align.LEFT);
            }
            text(d.count() + (d.count() == 1 ? " entry" : " entries"), M, y + h + 16, 9, MUTED, false, Paint.Align.LEFT);
            y += h + 34;
        }

        private void categories() {
            Map<String, Long> cats = d.expenseByCategory();
            if (cats.isEmpty()) return;
            long sum = 0;
            for (long v : cats.values()) sum += v;
            ensure(24 + 22);
            heading("Spending by category (Home)");
            for (Map.Entry<String, Long> e : cats.entrySet()) {
                ensure(22);
                int pc = (int) Math.round(100.0 * e.getValue() / sum);
                text(e.getKey(), M, y + 13, 10, INK, false, Paint.Align.LEFT);
                rect(M + 100, y + 4, 240, 9, SOFT, 4.5f);
                rect(M + 100, y + 4, Math.max(6f, 240f * e.getValue() / sum), 9, PURPLE, 4.5f);
                text(Format.money(e.getValue()) + "  ·  " + pc + "%", W - M, y + 13, 10, INK, false, Paint.Align.RIGHT);
                y += 22;
            }
            y += 12;
        }

        private void homeTable() {
            if (d.home.isEmpty()) return;
            ensure(24 + 20 + 18);
            heading("Home entries");
            table(d.home, "Category");
        }

        private void folders() {
            for (String name : d.folderNames()) {
                List<ExportData.Row> rows = d.rowsOf(name);
                long inc = ExportData.sum(rows, true), exp = ExportData.sum(rows, false);
                ensure(24 + 20 + 18);
                heading("Collection: " + ellipsize(name, 300, 12, true));
                String totals;
                if (inc > 0 && exp == 0) totals = "Income " + Format.money(inc);
                else if (exp > 0 && inc == 0) totals = "Expense " + Format.money(exp);
                else totals = "Income " + Format.money(inc) + "  ·  Expense " + Format.money(exp)
                        + "  ·  Balance " + Format.money(inc - exp);
                text(totals, M, y - 2, 9.5f, MUTED, false, Paint.Align.LEFT);
                y += 14;
                table(rows, "Type");
            }
        }

        private void heading(String s) {
            text(s, M, y + 12, 12, PURPLE, true, Paint.Align.LEFT);
            y += 22;
        }

        /** Date, Category or Type, Note, Amount. The header row repeats on every page. */
        private void table(List<ExportData.Row> rows, String middle) {
            tableHeader(middle);
            int i = 0;
            for (ExportData.Row r : rows) {
                if (y + 18 > H - BOTTOM) {
                    newPage();
                    tableHeader(middle);
                }
                if (i++ % 2 == 1) rect(M, y, W - 2 * M, 18, ZEBRA, 0);
                text(Format.dateTimeText(r.time), M + 6, y + 12.5f, 9, INK, false, Paint.Align.LEFT);
                String mid = "Type".equals(middle) ? (r.income ? "Income" : "Expense") : r.category;
                text(ellipsize(mid, 78, 9, false), M + 104, y + 12.5f, 9, INK, false, Paint.Align.LEFT);
                text(ellipsize(r.note.replaceAll("\\s+", " "), 190, 9, false), M + 190, y + 12.5f, 9, INK, false, Paint.Align.LEFT);
                text((r.income ? "+" : "−") + Format.money(r.paise), W - M - 6, y + 12.5f, 9, r.income ? GREEN : RED, true, Paint.Align.RIGHT);
                y += 18;
            }
            y += 16;
        }

        private void tableHeader(String middle) {
            rect(M, y, W - 2 * M, 20, SOFT, 4);
            text("Date", M + 6, y + 13.5f, 9, PURPLE, true, Paint.Align.LEFT);
            text(middle, M + 104, y + 13.5f, 9, PURPLE, true, Paint.Align.LEFT);
            text("Note", M + 190, y + 13.5f, 9, PURPLE, true, Paint.Align.LEFT);
            text("Amount", W - M - 6, y + 13.5f, 9, PURPLE, true, Paint.Align.RIGHT);
            y += 20;
        }

        // ---------- drawing helpers (do nothing on the counting pass) ----------

        private void rect(float x, float top, float w, float h, int color, float radius) {
            if (canvas == null) return;
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(color);
            if (radius > 0) canvas.drawRoundRect(new RectF(x, top, x + w, top + h), radius, radius, fill);
            else canvas.drawRect(x, top, x + w, top + h, fill);
        }

        private void outline(float x, float top, float w, float h, float radius) {
            if (canvas == null) return;
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(0.8f);
            fill.setColor(LINE);
            canvas.drawRoundRect(new RectF(x, top, x + w, top + h), radius, radius, fill);
            fill.setStyle(Paint.Style.FILL);
        }

        private void text(String s, float x, float baseline, float size, int color, boolean bold, Paint.Align align) {
            if (canvas == null) return;
            ink.setTextSize(size);
            ink.setColor(color);
            ink.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            ink.setTextAlign(align);
            canvas.drawText(s, x, baseline, ink);
        }

        private String ellipsize(String s, float width, float size, boolean bold) {
            ink.setTextSize(size);
            ink.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            return TextUtils.ellipsize(s, ink, width, TextUtils.TruncateAt.END).toString();
        }
    }
}
