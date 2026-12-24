package ironherb;

import static ironherb.Planner.*;

import java.util.Map;

// Pure game-tick reducer. No actions, menus or client state are modified.
final class Observer {
    private static final int MATCH_TICKS = 6;
    private int region = -1, stage = -1, picked, lastXp = -1;
    private int pending = -1, age, confirmedSeed = -1;
    private long since;
    // A non-null snapshot means the seed went first. Otherwise the patch changed first.
    private Stock pendingBefore;
    private Map<Integer, Integer> previous = Map.of();

    // Herb patch varbits and adjacent regions, RuneLite FarmingWorld 1.13.10.
    static int patch(int region) {
        switch (region) {
            case 11062:
            case 11061:
            case 11317:
            case 11318:
                return 11062;
            case 6192:
            case 6447:
            case 6448:
            case 6449:
            case 6191:
            case 6193:
                return 6192;
            case 6967:
            case 6711:
                return 6967;
            case 14391:
            case 14390:
                return 14391;
            case 10548:
            case 12083:
            case 15148:
            case 11321:
            case 11325:
                return region;
            case 4922:
            case 5177:
            case 5178:
            case 5179:
            case 4921:
            case 4923:
            case 4665:
            case 4666:
            case 4667:
                return 4922;
            default:
                return -1;
        }
    }

    static int field(int region) {
        switch (patch(region)) {
            case 15148:
                return 4772;
            case 11321:
            case 11325:
                return 4771;
            case 4922:
                return 4775;
            case -1:
                return -1;
            default:
                return 4774;
        }
    }

    static boolean empty(int v) {
        return (v >= 0 && v <= 3)
                || v == 67
                || (v >= 176 && v <= 191)
                || (v >= 204 && v <= 219)
                || (v >= 221 && v <= 255);
    }

    // Huasca and goutweed occupy the patch but are outside this planner's recipes.
    static boolean otherCrop(int v) {
        return (v >= 60 && v <= 66) || (v >= 173 && v <= 175) || (v >= 192 && v <= 203);
    }

    static boolean dead(int v) {
        return v >= 170 && v <= 172;
    }

    static int mature(int v) {
        for (int i = 0; i < N; i++) if (v >= START[i] + 4 && v <= START[i] + 6) return i;
        return -1;
    }

    static int healthyCrop(int v) {
        for (int i = 0; i < N; i++) if (v >= START[i] && v <= START[i] + 6) return i;
        return -1;
    }

    private int delta(Map<Integer, Integer> next, int id) {
        return next.getOrDefault(id, 0) - previous.getOrDefault(id, 0);
    }

    Stock displayStock(Stock current) {
        return pendingBefore == null ? current : pendingBefore;
    }

    private void clearPending() {
        pending = -1;
        pendingBefore = null;
    }

    private boolean planting(
            int state,
            Map<Integer, Integer> pack,
            Stock before,
            Stock after,
            Options options,
            int farming,
            long time,
            Run run,
            boolean gainedXp) {
        if ((pending >= 0 || confirmedSeed >= 0)
                && (++age > MATCH_TICKS || time < since || time - since > 5000)) {
            clearPending();
            confirmedSeed = -1;
        }
        int loss = -1, start = -1;
        for (int i = 0; i < N; i++) {
            if (state != stage && state == START[i]) start = i;
            if (delta(pack, CROPS[i].seed) == -1 && before.seeds[i] - after.seeds[i] == 1) loss = i;
        }
        // A delayed patch update for a planting already counted via XP is not a new planting.
        if (confirmedSeed >= 0) {
            if (start == confirmedSeed) start = -1;
            if (!empty(state)) confirmedSeed = -1;
        }
        // Require the original seed loss to still be visible when the patch catches up.
        if (pendingBefore != null && pendingBefore.seeds[pending] - after.seeds[pending] != 1)
            clearPending();
        if (pending >= 0 && pendingBefore == null && state != START[pending]) clearPending();
        if (pendingBefore != null && start < 0 && !empty(state) && state != stage) clearPending();
        boolean lossFirst = pendingBefore != null && start == pending && loss < 0;
        boolean patchFirst = pendingBefore == null && pending >= 0 && loss == pending;
        // XP can arrive with consumption before the patch refreshes or a teleport.
        boolean xpMatch =
                gainedXp && loss >= 0 && empty(stage) && empty(state) && confirmedSeed < 0;
        if (lossFirst || patchFirst || (loss >= 0 && loss == start) || xpMatch) {
            if (xpMatch) {
                confirmedSeed = loss;
                age = 0;
                since = time;
            }
            run.plant(
                    lossFirst ? pending : loss,
                    lossFirst ? pendingBefore : before,
                    after,
                    options,
                    farming,
                    time,
                    region);
            clearPending();
            return true;
        }
        if (start >= 0 || loss >= 0) {
            clearPending();
            if (start >= 0 && loss < 0) pending = start;
            else if (loss >= 0 && (empty(state) || mature(state) >= 0 || dead(state))) {
                pending = loss;
                pendingBefore = before;
            }
            age = 0;
            since = time;
        }
        return false;
    }

    boolean observe(
            int area,
            int state,
            Map<Integer, Integer> pack,
            Stock before,
            Stock after,
            Options options,
            int farming,
            long time,
            Run run,
            int xp) {
        boolean update = run.expire(time);
        update |= run.fields.expire(time);
        area = patch(area);
        if (area < 0 || area != region || state < 0 || stage < 0) {
            picked = 0;
            confirmedSeed = -1;
            clearPending();
        } else {
            int m = mature(stage);
            int gain = 0;
            if (m >= 0) {
                gain = delta(pack, CROPS[m].grimy) + delta(pack, CROPS[m].clean);
                // Bank withdrawals also increase the inventory near the Farming Guild patch.
                if (gain < 1
                        || gain > 3
                        || (before != null && after != null && after.ot[m] - before.ot[m] != gain))
                    gain = 0;
                picked = Math.max(picked, run.fields.picked(area, m)) + gain;
                if (empty(state) && picked >= 3 && picked <= 60) {
                    run.herbs += picked;
                    run.harvested++;
                    update = true;
                }
                if (mature(state) != m) picked = 0;
            }
            if (dead(stage) && empty(state)) {
                run.dead++;
                update = true;
            }
            update |= run.fields.observe(area, state, stage, gain, time);
            if (before != null && after != null)
                update |=
                        planting(
                                state,
                                pack,
                                before,
                                after,
                                options,
                                farming,
                                time,
                                run,
                                lastXp > 0 && xp > lastXp);
            else clearPending();
        }
        lastXp = xp;
        previous = pack;
        region = area;
        stage = state;
        return update;
    }
}
