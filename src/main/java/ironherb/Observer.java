package ironherb;

import static ironherb.Planner.*;

import java.util.Map;

// Pure game-tick reducer. No actions, menus or client state are modified.
final class Observer {
    private int region = -1, stage = -1, picked, priorLoss = -1, priorStart = -1;
    private Stock pendingBefore;
    private Map<Integer, Integer> previous = Map.of();

    // Herb patch varbits and adjacent regions, RuneLite FarmingWorld 1.13.10.
    static int field(int region) {
        switch (region) {
            case 10548:
            case 11062:
            case 11061:
            case 11317:
            case 11318:
            case 6192:
            case 6447:
            case 6448:
            case 6449:
            case 6191:
            case 6193:
            case 12083:
            case 6967:
            case 6711:
            case 14391:
            case 14390:
                return 4774;
            case 15148:
                return 4772;
            case 11321:
            case 11325:
                return 4771;
            case 4922:
            case 5177:
            case 5178:
            case 5179:
            case 4921:
            case 4923:
            case 4665:
            case 4666:
            case 4667:
                return 4775;
            default:
                return -1;
        }
    }

    static boolean empty(int v) {
        return (v >= 0 && v <= 3) || v == 67;
    }

    static boolean dead(int v) {
        return v >= 170 && v <= 172;
    }

    static int mature(int v) {
        for (int i = 0; i < N; i++) if (v >= START[i] + 4 && v <= START[i] + 6) return i;
        return -1;
    }

    private int delta(Map<Integer, Integer> next, int id) {
        return next.getOrDefault(id, 0) - previous.getOrDefault(id, 0);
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
            Run run) {
        boolean update = run.expire(time);
        int loss = -1, start = -1;
        if (area != region || state < 0 || stage < 0) {
            picked = 0;
        } else {
            int m = mature(stage);
            if (m >= 0) {
                int gain = delta(pack, CROPS[m].grimy) + delta(pack, CROPS[m].clean);
                if (gain > 0 && gain <= 3) picked += gain;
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
            // Allow only a single tick of skew, in either direction.
            if (empty(stage) || priorStart >= 0)
                for (int i = 0; i < N; i++) {
                    if (delta(pack, CROPS[i].seed) == -1) loss = i;
                    if (empty(stage) && state == START[i]) start = i;
                }
            int crop = start >= 0 ? start : priorStart;
            if (crop >= 0 && state == START[crop] && (loss == crop || priorLoss == crop)) {
                Stock initial = priorLoss == crop ? pendingBefore : before;
                if (initial != null && after != null) {
                    run.plant(crop, initial, after, options, farming, time);
                    update = true;
                }
                loss = start = -1;
            }
        }
        priorLoss = loss;
        priorStart = start;
        pendingBefore = loss < 0 ? null : before;
        previous = pack;
        region = area;
        stage = state;
        return update;
    }
}
