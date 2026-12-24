package ironherb;

import static ironherb.Planner.*;

import static org.junit.Assert.*;

import org.junit.Test;

import java.awt.Component;
import java.util.Arrays;
import java.util.Map;

import javax.swing.*;

public class DoseHistoryTest {
    private static final long TODAY = 21000;
    private static final Map<Integer, Integer> FULL = Map.of(2434, 1), THREE = Map.of(139, 1);

    @Test
    public void allDosesAndFinalSip() {
        DoseHistory usage = new DoseHistory();
        for (int i = 0; i < DoseHistory.TYPES; i++) {
            int[] ids = DoseHistory.ids(i);
            for (int d = 3; d >= 0; d--) {
                Map<Integer, Integer> before = Map.of(ids[d], 2);
                Map<Integer, Integer> after =
                        d == 0 ? Map.of(ids[0], 1) : Map.of(ids[d], 1, ids[d - 1], 1);
                usage.drink(ids[d]);
                assertTrue(usage.observe(before, after, false, TODAY));
                assertFalse(usage.observe(before, after, false, TODAY));
            }
            assertEquals(4, usage.totals(TODAY)[i]);
        }
        assertEquals(60, Arrays.stream(usage.totals(TODAY)).sum());
    }

    @Test
    public void noTransfersOrDecanting() {
        DoseHistory usage = new DoseHistory();
        assertFalse(usage.observe(FULL, THREE, false, TODAY));
        usage.drink(2434);
        assertFalse(usage.observe(FULL, THREE, true, TODAY));
        assertFalse(usage.observe(FULL, THREE, false, TODAY));
        usage.drink(2434);
        assertFalse(usage.observe(FULL, Map.of(141, 2), false, TODAY));
        usage.drink(2434);
        assertFalse(usage.observe(FULL, Map.of(), false, TODAY));
        usage.drink(2434);
        assertFalse(usage.observe(FULL, Map.of(143, 3), false, TODAY));
        usage.drink(3024);
        assertFalse(usage.observe(FULL, THREE, false, TODAY));
        usage.drink(-1);
        assertFalse(usage.observe(FULL, THREE, false, TODAY));
        assertEquals(0, Arrays.stream(usage.totals(TODAY)).sum());
    }

    @Test
    public void failedAndDelayedDrinks() {
        DoseHistory history = new DoseHistory();
        history.drink(2434);
        assertFalse(history.observe(FULL, FULL, false, TODAY));
        assertTrue(history.observe(FULL, THREE, false, TODAY));
        history.drink(2434);
        for (int i = 0; i < 2; i++) assertFalse(history.observe(FULL, FULL, false, TODAY));
        assertFalse(history.observe(FULL, THREE, false, TODAY));
        assertEquals(1, history.totals(TODAY)[RANARR]);
    }

    @Test
    public void expiryAndReload() {
        DoseHistory history = new DoseHistory();
        for (long day = TODAY - 8; day <= TODAY; day++) {
            history.drink(2434);
            assertTrue(history.observe(FULL, THREE, false, day));
        }
        history.drink(2434);
        DoseHistory restored = DoseHistory.decode(history.encode(TODAY), TODAY);
        assertFalse(restored.observe(FULL, THREE, false, TODAY));
        assertEquals(7, restored.totals(TODAY)[RANARR]);
        assertEquals(1, restored.totals(TODAY + 6)[RANARR]);
        assertEquals(0, restored.totals(TODAY + 7)[RANARR]);
        for (String text :
                new String[] {
                    null,
                    "",
                    "2",
                    "1;21000,1",
                    "1;bad",
                    history.encode(TODAY).replace(",1,", ",-1,")
                })
            assertEquals(0, Arrays.stream(DoseHistory.decode(text, TODAY).totals(TODAY)).sum());
    }

    @Test
    public void withdrawalRemovesNoteAndPreservesPlan() {
        Stores stores = new Stores();
        stores.bank = Map.of(5296, 5);
        stores.vault = Map.of(5296, 2);
        Stock first = new Stock(stores.combined(), stores.vault);
        assertEquals(1, first.neededFromVault(TOAD, 6));
        assertEquals(0, first.neededFromVault(TOAD, 5));
        stores.vault = Map.of(5296, 1);
        stores.pack = Map.of(5296, 1);
        Stock second = new Stock(stores.combined(), stores.vault);
        assertEquals(0, second.neededFromVault(TOAD, 6));
        assertArrayEquals(first.seeds, second.seeds);
        assertArrayEquals(
                plan(first, new Options(), 76, 8, new int[N], 6).count,
                plan(second, new Options(), 76, 8, new int[N], 6).count);
    }

    private static boolean has(Advisor a, String s) {
        for (Component c : a.getComponents())
            if (c instanceof JLabel && s.equals(((JLabel) c).getText())) return true;
        return false;
    }

    @Test
    public void onlyStockShowsDoseHistory() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    for (boolean tr : new boolean[] {false, true}) {
                        Options o = new Options();
                        o.tr = tr;
                        o.patches = 6;
                        Advisor a = new Advisor(o, opts -> {}, () -> {});
                        DoseHistory history = new DoseHistory();
                        history.drink(2434);
                        assertTrue(history.observe(FULL, THREE, false, TODAY));
                        Stock s =
                                new Stock(
                                        Map.of(5296, 7), Map.of(5296, 2), history.snapshot(TODAY));
                        a.display(s, 76, 66, new Run(), 0, 0, false, false);
                        String hint = tr ? "Seed Vault’tan 1 al" : "Take 1 from Seed Vault";
                        assertTrue(has(a, hint));
                        assertFalse(has(a, "Prayer potion"));
                        a.select(1);
                        assertFalse(has(a, "Prayer potion"));
                        for (Component c : a.getComponents())
                            if ("Dose history".equals(c.getName())) ((JButton) c).doClick(0);
                        assertTrue(has(a, "Prayer potion"));
                        a.display(
                                new Stock(s.counts, Map.of(5296, 2)),
                                76,
                                66,
                                new Run(),
                                0,
                                0,
                                false,
                                false);
                        assertFalse(has(a, "Prayer potion"));
                        a.select(0);
                        a.display(
                                new Stock(Map.of(5296, 7)), 76, 66, new Run(), 0, 0, false, false);
                        assertFalse(has(a, hint));
                    }
                });
    }
}
