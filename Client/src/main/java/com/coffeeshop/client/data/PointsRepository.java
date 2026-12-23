// Dữ liệu mẫu tĩnh – giữ trong code, sẽ chuyển sang backend sau.
package com.coffeeshop.client.data;

import com.coffeeshop.client.model.PointTransaction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class PointsRepository {
    private PointsRepository() { }

    private static final List<PointTransaction> TRANSACTIONS = new ArrayList<>();

    private static int nextId = 1;

    public static synchronized void replaceTransactions(List<PointTransaction> items) {
        TRANSACTIONS.clear();
        if (items != null) {
            TRANSACTIONS.addAll(items);
        }
    }

    public static synchronized void clear() {
        TRANSACTIONS.clear();
    }

    public static synchronized List<PointTransaction> getTransactions() {
        return Collections.unmodifiableList(new ArrayList<>(TRANSACTIONS));
    }

    public static synchronized void addTransaction(String title, int points, String date) {
        PointTransaction t = new PointTransaction(nextId++, title, points, date);
        TRANSACTIONS.add(0, t);
    }

    public static synchronized int getTotalPoints() {
        int sum = 0;
        for (PointTransaction t : TRANSACTIONS) {
            sum += t.points;
        }
        return sum;
    }

    public static String getTier() {
        return getTotalPoints() >= 200 ? "Vàng" : "Thân Thiết";
    }

    public static int getRemainingToNextTier() {
        return Math.max(0, 200 - getTotalPoints());
    }

    public static synchronized List<PointTransaction> getFilteredTransactions(int filterType) {
        List<PointTransaction> all = getTransactions();
        if (filterType == 1) {
            List<PointTransaction> result = new ArrayList<>();
            for (PointTransaction t : all) {
                if (t.points > 0) result.add(t);
            }
            return Collections.unmodifiableList(result);
        } else if (filterType == 2) {
            List<PointTransaction> result = new ArrayList<>();
            for (PointTransaction t : all) {
                if (t.points < 0) result.add(t);
            }
            return Collections.unmodifiableList(result);
        }
        return all;
    }
}
