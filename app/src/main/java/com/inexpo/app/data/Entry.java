package com.inexpo.app.data;

/** A main expense (collectionId = 0) or a collection entry. */
public class Entry {
    public long id;
    public long collectionId;
    public long paise;
    public long time;
    public String category = "Other";
    public String type = "EXPENSE";
    public String note = "";

    public boolean isIncome() { return "INCOME".equals(type); }
}
