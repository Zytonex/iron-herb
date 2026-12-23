package ironherb;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.PluginPanel;

@PluginDescriptor(name="Iron Herb", description="Plan herb runs from potion targets and stored supplies")
public class IronHerbPlugin extends Plugin {
    private static final int BOX_GROUP = 128;
    private static final String GROUP = "ironherb";
    @Inject private Client client;
    @Inject private ClientToolbar toolbar;
    @Inject private ConfigManager config;
    private NavigationButton button;
    private Advisor view;
    private Stores stores = new Stores();
    private String profile;
    private boolean boxOpen, dirty;
    private int farm, herb;

    @Override protected void startUp() {
        view = new Advisor(config.getConfiguration(GROUP,"options"),
            value -> config.setConfiguration(GROUP,"options",value));
        PluginPanel panel = new PluginPanel() {};
        panel.setLayout(new BorderLayout());
        panel.add(view, BorderLayout.NORTH);
        BufferedImage icon = new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        g.setColor(new Color(119,225,170));
        g.fillOval(1,5,7,5);
        g.fillOval(8,1,7,7);
        g.drawLine(7,14,9,5);
        g.dispose();
        button = NavigationButton.builder().tooltip("Iron Herb").icon(icon).panel(panel).build();
        toolbar.addNavigation(button);
        reset();
    }

    @Override protected void shutDown() {
        toolbar.removeNavigation(button);
        reset();
    }

    private void reset() {
        stores = new Stores();
        profile = null;
        dirty = true;
        boxOpen = false;
        Advisor target = view;
        SwingUtilities.invokeLater(() -> target.display(null,0,0,0,0));
    }

    @Subscribe public void onGameStateChanged(GameStateChanged e) {
        GameState s = e.getGameState();
        if (s == GameState.LOGIN_SCREEN || s == GameState.HOPPING ||
            s == GameState.LOGGING_IN || s == GameState.CONNECTION_LOST) reset();
    }

    @Subscribe public void onItemContainerChanged(ItemContainerChanged e) {
        int id = e.getContainerId();
        if (id == InventoryID.BANK.getId() || id == InventoryID.INVENTORY.getId()
            || id == InventoryID.SEED_VAULT.getId()) dirty = true;
    }

    @Subscribe public void onWidgetLoaded(WidgetLoaded e) {
        if (e.getGroupId() == BOX_GROUP) boxOpen = true;
    }

    @Subscribe public void onWidgetClosed(WidgetClosed e) {
        if (e.getGroupId() == BOX_GROUP) boxOpen = false;
    }

    private Map<Integer,Integer> read(ItemContainer items, boolean seedsOnly, boolean notes) {
        Map<Integer,Integer> result = new HashMap<>();
        for (Item item : items.getItems()) {
            int id = item.getId();
            if (id <= 0 || item.getQuantity() <= 0) continue;
            if (notes && !Stores.TRACKED.contains(id)) {
                ItemComposition def = client.getItemDefinition(id);
                if (def.getNote() != -1) id = def.getLinkedNoteId();
            }
            Stores.add(result,id,item.getQuantity(),seedsOnly);
        }
        return result;
    }

    // Only count visible item widgets. Never infer contents from the box item itself.
    private void collect(Widget w, Map<Integer,Integer> out) {
        if (w == null || w.isHidden()) return;
        int id = w.getItemId();
        if (Stores.SEEDS.contains(id) && w.getItemQuantity() > 0)
            out.merge(id,w.getItemQuantity(),Math::max);
        Widget[] children = w.getChildren();
        if (children != null) for (Widget child : children) {
            if (child != null && !child.isHidden() && Stores.SEEDS.contains(child.getItemId())
                && child.getItemQuantity() > 0)
                out.merge(child.getItemId(),child.getItemQuantity(),Math::max);
        }
    }

    @Subscribe public void onGameTick(GameTick tick) {
        if (client.getGameState() != GameState.LOGGED_IN) return;
        String key = config.getRSProfileKey();
        if (key == null) {
            if (profile != null) reset();
            return;
        }
        if (!key.equals(profile)) {
            if (profile != null) reset();
            profile = key;
            stores.restoreVault(config.getRSProfileConfiguration(GROUP,"vault"));
            dirty = true;
        }

        int f = client.getRealSkillLevel(Skill.FARMING);
        int h = client.getRealSkillLevel(Skill.HERBLORE);
        boolean change = f != farm || h != herb;
        farm = f;
        herb = h;

        // Coalesce bank and inventory transfers before publishing a single total.
        if (dirty) {
            dirty = false;
            ItemContainer inv = client.getItemContainer(InventoryID.INVENTORY);
            ItemContainer bank = client.getItemContainer(InventoryID.BANK);
            ItemContainer vault = client.getItemContainer(InventoryID.SEED_VAULT);
            if (inv != null) {
                Map<Integer,Integer> next = read(inv,false,true);
                change |= !next.equals(stores.pack);
                stores.replacePack(next);
            }
            if (bank != null) {
                Map<Integer,Integer> next = read(bank,false,false);
                change |= !next.equals(stores.bank);
                stores.bank = next;
            }
            if (vault != null) {
                Map<Integer,Integer> next = read(vault,true,false);
                if (!next.equals(stores.vault)) {
                    stores.vault = next;
                    config.setRSProfileConfiguration(GROUP,"vault",stores.saveVault());
                    change = true;
                }
                change |= stores.cachedVault;
                stores.cachedVault = false;
            }
        }

        if (boxOpen) {
            Map<Integer,Integer> next = new HashMap<>();
            for (int i=0; i<64; i++) collect(client.getWidget(BOX_GROUP,i),next);
            change |= !next.equals(stores.box) || stores.uncertainBox;
            stores.box = next;
            stores.uncertainBox = false;
        }
        if (!change) return;
        Map<Integer,Integer> totals = stores.combined();
        int vaultState = stores.vault == null ? 0 : stores.cachedVault ? 1 : 2;
        int boxState = stores.box == null ? 0 : stores.uncertainBox ? 1 : stores.box.isEmpty() ? 2 : 3;
        Advisor target = view;
        SwingUtilities.invokeLater(() -> target.display(totals,f,h,vaultState,boxState));
    }
}
