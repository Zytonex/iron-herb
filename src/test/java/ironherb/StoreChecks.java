package ironherb;

import java.util.Map;

public final class StoreChecks {
    private static void check(boolean b) {
        if (!b) throw new AssertionError();
    }

    public static void main(String[] args) throws Exception {
        Stores s=new Stores();
        check(s.combined()==null);
        s.bank=Map.of(5295,4,2434,3);
        s.vault=Map.of(5295,3,2434,100);
        s.replacePack(Map.of(5295,2,2434,1));
        s.box=Map.of(5295,2);
        check(s.combined().get(5295)==11);
        check(s.combined().get(2434)==4);
        s.replacePack(Map.of(5295,4,2434,1));
        check(s.uncertainBox && s.combined().get(5295)==11);
        s.bank=Map.of(5295,2);
        s.replacePack(Map.of(5295,6));
        check(s.combined().get(5295)==11);
        Stores other=new Stores();
        other.restoreVault("v1,broken");
        check(other.vault==null);
        other.restoreVault(s.saveVault());
        check(other.cachedVault && other.vault.equals(Map.of(5295,3)));
        check(other.combined()==null);
        check(Stores.sum(Integer.MAX_VALUE,2)==Integer.MAX_VALUE);
        check(Stores.SEEDS.size()==13);
        javax.swing.SwingUtilities.invokeAndWait(()->{
            Advisor panel=new Advisor(null,x->{});
            panel.display(s.combined(),80,82,1,1);
            panel.display(null,0,0,0,0);
        });
        System.out.println("10 store checks + panel smoke test passed");
    }
}
