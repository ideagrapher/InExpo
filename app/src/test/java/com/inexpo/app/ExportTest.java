package com.inexpo.app;

import static org.junit.Assert.*;

import com.inexpo.app.data.Entry;
import com.inexpo.app.data.Folder;
import com.inexpo.app.export.CsvWriter;
import com.inexpo.app.export.ExportData;
import com.inexpo.app.export.XlsxWriter;
import com.inexpo.app.sms.SmsParser;
import com.inexpo.app.util.Format;
import com.inexpo.app.util.Links;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;

public class ExportTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private static Entry entry(long paise, String type, String category, LocalDate day, String note) {
        Entry e = new Entry();
        e.paise = paise;
        e.type = type;
        e.category = category;
        e.time = Format.millis(day.atTime(10, 30));
        e.note = note;
        return e;
    }

    private static ExportData sample(String period, String include) {
        List<Entry> home = new ArrayList<>(Arrays.asList(
                entry(12050, "EXPENSE", "Food", TODAY, "Lunch, \"thali\""),
                entry(2500000, "INCOME", "Salary", TODAY.minusDays(3), "Salary"),
                entry(49900, "EXPENSE", "Bills", TODAY.minusDays(5), "=HYPERLINK(\"x\")"),
                entry(89900, "EXPENSE", "Shopping", TODAY.minusMonths(2), "Old shirt")));
        Folder f = new Folder();
        f.id = 7;
        f.name = "College trip";
        Map<Long, List<Entry>> tx = new HashMap<>();
        tx.put(7L, Arrays.asList(entry(180000, "EXPENSE", "Other", TODAY.minusDays(4), "Van"),
                entry(500000, "INCOME", "Other", TODAY.minusDays(5), "Share")));
        return ExportData.build(home, Arrays.asList(f), tx, period, include, TODAY);
    }

    @Test public void periodAndIncludeFilter() {
        assertEquals(4, sample("All time", "Home").count());
        assertEquals(2, sample("All time", "Collections").count());
        assertEquals(6, sample("All time", "Both").count());
        assertEquals(5, sample("1 month", "Both").count());       // the 2 month old entry drops out
        assertEquals(6, sample("3 months", "Both").count());      // 2 months old is inside 3 months
    }

    @Test public void totalsAddHomeAndCollections() {
        ExportData d = sample("All time", "Both");
        assertEquals(2500000 + 500000, d.income());
        assertEquals(12050 + 49900 + 89900 + 180000, d.expense());
    }

    @Test public void csvHasBomHeaderAndSafeCells() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CsvWriter.write(out, sample("All time", "Home"));
        String s = new String(out.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(s.startsWith("\uFEFFDate,Time,Source,Folder,Type,Category,Note,Amount (INR),Signed amount (INR)\r\n"));
        assertTrue(s.contains("\"Lunch, \"\"thali\"\"\""));          // comma and quotes escaped
        assertTrue(s.contains("\"'=HYPERLINK(\"\"x\"\")\""));        // formula neutralised
        assertTrue(s.contains(",120.50,-120.50\r\n"));
        assertTrue(s.contains(",25000.00,25000.00\r\n"));
    }

    @Test public void xlsxIsAZipOfWellFormedXml() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        XlsxWriter.write(out, sample("All time", "Both"));
        List<String> names = new ArrayList<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(out.toByteArray()))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                names.add(e.getName());
                byte[] data = z.readAllBytes();
                DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(data));
            }
        }
        assertEquals("[Content_Types].xml", names.get(0));
        for (String n : new String[]{"xl/workbook.xml", "xl/styles.xml", "xl/worksheets/sheet1.xml",
                "xl/worksheets/sheet2.xml", "xl/worksheets/sheet3.xml"}) assertTrue(n, names.contains(n));
    }

    @Test public void xlsxSurvivesAwkwardText() throws Exception {
        List<Entry> home = new ArrayList<>(Arrays.asList(
                entry(100, "EXPENSE", "Food", TODAY, "<tag> & \"quote\" \u0001 \u2603 பேருந்து")));
        ExportData d = ExportData.build(home, new ArrayList<>(), new HashMap<>(), "All time", "Both", TODAY);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        XlsxWriter.write(out, d);
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(out.toByteArray()))) {
            while (z.getNextEntry() != null) {
                DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(z.readAllBytes()));
            }
        }
    }

    @Test public void emptyFolderSheetStillBuilds() throws Exception {
        ExportData d = ExportData.build(new ArrayList<>(), new ArrayList<>(), new HashMap<>(), "All time", "Both", TODAY);
        assertEquals(0, d.count());
        XlsxWriter.write(new ByteArrayOutputStream(), d);
    }

    @Test public void categoriesSortedBiggestFirst() {
        String first = sample("All time", "Home").expenseByCategory().keySet().iterator().next();
        assertEquals("Shopping", first);
    }

    @Test public void githubLinks() {
        assertEquals("https://github.com/ideagrapher/InExpo", Links.REPO);
        String bug = Links.bug("2.4", "Android 14 (API 34)");
        assertEquals("https://github.com/ideagrapher/InExpo/issues/new?template=bug.yml&labels=bug&version=2.4&android=Android+14+%28API+34%29", bug);
        assertTrue(Links.SHARE_TEXT.endsWith("https://github.com/ideagrapher/InExpo"));
    }

    @Test public void overlongSmsIsIgnored() {
        StringBuilder b = new StringBuilder("Rs.450.00 debited from A/c XX12 at SRI CAFE via UPI. ");
        for (int i = 0; i < 200; i++) b.append("padding text ");
        assertNull(SmsParser.parse(b.toString()));
    }
}
