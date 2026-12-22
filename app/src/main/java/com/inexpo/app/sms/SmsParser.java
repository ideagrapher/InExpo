package com.inexpo.app.sms;

import com.inexpo.app.util.Format;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds a debit (expense) or a credit (income) in an SMS. Returns null when unsure. Plain Java, unit tested. */
public final class SmsParser {
    public static class Result {
        public final long paise;
        /** Shop or payee for an expense; sender for income ("Unknown" when the SMS does not say). */
        public final String merchant;
        public final boolean income;
        /** Suggested Home category: "Salary" or "Other" for income, "Other" for an expense. */
        public final String category;

        Result(long paise, String merchant, boolean income, String category) {
            this.paise = paise;
            this.merchant = merchant;
            this.income = income;
            this.category = category;
        }
    }

    /** "at SHOP" for an expense, "from SENDER" for income. */
    public static String where(boolean income, String party) {
        if (!income) return "at " + party;
        return "Unknown".equals(party) ? "received" : "from " + party;
    }

    private static final String MONEY =
            "(?:\\brs\\b\\.?|\\binr\\b\\.?|₹|\\brupees\\b)\\s*:?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)";
    private static final Pattern AMOUNT = pattern(MONEY);
    // SBI UPI writes "debited by 719.0" with no Rs, so read the number right after the verb first.
    private static final Pattern DEBITED_AMOUNT = pattern(
            "\\bdebited\\s+(?:by|for|with)\\s+(?:(?:rs\\.?|inr|₹)\\s*:?\\s*)?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)");
    private static final Pattern DEBIT = pattern(
            "\\b(debited|debit (?:by|of|for)|spent|paid|withdrawn|sent|deducted|transferred|charged|purchase"
            + "|payment of|txn of|transaction of|used (?:at|for))\\b|\\bdr\\b\\.?\\s*(?:with|by|for|rs|inr)");
    // A real bank alert names an account, card or payment rail. Adverts usually do not.
    private static final Pattern BANKING = pattern(
            "a/c|\\b(ac|acct|account|card|upi|atm|bank|neft|imps|rtgs|wallet|vpa)\\b");
    // Not a completed payment: codes, failures, reminders, requests and adverts.
    private static final Pattern IGNORE = pattern(
            "\\b(?:otp|one time password)\\s*(?:is\\b|for\\b|:)|\\bis\\s+(?:your\\s+|the\\s+)?(?:otp|one time password)\\b"
            + "|\\b(failed|declined|unsuccessful|reversed|refunded|will be|is due|due on|due date|amount due"
            + "|has requested|requested money|collect request|pre-?approved|apply now|congratulations)\\b"
            + "|\\brefund of\\b");
    // Money in: credited, received, deposited, or the older "credit by transfer of".
    private static final Pattern CREDIT = pattern("\\b(?:credited|received|deposited)\\b|\\bcredit\\s+(?:by|of|for)\\b");
    // Credit SMS that are not income: card or loan payments, statements, adverts.
    private static final Pattern IGNORE_INCOME = pattern(
            "\\b(?:credit card|loan|emi|statement|minimum due|total due|offer|promo|win|lottery|click)\\b|https?://|www\\.");
    private static final Pattern CREDITED_AMOUNT = pattern(
            "\\b(?:credited|deposited)\\s+(?:by|for|with)\\s+(?:(?:rs\\.?|inr|₹)\\s*:?\\s*)?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)");
    private static final Pattern FROM_VPA = pattern("\\b(?:from|by)\\s+(?:vpa\\s+)?([a-z0-9._-]{2,}@[a-z]{2,})");
    // "from NAME", "by NAME", "trf from NAME". Skips "by Rs", "by a/c", "by 123".
    private static final Pattern SENDER = pattern(
            "\\b(?:from|by)\\s+(?!rs\\b|inr\\b|a/c|your\\b|vpa\\b|[0-9])([A-Za-z][A-Za-z0-9&' ._-]{2,40}?)"
            + "(?=\\s*\\.?\\s*(?:RRN|UPI|Ref|Refno|IMPS|NEFT)\\b|\\s+(?:on|via|to|ref|towards)\\b|\\.\\s|\\.$|;|,|\\(|\\r|\\n|$)");
    private static final Pattern SALARY = pattern("\\bsalary\\b|\\bsal\\b");
    private static final Pattern BALANCE_BEFORE = pattern("(bal|balance|lmt|limit|outstanding)\\W*(?:is\\W*)?$");
    private static final Pattern VPA = pattern("\\bto\\s+(?:vpa\\s+)?([a-z0-9._-]{2,}@[a-z]{2,})");
    // "UPI/P2M/1234/NAME" style.
    private static final Pattern UPI_PATH = pattern("\\bupi/(?:p2[am]/)?[0-9]+/([^/\\n.,]{3,40})");
    private static final Pattern MERCHANT = pattern(
            "\\b(?:at|to)\\s+(?!a/c)(?!your\\b)(?!block)(?![0-9]{4})([A-Za-z0-9&' ._-]{3,40}?)"
            + "(?=\\s*\\.?\\s*(?:RRN|UPI|Ref|Refno)\\b|\\s+(?:on|via)\\b|\\.\\s|\\.$|;|,|\\(|\\r|\\n|$)");
    // ICICI: "...; PERSON NAME credited."
    private static final Pattern PAYEE_CREDITED = pattern(";\\s*([A-Za-z0-9&@' ._-]{3,40}?)\\s+credited");
    // Card alerts: "... on 20-Oct-26 on AMAZON."
    private static final Pattern CARD_PLACE = pattern(
            "\\bon\\s+[0-9]{1,2}-[A-Za-z]{3}-[0-9]{2,4}\\s+(?:on|at)\\s+([A-Za-z0-9&@' _-]{3,40}?)(?=\\.|,|$)");
    private static final Pattern TO_ACCOUNT = pattern("credited to a/c(?: no)?\\.?\\s*[X*]*([0-9]{3,6})");

    private SmsParser() { }

    private static Pattern pattern(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }

    public static Result parse(String body) {
        // Real bank alerts are short. A very long text is skipped, so a crafted message cannot slow the parser.
        if (body == null || body.length() > 1500 || IGNORE.matcher(body).find()) return null;
        if (!BANKING.matcher(body).find()) return null;
        String lower = body.toLowerCase(Locale.ROOT);
        // "debited ... payee credited" is still a debit, so a credit needs no "debit" word at all.
        if (CREDIT.matcher(body).find() && !lower.contains("debit")) return income(body, lower);
        if (!DEBIT.matcher(body).find()) return null;

        String number = null;
        Matcher amount = DEBITED_AMOUNT.matcher(body);
        if (amount.find()) {
            number = amount.group(1);
        } else {
            amount = AMOUNT.matcher(body);
            while (number == null && amount.find()) {
                // Skip the available balance or card limit.
                if (!BALANCE_BEFORE.matcher(body.substring(0, amount.start())).find()) number = amount.group(1);
            }
        }
        if (number == null) return null;
        long paise = Format.parsePaise(number.replace(",", ""));
        if (paise < 0) return null;

        if (lower.contains("withdrawn") && lower.contains("atm")) return expense(paise, "ATM withdrawal");
        Matcher account = TO_ACCOUNT.matcher(body);
        if (account.find()) return expense(paise, "Transfer to A/c " + account.group(1));
        for (Pattern p : new Pattern[]{VPA, UPI_PATH, PAYEE_CREDITED, CARD_PLACE, MERCHANT}) {
            Matcher m = p.matcher(body);
            if (m.find()) return expense(paise, m.group(1).trim());
        }
        return expense(paise, "Unknown");
    }

    private static Result expense(long paise, String merchant) {
        return new Result(paise, merchant, false, "Other");
    }

    private static Result income(String body, String lower) {
        if (IGNORE_INCOME.matcher(body).find()) return null;
        String number = null;
        Matcher amount = CREDITED_AMOUNT.matcher(body);
        if (amount.find()) {
            number = amount.group(1);
        } else {
            amount = AMOUNT.matcher(body);
            while (number == null && amount.find()) {
                if (!BALANCE_BEFORE.matcher(body.substring(0, amount.start())).find()) number = amount.group(1);
            }
        }
        if (number == null) return null;
        long paise = Format.parsePaise(number.replace(",", ""));
        if (paise < 0) return null;

        String sender = null;
        for (Pattern p : new Pattern[]{FROM_VPA, SENDER}) {
            Matcher m = p.matcher(body);
            if (m.find()) {
                sender = m.group(1).trim();
                break;
            }
        }
        if (sender == null) {
            sender = lower.contains("imps") ? "IMPS transfer" : lower.contains("neft") ? "NEFT transfer" : "Unknown";
        }
        return new Result(paise, sender, true, SALARY.matcher(body).find() ? "Salary" : "Other");
    }
}
