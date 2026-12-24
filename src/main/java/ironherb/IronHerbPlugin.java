package ironherb;

import static ironherb.Planner.*;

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
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.PluginPanel;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import javax.inject.Inject;
import javax.swing.SwingUtilities;

@PluginDescriptor(
        name = "Iron Herb",
        description = "Plan herb runs from available seeds, supplies and priorities")
public class IronHerbPlugin extends Plugin {
    private static final String GROUP = "ironherb";
    @Inject private Client client;
    @Inject private ClientThread thread;
    @Inject private ClientToolbar toolbar;
    @Inject private ConfigManager config;
    private NavigationButton button;
    private Advisor view;
    private Stores stores;
    private Observer observer;
    private Run run;
    private DoseHistory history;
    private Options options;
    private Stock stock;
    private volatile String profile;
    private volatile boolean reloadProfile;
    private volatile Stores visibleStores;
    private boolean dirtyBank, dirtyPack, dirtyVault;
    private int farm, herb;
    private long lastDisplay;

    @Override
    protected void startUp() {
        view = new Advisor(new Options(), next -> edit(next), () -> edit(null));
        PluginPanel panel = new PluginPanel() {};
        panel.setLayout(new BorderLayout());
        panel.add(view, BorderLayout.NORTH);
        button =
                NavigationButton.builder()
                        .tooltip("Iron Herb")
                        .icon(new Art(0).image)
                        .panel(panel)
                        .build();
        toolbar.addNavigation(button);
        reset();
    }

    @Override
    protected void shutDown() {
        toolbar.removeNavigation(button);
        reset();
    }

    private void reset() {
        visibleStores = null;
        profile = null;
        stores = new Stores();
        observer = new Observer();
        stock = null;
        run = new Run();
        history = new DoseHistory();
        dirtyBank = dirtyPack = dirtyVault = true;
        Advisor target = view;
        SwingUtilities.invokeLater(() -> target.display(null, 0, 0, new Run(), 0, 0, false, false));
    }

    private void edit(Options next) {
        String key = profile;
        Stores source = visibleStores;
        if (key == null || source == null) return;
        thread.invokeLater(
                () -> {
                    if (reloadProfile
                            || source != stores
                            || !key.equals(profile)
                            || !key.equals(config.getRSProfileKey())) return;
                    if (next == null) {
                        run.reset();
                        observer = new Observer();
                        config.setRSProfileConfiguration(GROUP, "run11", run.encode());
                    } else {
                        options = next;
                        config.setRSProfileConfiguration(GROUP, "options11", options.legacy());
                        config.setRSProfileConfiguration(
                                GROUP, "smart13", Boolean.toString(options.smart));
                    }
                    publish(System.currentTimeMillis());
                });
    }

    private void load(String key, long now) {
        if (profile != null) reset();
        stores.restore(config.getRSProfileConfiguration(GROUP, "bank11"), false);
        stores.restore(config.getRSProfileConfiguration(GROUP, "vault11"), true);
        stores.migrate(config.getRSProfileConfiguration(GROUP, "vault"));
        run = Run.decode(config.getRSProfileConfiguration(GROUP, "run11"), now);
        run.fields = Fields.decode(config.getRSProfileConfiguration(GROUP, "fields15"), now);
        history =
                DoseHistory.decode(
                        config.getRSProfileConfiguration(GROUP, "doses12"),
                        LocalDate.now().toEpochDay());
        String saved = config.getRSProfileConfiguration(GROUP, "options11");
        options = Options.decode(saved);
        options.smart = !"false".equals(config.getRSProfileConfiguration(GROUP, "smart13"));
        if (saved == null) {
            String old = config.getConfiguration(GROUP, "options");
            if (old != null) {
                String[] parts = old.split(",");
                if (parts.length >= 4) {
                    options.tr = "1".equals(parts[3]);
                    if (parts[0].matches("[1-9]|10")) options.patches = Integer.parseInt(parts[0]);
                }
            }
        }
        profile = key;
        Advisor target = view;
        Options snapshot = options;
        Stores source = stores;
        SwingUtilities.invokeLater(
                () -> {
                    target.options(snapshot);
                    visibleStores = source;
                });
    }

    @Subscribe
    public void onProfileChanged(ProfileChanged event) {
        // RuneLite profiles can change without a RuneScape logout.
        reloadProfile = true;
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged e) {
        GameState s = e.getGameState();
        if (s == GameState.LOGIN_SCREEN
                || s == GameState.HOPPING
                || s == GameState.LOGGING_IN
                || s == GameState.CONNECTION_LOST) reset();
    }

    // Observe only the player's own drink action. Never consume or change a menu event.
    @Subscribe
    public void onMenuOptionClicked(MenuOptionClicked e) {
        if (profile != null
                && !reloadProfile
                && !e.isConsumed()
                && e.isItemOp()
                && "Drink".equalsIgnoreCase(e.getMenuOption())) {
            history.drink(e.getItemId());
        }
    }

    @Subscribe
    public void onItemContainerChanged(ItemContainerChanged e) {
        int id = e.getContainerId();
        if (id == InventoryID.BANK.getId()) dirtyBank = true;
        if (id == InventoryID.INVENTORY.getId()) dirtyPack = true;
        if (id == InventoryID.SEED_VAULT.getId()) dirtyVault = true;
    }

    private Map<Integer, Integer> read(ItemContainer items, boolean seedsOnly, boolean notes) {
        Map<Integer, Integer> result = new HashMap<>();
        for (Item item : items.getItems()) {
            int id = item.getId();
            if (id <= 0 || item.getQuantity() <= 0) continue;
            if (notes && !Stores.TRACKED.contains(id)) {
                ItemComposition def = client.getItemDefinition(id);
                if (def.getNote() != -1) id = def.getLinkedNoteId();
            }
            Stores.add(result, id, item.getQuantity(), seedsOnly);
        }
        return result;
    }

    private boolean sync(boolean seeds, long now) {
        ItemContainer items =
                client.getItemContainer(seeds ? InventoryID.SEED_VAULT : InventoryID.BANK);
        if (items == null || items.size() == 0) return false;
        Map<Integer, Integer> next = read(items, seeds, false);
        if (seeds) {
            if (stores.vaultSeen && next.equals(stores.vault) && now - stores.vaultAt < 60000)
                return false;
            stores.vault = next;
            stores.vaultSeen = true;
            stores.vaultAt = now;
        } else {
            if (stores.bankSeen && next.equals(stores.bank) && now - stores.bankAt < 60000)
                return false;
            stores.bank = next;
            stores.bankSeen = true;
            stores.bankAt = now;
        }
        config.setRSProfileConfiguration(GROUP, seeds ? "vault11" : "bank11", stores.encode(seeds));
        return true;
    }

    @Subscribe
    public void onGameTick(GameTick tick) {
        if (reloadProfile) {
            reloadProfile = false;
            reset();
        }
        if (client.getGameState() != GameState.LOGGED_IN) return;
        String key = config.getRSProfileKey();
        if (key == null) {
            if (profile != null) reset();
            return;
        }
        long now = System.currentTimeMillis();
        boolean changed = !key.equals(profile);
        if (changed) load(key, now);
        int f = client.getRealSkillLevel(Skill.FARMING);
        int h = client.getRealSkillLevel(Skill.HERBLORE);
        changed |= farm != f || herb != h;
        farm = f;
        herb = h;

        // Coalesce all transfers in the same tick before calculating a plan.
        Stock before = stock;
        Map<Integer, Integer> oldPack = stores.pack;
        if (dirtyPack) {
            ItemContainer inv = client.getItemContainer(InventoryID.INVENTORY);
            if (inv != null) {
                Map<Integer, Integer> next = read(inv, false, true);
                changed |= !next.equals(stores.pack);
                stores.pack = next;
            }
        }
        if (dirtyBank) changed |= sync(false, now);
        if (dirtyVault) changed |= sync(true, now);
        long day = LocalDate.now().toEpochDay();
        boolean newDay = history.visit(day);
        if (history.observe(oldPack, stores.pack, dirtyBank, day) || newDay) {
            config.setRSProfileConfiguration(GROUP, "doses12", history.encode(day));
            changed = true;
        }
        dirtyBank = dirtyPack = dirtyVault = false;
        if (changed && stores.bank != null)
            stock = new Stock(stores.combined(), stores.vault, history.snapshot(day));
        int region =
                client.getLocalPlayer() == null
                        ? -1
                        : client.getLocalPlayer().getWorldLocation().getRegionID();
        int field = Observer.field(region);
        int state = field < 0 ? -1 : client.getVarbitValue(field);
        Stock priorDisplay = observer.displayStock(before);
        if (observer.observe(
                region,
                state,
                stores.pack,
                before,
                stock,
                options,
                farm,
                now,
                run,
                client.getSkillExperience(Skill.FARMING))) {
            config.setRSProfileConfiguration(GROUP, "run11", run.encode());
            config.setRSProfileConfiguration(GROUP, "fields15", run.fields.encode());
            changed = true;
        }
        if (changed || priorDisplay != observer.displayStock(stock) || now - lastDisplay >= 60000)
            publish(now);
    }

    private void publish(long now) {
        Advisor target = view;
        Run snapshot = run.forDisplay(now);
        Stock items = observer.displayStock(stock);
        int f = farm, h = herb;
        long b = stores.bankAt, v = stores.vaultAt;
        boolean cb = !stores.bankSeen && stores.bank != null,
                cv = !stores.vaultSeen && stores.vault != null;
        SwingUtilities.invokeLater(() -> target.display(items, f, h, snapshot, b, v, cb, cv));
        lastDisplay = now;
    }
}
