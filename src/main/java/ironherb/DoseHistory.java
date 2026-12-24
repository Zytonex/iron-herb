package ironherb;

import static ironherb.Planner.*;

import java.util.Arrays;
import java.util.Map;

/** Seven local calendar days of observed doses. Only per-potion counts are persisted. */
final class DoseHistory {
    static final int DAYS = 7;
    static final int TYPES = N + 1; // Stamina and super energy share an herb, not a dose history.
    private final int[][] daily = new int[DAYS][TYPES];
    private final long[] dates = new long[DAYS];
    private int type, dose, ticks;

    static int[] ids(int i) {
        return i == N ? STAMINA : CROPS[i].ids;
    }

    static String name(int i) {
        return i == N ? "Stamina" : CROPS[i].potion;
    }

    void drink(int itemId) {
        ticks = 0;
        for (int i = 0; i < TYPES; i++) {
            int[] items = ids(i);
            for (int j = 0; j < items.length; j++) {
                if (items[j] != itemId) continue;
                type = i;
                dose = j;
                ticks = 2;
                return;
            }
        }
    }

    boolean observe(
            Map<Integer, Integer> before,
            Map<Integer, Integer> after,
            boolean bankUpdate,
            long day) {
        if (ticks == 0) return false;
        if (bankUpdate) {
            ticks = 0;
            return false;
        }
        ticks--;
        int[] items = ids(type);
        if (doses(before, items) == doses(after, items)) return false;
        ticks = 0;
        for (int j = 0; j < items.length; j++) {
            int delta = after.getOrDefault(items[j], 0) - before.getOrDefault(items[j], 0);
            int expected = j == dose ? -1 : j == dose - 1 ? 1 : 0;
            if (delta != expected) return false;
        }
        int slot = Math.floorMod(day, DAYS);
        visit(day);
        daily[slot][type]++;
        return true;
    }

    boolean visit(long day) {
        int slot = Math.floorMod(day, DAYS);
        if (dates[slot] == day) return false;
        Arrays.fill(daily[slot], 0);
        dates[slot] = day;
        return true;
    }

    // A snapshot for the planner and Swing. Never share the mutable history across threads.
    static final class Usage {
        final int[] totals = new int[TYPES], drinkingDays = new int[TYPES];
        private final int[] demand = new int[N],
                demandDays = new int[N],
                peak = new int[N],
                second = new int[N];
        int days;

        private void add(int[] row) {
            for (int i = 0; i < TYPES; i++) {
                totals[i] += row[i];
                if (row[i] > 0) drinkingDays[i]++;
                if (i == N) continue;
                int consumed = row[i];
                if (i == AVANTOE) consumed += row[N];
                if (i == IRIT || i == KWUARM || i == CADANTINE) consumed += row[TORSTOL];
                if (consumed == 0) continue;
                demand[i] += consumed;
                demandDays[i]++;
                second[i] = Math.max(second[i], Math.min(peak[i], consumed));
                peak[i] = Math.max(peak[i], consumed);
            }
        }

        // Estimate duration from actual drinks of this exact potion only.
        double rate(int i) {
            return drinkingDays[i] >= 2 && totals[i] >= 4 ? (double) totals[i] / days : 0;
        }

        // For planning only, cap a single unusually busy day at twice the next busiest.
        double demandPerDay(int i) {
            if (demandDays[i] < 2 || demand[i] < 4) return 0;
            return (demand[i] - Math.max(0, peak[i] - 2 * second[i])) / (double) days;
        }
    }

    Usage snapshot(long today) {
        Usage usage = new Usage();
        for (int k = 0; k < DAYS; k++) {
            if (dates[k] <= 0 || dates[k] > today || dates[k] <= today - DAYS) continue;
            usage.days = Math.max(usage.days, (int) (today - dates[k]) + 1);
            usage.add(daily[k]);
        }
        return usage;
    }

    int[] totals(long today) {
        return snapshot(today).totals;
    }

    String encode(long today) {
        StringBuilder out = new StringBuilder("1");
        for (int k = 0; k < DAYS; k++) {
            if (dates[k] <= today - DAYS || dates[k] > today) continue;
            out.append(';').append(dates[k]);
            for (int value : daily[k]) out.append(',').append(value);
        }
        return out.toString();
    }

    static DoseHistory decode(String data, long today) {
        DoseHistory result = new DoseHistory();
        if (data == null || data.length() > 1200) return result;
        String[] rows = data.split(";", -1);
        if (!rows[0].equals("1") || rows.length > DAYS + 1) return result;
        try {
            for (int r = 1; r < rows.length; r++) {
                String[] row = rows[r].split(",", -1);
                if (row.length != TYPES + 1) return new DoseHistory();
                long day = Long.parseLong(row[0]);
                if (day <= today - DAYS || day > today) continue;
                int slot = Math.floorMod(day, DAYS);
                if (result.dates[slot] != 0) return new DoseHistory();
                result.dates[slot] = day;
                for (int i = 0; i < TYPES; i++) {
                    int count = Integer.parseInt(row[i + 1]);
                    if (count < 0 || count > 100000) return new DoseHistory();
                    result.daily[slot][i] = count;
                }
            }
        } catch (NumberFormatException ex) {
            return new DoseHistory();
        }
        return result;
    }
}
