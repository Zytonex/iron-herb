package ironherb;

import static ironherb.Planner.*;

import java.awt.*;
import java.awt.event.*;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.*;

final class Advisor extends JPanel {
    static final int W = 213;
    static final Color BG = new Color(0x25262a),
            SUB = new Color(0x303136),
            EDGE = new Color(0x48494e),
            TEXT = new Color(0xf2f1ec),
            GRAY = new Color(0xbfc1c6),
            GOLD = new Color(0xffbf65),
            GREEN = new Color(0x85dfba),
            MUTED = new Color(0x969aa3);
    private final Consumer<Options> save;
    private final Runnable cancel;
    private Options o;
    private int tab, farm, herb, y;
    private Run run = new Run();
    private Stock stock;
    private long bankAt, vaultAt;
    private boolean cachedBank, cachedVault, stats;
    private final int[] remembered = new int[N];
    private final Font type = new Font("Dialog", Font.PLAIN, 12);

    Advisor(Options options, Consumer<Options> save, Runnable cancel) {
        this.save = save;
        this.cancel = cancel;
        setLayout(null);
        setBackground(BG);
        options(options);
        addMouseListener(
                new MouseAdapter() {
                    @Override
                    public void mousePressed(MouseEvent e) {
                        popup(e);
                    }

                    @Override
                    public void mouseReleased(MouseEvent e) {
                        popup(e);
                    }
                });
    }

    void options(Options next) {
        o = Options.decode(next.encode());
        for (int i = 0; i < N; i++) remembered[i] = Math.max(1, o.importance[i]);
        refresh();
    }

    void display(
            Stock stock,
            int farm,
            int herb,
            Run run,
            long bankAt,
            long vaultAt,
            boolean cb,
            boolean cv) {
        this.stock = stock;
        this.farm = farm;
        this.herb = herb;
        this.run = run;
        this.bankAt = bankAt;
        this.vaultAt = vaultAt;
        cachedBank = cb;
        cachedVault = cv;
        refresh();
    }

    void select(int page) {
        tab = page;
        refresh();
        scrollRectToVisible(new Rectangle(0, 0, 1, 1));
    }

    private void popup(MouseEvent e) {
        if (!e.isPopupTrigger() || (!run.active() && tab != 1)) return;
        JPopupMenu menu = new JPopupMenu();
        if (tab == 1)
            menu.add(tr("Reset row order", "Satır sırasını sıfırla"))
                    .addActionListener(
                            a -> {
                                o.resetRows();
                                changed();
                            });
        if (run.active())
            menu.add(tr("Reset current run", "Turu sıfırla")).addActionListener(a -> cancel.run());
        menu.show(e.getComponent(), e.getX(), e.getY());
    }

    private void changed() {
        save.accept(Options.decode(o.encode()));
        refresh();
    }

    private String tr(String en, String turkish) {
        return o.tr ? turkish : en;
    }

    private JLabel text(String s, int x, int top, int w, int h, int size, Color col, int align) {
        JLabel l = new JLabel(s, align);
        l.setForeground(col);
        Font f = type.deriveFont(size < 0 ? Font.BOLD : Font.PLAIN, (float) Math.abs(size));
        while (f.getSize() > 9 && l.getFontMetrics(f).stringWidth(s) > w)
            f = f.deriveFont(f.getSize2D() - 0.5f);
        l.setFont(f);
        if (l.getFontMetrics(f).stringWidth(s) > w) l.setToolTipText(s);
        l.setBounds(x, top, w, h);
        add(l, 0);
        return l;
    }

    private void bg(int x, int top, int w, int h, Color col) {
        JLabel box = new JLabel();
        box.setOpaque(true);
        box.setBackground(col);
        box.setBounds(x, top, w, h);
        add(box, 0);
    }

    private void image(int i, int x, int top) {
        JLabel l = new JLabel(Art.get(i));
        l.setBounds(x, top, 18, 20);
        add(l, 0);
    }

    private void action(String name, int x, int top, int w, int h, Runnable task) {
        JButton b = new JButton();
        b.setName(name);
        b.getAccessibleContext().setAccessibleName(name);
        b.setBounds(x, top, w, h);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> task.run());
        add(b, 0);
    }

    private void header(String name, String right) {
        text(name, 8, y, 140, 28, -11, GOLD, 2);
        text(right, 149, y, 56, 28, -11, GRAY, 4);
        y += 28;
    }

    private void pair(String key, String value, Color color) {
        text(key, 10, y, 107, 22, 11, GRAY, 2);
        text(value, 119, y, 84, 22, -11, color, 4);
        y += 22;
    }

    private void refresh() {
        removeAll();
        bg(0, 0, W, 36, SUB);
        image(RANARR, 9, 8);
        text("Iron Herb", 34, 0, 98, 36, -16, TEXT, 2);
        text("1.1", 121, 1, 28, 36, -10, MUTED, 2);
        text(o.tr ? "TR" : "EN", 167, 0, 43, 36, -11, GREEN, 0);
        action(
                "TR / EN",
                166,
                0,
                47,
                36,
                () -> {
                    o.tr = !o.tr;
                    changed();
                });
        String[] names = {tr("Run", "Tur"), tr("Stock", "Stok"), tr("Settings", "Ayarlar")};
        for (int k = 0; k < 3; k++) {
            final int index = k;
            text(names[k], k * 71, 37, 71, 30, -12, k == tab ? GOLD : GRAY, 0);
            bg(k * 71, 67, 71, 2, k == tab ? GOLD : EDGE);
            action(names[k], k * 71, 37, 71, 32, () -> select(index));
        }
        y = 75;
        if (tab == 2) settings();
        else if (stock == null) {
            text(
                    tr("Open the bank to sync", "İlk kayıt için bankayı aç"),
                    4,
                    y,
                    W - 8,
                    40,
                    -12,
                    GOLD,
                    0);
            y += 40;
        } else if (tab == 0)
            current(plan(stock, o, farm, run.estimate(farm), new int[N], o.patches));
        else details();
        setPreferredSize(new Dimension(W, y + 8));
        revalidate();
        repaint();
    }

    private void current(Plan p) {
        boolean locked = run.active();
        int[] goals = locked ? run.goal : p.count;
        int[] safe = new int[N];
        protect(goals, safe, o);
        int n = Arrays.stream(goals).sum();
        header(
                locked
                        ? tr("IN PROGRESS", "TUR DEVAM EDİYOR")
                        : tr("NEXT HERB RUN", "SIRADAKİ HERB RUN"),
                (locked ? run.progress() : n) + " / " + (locked ? run.total : o.patches));
        int shown = 0;
        for (int i : ORDER)
            if (goals[i] > 0) {
                int left = goals[i] - run.done[i];
                Color ink = left == 0 ? MUTED : GREEN;
                bg(6, y, W - 12, 39, SUB);
                image(i, 12, y + 10);
                text(CROPS[i].name, 36, y + 1, 108, 20, -13, left > 0 ? TEXT : MUTED, 2);
                text(CROPS[i].potion, 36, y + 19, 115, 17, 11, GRAY, 2);
                String amount =
                        left == 0 ? "✓" : locked ? tr("Left ", "Kalan ") + left : left + " ×";
                text(amount, 147, y, 52, 39, locked && left > 0 ? -12 : -15, ink, 4);
                y += 40;
                shown++;
                if (safe[i] > 0 && left > 0) {
                    text(
                            tr("Protected patch × ", "Korumalı patch × ") + Math.min(safe[i], left),
                            36,
                            y,
                            157,
                            18,
                            11,
                            GOLD,
                            2);
                    y += 20;
                }
            }
        if (shown == 0) {
            text(
                    p.order.isEmpty()
                            ? tr("Select herbs in Settings", "Ayarlardan herb seç")
                            : tr("No plantable seeds", "Ekilebilir tohum yok"),
                    8,
                    y,
                    W - 16,
                    26,
                    12,
                    GRAY,
                    2);
            y += 26;
        }
        for (int pass = 0; pass < 2; pass++) {
            boolean started = false;
            for (Map.Entry<String, Long> entry : p.shortages.entrySet()) {
                String key = entry.getKey();
                int id =
                        key.equals("Limpwurt root")
                                ? 0
                                : key.equals("White berries")
                                        ? 1
                                        : key.equals("Snape grass")
                                                ? 2
                                                : key.equals("Red spiders' eggs")
                                                        ? 3
                                                        : key.equals("Crushed nest") ? 4 : 5;
                boolean along =
                        (id == 0 && farm >= 26 && stock.counts.getOrDefault(5100, 0) > 0)
                                || (id == 1 && farm >= 59)
                                || (id == 2
                                        && farm >= 61
                                        && stock.counts.getOrDefault(22879, 0) >= 3);
                if (along != (pass == 0)) continue;
                if (!started) {
                    y += 7;
                    header(
                            along
                                    ? tr("ALONG THE RUN", "TURDA EK VE TOPLA")
                                    : tr("GATHER LATER", "TUR DIŞINDA TOPLA"),
                            tr("Short", "Eksik"));
                    started = true;
                }
                String sub = "";
                if (along) {
                    if (id == 0) sub = tr("Plant in flower patch", "Flower patch’e ek");
                    if (id == 1) sub = tr("Pick from bush", "Çalıdan topla");
                    if (id == 2) sub = tr("Plant in allotment", "Allotment’a ek");
                }
                int height = along ? 37 : 26;
                if (id < 5) image(-id - 1, 10, y + (height - 20) / 2);
                else text("•", 9, y, 18, height, -15, GREEN, 0);
                text(key, 34, y, 129, along ? 20 : height, -12, TEXT, 2);
                if (along) text(sub, 34, y + 17, 145, 17, 10, GRAY, 2);
                text("" + entry.getValue(), 162, y, 41, height, -12, GOLD, 4);
                y += height;
            }
        }
        if (p.hint >= 0 && !locked) {
            y += 7;
            bg(6, y, W - 12, 29, new Color(0x38332d));
            text(
                    tr("Look out for ", "Denk gelirsen al · ")
                            + CROPS[p.hint].name
                            + tr(" seeds", " seed"),
                    10,
                    y,
                    193,
                    29,
                    11,
                    GOLD,
                    0);
            y += 31;
        }
    }

    private String age(long when, boolean cached) {
        if (when == 0) return cached ? tr("Saved", "Kayıtlı") : tr("Unseen", "Açılmadı");
        long mins = Math.max(0, System.currentTimeMillis() - when) / 60000;
        String time =
                mins == 0
                        ? tr("Now", "Şimdi")
                        : mins < 60
                                ? mins + tr("m", " dk")
                                : mins < 1440
                                        ? mins / 60 + tr("h", " sa")
                                        : mins / 1440 + tr("d", " g");
        return cached ? tr("Saved ", "Kayıt ") + time : time;
    }

    private static final int ROW = 25;

    private void dragRows(int top, int[] rows) {
        if (rows.length < 2) return;
        JComponent area =
                new JComponent() {
                    @Override
                    public String getToolTipText(MouseEvent e) {
                        int index = e.getY() / ROW;
                        return index >= 0 && index < rows.length
                                ? CROPS[rows[index]].potion
                                        + tr(" · Drag to reorder", " · Sürükleyerek sırala")
                                : null;
                    }
                };
        area.setName("Stock rows");
        area.setBounds(5, top, 85, rows.length * ROW);
        area.setToolTipText("");
        area.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        add(area, 0);
        JLabel marker = new JLabel();
        marker.setOpaque(true);
        marker.setBackground(GREEN);
        marker.setVisible(false);
        add(marker, 0);
        MouseAdapter drag =
                new MouseAdapter() {
                    int from = -1;

                    private int target(MouseEvent e) {
                        return Math.max(0, Math.min(rows.length - 1, e.getY() / ROW));
                    }

                    @Override
                    public void mousePressed(MouseEvent e) {
                        popup(e);
                        from = SwingUtilities.isLeftMouseButton(e) ? target(e) : -1;
                    }

                    @Override
                    public void mouseDragged(MouseEvent e) {
                        if (from < 0) return;
                        int to = target(e);
                        int line = top + (to + (to > from ? 1 : 0)) * ROW;
                        marker.setBounds(5, line - 1, W - 10, 2);
                        marker.setVisible(from != to);
                        scrollRectToVisible(new Rectangle(5, top + to * ROW, 1, ROW));
                    }

                    @Override
                    public void mouseReleased(MouseEvent e) {
                        popup(e);
                        marker.setVisible(false);
                        int start = from;
                        from = -1;
                        if (start < 0
                                || area.getParent() != Advisor.this
                                || !SwingUtilities.isLeftMouseButton(e)) return;
                        int to = target(e);
                        if (start == to) return;
                        o.moveRow(start, to);
                        changed();
                    }
                };
        area.addMouseListener(drag);
        area.addMouseMotionListener(drag);
    }

    private void details() {
        int[] rows = o.stockRows();
        header(tr("SUPPLIES", "STOK LİSTESİ"), rows.length > 1 ? tr("↕ Drag", "↕ Sürükle") : "");
        text("Herb", 18, y, 72, 20, 11, GRAY, 2);
        text(tr("Herbs", "Ot"), 93, y, 34, 20, 11, GRAY, 4);
        text(tr("Dose", "Doz"), 128, y, 39, 20, 11, GRAY, 4);
        text("Seed", 169, y, 35, 20, 11, GRAY, 4);
        y += 20;
        int top = y;
        for (int j = 0; j < rows.length; j++) {
            int i = rows[j];
            if (j % 2 == 0) bg(5, y, W - 10, ROW, SUB);
            if (rows.length > 1) for (int k = 0; k < 3; k++) bg(9, y + 8 + 4 * k, 3, 2, MUTED);
            text(CROPS[i].name, 18, y, 72, ROW, -11, TEXT, 2);
            text("" + stock.ot[i], 91, y, 36, ROW, 11, TEXT, 4);
            text("" + stock.dose[i], 128, y, 39, ROW, 11, GRAY, 4);
            text("" + stock.seeds[i], 168, y, 36, ROW, -11, stock.seeds[i] == 0 ? GOLD : GREEN, 4);
            y += ROW;
        }
        dragRows(top, rows);
        text(tr("Herbs", "Ot") + " = grimy + clean + unfinished", 8, y, W - 16, 22, 10, GRAY, 2);
        y += 24;
        if (o.importance[TORSTOL] > 0) {
            header("SUPER COMBAT", stock.dose[TORSTOL] / 4 + " × (4)");
            for (int i : new int[] {IRIT, KWUARM, CADANTINE, TORSTOL}) {
                long amount = i == TORSTOL ? stock.ot[i] : stock.dose[i] / 4;
                pair(
                        i == TORSTOL ? "Torstol" : CROPS[i].potion + " (4)",
                        "" + amount,
                        amount == stock.combat ? GOLD : TEXT);
            }
            pair(
                    tr("Can make", "Üretilebilir"),
                    herb >= 90 ? "+" + stock.combat : tr("Herblore 90", "Herblore 90"),
                    GREEN);
        }
        y += 5;
        bg(8, y, W - 16, 1, EDGE);
        y += 5;
        pair(tr("Bank", "Banka"), age(bankAt, cachedBank), cachedBank ? GOLD : GREEN);
        pair("Seed Vault", age(vaultAt, cachedVault), cachedVault || vaultAt == 0 ? GOLD : GREEN);
        bg(6, y + 5, W - 12, 27, SUB);
        text(
                (stats ? "− " : "+ ") + tr("Harvest history", "Hasat geçmişi"),
                11,
                y + 5,
                W - 22,
                27,
                -11,
                TEXT,
                2);
        action(
                "Stats",
                6,
                y + 5,
                W - 12,
                27,
                () -> {
                    stats = !stats;
                    refresh();
                });
        y += 35;
        if (stats) {
            pair(tr("Runs", "Tamamlanan tur"), "" + run.runs, TEXT);
            pair(tr("Picked patches", "Hasat edilen"), "" + run.harvested, TEXT);
            pair(tr("Herbs", "Toplanan ot"), "" + run.herbs, TEXT);
            long samples = run.dead + run.harvested;
            pair(
                    tr("Deaths", "Ölen patch"),
                    samples == 0
                            ? "—"
                            : run.dead + " (" + Math.round(100.0 * run.dead / samples) + "%)",
                    TEXT);
            pair(
                    samples < 20
                            ? tr("Est. per patch", "Tahmini verim")
                            : tr("Your average", "Kendi ortalaman"),
                    String.format(java.util.Locale.ROOT, "%.2f", run.estimate(farm)),
                    GREEN);
        }
    }

    private void step(
            String label, int value, int low, int high, java.util.function.IntConsumer update) {
        text(label, 9, y, 109, 26, 12, TEXT, 2);
        bg(123, y + 1, 81, 24, SUB);
        text("−", 123, y, 26, 26, -14, GRAY, 0);
        text("" + value, 150, y, 27, 26, -12, TEXT, 0);
        text("+", 178, y, 26, 26, -14, GRAY, 0);
        action(
                label + " -",
                123,
                y,
                26,
                26,
                () -> {
                    update.accept(Math.max(low, value - 1));
                    changed();
                });
        action(
                label + " +",
                178,
                y,
                26,
                26,
                () -> {
                    update.accept(Math.min(high, value + 1));
                    changed();
                });
        y += 29;
    }

    private void settings() {
        header(tr("PLANNING MODE", "EKİM MODU"), "");
        for (int n = 0; n < 2; n++) {
            boolean weighted = n == 1, selected = o.weighted == weighted;
            int x = 7 + n * 100;
            bg(x, y, 99, 27, selected ? new Color(0x37554e) : SUB);
            text(
                    weighted ? tr("Weighted", "Ağırlıklı") : tr("Balanced", "Dengeli"),
                    x,
                    y,
                    99,
                    27,
                    -11,
                    selected ? GREEN : TEXT,
                    0);
            action(
                    weighted ? "Weighted" : "Balanced",
                    x,
                    y,
                    99,
                    27,
                    () -> {
                        o.weighted = weighted;
                        changed();
                    });
        }
        y += 35;
        step(
                tr("Patches", "Patch sayısı"),
                o.patches,
                1,
                10,
                v -> {
                    o.patches = v;
                    o.safe = Math.min(o.safe, v);
                });
        step(tr("Protected", "Korumalı patch"), o.safe, 0, o.patches, v -> o.safe = v);
        header(tr("INCLUDE HERBS", "HERB SEÇİMİ"), tr("Rank 1–5", "Önem 1–5"));
        for (int i : ORDER) {
            if (i == 7) {
                y += 3;
                bg(8, y, W - 16, 1, EDGE);
                y += 5;
            }
            int rank = o.importance[i];
            boolean on = rank > 0;
            bg(10, y + 6, 13, 13, on ? GREEN : MUTED);
            if (on) text("✓", 10, y + 4, 13, 16, -12, BG, 0);
            else bg(11, y + 7, 11, 11, BG);
            text(CROPS[i].name, 30, y, 92, 25, 12, on ? TEXT : MUTED, 2);
            action(
                    CROPS[i].name,
                    7,
                    y,
                    114,
                    25,
                    () -> {
                        o.importance[i] = on ? 0 : remembered[i];
                        changed();
                    });
            for (int j = 1; j <= 5; j++) {
                int x = 124 + (j - 1) * 16;
                bg(x, y + 8, 13, 9, j <= rank ? (o.weighted ? GOLD : MUTED) : EDGE);
                int score = j;
                action(
                        CROPS[i].name + " " + score,
                        x - 1,
                        y,
                        16,
                        25,
                        () -> {
                            remembered[i] = score;
                            o.importance[i] = score;
                            changed();
                        });
            }
            y += 25;
        }
        text(
                o.weighted
                        ? tr("Click bars to set priority", "Öncelik için çubuklara tıkla")
                        : tr("Equal priority for enabled herbs", "Seçili herb’lerin önemi eşit"),
                8,
                y,
                W - 16,
                25,
                10,
                GRAY,
                0);
        y += 26;
    }
}
