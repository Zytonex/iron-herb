package ironherb;
import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;
public class Launch {
    public static void main(String[] args) throws Exception {
        ExternalPluginManager.loadBuiltin(IronHerbPlugin.class);
        RuneLite.main(args);
    }
}
