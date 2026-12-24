package ironherb;

import static ironherb.Planner.*;

import static org.junit.Assert.*;

import org.junit.Test;

import java.awt.Component;
import java.util.*;

import javax.swing.*;

public class SmartTest {
    private static final long DAY = 22000;
    private final DoseHistory history = new DoseHistory();
    private final Options options = new Options();
    private final Map<Integer, Integer> items = new HashMap<>();

    private void drink(int i, int count, int offset) {
        int id = DoseHistory.ids(i)[0];
        for (int k = 0; k < count; k++) {
            history.drink(id);
            assertTrue(history.observe(Map.of(id, 1), Map.of(), false, DAY + offset));
        }
    }

    private Stock stock() {
        return new Stock(new HashMap<>(items), Map.of(), history.snapshot(DAY));
    }

    private Plan planNow(int limit) {
        return plan(stock(), options, 90, 8, new int[N], limit);
    }

    private void setup() {
        items.putAll(Map.of(5295, 20, 5300, 20, 2434, 125, 3024, 50));
        for (int i = -6; i <= 0; i++) {
            drink(RANARR, 100, i);
            drink(SNAP, 5, i);
        }
    }

    @Test
    public void fasterUseWinsAndChangesAfterAllocation() {
        setup();
        assertEquals(100, stock().usage.rate(RANARR), 0);
        assertEquals(5, stock().usage.rate(SNAP), 0);
        assertEquals(5, stock().readyDoses(RANARR) / stock().usage.rate(RANARR), 0);
        assertEquals(40, stock().readyDoses(SNAP) / stock().usage.rate(SNAP), 0);
        assertEquals(1, planNow(1).count[RANARR]);
        // Faster use still wins the first patch, but no longer takes the entire run.
        assertEquals(6, planNow(8).count[RANARR]);
        assertEquals(2, planNow(8).count[SNAP]);
        items.put(2434, 170);
        assertEquals(1, planNow(1).count[RANARR]);
        assertTrue(planNow(8).count[SNAP] > 0);
        items.put(2434, 125);
        options.smart = false;
        assertEquals(1, planNow(1).count[SNAP]);
        options.smart = true;
        options.weighted = false;
        assertEquals(1, planNow(1).count[RANARR]);
        items.put(99, 800);
        assertEquals(1, planNow(1).count[SNAP]);
    }

    @Test
    public void futureBrewsReceivePatchesBeforeHerbloreUnlock() throws Exception {
        items.putAll(Map.of(5296, 10, 5297, 10, 259, 100, 2998, 100));
        options.weighted = false;
        for (int d = -6; d <= 0; d++) drink(IRIT, 20, d);
        Plan p = plan(stock(), options, 76, 8, new int[N], 8);
        assertEquals(5, p.count[IRIT]);
        assertEquals(3, p.count[TOAD]);
        assertEquals(0, p.reasons[TOAD].usage, 0);
        assertEquals(35, p.reasons[TOAD].future, 0);
        assertEquals(28, p.reasons[IRIT].future, 0);
        assertEquals(0, new Brewing(stock(), options, 70).potions[TOAD]);
        SwingUtilities.invokeAndWait(
                () -> {
                    Advisor a = new Advisor(options, o -> {}, () -> {});
                    a.display(stock(), 76, 70, new Run(), 1, 1, false, false);
                    String tip = find(a, "Why Toadflax").getToolTipText();
                    assertTrue(tip.contains("Herblore 81"));
                    assertTrue(tip.contains("35.0/35"));
                });
        for (int d = -6; d <= 0; d++) drink(IRIT, 40, d);
        p = planNow(8);
        assertEquals(7, p.count[IRIT]);
        assertEquals(1, p.count[TOAD]);
        assertEquals(25, p.reasons[IRIT].usage, 0);
        items.put(2998, 500);
        items.put(259, 50);
        assertEquals(8, planNow(8).count[IRIT]);
        items.remove(5296);
        assertEquals(8, planNow(8).count[IRIT]);
    }

    @Test
    public void longTermDefaultsAndManualControl() {
        options.weighted = false;
        for (int i : new int[] {TOAD, SNAP, TORSTOL}) {
            items.clear();
            items.putAll(Map.of(CROPS[i].seed, 8, CROPS[IRIT].seed, 8));
            Plan p = planNow(8);
            assertEquals(1, p.firstPatch[i]);
            assertEquals(35, p.reasons[i].future, 0);
            assertEquals(0, p.reasons[i].usage, 0);
        }
        options.weighted = true;
        options.importance[TORSTOL] = 1;
        assertEquals(1, planNow(8).firstPatch[IRIT]);
        options.importance[TORSTOL] = 0;
        assertEquals(0, planNow(8).count[TORSTOL]);
        options.importance[TORSTOL] = 5;
        options.smart = false;
        options.weighted = false;
        items.put(269, 500);
        items.put(259, 499);
        assertEquals(1, planNow(1).count[IRIT]);
        assertNull(planNow(1).reasons[IRIT]);
    }

    @Test
    public void smartPointsStayBoundedEvenWithExtremeDemand() {
        Priority max = new Priority(0, 0, 8, 5, Double.MAX_VALUE, 0, 8);
        assertEquals(40, max.stock, 0);
        assertEquals(35, max.future, 0);
        assertEquals(25, max.usage, 0);
        assertEquals(100, max.total(), 0);
        Priority later = new Priority(16, 0, 8, 5, Double.MAX_VALUE, 2, 8);
        assertTrue(later.stock < max.stock && later.future < max.future);
        assertEquals(25, later.usage, 0);
    }

    @Test
    public void waitForEvidenceAndLimitSpike() {
        drink(RANARR, 100, 0);
        assertEquals(0, stock().usage.demandPerDay(RANARR), 0);
        drink(RANARR, 2, -1);
        assertEquals(51, stock().usage.rate(RANARR), 0);
        assertEquals(3, stock().usage.demandPerDay(RANARR), 0);
        drink(SNAP, 1, 0);
        drink(SNAP, 2, -1);
        assertEquals(0, stock().usage.rate(SNAP), 0);
        assertEquals(0, stock().usage.demandPerDay(SNAP), 0);
        assertTrue(history.visit(DAY - 5));
        assertFalse(history.visit(DAY - 5));
        DoseHistory h = DoseHistory.decode(history.encode(DAY), DAY);
        assertEquals(17, h.snapshot(DAY).rate(RANARR), 0);
        assertEquals(0, h.snapshot(DAY + 6).rate(RANARR), 0);
        assertEquals(0, h.snapshot(DAY + 7).totals[RANARR]);
        assertEquals(0, new DoseHistory().snapshot(DAY).rate(RANARR), 0);
    }

    @Test
    public void sharedInputsAndExactDoseTypes() {
        items.putAll(Map.of(12625, 3, 3016, 2, 12695, 4));
        for (int d = -1; d <= 0; d++) {
            drink(TORSTOL, 3, d);
            drink(KWUARM, 2, d);
            drink(N, 4, d);
            drink(AVANTOE, 3, d);
        }
        Stock s = stock();
        assertEquals(12, s.readyDoses(N));
        assertEquals(8, s.readyDoses(AVANTOE));
        assertEquals(20, s.dose[AVANTOE]);
        assertEquals(7, s.usage.demandPerDay(AVANTOE), 0);
        assertEquals(4, s.usage.rate(N), 0);
        assertEquals(3, s.usage.rate(AVANTOE), 0);
        assertEquals(5, s.usage.demandPerDay(KWUARM), 0);
        assertEquals(3, s.usage.demandPerDay(IRIT), 0);
        assertEquals(3, s.usage.demandPerDay(CADANTINE), 0);
        assertEquals(2, s.usage.rate(KWUARM), 0);
        assertEquals(0, s.usage.rate(IRIT), 0);
        assertEquals(0, s.readyDoses(IRIT));
    }

    @Test
    public void planIsLockedAndKeepsOldSettingsCompatible() {
        setup();
        Stock before = stock();
        Run run = new Run();
        Plan preview = plan(before, options, 90, run.estimate(90), new int[N], 8);
        items.put(5295, 19);
        run.plant(RANARR, before, stock(), options, 90, 500);
        assertArrayEquals(preview.count, run.goal);
        options.smart = false;
        options.tr = true;
        Run frozen = run.forDisplay(600);
        assertTrue(frozen.decision.options.smart);
        assertEquals(20, frozen.decision.stock.seeds[RANARR]);
        assertArrayEquals(preview.count, frozen.decision.plan.count);
        options.moveRow(0, 2);
        Options restored = Options.decode(options.encode());
        assertFalse(restored.smart);
        assertTrue(restored.tr);
        assertArrayEquals(options.stockRows(), restored.stockRows());
        assertTrue(Options.decode(options.legacy()).smart);
        assertEquals(2 * N + 4, options.legacy().split(",").length);
        run = Run.decode(run.encode(), 1000);
        run.plant(RANARR, stock(), stock(), restored, 90, 1100);
        assertArrayEquals(preview.count, run.goal);
        assertEquals(2, run.progress());
        assertTrue(run.expire(1100 + Run.TIMEOUT));
    }

    @Test
    public void eligibilityAndRankingAreIndependentOfRowOrder() {
        setup();
        items.put(5295, 2);
        assertEquals(2, planNow(8).count[RANARR]);
        assertEquals(6, planNow(8).count[SNAP]);
        options.moveRow(0, 6);
        assertEquals(2, planNow(8).count[RANARR]);
        options.importance[RANARR] = 0;
        assertEquals(8, planNow(8).count[SNAP]);
        options.importance[RANARR] = 5;
        items.remove(5295);
        assertEquals(8, planNow(8).count[SNAP]);
        assertEquals(0, Arrays.stream(plan(stock(), options, 31, 8, new int[N], 8).count).sum());
    }

    @Test
    public void materialsAndWaterAreSpentOnce() {
        items.putAll(
                Map.of(99, 3, 207, 5, 231, 7, 227, 2, 259, 7, 221, 20, 105, 10, 95, 12, 225, 15));
        options.importance[12] = 3;
        Brewing b = new Brewing(stock(), options, 90);
        assertEquals(5, b.potions[RANARR]);
        assertEquals(2, b.waterUsed);
        assertTrue(b.shortOfWater);
        assertEquals(0, b.potions[IRIT]);
        assertEquals(10, b.potions[KWUARM]);
        assertEquals(5, b.potions[12]);
        assertEquals(20, b.total);
        assertEquals(7L, (long) planNow(8).shortages.get("Limpwurt root"));
        assertEquals(0, new Brewing(stock(), options, 10).total);
    }

    @Test
    public void rawMaterialsAndCache() {
        items.putAll(
                Map.of(
                        3002, 20, 6693, 4, 5075, 10, 22798, 50, 2483, 5, 243, 5, 97, 3, 1973, 2, 93,
                        7, 237, 3));
        for (int i : RAW.keySet()) options.importance[i] = 1;
        Stores stores = new Stores();
        stores.bank = new HashMap<>();
        stores.bankAt = 1;
        items.forEach((id, q) -> Stores.add(stores.bank, id, q, false));
        Stores copy = new Stores();
        copy.restore(stores.encode(false), false);
        assertFalse(copy.bank.containsKey(22798));
        Brewing b = new Brewing(new Stock(copy.combined()), options, 81);
        assertEquals(14, b.potions[TOAD]);
        assertEquals(10, b.grind[TOAD]);
        assertEquals(5, b.grind[7]);
        assertEquals(2, b.grind[9]);
        assertEquals(3, b.grind[11]);
        assertEquals(6L, (long) planNow(8).shortages.get("Crushed nest"));
        assertEquals(0, new Brewing(stock(), options, 80).potions[TOAD]);
    }

    @Test
    public void combatUsesOnlyExistingComponentDoses() {
        items.putAll(Map.of(111, 6, 2436, 5, 2440, 7, 2442, 3, 167, 4, 107, 9, 239, 9));
        Brewing b = new Brewing(stock(), options, 90);
        assertEquals(4, b.potions[TORSTOL]);
        assertEquals(9, b.potions[CADANTINE]);
        assertEquals(0, new Brewing(stock(), options, 89).potions[TORSTOL]);
    }

    @Test
    public void randomizedSmartPlansAndBatchBudgets() {
        Random random = new Random(1313);
        for (int i = 0; i < DoseHistory.TYPES; i++) {
            drink(i, 1 + random.nextInt(50), -1);
            drink(i, 1 + random.nextInt(50), 0);
        }
        DoseHistory.Usage usage = history.snapshot(DAY);
        for (int trial = 0; trial < 5000; trial++) {
            Map<Integer, Integer> quantities = new HashMap<>();
            for (int id : Stores.TRACKED) quantities.put(id, random.nextInt(20));
            Stock s = new Stock(quantities, Map.of(), usage);
            int farm = random.nextInt(99) + 1, level = random.nextInt(99) + 1;
            options.patches = 1 + random.nextInt(10);
            options.weighted = random.nextBoolean();
            options.safe = random.nextInt(options.patches + 1);
            for (int i = 0; i < N; i++) options.importance[i] = random.nextInt(6);
            Plan p = plan(s, options, farm, 8, new int[N], options.patches);
            Brewing b = new Brewing(s, options, level);
            Map<Integer, Long> spent = new HashMap<>();
            long water = 0;
            int capacity = 0;
            for (int i = 0; i < N; i++) {
                Crop c = CROPS[i];
                boolean enabled = options.importance[i] > 0;
                if (enabled && farm >= c.farm) capacity += s.seeds[i];
                else assertEquals(0, p.count[i]);
                assertTrue(p.count[i] <= s.seeds[i]);
                if (p.count[i] > 0) {
                    Priority score = p.reasons[i];
                    assertTrue(score.stock >= 0 && score.stock <= 40);
                    assertTrue(score.future >= 0 && score.future <= 35);
                    assertTrue(score.usage >= 0 && score.usage <= 25);
                    assertTrue(score.total() <= 100);
                }
                assertTrue(p.protectedCount[i] <= p.count[i]);
                if (!enabled || level < c.level) assertEquals(0, b.potions[i]);
                if (i == TORSTOL) {
                    assertTrue(b.potions[i] <= s.combat);
                    continue;
                }
                assertTrue(b.potions[i] <= s.ot[i]);
                water += Math.max(0, b.potions[i] - quantities.get(c.unf));
                assertTrue(spent.merge(c.ingredient, b.potions[i], Long::sum) <= s.secondary[i]);
                assertTrue(b.grind[i] <= s.raw(i));
            }
            assertEquals(Math.min(options.patches, capacity), Arrays.stream(p.count).sum());
            assertTrue(water <= quantities.get(WATER));
            assertEquals(water, b.waterUsed);
        }
    }

    private static JComponent find(Advisor a, String name) {
        for (Component c : a.getComponents()) if (name.equals(c.getName())) return (JComponent) c;
        throw new AssertionError(name);
    }

    @Test
    public void compactSidebarBothLanguages() throws Exception {
        setup();
        items.putAll(Map.of(99, 3, 231, 3));
        SwingUtilities.invokeAndWait(
                () -> {
                    for (boolean tr : new boolean[] {false, true}) {
                        options.tr = tr;
                        Options[] saved = {options};
                        Advisor a = new Advisor(options, o -> saved[0] = o, () -> {});
                        a.display(stock(), 90, 90, new Run(), 1, 1, false, false);
                        String tip = find(a, "Why Ranarr").getToolTipText();
                        assertTrue(
                                tip.contains("Smart ·")
                                        && tip.contains("/40")
                                        && tip.contains("/35")
                                        && tip.contains("/25"));
                        a.select(1);
                        ((JButton) find(a, "Dose history")).doClick(0);
                        ((JButton) find(a, "Ready to brew")).doClick(0);
                        for (Component c : a.getComponents()) {
                            assertTrue(c.getX() >= 0 && c.getX() + c.getWidth() <= Advisor.W);
                            assertTrue(c.getY() + c.getHeight() <= a.getPreferredSize().height);
                        }
                        assertTrue(
                                Arrays.stream(a.getComponents())
                                        .anyMatch(
                                                c ->
                                                        c instanceof JLabel
                                                                && "+3 (3)"
                                                                        .equals(
                                                                                ((JLabel) c)
                                                                                        .getText())));
                        a.select(2);
                        ((JButton) find(a, "Smart priority")).doClick(0);
                        assertFalse(saved[0].smart);
                        a.select(0);
                        assertFalse(find(a, "Why Snapdragon").getToolTipText().contains("Smart ·"));
                    }
                });
    }
}
