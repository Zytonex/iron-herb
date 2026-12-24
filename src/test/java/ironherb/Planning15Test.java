package ironherb;

import static ironherb.Planner.*;

import static org.junit.Assert.*;

import org.junit.Test;

import java.awt.Component;
import java.util.*;

import javax.swing.*;

public class Planning15Test {
    private final Options options = new Options();
    private final Observer watcher = new Observer();
    private final Run run = new Run();
    private long now = 100000;
    private Stock stock;
    private int xp = 1000;

    private void tick(int region, int state, int seeds, int herbs) {
        now += 600;
        Map<Integer, Integer> pack = Map.of(CROPS[RANARR].seed, seeds, CROPS[RANARR].grimy, herbs);
        Stock next = new Stock(pack);
        watcher.observe(region, state, pack, stock, next, options, 90, now, run, xp);
        stock = next;
    }

    private void only(int... herbs) {
        Arrays.fill(options.importance, 0);
        for (int i : herbs) options.importance[i] = 4;
    }

    @Test
    public void confirmedCropsOutliveTheLockAndAreRemovedOnHarvestOrDeath() {
        tick(11061, 3, 9, 0);
        tick(11318, START[RANARR], 8, 0);
        assertEquals(1, run.fields.counts()[RANARR]);
        tick(6192, 3, 8, 0); // separate patch sharing the varbit
        xp += 27;
        tick(6192, 3, 7, 0);
        tick(6192, 3, 7, 0);
        tick(6192, START[RANARR], 7, 0);
        assertEquals(2, run.fields.counts()[RANARR]);
        assertEquals(2, run.progress());
        Run view = run.forDisplay(now);
        now += Run.TIMEOUT;
        tick(-1, -1, 7, 0);
        assertFalse(run.active());
        assertEquals(2, run.fields.counts()[RANARR]);
        tick(11317, START[RANARR] + 5, 7, 0);
        tick(11062, START[RANARR] + 5, 7, 1);
        assertEquals(2, run.fields.counts()[RANARR]);
        assertEquals(1, run.fields.picked(11062, RANARR));
        tick(11062, 3, 7, 2);
        assertEquals(1, run.fields.counts()[RANARR]);
        tick(6447, 170, 7, 2);
        tick(6447, 170, 7, 2);
        assertEquals(0, run.fields.counts()[RANARR]);
        assertEquals(2, view.fields.counts()[RANARR]);
    }

    @Test
    public void noPhantomPlantFromWalkingPastOrLosingASeed() {
        tick(10548, START[RANARR], 8, 0);
        tick(10548, 3, 8, 0);
        tick(10548, 3, 7, 0);
        tick(6192, START[RANARR], 7, 0);
        assertEquals(0, run.fields.counts()[RANARR]);
        tick(6192, 3, 7, 0);
        tick(6192, START[RANARR], 6, 0);
        run.reset();
        now += 6000;
        tick(-1, -1, 6, 0);
        tick(6192, 3, 6, 0); // first frame on arrival can still show an old varbit
        assertEquals(1, run.fields.counts()[RANARR]);
        tick(6192, 3, 6, 0);
        assertEquals(0, run.fields.counts()[RANARR]);
    }

    @Test
    public void profileSnapshotIsBoundedAndReplantingReplacesOldCrop() {
        run.fields.plant(10548, RANARR, now);
        run.fields.plant(10548, CADANTINE, now + 1);
        run.fields.plant(11321, CADANTINE, now + 1);
        run.fields.plant(11325, IRIT, now + 1);
        String data = run.fields.encode();
        Fields restored =
                Fields.decode(data + ",x,foo:y:z,1:2:3,11062:99:2,4922:2:9999999", now + 2);
        assertEquals(data, restored.encode());
        assertEquals(0, restored.counts()[RANARR]);
        assertEquals(2, restored.counts()[CADANTINE]);
        assertEquals(1, restored.counts()[IRIT]);
        assertTrue(Fields.decode(null, now).encode().isEmpty());
        assertTrue(Fields.decode(data, now + 1 + Fields.MAX_AGE).encode().isEmpty());
        assertTrue(restored.expire(now + 1 + Fields.MAX_AGE));
        assertTrue(restored.encode().isEmpty());
    }

    @Test
    public void onePatchCanMoveWithoutInventingAnyItems() {
        only(RANARR, SNAP);
        options.patches = 1;
        Stock s = new Stock(Map.of(5295, 3, 5300, 3, 227, 50, 231, 50));
        assertEquals(1, run.preview(s, options, 90).count[RANARR]);
        run.plant(RANARR, s, new Stock(Map.of(5295, 2, 5300, 3)), options, 90, now, 10548);
        assertFalse(run.active());
        Plan p = run.preview(s, options, 90);
        assertEquals(1, p.count[SNAP]);
        assertEquals(run.estimate(90), p.expected[RANARR], 0);
        assertEquals(0, s.equivalent(RANARR), 0);
        assertEquals(0, new Brewing(s, options, 90).potions[RANARR]);
        assertTrue(p.shortages.isEmpty());
        assertTrue(run.preview(new Stock(Map.of(5295, 3)), options, 90).shortages.isEmpty());
    }

    @Test
    public void offPlanReallocationCountsEachFieldOnce() {
        only(RANARR, SNAP);
        options.patches = 3;
        run.fields.plant(10548, RANARR, now);
        Stock before = new Stock(Map.of(5295, 5, 5300, 5, 257, 500));
        Stock after = new Stock(Map.of(5295, 4, 5300, 5, 257, 500));
        assertEquals(0, run.preview(before, options, 90).count[RANARR]);
        run.plant(RANARR, before, after, options, 90, now, 6192);
        assertEquals(2 * run.estimate(90), run.decision.plan.expected[RANARR], 0);
        assertEquals(1, run.done[RANARR]);
        assertEquals(2, run.goal[SNAP]);
    }

    private Plan batch(int herb, int amount, int secondary, int growing) {
        only(herb);
        Crop c = CROPS[herb];
        Stock s = new Stock(Map.of(c.seed, 8, c.unf, amount, c.ingredient, secondary));
        int[] plants = new int[N];
        plants[herb] = growing;
        return plan(s, options, 90, 8, new int[N], 8, plants);
    }

    @Test
    public void secondaryOnlyTapersStockAfterTwoRunsAndNeverBlocksPlanting() {
        assertEquals(0, batch(DWARF, 128, 0, 0).reasons[DWARF].reduction, 0);
        Plan mid = batch(DWARF, 192, 0, 0);
        assertEquals(4, mid.reasons[DWARF].reduction, 0.00001);
        assertEquals(28, mid.reasons[DWARF].future, 0);
        assertEquals(8, batch(DWARF, 9999, 0, 0).reasons[DWARF].reduction, 0);
        assertEquals(8, batch(DWARF, 9999, 0, 0).count[DWARF]);
        assertEquals(0, batch(DWARF, 256, 256, 0).reasons[DWARF].reduction, 0);
        Plan projected = batch(DWARF, 128, 0, 8);
        assertEquals(mid.reasons[DWARF].total(), projected.reasons[DWARF].total(), 0);
        assertEquals(128L, (long) projected.shortages.get(CROPS[DWARF].second));
        assertEquals(0, batch(TORSTOL, 900, 0, 0).reasons[TORSTOL].reduction, 0);
    }

    @Test
    public void preparedAndRawSuppliesAndSharedIngredientsAreCountedOnce() {
        only(TOAD);
        Stock nests = new Stock(Map.of(5296, 8, 2998, 300, 6693, 100, 5075, 200));
        Plan p = plan(nests, options, 90, 8, new int[N], 8);
        assertEquals(0, p.reasons[TOAD].reduction, 0);
        only(KWUARM, 12);
        Stock roots = new Stock(Map.of(5299, 8, 5293, 8, 263, 256, 253, 256, 225, 128));
        p = plan(roots, options, 90, 8, new int[N], 8);
        assertEquals(384L, (long) p.shortages.get("Limpwurt root"));
        assertEquals(4, p.reasons[KWUARM].reduction, 0.00001);
        assertEquals(4, p.reasons[12].reduction, 0.00001);
    }

    @Test
    public void aShortageCanChangeTheWinnerWhileClassicModeIsUnaffected() {
        only(IRIT, DWARF);
        options.patches = 1;
        Stock noWine = new Stock(Map.of(5297, 8, 5303, 8, 259, 42, 267, 40, 221, 42));
        Stock wine = new Stock(Map.of(5297, 8, 5303, 8, 259, 42, 267, 40, 221, 42, 245, 40));
        assertEquals(1, run.preview(noWine, options, 90).count[IRIT]);
        assertEquals(1, run.preview(wine, options, 90).count[DWARF]);
        options.smart = false;
        assertArrayEquals(
                run.preview(noWine, options, 90).count, run.preview(wine, options, 90).count);
    }

    @Test
    public void hintsRequireAnActualNewAllocationAndRespectLevelsAndSettings() {
        only(IRIT, DWARF);
        options.patches = 2;
        Stock full = new Stock(Map.of(5297, 2, 267, 5000));
        assertEquals(-1, run.preview(full, options, 90).hint);
        Stock one = new Stock(Map.of(5297, 1, 267, 5000));
        Plan p = run.preview(one, options, 90);
        assertEquals(DWARF, p.hint);
        assertEquals(2, p.hintPatch);
        assertEquals(0, p.count[DWARF]);
        assertEquals(0, one.seeds[DWARF]);
        assertEquals(-1, run.preview(one, options, 78).hint);
        only(IRIT);
        assertEquals(-1, run.preview(one, options, 90).hint);
    }

    @Test
    public void randomHintsMatchAnIndependentReplayWithOneActualSeed() {
        Random random = new Random(150);
        for (int test = 0; test < 1000; test++) {
            int level = random.nextInt(99) + 1;
            options.smart = random.nextBoolean();
            options.weighted = random.nextBoolean();
            options.patches = random.nextInt(10) + 1;
            Map<Integer, Integer> items = new HashMap<>();
            for (int i : ORDER) {
                options.importance[i] = random.nextInt(6);
                items.put(CROPS[i].seed, random.nextInt(3));
                items.put(CROPS[i].grimy, random.nextInt(800));
            }
            Plan p = run.preview(new Stock(items), options, level);
            int earliest = Integer.MAX_VALUE;
            for (int i : ORDER) {
                if (options.importance[i] == 0
                        || level < CROPS[i].farm
                        || items.get(CROPS[i].seed) > 0) continue;
                Map<Integer, Integer> more = new HashMap<>(items);
                more.put(CROPS[i].seed, 1);
                Plan trial = run.preview(new Stock(more), options, level);
                if (trial.count[i] > 0) earliest = Math.min(earliest, trial.firstPatch[i]);
                if (i == p.hint) {
                    assertEquals(1, trial.count[i]);
                    assertEquals(trial.firstPatch[i], p.hintPatch);
                }
            }
            assertEquals(earliest == Integer.MAX_VALUE, p.hint < 0);
            if (p.hint >= 0) {
                assertEquals(earliest, p.hintPatch);
                assertEquals(0, (int) items.get(CROPS[p.hint].seed));
                assertTrue(options.importance[p.hint] > 0 && level >= CROPS[p.hint].farm);
            }
        }
    }

    @Test
    public void tooltipExplainsEstimatedSupplyAndSecondaryWithoutExtraRows() throws Exception {
        only(IRIT, DWARF);
        run.fields.plant(10548, IRIT, now);
        Stock s = new Stock(Map.of(5297, 5, 259, 450));
        SwingUtilities.invokeAndWait(
                () -> {
                    for (boolean tr : new boolean[] {true, false}) {
                        options.tr = tr;
                        Advisor a = new Advisor(options, v -> {}, () -> {});
                        a.display(s, 90, 80, run, now, now, false, false);
                        int matches = 0, notes = 0;
                        for (Component c : a.getComponents())
                            if (c instanceof JLabel) {
                                JLabel l = (JLabel) c;
                                if ("Why Irit".equals(l.getName())) {
                                    assertTrue(
                                            l.getToolTipText().contains(tr ? "Ekili" : "Growing"));
                                    assertTrue(l.getToolTipText().contains("Eye of newt"));
                                    matches++;
                                }
                                if (l.getText() != null && l.getText().contains("Dwarf weed")) {
                                    assertTrue(
                                            l.getToolTipText()
                                                    .contains(tr ? "Bir tohum" : "With one seed"));
                                    notes++;
                                }
                            }
                        assertEquals(1, matches);
                        assertEquals(1, notes);
                    }
                });
    }
}
