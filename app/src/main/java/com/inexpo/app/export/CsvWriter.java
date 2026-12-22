package com.inexpo.app.export;

import com.inexpo.app.util.Format;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/** One flat table. UTF-8 with a byte order mark so Excel shows the rupee sign correctly. */
public final class CsvWriter {
    private CsvWriter() { }

    public static void write(OutputStream out, ExportData d) throws IOException {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Date,Time,Source,Folder,Type,Category,Note,Amount (INR),Signed amount (INR)\r\n");
        for (ExportData.Row r : d.home) line(sb, r, "Home");
        for (ExportData.Row r : d.collections) line(sb, r, "Collection");
        out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    private static void line(StringBuilder sb, ExportData.Row r, String source) {
        String amount = BigDecimal.valueOf(r.paise, 2).toPlainString();
        sb.append(Format.date(Format.dateTime(r.time).toLocalDate())).append(',')
          .append(Format.dateTime(r.time).toLocalTime().toString().substring(0, 5)).append(',')
          .append(source).append(',')
          .append(text(r.folder)).append(',')
          .append(r.income ? "Income" : "Expense").append(',')
          .append(text(r.category)).append(',')
          .append(text(r.note)).append(',')
          .append(amount).append(',')
          .append(r.income ? "" : "-").append(amount).append("\r\n");
    }

    /** Quotes the cell, and stops a spreadsheet from running it as a formula. */
    static String text(String s) {
        if (s == null) return "";
        s = s.replaceAll("[\\p{Cntrl}&&[^\\t]]", " ");
        if (!s.isEmpty() && "=+-@\t".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
