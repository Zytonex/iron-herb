package ironherb;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.*;
import static ironherb.Planner.*;

final class Advisor extends JPanel {
    private static final Color GOLD = new Color(255,198,107);
    private static final Color MINT = new Color(134,228,182);
    private static final Color INK = new Color(36,40,44);
    private final JSpinner patches = spinner(8,1,10);
    private final JSpinner harvest = spinner(8,1,20);
    private final JSpinner[] goals = new JSpinner[CROPS.length];
    private final JCheckBox future = new JCheckBox();
    private final JCheckBox turkish = new JCheckBox("Türkçe");
    private final JToggleButton edit = new JToggleButton();
    private final JLabel patchText = new JLabel(), yieldText = new JLabel();
    private final JLabel summary = new JLabel();
    private final JPanel cards = new JPanel(new GridLayout(0,1,0,5));
    private Map<Integer,Integer> stock;
    private int farming, herblore, vault, box;
    private final Consumer<String> save;

    private static JSpinner spinner(int value, int min, int max) {
        return new JSpinner(new SpinnerNumberModel(value,min,max,1));
    }

    private static JPanel line(JLabel label, JSpinner input) {
        JPanel row = new JPanel(new BorderLayout());
        row.add(label,BorderLayout.CENTER);
        row.add(input,BorderLayout.EAST);
        return row;
    }

    Advisor(String saved, Consumer<String> save) {
        this.save = save;
        setLayout(new BorderLayout(0,6));
        setBorder(BorderFactory.createEmptyBorder(4,4,4,4));
        JPanel controls = new JPanel(new GridLayout(0,1,0,3));
        JPanel title = new JPanel(new BorderLayout());
        title.add(new JLabel("IRON HERB"),BorderLayout.WEST);
        title.add(turkish,BorderLayout.EAST);
        controls.add(title);
        controls.add(line(patchText,patches));
        controls.add(line(yieldText,harvest));
        controls.add(future);
        controls.add(edit);
        JPanel settings = new JPanel(new GridLayout(0,1,0,3));
        for (int i=0;i<CROPS.length;i++) {
            Crop c = CROPS[i];
            goals[i] = spinner(c.target,0,99999);
            settings.add(line(new JLabel(c.name),goals[i]));
        }
        restore(saved);
        edit.addActionListener(e -> {
            settings.setVisible(edit.isSelected());
            revalidate();
        });
        settings.setVisible(false);
        JPanel header = new JPanel(new BorderLayout(0,5));
        header.add(controls,BorderLayout.NORTH);
        header.add(settings,BorderLayout.CENTER);
        header.add(summary,BorderLayout.SOUTH);
        add(header,BorderLayout.NORTH);
        add(cards,BorderLayout.CENTER);
        patches.addChangeListener(e -> changed());
        harvest.addChangeListener(e -> changed());
        for (JSpinner goal : goals) goal.addChangeListener(e -> changed());
        future.addActionListener(e -> changed());
        turkish.addActionListener(e -> changed());
        refresh();
    }

    private void restore(String saved) {
        if (saved == null || saved.length()>200) return;
        String[] parts = saved.split(",");
        if (parts.length != goals.length+4) return;
        try {
            int[] options = java.util.Arrays.stream(parts).mapToInt(Integer::parseInt).toArray();
            if (options[0]<1 || options[0]>10 || options[1]<1 || options[1]>20) return;
            for (int v : options) if (v<0 || v>99999) return;
            patches.setValue(options[0]);
            harvest.setValue(options[1]);
            future.setSelected(options[2]==1);
            turkish.setSelected(options[3]==1);
            for (int i=0;i<goals.length;i++) goals[i].setValue(options[i+4]);
        } catch (NumberFormatException ignored) {
            // Malformed settings leave defaults in place.
        }
    }

    private void changed() {
        StringBuilder out = new StringBuilder();
        out.append(patches.getValue()).append(',').append(harvest.getValue())
            .append(future.isSelected() ? ",1" : ",0").append(turkish.isSelected() ? ",1" : ",0");
        for (JSpinner goal : goals) out.append(',').append(goal.getValue());
        save.accept(out.toString());
        refresh();
    }

    void display(Map<Integer,Integer> data,int farm,int herb,int vaultState,int boxState) {
        stock=data;
        farming=farm;
        herblore=herb;
        vault=vaultState;
        box=boxState;
        refresh();
    }

    private String tr(String en, String local) {
        return turkish.isSelected() ? local : en;
    }

    private static void style(JLabel label, Color color) {
        label.setOpaque(true);
        label.setBackground(INK);
        label.setForeground(color);
        label.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
    }

    private void refresh() {
        cards.removeAll();
        patchText.setText(tr("Patches","Patch sayısı"));
        yieldText.setText(tr("Herbs per patch","Ot / patch"));
        future.setText(tr("Plan ahead for levels","İleri seviye için stokla"));
        edit.setText(tr("Dose targets","Doz hedefleri"));
        style(summary,GOLD);
        if (stock == null) {
            summary.setText(tr("Open your bank","Bankanı aç"));
        } else {
            int[] targets = new int[goals.length];
            for (int i=0;i<targets.length;i++) targets[i]=(int)goals[i].getValue();
            int count=(int)patches.getValue();
            int used=0;
            StringBuilder planText=new StringBuilder();
            for (Stock s : plan(stock,farming,herblore,count,(int)harvest.getValue(),future.isSelected(),targets)) {
                if (s.target==0) continue;
                Crop c=s.crop;
                if (s.plant>0) {
                    used+=s.plant;
                    planText.append("<br>").append(s.plant).append(" × ").append(c.name);
                }
                long need=Math.max(0,(s.target-s.doses+2)/3);
                long shortage=Math.max(0,need-s.secondary);
                String reason=s.doses>=s.target ? tr("Target met","Hedef tamam") :
                    s.missing()==0 ? tr("Enough herbs","Ot yeterli") :
                    farming<c.farm ? "Farming "+c.farm :
                    s.seeds==0 ? tr("No seeds","Tohum yok") :
                    tr("Herbs needed ","Eksik ot ")+s.missing();
                JLabel card=new JLabel("<html><b>"+c.name+" · "+s.seeds+tr(" seeds"," tohum")+
                    "</b><br>"+c.potion+"<br>"+s.doses+" / "+s.target+tr(" doses"," doz")+
                    "<br>"+tr("Herbs ","Ot ")+s.herbs+" · Unf "+s.unfinished+
                    "<br>"+c.second+" × "+s.secondary+"<br>"+
                    (herblore<c.level ? "Herblore "+c.level+" ↑" :
                    tr("Craftable +","Üretilebilir +")+3*Math.min(s.available(),s.secondary)+tr(" doses"," doz"))+
                    "<br>"+reason+"<br>"+(shortage>0 ? tr("Secondary short ","Ek malzeme açığı ")+shortage :
                    tr("Secondary covered","Ek malzeme yeterli"))+"</html>");
                style(card,s.plant>0 ? MINT : Color.WHITE);
                cards.add(card);
            }
            String v=vault==0 ? tr("unseen","açılmadı") : vault==1 ? tr("cached","kayıtlı") : tr("seen","okundu");
            String b=box==0 ? tr("unseen","açılmadı") : box==1 ? tr("reopen","tekrar aç") :
                box==2 ? tr("none read","okunan yok") : tr("last seen","son kayıt");
            summary.setText("<html>Farm "+farming+" · Herb "+herblore+"<br>Vault · "+v+
                "<br>Seed Box · "+b+"<br><br><b>"+tr("PLANT ","EKİM ")+used+" / "+count+"</b>"+
                planText+(used<count ? "<br>"+(count-used)+tr(" unassigned"," boş patch") : "")+"</html>");
        }
        revalidate();
        repaint();
    }
}
