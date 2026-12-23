package ironherb;

import net.runelite.client.ui.PluginPanel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;

import javax.swing.*;

public final class SidebarChecks {
    private static void layout(Container parent) {
        parent.doLayout();
        for (Component c : parent.getComponents())
            if (c instanceof Container) layout((Container) c);
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    PluginPanel outer = new PluginPanel() {};
                    outer.setLayout(new BorderLayout());
                    Planner.Options opt = new Planner.Options();
                    Advisor panel = new Advisor(opt, o -> {}, () -> {});
                    outer.add(panel, BorderLayout.NORTH);
                    JPanel wrapper = outer.getWrappedPanel();
                    wrapper.setSize(wrapper.getPreferredSize().width, 500);
                    BufferedImage image =
                            new BufferedImage(wrapper.getWidth(), 500, BufferedImage.TYPE_INT_RGB);
                    for (boolean tr : new boolean[] {false, true}) {
                        opt.tr = tr;
                        panel.options(opt);
                        panel.display(Checks.sample(), 90, 91, new Run(), 1, 1, true, true);
                        for (int tab = 0; tab < 3; tab++) {
                            panel.select(tab);
                            layout(wrapper);
                            if (panel.getWidth() < Advisor.W
                                    || panel.getHeight() < panel.getPreferredSize().height)
                                throw new AssertionError(panel.getSize());
                            for (Component c : panel.getComponents()) {
                                if (c.getX() + c.getWidth() > panel.getWidth()
                                        || c.getY() + c.getHeight() > panel.getHeight())
                                    throw new AssertionError(c.getBounds());
                            }
                            java.awt.Graphics g = image.createGraphics();
                            wrapper.printAll(g);
                            g.dispose();
                        }
                    }
                    System.out.println(
                            "RuneLite PluginPanel, 3 tabs x 2 languages passed. Content width "
                                    + panel.getWidth());
                });
    }
}
