package ironherb;

import static ironherb.Planner.*;

import java.util.*;

final class Run {
    static final long TIMEOUT = 20 * 60 * 1000L;
    int[] goal = new int[N], done = new int[N];
    long last, runs, harvested, herbs, dead;
    int total;

    int progress() {
        return Arrays.stream(done).sum();
    }

    boolean active() {
        return total > 0;
    }

    boolean expire(long now) {
        if (active() && (now - last >= TIMEOUT || now < last)) {
            reset();
            return true;
        }
        return false;
    }

    void reset() {
        last = 0;
        total = 0;
        Arrays.fill(goal, 0);
        Arrays.fill(done, 0);
    }

    double estimate(int farm) {
        // Six lives with ultracompost, approximate mid-herb save chance + secateurs.
        double save = 0.20 + 0.116 * (Math.max(1, Math.min(99, farm)) - 1) / 98.0;
        double initial = 6 / (1 - 1.10 * save) * 0.94;
        long samples = harvested + dead;
        return samples >= 20 ? Math.max(1.0, (double) herbs / samples) : initial;
    }

    void plant(int i, Stock before, Stock after, Options o, int farm, long now) {
        expire(now);
        if (!active()) {
            total = o.patches;
            goal = plan(before, o, farm, estimate(farm), done, total).count;
        }
        last = now;
        done[i]++;
        int remaining = total - progress();
        if (remaining == 0) {
            runs++;
            reset();
            return;
        }
        if (done[i] > goal[i]) {
            int[] tail = plan(after, o, farm, estimate(farm), done, remaining).count;
            for (int k = 0; k < N; k++) goal[k] = done[k] + tail[k];
        }
        // If fewer seeds were available, finish the short run after its last planting.
        total = Arrays.stream(goal).sum();
        if (progress() == total) {
            runs++;
            reset();
        }
    }

    String encode() {
        StringJoiner j = new StringJoiner(",");
        for (long x : new long[] {last, runs, harvested, herbs, dead, total}) j.add("" + x);
        for (int v : goal) j.add("" + v);
        for (int v : done) j.add("" + v);
        return j.toString();
    }

    static Run decode(String value, long now) {
        if (value == null || value.length() > 500) return new Run();
        try {
            long[] a = Arrays.stream(value.split(",")).mapToLong(Long::parseLong).toArray();
            if (a.length != 6 + 2 * N || a[5] > 10) return new Run();
            for (int i = 0; i < a.length; i++)
                if (a[i] < 0 || (i > 0 && a[i] > Integer.MAX_VALUE)) return new Run();
            Run r = new Run();
            r.last = a[0];
            r.runs = a[1];
            r.harvested = a[2];
            r.herbs = a[3];
            r.dead = a[4];
            r.total = (int) a[5];
            int count = 0;
            for (int i = 0; i < N; i++) {
                if (a[i + 6] > 10 || a[i + 6 + N] > a[i + 6]) return new Run();
                r.goal[i] = (int) a[i + 6];
                count += r.goal[i];
                r.done[i] = (int) a[i + 6 + N];
            }
            if (count != r.total || (r.active() && (r.progress() == 0 || r.progress() >= r.total)))
                return new Run();
            r.expire(now);
            return r;
        } catch (NumberFormatException bad) {
            return new Run();
        }
    }
}
