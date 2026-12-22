package com.inexpo.app.export;

import com.inexpo.app.util.Format;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Writes a real .xlsx file with no library: three sheets (Summary, Home, Collections), a purple header,
 * frozen first row, green income, red expense, zebra rows and SUM formulas (with cached values).
 */
public final class XlsxWriter {
    private XlsxWriter() { }

    // cellXfs indexes, see styles()
    private static final int TITLE = 1, HEAD = 2, HEAD_R = 3, TEXT = 4, TEXT_Z = 5, DATE = 6, DATE_Z = 7,
            INC = 8, INC_Z = 9, EXP = 10, EXP_Z = 11, LABEL = 12, MONEY_B = 13, INC_B = 14, EXP_B = 15,
            MUTED = 16, TOTAL_L = 17, TOTAL_M = 18, INT_B = 19, PCT = 20;

    public static void write(OutputStream out, ExportData d) throws IOException {
        try (ZipOutputStream z = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            put(z, "[Content_Types].xml", CONTENT_TYPES);
            put(z, "_rels/.rels", ROOT_RELS);
            put(z, "xl/workbook.xml", WORKBOOK);
            put(z, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS);
            put(z, "xl/styles.xml", styles());
            put(z, "docProps/core.xml", core());
            put(z, "docProps/app.xml", APP);
            put(z, "xl/worksheets/sheet1.xml", summary(d));
            put(z, "xl/worksheets/sheet2.xml", homeSheet(d));
            put(z, "xl/worksheets/sheet3.xml", collectionSheet(d));
        }
    }

    // ---------- sheets ----------

    private static String summary(ExportData d) {
        Sheet s = new Sheet(new double[]{30, 22, 14});
        int h = d.home.size(), c = d.collections.size();
        s.row(1).text("A", "InExpo Report", TITLE);
        s.row(2).text("A", "Period: " + d.period + "   Include: " + d.include, MUTED);
        s.row(3).text("A", "Generated: " + Format.date(d.generated), MUTED);

        long inc = d.income(), exp = d.expense();
        String incF = formula("SUMIF(Home!F2:F%d,\">0\")", h, "SUMIF(Collections!F2:F%d,\">0\")", c);
        String expF = "-(" + formula("SUMIF(Home!F2:F%d,\"<0\")", h, "SUMIF(Collections!F2:F%d,\"<0\")", c) + ")";
        s.row(5).text("A", "Total income", LABEL).formula("B", incF, inc, INC_B);
        s.row(6).text("A", "Total expense", LABEL).formula("B", expF, exp, EXP_B);
        s.row(7).text("A", "Balance", TOTAL_L).formula("B", "B5-B6", inc - exp, TOTAL_M);
        s.row(8).text("A", "Entries", LABEL).formula("B", (h > 0 ? "COUNT(Home!F2:F" + (h + 1) + ")" : "0")
                + "+" + (c > 0 ? "COUNT(Collections!F2:F" + (c + 1) + ")" : "0"), h + c, INT_B);

        int r = 10;
        Map<String, Long> cats = d.expenseByCategory();
        if (!cats.isEmpty()) {
            s.row(r).text("A", "Spending by category (Home)", HEAD).text("B", "Amount", HEAD_R).text("C", "Share", HEAD_R);
            long total = 0;
            for (long v : cats.values()) total += v;
            int i = 0;
            for (Map.Entry<String, Long> e : cats.entrySet()) {
                r++;
                boolean z = i++ % 2 == 1;
                s.row(r).text("A", e.getKey(), z ? TEXT_Z : TEXT).money("B", e.getValue(), z ? EXP_Z : EXP)
                        .number("C", Math.round(1000.0 * e.getValue() / total) / 1000.0, PCT);
            }
        }
        return s.xml(false, 0);
    }

    private static String homeSheet(ExportData d) {
        Sheet s = new Sheet(new double[]{13, 8, 11, 14, 38, 16});
        s.row(1).text("A", "Date", HEAD).text("B", "Time", HEAD).text("C", "Type", HEAD).text("D", "Category", HEAD)
                .text("E", "Note", HEAD).text("F", "Amount", HEAD_R);
        int r = 1;
        for (ExportData.Row x : d.home) {
            r++;
            boolean z = r % 2 == 1;
            s.row(r).date("A", x.time, z ? DATE_Z : DATE).text("B", time(x.time), z ? TEXT_Z : TEXT)
                    .text("C", x.income ? "Income" : "Expense", z ? TEXT_Z : TEXT)
                    .text("D", x.category, z ? TEXT_Z : TEXT).text("E", x.note, z ? TEXT_Z : TEXT)
                    .money("F", x.income ? x.paise : -x.paise, x.income ? (z ? INC_Z : INC) : (z ? EXP_Z : EXP));
        }
        total(s, d.home, r, "E");
        return s.xml(true, 1);
    }

    private static String collectionSheet(ExportData d) {
        Sheet s = new Sheet(new double[]{13, 8, 20, 11, 38, 16});
        s.row(1).text("A", "Date", HEAD).text("B", "Time", HEAD).text("C", "Folder", HEAD).text("D", "Type", HEAD)
                .text("E", "Note", HEAD).text("F", "Amount", HEAD_R);
        int r = 1;
        for (ExportData.Row x : d.collections) {
            r++;
            boolean z = r % 2 == 1;
            s.row(r).date("A", x.time, z ? DATE_Z : DATE).text("B", time(x.time), z ? TEXT_Z : TEXT)
                    .text("C", x.folder, z ? TEXT_Z : TEXT).text("D", x.income ? "Income" : "Expense", z ? TEXT_Z : TEXT)
                    .text("E", x.note, z ? TEXT_Z : TEXT)
                    .money("F", x.income ? x.paise : -x.paise, x.income ? (z ? INC_Z : INC) : (z ? EXP_Z : EXP));
        }
        total(s, d.collections, r, "E");
        return s.xml(true, 1);
    }

    private static void total(Sheet s, List<ExportData.Row> rows, int last, String labelCol) {
        if (rows.isEmpty()) return;
        long net = ExportData.sum(rows, true) - ExportData.sum(rows, false);
        s.row(last + 1).text(labelCol, "Net total", TOTAL_L).formula("F", "SUM(F2:F" + last + ")", net, TOTAL_M);
    }

    private static String formula(String a, int na, String b, int nb) {
        String x = na > 0 ? String.format(a, na + 1) : "0";
        String y = nb > 0 ? String.format(b, nb + 1) : "0";
        return x + "+" + y;
    }

    private static String time(long millis) { return Format.dateTime(millis).toLocalTime().toString().substring(0, 5); }

    // ---------- tiny sheet builder ----------

    private static final class Sheet {
        private final double[] widths;
        private final List<Row> rows = new ArrayList<>();

        Sheet(double[] widths) { this.widths = widths; }

        Row row(int n) {
            for (Row r : rows) if (r.n == n) return r;
            Row r = new Row(n);
            rows.add(r);
            return r;
        }

        String xml(boolean freezeHeader, int frozenRows) {
            StringBuilder b = new StringBuilder(XML);
            b.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>");
            b.append("<sheetViews><sheetView workbookViewId=\"0\" showGridLines=\"0\">");
            if (freezeHeader) {
                b.append("<pane ySplit=\"").append(frozenRows).append("\" topLeftCell=\"A").append(frozenRows + 1)
                 .append("\" activePane=\"bottomLeft\" state=\"frozen\"/>");
            }
            b.append("</sheetView></sheetViews><sheetFormatPr defaultRowHeight=\"18\"/><cols>");
            for (int i = 0; i < widths.length; i++) {
                b.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1).append("\" width=\"")
                 .append(widths[i]).append("\" customWidth=\"1\"/>");
            }
            b.append("</cols><sheetData>");
            rows.sort((x, y) -> Integer.compare(x.n, y.n));
            for (Row r : rows) {
                b.append("<row r=\"").append(r.n).append("\" ht=\"").append(r.n == 1 && freezeHeader ? 22 : 18)
                 .append("\" customHeight=\"1\">").append(r.cells).append("</row>");
            }
            return b.append("</sheetData><pageMargins left=\"0.5\" right=\"0.5\" top=\"0.6\" bottom=\"0.6\" header=\"0.3\" footer=\"0.3\"/><pageSetup orientation=\"portrait\" fitToWidth=\"1\" fitToHeight=\"0\"/></worksheet>").toString();
        }

        final class Row {
            final int n;
            final StringBuilder cells = new StringBuilder();
            Row(int n) { this.n = n; }

            Row text(String col, String v, int style) {
                cells.append("<c r=\"").append(col).append(n).append("\" s=\"").append(style)
                     .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(esc(v)).append("</t></is></c>");
                return this;
            }
            Row money(String col, long paise, int style) { return number(col, BigDecimal.valueOf(paise, 2).toPlainString(), style); }
            Row number(String col, double v, int style) { return number(col, Double.toString(v), style); }
            Row number(String col, String v, int style) {
                cells.append("<c r=\"").append(col).append(n).append("\" s=\"").append(style).append("\"><v>").append(v).append("</v></c>");
                return this;
            }
            Row date(String col, long millis, int style) {
                LocalDate day = Format.dateTime(millis).toLocalDate();
                return number(col, Long.toString(day.toEpochDay() + 25569), style);
            }
            Row formula(String col, String f, long paise, int style) {
                String v = col.equals("B") && style == INT_B ? Long.toString(paise) : BigDecimal.valueOf(paise, 2).toPlainString();
                cells.append("<c r=\"").append(col).append(n).append("\" s=\"").append(style).append("\"><f>").append(esc(f))
                     .append("</f><v>").append(v).append("</v></c>");
                return this;
            }
        }
    }

    /** Escapes XML and drops characters XML cannot hold. */
    static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            boolean ok = cp == 9 || cp == 10 || cp == 13 || (cp >= 0x20 && cp <= 0xD7FF) || (cp >= 0xE000 && cp <= 0xFFFD) || cp >= 0x10000;
            if (!ok) continue;
            switch (cp) {
                case '&': b.append("&amp;"); break;
                case '<': b.append("&lt;"); break;
                case '>': b.append("&gt;"); break;
                case '"': b.append("&quot;"); break;
                case '\'': b.append("&apos;"); break;
                default: b.appendCodePoint(cp);
            }
        }
        return b.toString();
    }

    private static void put(ZipOutputStream z, String name, String body) throws IOException {
        z.putNextEntry(new ZipEntry(name));
        z.write(body.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }

    // ---------- static parts ----------

    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n";

    private static final String CONTENT_TYPES = XML
            + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
            + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
            + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
            + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
            + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            + "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            + "<Override PartName=\"/xl/worksheets/sheet3.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
            + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>"
            + "<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>"
            + "</Types>";

    private static final String ROOT_RELS = XML
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
            + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
            + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>"
            + "</Relationships>";

    private static final String WORKBOOK = XML
            + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
            + "<bookViews><workbookView activeTab=\"0\"/></bookViews><sheets>"
            + "<sheet name=\"Summary\" sheetId=\"1\" r:id=\"rId1\"/>"
            + "<sheet name=\"Home\" sheetId=\"2\" r:id=\"rId2\"/>"
            + "<sheet name=\"Collections\" sheetId=\"3\" r:id=\"rId3\"/>"
            + "</sheets><calcPr calcId=\"191029\" fullCalcOnLoad=\"1\"/></workbook>";

    private static final String WORKBOOK_RELS = XML
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
            + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/>"
            + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet3.xml\"/>"
            + "<Relationship Id=\"rId4\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
            + "</Relationships>";

    private static final String APP = XML
            + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\"><Application>InExpo</Application></Properties>";

    private static String core() {
        return XML + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" "
                + "xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>InExpo Report</dc:title><dc:creator>InExpo</dc:creator></cp:coreProperties>";
    }

    /** Fonts, fills, borders and the 21 cell styles used above. */
    private static String styles() {
        String money = "&quot;₹&quot;#,##0.00;-&quot;₹&quot;#,##0.00";
        StringBuilder b = new StringBuilder(XML);
        b.append("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        b.append("<numFmts count=\"3\"><numFmt numFmtId=\"164\" formatCode=\"").append(money).append("\"/>")
         .append("<numFmt numFmtId=\"165\" formatCode=\"dd\\-mm\\-yyyy\"/><numFmt numFmtId=\"166\" formatCode=\"0.0%\"/></numFmts>");
        b.append("<fonts count=\"9\">")
         .append("<font><sz val=\"11\"/><color rgb=\"FF1C1730\"/><name val=\"Calibri\"/></font>")                       // 0 normal
         .append("<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>")                   // 1 header
         .append("<font><b/><sz val=\"18\"/><color rgb=\"FF6A3FD1\"/><name val=\"Calibri\"/></font>")                   // 2 title
         .append("<font><sz val=\"11\"/><color rgb=\"FF177A45\"/><name val=\"Calibri\"/></font>")                       // 3 income
         .append("<font><sz val=\"11\"/><color rgb=\"FFC2333F\"/><name val=\"Calibri\"/></font>")                       // 4 expense
         .append("<font><b/><sz val=\"11\"/><color rgb=\"FF1C1730\"/><name val=\"Calibri\"/></font>")                   // 5 bold
         .append("<font><b/><sz val=\"12\"/><color rgb=\"FF177A45\"/><name val=\"Calibri\"/></font>")                   // 6 income bold
         .append("<font><b/><sz val=\"12\"/><color rgb=\"FFC2333F\"/><name val=\"Calibri\"/></font>")                   // 7 expense bold
         .append("<font><sz val=\"10\"/><color rgb=\"FF6C6684\"/><name val=\"Calibri\"/></font>")                       // 8 muted
         .append("</fonts>");
        b.append("<fills count=\"4\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>")
         .append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF6A3FD1\"/><bgColor indexed=\"64\"/></patternFill></fill>")
         .append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFF4F0FD\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>");
        b.append("<borders count=\"3\"><border><left/><right/><top/><bottom/><diagonal/></border>")
         .append("<border><left/><right/><top/><bottom style=\"thin\"><color rgb=\"FFE6E1F2\"/></bottom><diagonal/></border>")
         .append("<border><left/><right/><top style=\"medium\"><color rgb=\"FF6A3FD1\"/></top><bottom/><diagonal/></border></borders>");
        b.append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>");
        b.append("<cellXfs count=\"21\">");
        xf(b, 0, 0, 0, 0, null);            // 0 default
        xf(b, 0, 2, 0, 0, null);            // 1 title
        xf(b, 0, 1, 2, 0, "left");          // 2 header
        xf(b, 0, 1, 2, 0, "right");         // 3 header right
        xf(b, 0, 0, 0, 1, null);            // 4 text
        xf(b, 0, 0, 3, 1, null);            // 5 text zebra
        xf(b, 165, 0, 0, 1, "left");        // 6 date
        xf(b, 165, 0, 3, 1, "left");        // 7 date zebra
        xf(b, 164, 3, 0, 1, null);          // 8 income
        xf(b, 164, 3, 3, 1, null);          // 9 income zebra
        xf(b, 164, 4, 0, 1, null);          // 10 expense
        xf(b, 164, 4, 3, 1, null);          // 11 expense zebra
        xf(b, 0, 5, 0, 0, null);            // 12 label
        xf(b, 164, 5, 0, 0, null);          // 13 money bold
        xf(b, 164, 6, 0, 0, null);          // 14 income bold
        xf(b, 164, 7, 0, 0, null);          // 15 expense bold
        xf(b, 0, 8, 0, 0, null);            // 16 muted
        xf(b, 0, 5, 0, 2, null);            // 17 total label
        xf(b, 164, 5, 0, 2, null);          // 18 total money
        xf(b, 1, 5, 0, 0, null);            // 19 integer bold
        xf(b, 166, 0, 0, 1, null);          // 20 percent
        b.append("</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>");
        return b.toString();
    }

    private static void xf(StringBuilder b, int fmt, int font, int fill, int border, String align) {
        b.append("<xf numFmtId=\"").append(fmt).append("\" fontId=\"").append(font).append("\" fillId=\"").append(fill)
         .append("\" borderId=\"").append(border).append("\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"");
        if (align != null) b.append(" applyAlignment=\"1\"><alignment horizontal=\"").append(align).append("\" vertical=\"center\"/></xf>");
        else b.append(" applyAlignment=\"1\"><alignment vertical=\"center\"/></xf>");
    }
}
