package ironherb;

import java.util.Map;
import java.util.ArrayList;
import java.util.List;

final class Planner {
    static final class Crop {
        final String name, potion, second;
        final int farm, level, seed, grimy, clean, unf, ingredient, target;
        final int[] ids;
        Crop(String name, String potion, String second, int farm, int level,
             int seed, int grimy, int clean, int unf, int ingredient,
             int one, int two, int three, int four, int target) {
            this.name=name; this.potion=potion; this.second=second;
            this.farm=farm; this.level=level; this.seed=seed; this.grimy=grimy;
            this.clean=clean; this.unf=unf; this.ingredient=ingredient;
            this.target=target; ids=new int[]{one,two,three,four};
        }
    }
    static final Crop[] CROPS = {
        new Crop("Ranarr","Prayer potion","Snape grass",32,38,5295,207,257,99,231,143,141,139,2434,400),
        new Crop("Snapdragon","Super restore","Red spiders' eggs",62,63,5300,3051,3000,3004,223,3030,3028,3026,3024,200),
        new Crop("Toadflax","Saradomin brew","Crushed nest",38,81,5296,3049,2998,3002,6693,6691,6689,6687,6685,200),
        new Crop("Irit","Super attack","Eye of newt",44,45,5297,209,259,101,221,149,147,145,2436,120),
        new Crop("Avantoe","Super energy","Mort myre fungus",50,52,5298,211,261,103,2970,3022,3020,3018,3016,120),
        new Crop("Kwuarm","Super strength","Limpwurt root",56,55,5299,213,263,105,225,161,159,157,2440,120),
        new Crop("Cadantine","Super defence","White berries",67,66,5301,215,265,107,239,167,165,163,2442,120),
        new Crop("Lantadyme","Antifire","Dragon scale dust",73,69,5302,2485,2481,2483,241,2458,2456,2454,2452,60),
        new Crop("Dwarf weed","Ranging potion","Wine of zamorak",79,72,5303,217,267,109,245,173,171,169,2444,160),
        new Crop("Harralander","Energy potion","Chocolate dust",26,26,5294,205,255,97,1975,3014,3012,3010,3008,0),
        new Crop("Guam","Attack potion","Eye of newt",9,3,5291,199,249,91,221,125,123,121,2428,0),
        new Crop("Marrentill","Antipoison","Unicorn horn dust",14,5,5292,201,251,93,235,179,177,175,2446,0),
        new Crop("Tarromin","Strength potion","Limpwurt root",19,12,5293,203,253,95,225,119,117,115,113,0),
    };

    static final class Stock {
        final Crop crop;
        final int target;
        final long seeds, herbs, unfinished, secondary;
        long doses;
        int plant;
        Stock(Crop c, Map<Integer,Integer> bank, int target) {
            crop=c; this.target=target;
            seeds=bank.getOrDefault(c.seed,0);
            herbs=(long)bank.getOrDefault(c.clean,0)+bank.getOrDefault(c.grimy,0);
            unfinished=bank.getOrDefault(c.unf,0);
            secondary=bank.getOrDefault(c.ingredient,0);
            for(int i=0;i<4;i++) doses+=(i+1L)*bank.getOrDefault(c.ids[i],0);
        }
        long available() { return herbs+unfinished; }
        long missing() { return Math.max(0L,(target-doses+2L)/3L-available()); }
        double score(int farming,int herblore,int harvest,boolean future) {
            if(target<=0 || seeds<=plant || farming<crop.farm) return 0;
            double gap=target-doses-3.0*(available()+plant*harvest);
            if(gap<=0) return 0;
            double priority=gap/target;
            if(herblore<crop.level) return future ? priority*0.15 : 0;
            if(secondary<=available()+plant*harvest) priority*=0.5;
            return priority;
        }
    }
    static List<Stock> plan(Map<Integer,Integer> bank,int farming,int herblore,
                            int patches,int harvest,boolean future,int[] targets) {
        List<Stock> rows=new ArrayList<>();
        for(int i=0;i<CROPS.length;i++) rows.add(new Stock(CROPS[i],bank,targets[i]));
        for(int p=0;p<patches;p++) {
            Stock best=null;
            double high=0;
            for(Stock row:rows) {
                double score=row.score(farming,herblore,harvest,future);
                if(score>high) { high=score; best=row; }
            }
            if(best==null) break;
            best.plant++;
        }
        rows.sort((a,b)->Integer.compare(b.plant,a.plant));
        return rows;
    }
}
