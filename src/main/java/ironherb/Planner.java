package ironherb;

import java.util.*;

final class Planner {
    static final int RANARR = 0,
            SNAP = 1,
            TOAD = 2,
            IRIT = 3,
            AVANTOE = 4,
            KWUARM = 5,
            CADANTINE = 6,
            DWARF = 8,
            TORSTOL = 13;
    static final int[] STAMINA = {12631, 12629, 12627, 12625};
    static final int[] ORDER = {
        RANARR, SNAP, TOAD, TORSTOL, KWUARM, IRIT, CADANTINE, DWARF, AVANTOE, 7, 9, 10, 11, 12
    };
    private static final int[] STOCK_ORDER = {
        TOAD, SNAP, TORSTOL, IRIT, KWUARM, CADANTINE, RANARR, DWARF, AVANTOE, 7, 9, 10, 11, 12
    };
    static final int[] START = {32, 75, 39, 46, 53, 68, 82, 89, 96, 25, 4, 11, 18, 103};
    static final int MIN_SHORTAGE = 5;
    static final int WATER = 227;
    // One item yields one prepared secondary. Only empty bird nests qualify.
    static final Map<Integer, Integer> RAW = Map.of(TOAD, 5075, 7, 243, 9, 1973, 11, 237);

    static final class Crop {
        final String name, potion, second;
        final int farm, level, seed, grimy, clean, unf, ingredient, weight;
        final int[] ids;

        Crop(
                String name,
                String potion,
                String second,
                int farm,
                int level,
                int seed,
                int grimy,
                int clean,
                int unf,
                int ingredient,
                int one,
                int two,
                int three,
                int four,
                int weight) {
            this.name = name;
            this.potion = potion;
            this.second = second;
            this.farm = farm;
            this.level = level;
            this.seed = seed;
            this.grimy = grimy;
            this.clean = clean;
            this.unf = unf;
            this.ingredient = ingredient;
            this.weight = weight;
            ids = new int[] {one, two, three, four};
        }
    }

    static final Crop[] CROPS = {
        new Crop(
                "Ranarr",
                "Prayer potion",
                "Snape grass",
                32,
                38,
                5295,
                207,
                257,
                99,
                231,
                143,
                141,
                139,
                2434,
                5),
        new Crop(
                "Snapdragon",
                "Super restore",
                "Red spiders' eggs",
                62,
                63,
                5300,
                3051,
                3000,
                3004,
                223,
                3030,
                3028,
                3026,
                3024,
                5),
        new Crop(
                "Toadflax",
                "Saradomin brew",
                "Crushed nest",
                38,
                81,
                5296,
                3049,
                2998,
                3002,
                6693,
                6691,
                6689,
                6687,
                6685,
                5),
        new Crop(
                "Irit",
                "Super attack",
                "Eye of newt",
                44,
                45,
                5297,
                209,
                259,
                101,
                221,
                149,
                147,
                145,
                2436,
                4),
        new Crop(
                "Avantoe",
                "Super energy",
                "Mort myre fungus",
                50,
                52,
                5298,
                211,
                261,
                103,
                2970,
                3022,
                3020,
                3018,
                3016,
                3),
        new Crop(
                "Kwuarm",
                "Super strength",
                "Limpwurt root",
                56,
                55,
                5299,
                213,
                263,
                105,
                225,
                161,
                159,
                157,
                2440,
                4),
        new Crop(
                "Cadantine",
                "Super defence",
                "White berries",
                67,
                66,
                5301,
                215,
                265,
                107,
                239,
                167,
                165,
                163,
                2442,
                4),
        new Crop(
                "Lantadyme",
                "Antifire",
                "Dragon scale dust",
                73,
                69,
                5302,
                2485,
                2481,
                2483,
                241,
                2458,
                2456,
                2454,
                2452,
                0),
        new Crop(
                "Dwarf weed",
                "Ranging potion",
                "Wine of zamorak",
                79,
                72,
                5303,
                217,
                267,
                109,
                245,
                173,
                171,
                169,
                2444,
                4),
        new Crop(
                "Harralander",
                "Energy potion",
                "Chocolate dust",
                26,
                26,
                5294,
                205,
                255,
                97,
                1975,
                3014,
                3012,
                3010,
                3008,
                0),
        new Crop(
                "Guam",
                "Attack potion",
                "Eye of newt",
                9,
                3,
                5291,
                199,
                249,
                91,
                221,
                125,
                123,
                121,
                2428,
                0),
        new Crop(
                "Marrentill",
                "Antipoison",
                "Unicorn horn dust",
                14,
                5,
                5292,
                201,
                251,
                93,
                235,
                179,
                177,
                175,
                2446,
                0),
        new Crop(
                "Tarromin",
                "Strength potion",
                "Limpwurt root",
                19,
                12,
                5293,
                203,
                253,
                95,
                225,
                119,
                117,
                115,
                113,
                0),
        new Crop(
                "Torstol",
                "Super combat",
                "",
                85,
                90,
                5304,
                219,
                269,
                111,
                0,
                12701,
                12699,
                12697,
                12695,
                5)
    };
    static final int N = CROPS.length;

    static class Options {
        int patches = 8, safe = 0;
        boolean weighted = true, tr = false, smart = true;
        int[] importance = Arrays.stream(CROPS).mapToInt(c -> c.weight).toArray();
        private int[] stockOrder = STOCK_ORDER.clone();

        int[] stockRows() {
            return Arrays.stream(stockOrder).filter(i -> importance[i] > 0).toArray();
        }

        int rank(int i) {
            if (importance[i] == 0) return 0;
            if (weighted) return importance[i];
            return smart ? Math.max(1, CROPS[i].weight) : 1;
        }

        void resetRows() {
            stockOrder = STOCK_ORDER.clone();
        }

        void moveRow(int from, int to) {
            int[] visible = stockRows();
            if (from < 0 || to < 0 || from >= visible.length || to >= visible.length || from == to)
                return;
            int moved = visible[from];
            System.arraycopy(
                    visible,
                    from < to ? from + 1 : to,
                    visible,
                    from < to ? from : to + 1,
                    Math.abs(to - from));
            visible[to] = moved;
            int j = 0;
            for (int i = 0; i < N; i++)
                if (importance[stockOrder[i]] > 0) stockOrder[i] = visible[j++];
        }

        String encode() {
            return legacy() + (smart ? "" : ",0");
        }

        String legacy() {
            StringJoiner s = new StringJoiner(",");
            s.add("" + patches).add("" + safe).add(weighted ? "1" : "0").add(tr ? "1" : "0");
            for (int x : importance) s.add("" + x);
            for (int x : stockOrder) s.add("" + x);
            return s.toString();
        }

        static Options decode(String s) {
            Options o = new Options();
            if (s == null || s.length() > 150) return o;
            try {
                int[] a = Arrays.stream(s.split(",")).mapToInt(Integer::parseInt).toArray();
                if (a.length == 2 * N + 5) {
                    o.smart = a[a.length - 1] != 0;
                    a = Arrays.copyOf(a, a.length - 1);
                }
                if ((a.length != N + 4 && a.length != 2 * N + 4)
                        || a[0] < 1
                        || a[0] > 10
                        || a[1] < 0
                        || a[1] > a[0]) return o;
                for (int i = 4; i < N + 4; i++) if (a[i] < 0 || a[i] > 5) return o;
                o.patches = a[0];
                o.safe = a[1];
                o.weighted = a[2] == 1;
                o.tr = a[3] == 1;
                o.importance = Arrays.copyOfRange(a, 4, N + 4);
                if (a.length == 2 * N + 4) {
                    int[] rows = Arrays.copyOfRange(a, N + 4, a.length);
                    if (Arrays.stream(rows).allMatch(i -> i >= 0 && i < N)
                            && Arrays.stream(rows).distinct().count() == N) o.stockOrder = rows;
                }
                return o;
            } catch (NumberFormatException e) {
                return new Options();
            }
        }
    }

    static long doses(Map<Integer, Integer> items, int[] ids) {
        long sum = 0;
        for (int j = 0; j < ids.length; j++) sum += (1L + j) * items.getOrDefault(ids[j], 0);
        return sum;
    }

    static final class Stock {
        final long[] ot = new long[N], dose = new long[N], secondary = new long[N];
        final int[] seeds = new int[N], vaulted = new int[N];
        final long combat;
        final DoseHistory.Usage usage;
        final Map<Integer, Integer> counts;

        Stock(Map<Integer, Integer> items) {
            this(items, Map.of());
        }

        Stock(Map<Integer, Integer> items, Map<Integer, Integer> vault) {
            this(items, vault, new DoseHistory.Usage());
        }

        Stock(Map<Integer, Integer> items, Map<Integer, Integer> vault, DoseHistory.Usage usage) {
            this.usage = usage;
            counts = items;
            for (int i = 0; i < N; i++) {
                Crop c = CROPS[i];
                seeds[i] = items.getOrDefault(c.seed, 0);
                vaulted[i] = vault == null ? 0 : Math.min(seeds[i], vault.getOrDefault(c.seed, 0));
                ot[i] =
                        (long) items.getOrDefault(c.clean, 0)
                                + items.getOrDefault(c.grimy, 0)
                                + items.getOrDefault(c.unf, 0);
                dose[i] = doses(items, c.ids);
                secondary[i] = (long) items.getOrDefault(c.ingredient, 0) + raw(i);
            }
            dose[AVANTOE] += doses(items, STAMINA);
            combat =
                    Math.min(
                            Math.min(dose[IRIT], dose[KWUARM]) / 4,
                            Math.min(dose[CADANTINE] / 4, ot[TORSTOL]));
        }

        int raw(int i) {
            return RAW.containsKey(i) ? counts.getOrDefault(RAW.get(i), 0) : 0;
        }

        long readyDoses(int type) {
            return doses(counts, DoseHistory.ids(type));
        }

        int neededFromVault(int i, int goal) {
            return Math.max(0, Math.min(goal, seeds[i]) - (seeds[i] - vaulted[i]));
        }

        double equivalent(int i) {
            if (i == TORSTOL) return ot[i] + dose[i] / 4.0;
            long used = (i == IRIT || i == KWUARM || i == CADANTINE) ? dose[TORSTOL] : 0;
            return ot[i] + (dose[i] + used) / 3.0;
        }
    }

    // A decision explains the first patch allocated to this herb, including earlier allocations.
    static final class Priority {
        final double stock, future, usage, reduction;

        Priority(
                double supply,
                double lowest,
                double patchYield,
                int rank,
                double weeklyNeed,
                int allocated,
                int patches) {
            this(supply, lowest, patchYield, rank, weeklyNeed, allocated, patches, 0);
        }

        Priority(
                double supply,
                double lowest,
                double patchYield,
                int rank,
                double weeklyNeed,
                int allocated,
                int patches,
                double discount) {
            double patch = Math.max(1, patchYield);
            // One patch of smoothing prevents a zero balance from flattening all other scores.
            double base = 40 * Math.sqrt((lowest + patch) / (supply + patch));
            reduction = base * discount;
            stock = base - reduction;
            // Already planting this herb fulfils some of the long-term investment this run.
            // The benefit declines smoothly with the share assigned. No fixed patch quotas.
            future = 35 * rank / 5.0 * patches / (patches + allocated);
            usage = weeklyNeed == 0 ? 0 : 25 * Math.min(1, weeklyNeed / Math.max(1, supply));
        }

        double total() {
            return stock + future + usage;
        }
    }

    static final class Plan {
        final Priority[] reasons = new Priority[N];
        final int[] count = new int[N], protectedCount = new int[N];
        final int[] firstPatch = new int[N];
        final double[] expected = new double[N];
        final Map<String, Long> shortages = new LinkedHashMap<>();
        final List<Integer> order = new ArrayList<>();
        int hint = -1, hintPatch, eligible;
    }

    // Plan one patch at a time. Never count planned herbs as items in the bank.
    static Plan plan(Stock s, Options o, int farming, double yield, int[] planted, int slots) {
        return plan(s, o, farming, yield, planted, slots, planted);
    }

    // Growing includes any crops planted this run. Only this run's allocations reduce
    // the long-term priority. Neither figure changes the physical stock or shortages.
    static Plan plan(
            Stock s,
            Options o,
            int farming,
            double yield,
            int[] planted,
            int slots,
            int[] growing) {
        double[] expected = new double[N];
        for (int i = 0; i < N; i++) expected[i] = growing[i] * yield;
        return planWithForecast(s, o, farming, yield, planted, slots, expected);
    }

    static Plan planWithForecast(
            Stock s,
            Options o,
            int farming,
            double yield,
            int[] planted,
            int slots,
            double[] expected) {
        Plan plan = new Plan();
        double[] supply = new double[N], weeklyNeed = new double[N], discount = new double[N];
        Map<String, Long> needed = new LinkedHashMap<>();
        Map<String, Double> projected = new HashMap<>();
        for (int i : ORDER) {
            if (o.importance[i] == 0) continue;
            Crop c = CROPS[i];
            plan.order.add(i);
            if (c.ingredient != 0) needed.merge(c.second, s.ot[i], Long::sum);
            plan.expected[i] = expected[i];
            if (c.ingredient != 0)
                projected.merge(c.second, s.ot[i] + plan.expected[i], Double::sum);
            supply[i] = s.equivalent(i) + plan.expected[i];
            weeklyNeed[i] = DoseHistory.DAYS * s.usage.demandPerDay(i) / (i == TORSTOL ? 4 : 3);
        }
        // Seedless herbs can provide a quiet hint, but never affect a plantable herb's score.
        plan.order.sort(Comparator.comparingDouble(i -> supply[i] / o.rank(i)));
        for (int i : plan.order) {
            Crop c = CROPS[i];
            if (c.ingredient != 0) {
                long missing = needed.get(c.second) - s.secondary[i];
                if (missing >= MIN_SHORTAGE) plan.shortages.put(c.second, missing);
                double total = projected.get(c.second);
                if (o.smart && total > s.secondary[i]) {
                    // Split a shared shortage in proportion to unbrewed stock. Leave two
                    // runs for future use, then taper only the stock score, by at most 20%.
                    double backlog =
                            (total - s.secondary[i]) * (s.ot[i] + plan.expected[i]) / total;
                    double runs = backlog / (Math.max(1, yield) * o.patches);
                    discount[i] = Math.min(0.20, Math.max(0, runs - 2) * 0.10);
                }
            }
            if (farming >= c.farm && s.seeds[i] > 0) plan.eligible++;
        }
        allocate(
                plan,
                s.seeds,
                o,
                farming,
                yield,
                planted,
                slots,
                supply.clone(),
                weeklyNeed,
                discount);
        protect(plan.count, plan.protectedCount, o);

        // Replay the exact same allocator, one missing seed at a time. A seed must
        // actually win a slot. Prefer the earliest slot, then rank, then supply order.
        int[] seeds = s.seeds.clone();
        for (int i : plan.order) {
            if (seeds[i] != 0 || farming < CROPS[i].farm) continue;
            Plan trial = new Plan();
            trial.order.addAll(plan.order);
            seeds[i] = 1;
            allocate(
                    trial,
                    seeds,
                    o,
                    farming,
                    yield,
                    planted,
                    slots,
                    supply.clone(),
                    weeklyNeed,
                    discount);
            seeds[i] = 0;
            int patch = trial.firstPatch[i];
            if (patch > 0
                    && (plan.hint < 0
                            || patch < plan.hintPatch
                            || (patch == plan.hintPatch && o.rank(i) > o.rank(plan.hint)))) {
                plan.hint = i;
                plan.hintPatch = patch;
            }
        }
        return plan;
    }

    private static void allocate(
            Plan plan,
            int[] seeds,
            Options o,
            int farming,
            double yield,
            int[] planted,
            int slots,
            double[] supply,
            double[] weeklyNeed,
            double[] discount) {
        for (int p = 0; p < slots; p++) {
            double lowest = Double.POSITIVE_INFINITY;
            for (int i : plan.order)
                if (farming >= CROPS[i].farm && plan.count[i] < seeds[i])
                    lowest = Math.min(lowest, supply[i]);
            if (!Double.isFinite(lowest)) break;
            int best = -1;
            Priority reason = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (int i : plan.order) {
                if (farming < CROPS[i].farm || plan.count[i] >= seeds[i]) continue;
                Priority candidate =
                        o.smart
                                ? new Priority(
                                        supply[i],
                                        lowest,
                                        yield,
                                        o.rank(i),
                                        weeklyNeed[i],
                                        planted[i] + plan.count[i],
                                        o.patches,
                                        discount[i])
                                : null;
                double score = o.smart ? candidate.total() : -supply[i] / o.rank(i);
                if (score > bestScore) {
                    best = i;
                    bestScore = score;
                    reason = candidate;
                }
            }
            if (best < 0) break;
            if (plan.count[best] == 0) {
                plan.firstPatch[best] = p + 1;
                plan.reasons[best] = reason;
            }
            plan.count[best]++;
            supply[best] += yield;
        }
    }

    static void protect(int[] counts, int[] safe, Options o) {
        int slots = o.safe;
        List<Integer> sorted = new ArrayList<>();
        for (int i : ORDER) if (counts[i] > 0) sorted.add(i);
        sorted.sort(
                Comparator.comparingInt((Integer i) -> o.smart ? o.rank(i) : o.importance[i])
                        .reversed()
                        .thenComparingInt(i -> -CROPS[i].farm));
        for (int i : sorted) {
            safe[i] = Math.min(slots, counts[i]);
            slots -= safe[i];
        }
    }
}
