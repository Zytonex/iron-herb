package ironherb;

import static ironherb.Planner.*;

import static org.junit.Assert.*;

import org.junit.Test;

import java.awt.Component;
import java.util.Map;

import javax.swing.*;

public class HarvestTest {
    private static final int A = 11062, B = 6192, RIPE = 38;
    private final Options options = new Options();
    private final Run run = new Run();
    private Observer watcher = new Observer();
    private long now = 5000000;
    private Stock stock;

    private void tick(int stage, int seeds, int inventory, int bank) {
        Map<Integer, Integer> pack = Map.of(5295, seeds, 207, inventory);
        Stock next = new Stock(Map.of(5295, seeds, 207, inventory + bank, 5300, 5, 3000, 5));
        now += 600;
        watcher.observe(A, stage, pack, stock, next, options, 90, now, run, 1000);
        stock = next;
    }

    private void ripe() {
        options.patches = 1;
        run.fields.plant(A, RANARR, now - 100000);
        tick(RIPE, 5, 0, 0);
    }

    private double projected() {
        return stock.ot[RANARR] + run.preview(stock, options, 90).expected[RANARR];
    }

    @Test
    public void firstPickKeepsRemainderAndPlanStable() {
        ripe();
        double before = projected();
        assertEquals(1, run.preview(stock, options, 90).count[SNAP]);
        for (int i = 1; i <= 7; i++) {
            tick(RIPE, 5, i, 0);
            assertEquals(before, projected(), 0.00001);
            assertEquals(1, run.preview(stock, options, 90).count[SNAP]);
        }
        tick(3, 5, 8, 0);
        assertEquals(8, projected(), 0);
        assertEquals(1, run.harvested);
        assertEquals(8, run.herbs);
    }

    @Test
    public void pickingMoreThanExpectedDoesNotReduceAnotherField() {
        ripe();
        run.fields.plant(B, RANARR, now - 100000);
        for (int i = 1; i <= 12; i++) tick(RIPE, 5, i, 0);
        assertEquals(run.estimate(90) + 12, projected(), 0.00001);
        tick(3, 5, 13, 0);
        assertEquals(run.estimate(90) + 13, projected(), 0.00001);
    }

    @Test
    public void inventoryTransfersByThePatchAreNotHarvests() {
        run.fields.plant(A, RANARR, now - 100000);
        tick(RIPE, 5, 0, 8);
        double before = projected();
        tick(RIPE, 5, 2, 6);
        tick(RIPE, 5, 4, 4);
        assertEquals(before, projected(), 0.00001);
        tick(3, 5, 4, 4);
        assertEquals(0, run.herbs);
        assertEquals(0, run.harvested);
    }

    @Test
    public void partialHarvestSurvivesHopWithoutMovingTheAverage() {
        ripe();
        double before = projected();
        tick(RIPE, 5, 2, 0);
        tick(37, 5, 4, 0);
        run.fields = Fields.decode(run.fields.encode(), now);
        watcher = new Observer();
        tick(37, 5, 4, 0);
        assertEquals(before, projected(), 0.00001);
        tick(36, 5, 6, 0);
        tick(3, 5, 8, 0);
        assertEquals(8, run.herbs);
        assertEquals(1, run.harvested);
    }

    @Test
    public void immediateReplantDoesNotCarryOldCropIntoLock() {
        ripe();
        options.patches = 3;
        tick(START[RANARR], 4, 0, 0);
        assertTrue(run.active());
        assertEquals(0, run.decision.plan.expected[RANARR], 0);
        assertEquals(1, run.fields.counts()[RANARR]);
    }

    @Test
    public void staleFieldClearsWhenPatchIsNowEmptyOrHoldsAnotherCrop() {
        for (int v : new int[] {60, 66, 176, 191, 193, 203, 204, 219, 221, 255}) {
            watcher = new Observer();
            run.fields.plant(A, RANARR, now - 100000);
            tick(v, 5, 0, 0);
            tick(v, 5, 0, 0);
            assertEquals("patch state " + v, 0, run.fields.counts()[RANARR]);
        }
    }

    @Test
    public void reEnablingDwarfWeedUsesItsDefaultWeightAfterReload() throws Exception {
        options.importance[DWARF] = 0;
        options.weighted = true;
        SwingUtilities.invokeAndWait(
                () -> {
                    Options[] saved = {options};
                    Advisor panel = new Advisor(options, change -> saved[0] = change, () -> {});
                    panel.select(2);
                    for (Component c : panel.getComponents()) {
                        if ("Dwarf weed".equals(c.getName())) ((JButton) c).doClick(0);
                    }
                    assertEquals(CROPS[DWARF].weight, saved[0].rank(DWARF));
                });
    }
}
