package ironherb;

import static ironherb.Planner.*;

import java.util.*;

public final class Checks {
    static Stock sample() {
        int[][] entries = {
            {5295, 12},
            {5300, 8},
            {5296, 20},
            {2434, 15},
            {3024, 15},
            {6685, 9},
            {257, 48},
            {3051, 45},
            {2998, 64},
            {231, 14},
            {223, 6},
            {6693, 46},
            {269, 6},
            {12695, 10},
            {259, 500},
            {2436, 80},
            {221, 600},
            {263, 499},
            {2440, 53},
            {225, 120},
            {265, 264},
            {2442, 8},
            {239, 233},
            {261, 165},
            {3016, 21},
            {2970, 184},
            {267, 93},
            {2444, 17},
            {245, 105},
            {5297, 56},
            {5298, 27},
            {5299, 14},
            {5301, 9},
            {5303, 5},
            {5100, 87},
            {22879, 126}
        };
        Map<Integer, Integer> items = new HashMap<>();
        for (int[] p : entries) items.put(p[0], p[1]);
        return new Stock(items);
    }

    private static int checks;

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
        checks++;
    }

    private static Plan choose(Map<Integer, Integer> items, Options o, int farm) {
        return plan(new Stock(items), o, farm, 8, new int[N], o.patches);
    }

    public static void main(String[] args) {
        checks = 0;
        Options o = new Options();
        Map<Integer, Integer> items =
                Map.of(5295, 10, 143, 1, 141, 1, 139, 1, 2434, 1, 207, 3, 257, 4, 99, 3);
        Stock s = new Stock(items);
        check(s.dose[RANARR] == 10 && s.ot[RANARR] == 10);
        check(choose(items, o, 32).count[RANARR] == 8);
        check(choose(items, o, 31).count[RANARR] == 0);
        check(choose(Map.of(5291, 99), o, 90).count[10] == 0);
        check(choose(Map.of(5295, 1), o, 32).count[RANARR] == 1);
        check(choose(Map.of(257, 9, 231, 5), o, 32).shortages.isEmpty());
        check(choose(Map.of(257, 9, 231, 4), o, 32).shortages.get("Snape grass") == 5);
        check(choose(Map.of(257, 9), o, 32).hint == RANARR);
        check(choose(Map.of(5295, 2), o, 32).hint == -1);
        check(choose(Map.of(5295, 2, 5300, 8), o, 90).count[SNAP] == 6);
        o.importance[12] = 1;
        check(choose(Map.of(253, 6, 263, 8, 225, 7), o, 90).shortages.get("Limpwurt root") == 7);
        o = new Options();
        o.patches = 1;
        Map<Integer, Integer> example = Map.of(259, 500, 263, 499, 5297, 4, 5299, 4);
        check(choose(example, o, 99).count[KWUARM] == 1);
        o.importance[IRIT] = 5;
        check(choose(example, o, 99).count[IRIT] == 1);
        o.weighted = false;
        check(choose(example, o, 99).count[KWUARM] == 1);
        o.importance[KWUARM] = 0;
        check(choose(example, o, 99).count[IRIT] == 1);
        check(Options.decode(o.encode()).encode().equals(o.encode()));
        check(Options.decode("x").patches == 8);
        s = new Stock(Map.of(2436, 80, 2440, 53, 2442, 8, 269, 6, 12695, 10, 12625, 5, 3016, 2));
        check(s.combat == 6 && s.equivalent(TORSTOL) == 16);
        check(s.equivalent(IRIT) == 120 && s.dose[AVANTOE] == 28);
        o = new Options();
        o.safe = 2;
        Plan p = choose(Checks.sample().counts, o, 90);
        int[] standard = {TOAD, SNAP, TORSTOL, IRIT, KWUARM, CADANTINE, RANARR, DWARF, AVANTOE};
        check(Arrays.equals(o.stockRows(), standard));
        String old = String.join(",", Arrays.copyOf(o.encode().split(","), N + 4));
        check(Arrays.equals(Options.decode(old).stockRows(), standard));
        check(Arrays.equals(Options.decode(old + ",0".repeat(N)).stockRows(), standard));
        o.moveRow(0, 5);
        o = Options.decode(o.encode());
        check(o.stockRows()[5] == TOAD && o.stockRows()[0] == SNAP);
        Plan after = choose(Checks.sample().counts, o, 90);
        check(
                Arrays.equals(after.count, p.count)
                        && Arrays.equals(after.protectedCount, p.protectedCount)
                        && p.order.equals(after.order)
                        && p.hint == after.hint
                        && p.shortages.equals(after.shortages));
        o.moveRow(5, 0);
        check(Arrays.equals(o.stockRows(), standard));
        o.importance[SNAP] = 0;
        o.moveRow(1, 0);
        check(o.stockRows()[0] == TORSTOL && o.stockRows()[1] == TOAD);
        o.importance[SNAP] = 4;
        check(o.stockRows()[1] == SNAP);
        o.resetRows();
        check(Arrays.equals(o.stockRows(), standard) && o.importance[SNAP] == 4);
        o.importance[SNAP] = 5;
        check(p.count[RANARR] == 3 && p.count[SNAP] == 3 && p.count[TOAD] == 2);
        check(p.protectedCount[SNAP] == 2 && p.hint == TORSTOL);
        check(p.shortages.size() == 5 && p.shortages.get("Limpwurt root") == 379);
        Run run = new Run();
        s = Checks.sample();
        run.plant(SNAP, s, s, o, 90, 100);
        int[] initial = run.goal.clone();
        run.plant(RANARR, s, new Stock(Map.of(5295, 10)), o, 90, 200);
        check(Arrays.equals(run.goal, initial) && run.progress() == 2);
        run.plant(IRIT, s, s, o, 90, 300);
        check(run.goal[IRIT] == 1 && run.progress() == 3 && Arrays.stream(run.goal).sum() == 8);
        run = Run.decode(run.encode(), 400);
        check(run.active() && run.progress() == 3);
        check(!run.expire(299 + Run.TIMEOUT) && run.expire(300 + Run.TIMEOUT));
        run.plant(RANARR, new Stock(Map.of(5295, 1)), new Stock(Map.of()), o, 90, 500);
        check(!run.active() && run.runs == 1);
        run.harvested = 18;
        run.herbs = 162;
        run.dead = 1;
        check(run.estimate(90) != 8.1);
        run.dead = 2;
        check(run.estimate(90) == 8.1);
        check(Run.decode("broken", 400).runs == 0);
        System.out.println(checks + " planner and run checks passed");
        Random rng = new Random(110);
        for (int t = 0; t < 10000; t++) {
            o = new Options();
            o.patches = 1 + rng.nextInt(10);
            o.safe = rng.nextInt(o.patches + 1);
            o.weighted = rng.nextBoolean();
            int level = 1 + rng.nextInt(99), seeds = 0;
            Map<Integer, Integer> bag = new HashMap<>();
            for (int i = 0; i < N; i++) {
                Crop c = CROPS[i];
                int count = rng.nextInt(4);
                bag.put(c.seed, count);
                bag.put(c.clean, rng.nextInt(20000));
                bag.put(c.ids[3], rng.nextInt(20000));
                o.importance[i] = rng.nextInt(6);
                if (o.importance[i] > 0 && level >= c.farm) seeds += count;
            }
            p = choose(bag, o, level);
            int total = Math.min(seeds, o.patches);
            check(Arrays.stream(p.count).sum() == total);
            check(Arrays.stream(p.protectedCount).sum() == Math.min(o.safe, total));
            for (int i = 0; i < N; i++) {
                check(p.protectedCount[i] <= p.count[i] && p.count[i] <= bag.get(CROPS[i].seed));
                if (level < CROPS[i].farm || o.importance[i] == 0) check(p.count[i] == 0);
            }
        }
        System.out.println("10000 randomized eligibility and allocation scenarios passed");
    }
}
