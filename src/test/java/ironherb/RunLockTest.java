package ironherb;

import static ironherb.Planner.*;

import static org.junit.Assert.*;

import org.junit.Test;

import java.awt.Component;
import java.util.Map;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

public class RunLockTest {
    private static final int A = 14391, B = 6192;
    private final Options options = new Options();
    private final Observer observer = new Observer();
    private Run run = new Run();
    private Stock stock;
    private long now = 10000;
    private int xp = 1000000;

    private void tick(int region, int stage, int ranarr, int cadantine) {
        options.weighted = false;
        Map<Integer, Integer> pack = Map.of(5295, ranarr, 5301, cadantine);
        Stock next = new Stock(Map.of(5295, ranarr, 5301, cadantine, 265, 200));
        now += 600;
        observer.observe(region, stage, pack, stock, next, options, 76, now, run, xp);
        stock = next;
    }

    private static boolean shows(Advisor panel, String text) {
        for (Component c : panel.getComponents())
            if (c instanceof JLabel && text.equals(((JLabel) c).getText())) return true;
        return false;
    }

    @Test
    public void noTransientReallocationAndNoStaleMatch() {
        tick(A, 3, 2, 9);
        Stock original = stock;
        tick(A, 3, 1, 9);
        assertSame(original, observer.displayStock(stock));
        for (int i = 0; i < 6; i++) tick(A, 3, 1, 9);
        tick(A, 32, 1, 9);
        assertSame(stock, observer.displayStock(stock));
        assertEquals(0, run.progress());
        now += 10000;
        tick(A, 32, 0, 9);
        assertEquals(0, run.progress());
    }

    @Test
    public void bankOrVaultTransferDoesNotStartRun() {
        tick(A, 3, 2, 9);
        Stock deposited = new Stock(Map.of(5295, 2, 5301, 9, 265, 200));
        observer.observe(
                A,
                3,
                Map.of(5295, 1, 5301, 9),
                stock,
                deposited,
                options,
                76,
                now + 600,
                run,
                xp + 27);
        observer.observe(
                A,
                32,
                Map.of(5295, 1, 5301, 9),
                deposited,
                deposited,
                options,
                76,
                now + 1200,
                run,
                xp + 27);
        assertEquals(0, run.progress());
    }

    @Test
    public void xpAndConsumptionBeforeTeleportCountOnce() {
        tick(A, 3, 3, 9);
        xp += 27;
        tick(A, 3, 2, 9);
        assertEquals(1, run.progress());
        tick(A, 32, 2, 9);
        tick(A, 32, 1, 9);
        assertEquals(1, run.progress());
        tick(B, 3, 1, 9);
        xp += 27;
        tick(B, 3, 0, 9);
        tick(-1, -1, 0, 9);
        assertEquals(2, run.done[RANARR]);
    }

    @Test
    public void plantingAfterHarvestCanSkipEmptyUpdate() {
        tick(A, 36, 2, 9);
        tick(A, 32, 1, 9);
        assertEquals(1, run.done[RANARR]);
        tick(B, 36, 1, 9);
        tick(B, 36, 0, 9);
        tick(B, 3, 0, 9);
        tick(B, 32, 0, 9);
        assertEquals(2, run.done[RANARR]);
    }

    @Test
    public void wrongSeedRegionAndReturnedSeedAreIgnored() {
        tick(A, 3, 2, 9);
        tick(A, 3, 1, 9);
        tick(B, 32, 1, 9);
        tick(B, 3, 1, 9);
        tick(B, 3, 0, 9);
        tick(B, 3, 1, 9);
        tick(B, 32, 1, 9);
        tick(A, 3, 1, 9);
        xp += 27;
        tick(A, 82, 0, 9);
        assertEquals(0, run.progress());
    }

    @Test
    public void twoRanarrLeaveSixCadantineEvenWithSpareSeeds() throws Exception {
        tick(A, 3, 2, 9);
        Plan plan = plan(stock, options, 76, run.estimate(76), new int[N], 8);
        assertEquals(2, plan.count[RANARR]);
        assertEquals(6, plan.count[CADANTINE]);
        tick(A, 3, 1, 9);
        tick(A, 3, 1, 9);
        tick(A, 32, 1, 9);
        now += 60000;
        tick(B, 3, 1, 9);
        tick(B, 32, 1, 9);
        tick(B, 32, 1, 9);
        tick(B, 32, 0, 9);
        assertEquals(2, run.progress());
        run = Run.decode(run.encode(), now);
        assertEquals(2, run.done[RANARR]);
        assertEquals(6, run.goal[CADANTINE] - run.done[CADANTINE]);
        SwingUtilities.invokeAndWait(
                () -> {
                    Advisor panel = new Advisor(options, ignored -> {}, () -> {});
                    panel.select(0);
                    panel.display(stock, 76, 78, run, now, now, false, false);
                    assertTrue(shows(panel, "2 / 8"));
                    assertTrue(shows(panel, "Cadantine"));
                    assertTrue(shows(panel, "Left 6"));
                    assertFalse(shows(panel, "8 ×"));
                });
        for (int i = 1; i <= 6; i++) {
            tick(A, 3, 0, 10 - i);
            tick(A, 82, 0, 9 - i);
            tick(A, 82, 0, 9 - i);
            assertEquals(i == 6 ? 0 : 2 + i, run.progress());
        }
        assertEquals(1, run.runs);
    }
}
