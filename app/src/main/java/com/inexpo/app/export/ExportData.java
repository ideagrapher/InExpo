package com.inexpo.app.export;

import com.inexpo.app.data.Entry;
import com.inexpo.app.data.Folder;
import com.inexpo.app.util.Format;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything an export needs, already filtered and sorted. Plain Java, so it can be unit tested. */
public final class ExportData {
    public static final String[] PERIODS = {"1 month", "3 months", "1 year", "All time"};
    public static final String[] INCLUDES = {"Both", "Home", "Collections"};

    public static final class Row {
        public final long time;
        public final String folder;   // empty for Home rows
        public final boolean income;
        public final String category; // empty for collection rows
        public final String note;
        public final long paise;

        Row(long time, String folder, boolean income, String category, String note, long paise) {
            this.time = time;
            this.folder = folder;
            this.income = income;
            this.category = category;
            this.note = note == null ? "" : note;
            this.paise = paise;
        }
    }

    public final List<Row> home = new ArrayList<>();
    public final List<Row> collections = new ArrayList<>();
    public final String period;
    public final String include;
    public final LocalDate generated;

    private ExportData(String period, String include, LocalDate generated) {
        this.period = period;
        this.include = include;
        this.generated = generated;
    }

    /** First millisecond covered by a period label. All time returns 0. */
    public static long fromMillis(String period, LocalDate today) {
        switch (period) {
            case "1 month": return Format.startOfDay(today.minusMonths(1).plusDays(1));
            case "3 months": return Format.startOfDay(today.minusMonths(3).plusDays(1));
            case "1 year": return Format.startOfDay(today.minusYears(1).plusDays(1));
            default: return 0;
        }
    }

    public static ExportData build(List<Entry> homeEntries, List<Folder> folders,
                                   Map<Long, List<Entry>> txns, String period, String include, LocalDate today) {
        ExportData d = new ExportData(period, include, today);
        long from = fromMillis(period, today), to = Format.endOfDay(today);
        if (!"Collections".equals(include)) {
            for (Entry e : homeEntries) {
                if (e.time >= from && e.time <= to) d.home.add(new Row(e.time, "", e.isIncome(), e.category, e.note, e.paise));
            }
        }
        if (!"Home".equals(include)) {
            for (Folder f : folders) {
                List<Entry> list = txns.get(f.id);
                if (list == null) continue;
                for (Entry e : list) {
                    if (e.time >= from && e.time <= to) d.collections.add(new Row(e.time, f.name, e.isIncome(), "", e.note, e.paise));
                }
            }
        }
        Comparator<Row> newest = (a, b) -> Long.compare(b.time, a.time);
        d.home.sort(newest);
        d.collections.sort(newest);
        return d;
    }

    public int count() { return home.size() + collections.size(); }

    public long income() { return sum(home, true) + sum(collections, true); }

    public long expense() { return sum(home, false) + sum(collections, false); }

    public static long sum(List<Row> rows, boolean income) {
        long t = 0;
        for (Row r : rows) if (r.income == income) t += r.paise;
        return t;
    }

    /** Expense per Home category, biggest first. */
    public Map<String, Long> expenseByCategory() {
        Map<String, Long> m = new LinkedHashMap<>();
        for (Row r : home) if (!r.income) m.merge(r.category.isEmpty() ? "Other" : r.category, r.paise, Long::sum);
        List<Map.Entry<String, Long>> es = new ArrayList<>(m.entrySet());
        es.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        Map<String, Long> out = new LinkedHashMap<>();
        for (Map.Entry<String, Long> e : es) out.put(e.getKey(), e.getValue());
        return out;
    }

    /** Folder names in the order they first appear. */
    public List<String> folderNames() {
        Set<String> s = new LinkedHashSet<>();
        for (Row r : collections) s.add(r.folder);
        return new ArrayList<>(s);
    }

    public List<Row> rowsOf(String folder) {
        List<Row> out = new ArrayList<>();
        for (Row r : collections) if (r.folder.equals(folder)) out.add(r);
        return out;
    }

    public String baseName() { return "InExpo-Report-" + generated; }
}
