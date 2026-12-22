package com.inexpo.app.ui;

import com.inexpo.app.R;

/** One icon for every category (Food, Salary, ...). */
final class Cat {
    private Cat() { }

    static int icon(String category, boolean income) {
        switch (category) {
            case "Food": return R.drawable.ic_cat_food;
            case "Travel": return R.drawable.ic_cat_travel;
            case "Shopping": return R.drawable.ic_cat_shopping;
            case "Bills": return R.drawable.ic_cat_bills;
            case "Health": return R.drawable.ic_cat_health;
            case "Education": return R.drawable.ic_cat_education;
            case "Salary": return R.drawable.ic_cat_salary;
            case "Allowance": return R.drawable.ic_cat_allowance;
            case "Gift": return R.drawable.ic_cat_gift;
            case "Refund": return R.drawable.ic_cat_refund;
            default: return R.drawable.ic_cat_other;
        }
    }
}
