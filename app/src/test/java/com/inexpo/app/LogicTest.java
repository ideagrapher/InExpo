package com.inexpo.app;

import static org.junit.Assert.*;

import com.inexpo.app.sms.SmsParser;
import com.inexpo.app.util.Format;
import java.time.LocalDate;
import org.junit.Test;

public class LogicTest {
    @Test public void debitSmsIsParsed() {
        SmsParser.Result r = SmsParser.parse("Rs.450.00 debited from A/c XX12 at SRI CAFE via UPI.");
        assertNotNull(r);
        assertEquals(45000, r.paise);
        assertEquals("SRI CAFE", r.merchant);
    }

    @Test public void otpAndFailedSmsAreIgnored() {
        assertNull(SmsParser.parse("483920 is your OTP for Rs.999 to be paid."));
        assertNull(SmsParser.parse("Payment of Rs.100 failed, amount not debited."));
    }

    @Test public void debitWithPayeeCreditedIsStillADebit() {
        assertNotNull(SmsParser.parse("A/c XX12 debited by Rs 1,250.50; RAVI credited."));
    }

    @Test public void indianBankDebit() {
        SmsParser.Result r = SmsParser.parse("Sent Rs.109.00 from A/c *1234 on 11-12-26 to Sample Tea Story."
                + "RRN 000000000001.Avl Bal Rs.5000.00.Not you?SMS BLOCK to 9289592895-Indian Bank");
        assertNotNull(r);
        assertEquals(10900, r.paise);
        assertEquals("Sample Tea Story", r.merchant);
    }

    @Test public void indianBankCreditIsIncome() {
        checkIncome("Your A/c *1234 is credited with Rs.140.00 on 09-12-26 by SAMPLE NAME. "
                + "RRN 000000000002. Available balance is Rs. 5140.00 - Indian Bank", 14000, "SAMPLE NAME", "Other");
    }

    @Test public void atmWithdrawal() {
        SmsParser.Result r = SmsParser.parse("Rs.3000.00 withdrawn from A/c XX1234 at ATM:AB1CD0001     on 10-12-26 14:16 hr. "
                + "Avl Bal Rs.5000.00.Not you? SMS BLOCK to 9231000001, Dial 1930 for Cyber Fraud-Indian Bank");
        assertNotNull(r);
        assertEquals(300000, r.paise);
        assertEquals("ATM withdrawal", r.merchant);
    }

    @Test public void hdfcMultiLineUpi() {
        SmsParser.Result r = SmsParser.parse("Sent Rs.103.54\nFrom HDFC Bank A/C *1234\nTo SAMPLE STORE\nOn 08/12/26\n"
                + "Ref 000000000000\nNot You?\nCall 18002586161/SMS BLOCK UPI to 7308080808");
        assertNotNull(r);
        assertEquals(10354, r.paise);
        assertEquals("SAMPLE STORE", r.merchant);
    }

    @Test public void accountTransferDebit() {
        SmsParser.Result r = SmsParser.parse("Your a/c no. XXXXXXXX1234 is debited for Rs.4700.00 on 03-12-2026 "
                + "and credited to a/c no. XXXXXXXX5678 (UPI Ref no 000000000000)");
        assertNotNull(r);
        assertEquals(470000, r.paise);
        assertEquals("Transfer to A/c 5678", r.merchant);
    }

    @Test public void impsCreditIsIncome() {
        checkIncome("Your a/c no. XXXXXXXX12 is credited by RS.350.00 on 13-12-26 by a/c linked "
                + "to mobile xxxxxxx999 (IMPS Ref no 000000000000).", 35000, "IMPS transfer", "Other");
    }

    @Test public void hdfcCreditFromVpa() {
        checkIncome("Credit Alert! Rs.500.00 credited to HDFC Bank A/c XX1234 on 12-12-26 from VPA sample@okaxis (UPI 000000000000)",
                50000, "sample@okaxis", "Other");
    }

    @Test public void iciciCreditFromName() {
        checkIncome("Dear Customer, Acct XX123 is credited with Rs 1,500.00 on 12-Dec-26 from SAMPLE SENDER. UPI:000000000000-ICICI Bank.",
                150000, "SAMPLE SENDER", "Other");
    }

    @Test public void sbiCreditTrfFrom() {
        checkIncome("Dear UPI user A/C X1234 credited by Rs 500.0 on date 05Nov26 trf from SAMPLE SENDER Refno 000000. -SBI",
                50000, "SAMPLE SENDER", "Other");
    }

    @Test public void sbiCreditNoCurrency() {
        checkIncome("Dear UPI user A/C X1234 credited by 719.0 on date 05Nov26 trf from SAMPLE SENDER Refno 000000. -SBI",
                71900, "SAMPLE SENDER", "Other");
    }

    @Test public void canaraCreditHasNoSender() {
        checkIncome("An amount of INR 500.00 has been CREDITED to your account XXX123 on 10/12/2026. "
                + "Total Avail.bal INR 1,000.00. - Canara Bank", 50000, "Unknown", "Other");
    }

    @Test public void salaryCreditGetsSalaryCategory() {
        SmsParser.Result r = SmsParser.parse("Your A/c XX1234 credited with Rs 25,000.00 on 01-12-26. Info: NEFT-SALARY-SAMPLE CO. Avl Bal Rs 30000.00");
        assertNotNull(r);
        assertTrue(r.income);
        assertEquals(2500000, r.paise);
        assertEquals("Salary", r.category);
    }

    @Test public void creditThatIsNotIncomeIsIgnored() {
        assertNull(SmsParser.parse("Payment of Rs.500 received towards your credit card XX1234. Thank you."));
        assertNull(SmsParser.parse("Rs.2000 will be credited to your A/c XX12 tomorrow."));
        assertNull(SmsParser.parse("Rs.100 reversed and credited to your A/c XX12."));
        assertNull(SmsParser.parse("Congratulations! Pre-approved loan of Rs.5,00,000 credited soon to your account. Click http://x.example"));
    }

    @Test public void whereText() {
        assertEquals("at SHOP", SmsParser.where(false, "SHOP"));
        assertEquals("from RAVI", SmsParser.where(true, "RAVI"));
        assertEquals("received", SmsParser.where(true, "Unknown"));
    }

    @Test public void sbiUpiNoCurrency() {
        check("Dear UPI user A/C X1234 debited by 719.0 on date 05Nov26 trf to SAMPLE TELECOM Refno 000000. If not u? call 1800111109. -SBI", 71900, "SAMPLE TELECOM");
    }

    @Test public void sbiOlder() {
        check("Dear Customer, Your A/C XXXXX123456 has a debit by transfer of Rs 500.00 on 11/03/26. Avl Bal Rs 9000.00.-SBI", 50000, "Unknown");
    }

    @Test public void iciciUpi() {
        check("ICICI Bank Acct XX123 debited for Rs 90.00 on 12-Dec-26; SAMPLE PERSON credited. UPI:000000. Call 18002662 for dispute. SMS BLOCK 123 to 9215676766.", 9000, "SAMPLE PERSON");
    }

    @Test public void iciciCard() {
        check("INR 1,250.00 spent on ICICI Bank Card XX1234 on 20-Oct-26 at SAMPLE MART. Avl Lmt: INR 50,000.00.", 125000, "SAMPLE MART");
    }

    @Test public void iciciCardUsing() {
        check("Rs 300.00 spent using ICICI Bank Card XX1234 on 20-Oct-26 on SAMPLE SHOP. Avl Limit: Rs 900.00.", 30000, "SAMPLE SHOP");
    }

    @Test public void canaraUpi() {
        check("Rs.50.00 paid thru A/C XX1234 on 12-12-26 13:10:00 to SAMPLE STALL, UPI Ref 000000. If not done, SMS BLOCKUPI to 9901771222-Canara Bank", 5000, "SAMPLE STALL");
    }

    @Test public void canaraDebit() {
        check("An amount of INR 500.00 has been DEBITED to your account XXX123 on 10/12/2026. Total Avail.bal INR 1,000.00. - Canara Bank", 50000, "Unknown");
    }

    @Test public void advertIsIgnored() {
        assertNull(SmsParser.parse("Your parcel is sent. Pay Rs.99 and win a prize."));
    }

    @Test public void vpaPayee() {
        check("Rs.250.00 debited from a/c **1234 on 01-12-26 to VPA sample.shop@okaxis (UPI Ref No 000000).", 25000, "sample.shop@okaxis");
    }

    @Test public void upiPathPayee() {
        check("INR 120.00 debited\nA/c no. XX1234\n01-12-26 12:00:00\nUPI/P2M/000000/SAMPLE CAFE\nNot you? SMS BLOCKUPI", 12000, "SAMPLE CAFE");
    }

    @Test public void otpWarningDoesNotHideDebit() {
        check("Rs.80.00 debited from A/c XX1234 to SAMPLE BAKERY on 01-12-26. Never share OTP, PIN with anyone.", 8000, "SAMPLE BAKERY");
    }

    @Test public void balanceBeforeAmount() {
        check("A/c XX1234 Avl Bal Rs 9000.00 after Rs 45.00 spent at SAMPLE KIOSK on 01-12-26.", 4500, "SAMPLE KIOSK");
    }

    @Test public void drStyle() {
        check("Your A/c XX1234 Dr. with Rs.60.00 on 01-12-26. -Sample Bank", 6000, "Unknown");
    }

    @Test public void reminderIsIgnoredAndReceiptIsIncome() {
        assertNull(SmsParser.parse("Payment of Rs.500 is due on 20-12-26 for your Card XX1234."));
        checkIncome("You have received Rs.90 sent by SAMPLE to your bank account.", 9000, "SAMPLE", "Other");
    }

    private static void checkIncome(String sms, long paise, String sender, String category) {
        SmsParser.Result r = SmsParser.parse(sms);
        assertNotNull(sms, r);
        assertTrue(sms, r.income);
        assertEquals(paise, r.paise);
        assertEquals(sender, r.merchant);
        assertEquals(category, r.category);
    }

    private static void check(String sms, long paise, String merchant) {
        SmsParser.Result r = SmsParser.parse(sms);
        assertNotNull(r);
        assertFalse(r.income);
        assertEquals(paise, r.paise);
        assertEquals(merchant, r.merchant);
    }

    @Test public void amounts() {
        assertEquals(1250, Format.parsePaise("12.5"));
        assertEquals(-1, Format.parsePaise("0"));
        assertEquals(-1, Format.parsePaise("-5"));
        assertEquals(-1, Format.parsePaise("1.234"));
    }

    @Test public void homeRanges() {
        LocalDate today = LocalDate.of(2026, 3, 31);
        assertEquals(today, Format.rangeStart("1D", today));
        assertEquals(LocalDate.of(2026, 3, 25), Format.rangeStart("1W", today));
        assertEquals(LocalDate.of(2026, 3, 1), Format.rangeStart("1M", today));
    }
}
