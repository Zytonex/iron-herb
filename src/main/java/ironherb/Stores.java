package ironherb;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class Stores {
    static final Set<Integer> SEEDS = new HashSet<>();
    static final Set<Integer> TRACKED = new HashSet<>();
    static {
        for (Planner.Crop c : Planner.CROPS) {
            SEEDS.add(c.seed);
            TRACKED.addAll(Set.of(c.seed, c.grimy, c.clean, c.unf, c.ingredient));
            for (int id : c.ids) TRACKED.add(id);
        }
    }

    Map<Integer,Integer> bank, vault, box;
    Map<Integer,Integer> pack = Map.of();
    boolean cachedVault, uncertainBox;

    static int sum(int a, int b) {
        return (int)Math.min(Integer.MAX_VALUE, (long)a + b);
    }

    static void add(Map<Integer,Integer> to, int id, int n, boolean seedsOnly) {
        if (n > 0 && (seedsOnly ? SEEDS : TRACKED).contains(id))
            to.merge(id, n, Stores::sum);
    }

    Map<Integer,Integer> combined() {
        if (bank == null) return null;
        Map<Integer,Integer> out = new HashMap<>(bank);
        pack.forEach((id,n) -> add(out,id,n,false));
        if (vault != null) vault.forEach((id,n) -> add(out,id,n,true));
        if (box != null && !uncertainBox) box.forEach((id,n) -> add(out,id,n,true));
        return out;
    }

    void replacePack(Map<Integer,Integer> next) {
        if (box != null && !box.isEmpty()) {
            for (int seed : box.keySet()) {
                if (next.getOrDefault(seed,0) > pack.getOrDefault(seed,0)) uncertainBox = true;
            }
        }
        pack = next;
    }

    String saveVault() {
        StringBuilder data = new StringBuilder("v1");
        for (Planner.Crop c : Planner.CROPS)
            data.append(',').append(vault.getOrDefault(c.seed,0));
        return data.toString();
    }

    void restoreVault(String data) {
        if (data == null || data.length() > 200) return;
        String[] parts = data.split(",", -1);
        if (parts.length != Planner.CROPS.length + 1 || !"v1".equals(parts[0])) return;
        Map<Integer,Integer> next = new HashMap<>();
        try {
            for (int i=0; i<Planner.CROPS.length; i++) {
                int n = Integer.parseInt(parts[i+1]);
                if (n < 0) return;
                add(next, Planner.CROPS[i].seed, n, true);
            }
        } catch (NumberFormatException badData) {
            return;
        }
        vault = next;
        cachedVault = true;
    }
}
