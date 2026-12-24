package ironherb;

import static ironherb.Planner.*;

import java.util.*;

// Only confirmed plantings. A varbit can be shared by several unrelated patches.
final class Fields {
    static final long MAX_AGE = 24L * 60 * 60 * 1000;
    private final Map<Integer, CropInGround> patches = new TreeMap<>();

    private static final class CropInGround {
        final int herb, picked;
        final long at;

        CropInGround(int herb, long at, int picked) {
            this.herb = herb;
            this.at = at;
            this.picked = picked;
        }

        boolean expired(long now) {
            return at > now || now - at >= MAX_AGE;
        }
    }

    void plant(int patch, int herb, long now) {
        if (patch >= 0) patches.put(patch, new CropInGround(herb, now, 0));
    }

    void clear(int patch) {
        patches.remove(patch);
    }

    int picked(int patch, int herb) {
        CropInGround crop = patches.get(patch);
        return crop != null && crop.herb == herb ? crop.picked : 0;
    }

    boolean expire(long now) {
        return patches.values().removeIf(c -> c.expired(now));
    }

    // Wait for the patch to refresh on arrival and after an XP-first confirmation.
    boolean observe(int patch, int state, int previous, int gain, long now) {
        CropInGround crop = patches.get(patch);
        if (crop == null || state < 0) return false;
        if (gain > 0 && Observer.mature(previous) == crop.herb) {
            if (Observer.mature(state) == crop.herb) {
                patches.put(
                        patch,
                        new CropInGround(crop.herb, crop.at, Math.min(61, crop.picked + gain)));
            } else clear(patch);
            return true;
        }
        if (now - crop.at <= 5000) return false;
        if (Observer.empty(state) || Observer.dead(state)) {
            if (Observer.healthyCrop(previous) != crop.herb && previous != state) return false;
        } else {
            int other = Observer.healthyCrop(state);
            if (previous != state
                    || (!Observer.otherCrop(state) && (other < 0 || other == crop.herb)))
                return false;
        }
        clear(patch);
        return true;
    }

    // Remove only herbs already picked from each patch. A large yield on one patch
    // must never consume the expected yield of another patch of the same herb.
    double[] expected(double perPatch, int[] done) {
        double[] remaining = new double[N];
        int[] known = new int[N];
        for (CropInGround crop : patches.values()) {
            remaining[crop.herb] += Math.max(0, perPatch - crop.picked);
            known[crop.herb]++;
        }
        // Legacy locked runs may have no stored patch identity.
        for (int i = 0; i < N; i++) remaining[i] += Math.max(0, done[i] - known[i]) * perPatch;
        return remaining;
    }

    int[] counts() {
        int[] result = new int[N];
        for (CropInGround crop : patches.values()) result[crop.herb]++;
        return result;
    }

    Fields copy() {
        Fields copy = new Fields();
        copy.patches.putAll(patches);
        return copy;
    }

    String encode() {
        StringJoiner out = new StringJoiner(",");
        patches.forEach(
                (patch, crop) ->
                        out.add(
                                patch
                                        + ":"
                                        + crop.herb
                                        + ":"
                                        + crop.at
                                        + (crop.picked == 0 ? "" : ":" + crop.picked)));
        return out.toString();
    }

    static Fields decode(String text, long now) {
        Fields fields = new Fields();
        if (text == null || text.isEmpty() || text.length() > 400) return fields;
        for (String entry : text.split(",")) {
            String[] parts = entry.split(":");
            if (parts.length != 3 && parts.length != 4) continue;
            try {
                int patch = Integer.parseInt(parts[0]);
                int herb = Integer.parseInt(parts[1]);
                long at = Long.parseLong(parts[2]);
                int picked = parts.length == 4 ? Integer.parseInt(parts[3]) : 0;
                if (patch >= 0
                        && Observer.patch(patch) == patch
                        && herb >= 0
                        && herb < N
                        && picked >= 0
                        && picked <= 61
                        && at >= 0
                        && at <= now
                        && now - at < MAX_AGE) {
                    fields.patches.put(patch, new CropInGround(herb, at, picked));
                }
            } catch (NumberFormatException ignored) {
                // Keep the other patches if a single entry is corrupt.
            }
        }
        return fields;
    }
}
