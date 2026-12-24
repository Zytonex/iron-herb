package ironherb;

import static ironherb.Planner.*;

import java.util.HashMap;
import java.util.Map;

/** A single feasible batch. Never promise the same vial or ingredient twice. */
final class Brewing {
    final long[] potions = new long[N], grind = new long[N];
    long total, waterUsed;
    boolean shortOfWater;

    Brewing(Stock stock, Options options, int herblore) {
        Map<Integer, Long> left = new HashMap<>();
        long water = stock.counts.getOrDefault(WATER, 0);
        for (int i : ORDER) {
            Crop c = CROPS[i];
            if (options.importance[i] == 0 || herblore < c.level) continue;
            if (i == TORSTOL) {
                // Count only the super potions already made, after decanting.
                potions[i] = stock.combat;
            } else {
                long available = left.getOrDefault(c.ingredient, stock.secondary[i]);
                long unfinished = stock.counts.getOrDefault(c.unf, 0);
                long possible = Math.min(available, stock.ot[i]);
                potions[i] = Math.min(possible, unfinished + water);
                shortOfWater |= possible > potions[i];
                long used = Math.max(0, potions[i] - unfinished);
                water -= used;
                waterUsed += used;
                left.put(c.ingredient, available - potions[i]);
                grind[i] = Math.max(0, potions[i] - stock.counts.getOrDefault(c.ingredient, 0));
            }
            total += potions[i];
        }
    }
}
