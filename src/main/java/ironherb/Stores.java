package ironherb;

import static ironherb.Planner.*;

import java.util.*;

final class Stores {
    static final Set<Integer> TRACKED = new HashSet<>(), SEEDS = new HashSet<>();

    static {
        for (Crop c : CROPS) {
            SEEDS.add(c.seed);
            TRACKED.addAll(Arrays.asList(c.seed, c.grimy, c.clean, c.unf, c.ingredient));
            for (int id : c.ids) TRACKED.add(id);
        }
        TRACKED.remove(0);
        TRACKED.add(WATER);
        TRACKED.addAll(RAW.values());
        for (int id : STAMINA) TRACKED.add(id);
        // Limpwurt, snape grass and whiteberry seeds.
        TRACKED.addAll(Arrays.asList(5100, 22879, 5105));
        SEEDS.addAll(Arrays.asList(5100, 22879, 5105));
    }

    static int sum(int a, int b) {
        return (int) Math.min(Integer.MAX_VALUE, (long) a + b);
    }

    static void add(Map<Integer, Integer> m, int id, int n, boolean seeds) {
        if (n > 0 && (seeds ? SEEDS : TRACKED).contains(id)) m.merge(id, n, Stores::sum);
    }

    Map<Integer, Integer> bank, vault, pack = Map.of();
    long bankAt, vaultAt;
    boolean bankSeen, vaultSeen;

    Map<Integer, Integer> combined() {
        if (bank == null) return null;
        Map<Integer, Integer> out = new HashMap<>(bank);
        pack.forEach((id, n) -> add(out, id, n, false));
        if (vault != null) vault.forEach((id, n) -> add(out, id, n, true));
        return out;
    }

    String encode(boolean seeds) {
        Map<Integer, Integer> src = seeds ? vault : bank;
        StringBuilder data = new StringBuilder(Long.toString(seeds ? vaultAt : bankAt));
        src.forEach((id, n) -> data.append(',').append(id).append('=').append(n));
        return data.toString();
    }

    void restore(String value, boolean seeds) {
        if (value == null || value.length() > 4096) return;
        try {
            String[] chunks = value.split(",");
            long when = Long.parseLong(chunks[0]);
            if (when <= 0) return;
            Map<Integer, Integer> out = new HashMap<>();
            for (int i = 1; i < chunks.length; i++) {
                String[] kv = chunks[i].split("=");
                if (kv.length != 2) return;
                add(out, Integer.parseInt(kv[0]), Integer.parseInt(kv[1]), seeds);
            }
            if (seeds) {
                vault = out;
                vaultAt = when;
            } else {
                bank = out;
                bankAt = when;
            }
        } catch (IllegalArgumentException | IndexOutOfBoundsException ignored) {
        }
    }

    void migrate(String value) {
        if (vault != null || value == null || !value.startsWith("v1,") || value.length() > 200)
            return;
        String[] chunks = value.split(",");
        if (chunks.length != 14) return;
        try {
            Map<Integer, Integer> next = new HashMap<>();
            for (int i = 1; i < 14; i++)
                add(next, CROPS[i - 1].seed, Integer.parseInt(chunks[i]), true);
            vault = next;
        } catch (NumberFormatException ignored) {
        }
    }
}
