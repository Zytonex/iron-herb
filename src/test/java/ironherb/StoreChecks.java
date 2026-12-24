package ironherb;

import static ironherb.Planner.*;

import java.awt.Component;
import java.awt.event.MouseEvent;
import java.util.*;

import javax.swing.*;

public final class StoreChecks {
    private static int checks;

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
        checks++;
    }

    private static Run simulate(int... steps) {
        Observer watcher = new Observer();
        Run r = new Run();
        Stock before = null;
        for (int k = 0; k < steps.length; k += 4) {
            Map<Integer, Integer> pack = Map.of(5295, steps[k + 2], 207, steps[k + 3]);
            Stock after = new Stock(pack);
            watcher.observe(
                    steps[k],
                    steps[k + 1],
                    pack,
                    before,
                    after,
                    new Options(),
                    90,
                    1000 + k * 150L,
                    r,
                    -1);
            before = after;
        }
        return r;
    }

    private static void click(Advisor a, String name) {
        for (Component c : a.getComponents())
            if (name.equals(c.getName())) {
                ((JButton) c).doClick(0);
                return;
            }
        throw new AssertionError("Missing button " + name);
    }

    private static boolean has(Advisor a, String label) {
        for (Component c : a.getComponents())
            if (c instanceof JLabel && label.equals(((JLabel) c).getText())) return true;
        return false;
    }

    private static void drag(Advisor a, int from, int to) {
        for (Component c : a.getComponents())
            if ("Stock rows".equals(c.getName())) {
                int[] kinds = {
                    MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_DRAGGED, MouseEvent.MOUSE_RELEASED
                };
                for (int kind : kinds) {
                    int row = kind == MouseEvent.MOUSE_PRESSED ? from : to;
                    c.dispatchEvent(
                            new MouseEvent(
                                    c,
                                    kind,
                                    1,
                                    0,
                                    10,
                                    row * 25 + 12,
                                    1,
                                    false,
                                    kind == MouseEvent.MOUSE_DRAGGED
                                            ? MouseEvent.NOBUTTON
                                            : MouseEvent.BUTTON1));
                }
                return;
            }
        throw new AssertionError("Missing drag area");
    }

    public static void main(String[] args) throws Exception {
        checks = 0;
        Stores s = new Stores();
        check(s.combined() == null);
        s.bank = Map.of(5295, 4, 2434, 3);
        s.bankAt = 153;
        s.vault = Map.of(5295, 3, 2434, 100);
        s.vaultAt = 223;
        s.pack = Map.of(5295, 2, 2434, 1);
        check(s.combined().get(5295) == 9 && s.combined().get(2434) == 4);
        s.bank = Map.of(5295, 2);
        s.pack = Map.of(5295, 4);
        check(s.combined().get(5295) == 9);
        Stores fresh = new Stores();
        fresh.restore(s.encode(false), false);
        fresh.restore(s.encode(true), true);
        check(fresh.bankAt == 153 && fresh.vaultAt == 223);
        check(fresh.combined().equals(Map.of(5295, 5)) && !fresh.vaultSeen && !fresh.bankSeen);
        fresh.restore("1,broken", true);
        check(fresh.vaultAt == 223);
        Stores other = new Stores();
        other.migrate("v1,4,0,0,0,0,0,0,0,0,0,0,0,0");
        check(other.vault.equals(Map.of(5295, 4)) && other.combined() == null);
        check(Stores.sum(Integer.MAX_VALUE, 2) == Integer.MAX_VALUE);
        check(
                Observer.field(10548) == 4774
                        && Observer.field(4922) == 4775
                        && Observer.field(1) < 0);
        int a = 10548, b = 11062;
        check(simulate(a, 3, 8, 0, a, 32, 7, 0, a, 32, 7, 0).progress() == 1);
        check(simulate(a, 3, 8, 0, a, 3, 7, 0, a, 32, 7, 0).progress() == 1);
        check(simulate(a, 3, 8, 0, a, 32, 8, 0, a, 32, 7, 0).progress() == 1);
        check(simulate(a, 3, 8, 0, a, 3, 7, 0, a, 3, 7, 0, a, 32, 7, 0).progress() == 1);
        check(simulate(a, 3, 8, 0, a, 32, 8, 0, a, 32, 8, 0).progress() == 0);
        check(simulate(a, 3, 8, 0, a, 75, 7, 0).progress() == 0);
        check(simulate(a, 3, 8, 0, b, 32, 7, 0).progress() == 0);
        check(simulate(a, 3, 8, 0, a, 3, 7, 0).progress() == 0);
        check(simulate(a, 3, 8, 0, a, 32, 7, 0, b, 3, 7, 0, b, 32, 6, 0).progress() == 2);
        check(simulate(a, 170, 0, 0, a, 3, 0, 0, a, 3, 0, 0).dead == 1);
        check(simulate(a, 170, 0, 0, b, 3, 0, 0).dead == 0);
        Run picked = simulate(a, 38, 0, 0, a, 38, 0, 2, a, 37, 0, 4, a, 36, 0, 6, a, 3, 0, 7);
        check(picked.harvested == 1 && picked.herbs == 7);
        check(simulate(a, 38, 0, 0, a, 3, 0, 1).harvested == 0);
        System.out.println(checks + " persistence and game tick checks passed");
        checks = 0;
        SwingUtilities.invokeAndWait(
                () -> {
                    Options[] saved = {new Options()};
                    Advisor panel = new Advisor(saved[0], v -> saved[0] = v, () -> {});
                    check(has(panel, "Open the bank to sync"));
                    panel.display(Checks.sample(), 90, 91, new Run(), 0, 0, false, false);
                    check(has(panel, "3 ×") && !has(panel, "Torstol"));
                    click(panel, "Settings");
                    click(panel, "Balanced");
                    check(!saved[0].weighted);
                    click(panel, "Weighted");
                    click(panel, "Ranarr 3");
                    check(saved[0].weighted && saved[0].importance[RANARR] == 3);
                    click(panel, "Ranarr");
                    check(saved[0].importance[RANARR] == 0);
                    click(panel, "Ranarr");
                    check(saved[0].importance[RANARR] == 3);
                    click(panel, "Patches +");
                    click(panel, "Protected +");
                    check(saved[0].patches == 9 && saved[0].safe == 1);
                    click(panel, "TR / EN");
                    click(panel, "Stok");
                    click(panel, "Stats");
                    check(saved[0].tr && has(panel, "Tahmini verim") && has(panel, "+6"));
                    check(!has(panel, "İHTİYAÇ SIRASI") && has(panel, "STOK LİSTESİ"));
                    String original = saved[0].encode();
                    drag(panel, 0, 3);
                    check(saved[0].stockRows()[3] == TOAD && saved[0].stockRows()[0] == SNAP);
                    panel.options(saved[0]);
                    panel.display(Checks.sample(), 90, 91, new Run(), 0, 0, true, false);
                    drag(panel, 3, 0);
                    check(original.equals(saved[0].encode()));
                    click(panel, "Tur");
                    panel.display(
                            new Stock(Map.of(257, 9, 22879, 2, 263, 8)),
                            90,
                            91,
                            new Run(),
                            0,
                            0,
                            true,
                            false);
                    check(!has(panel, "TURDA EK VE TOPLA") && has(panel, "TUR DIŞINDA TOPLA"));
                    panel.display(
                            new Stock(Map.of(257, 9, 22879, 3, 263, 8, 5100, 1)),
                            90,
                            91,
                            new Run(),
                            0,
                            0,
                            true,
                            false);
                    check(has(panel, "TURDA EK VE TOPLA") && !has(panel, "TUR DIŞINDA TOPLA"));
                    panel.display(new Stock(Map.of()), 90, 91, new Run(), 0, 0, true, false);
                    check(has(panel, "Ekilebilir tohum yok"));
                    panel.display(null, 0, 0, new Run(), 0, 0, false, false);
                    check(has(panel, "İlk kayıt için bankayı aç"));
                });
        System.out.println(checks + " Swing UI checks passed");
    }
}
