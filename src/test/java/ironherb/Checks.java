package ironherb;
import java.util.*;
import static ironherb.Planner.*;

public class Checks {
    private static void check(boolean condition) {
        if(!condition) throw new AssertionError();
    }
    public static void main(String[] args) {
        int[] goals=new int[CROPS.length];
        goals[0]=40;
        Map<Integer,Integer> bank=new HashMap<>();
        bank.put(5295,10);
        bank.put(143,1); bank.put(141,1); bank.put(139,1); bank.put(2434,1);
        Stock row=plan(bank,32,38,8,8,false,goals).get(0);
        check(row.doses==10 && row.plant==2);
        bank.put(99,3); bank.put(207,3); bank.put(257,4);
        check(plan(bank,32,38,8,8,false,goals).get(0).plant==0);
        bank.clear(); bank.put(5295,1);
        check(plan(bank,32,38,8,8,false,goals).get(0).plant==1);
        check(plan(bank,31,38,8,8,false,goals).get(0).plant==0);
        check(plan(bank,32,37,8,8,false,goals).get(0).plant==0);
        check(plan(bank,32,37,8,8,true,goals).get(0).plant==1);
        goals[1]=40; bank.put(5300,2); bank.put(223,50);
        check(plan(bank,62,63,1,8,false,goals).get(0).crop==CROPS[1]);
        check(plan(Collections.emptyMap(),99,99,10,8,true,goals).stream().allMatch(s->s.plant==0));
        System.out.println("8 checks passed");
    }
}
