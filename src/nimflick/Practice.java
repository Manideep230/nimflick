package nimflick;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Random;
import static nimflick.Art.*;
import static nimflick.Action.Kind;

/** Self-contained interactive test surface, isolated from Robot and the model. */
final class Practice {
    static final int W=960,H=600;
    static final String[] TASKS = {"Pack the camera", "Download the trail map", "Fill the water bottles"};
    static final Point[] TARGETS = {new Point(298,282), new Point(298,344), new Point(298,406),
        new Point(664,143), new Point(717,143)};
    final boolean[] on = new boolean[5];
    private String memo = "Meet at the trailhead at 6 AM.";

    Action plan(String raw, boolean guide) {
        String s = raw.toLowerCase(Locale.ROOT).strip();
        if (s.startsWith("type ")) {
            if (guide) return Action.reply("Switch to Act to replace the memo in the practice note.");
            if (raw.stripLeading().substring(5).length()>40) return Action.reply("Keep the practice memo under 41 characters.");
            return Action.manual(raw,new Rectangle(W,H));
        }
        int id;
        if (s.matches(".*(star|favou?rite|bookmark).*")) id=3;
        else if (s.matches(".*(theme|light|dark|moon|sun|night).*")) id=4;
        else if (s.matches(".*(first|camera|1st|task 1).*")) id=0;
        else if (s.matches(".*(second|map|2nd|task 2).*")) id=1;
        else if (s.matches(".*(third|last|water|bottle|3rd|task 3).*")) id=2;
        else if (s.contains("next")) {
            id=0;while (id<3 && on[id]) id++;
            if (id==3) return Action.reply("All three tasks are complete. Reset the list to try again.");
        } else return Action.reply("Try “Star this note”, “Show me the map task”, “Switch theme” or “Type See you at dawn”.");
        boolean point = guide || s.matches(".*(where|show|point|find|locate).*");
        boolean toggle = s.matches(".*(toggle|switch|change|flip).*");
        boolean wanted = !s.matches(".*(uncheck|unstar|remove|undo|light|clear|unmark).*");
        if (!point && !toggle && on[id]==wanted) return Action.reply("Already done. Try another task or switch the theme.");
        String note;
        if (id<3) note = (point ? "Find the checkbox for " : (on[id] ? "Uncheck " : "Check off ")) + "“"+TASKS[id]+"”.";
        else if (id==3) note=point ? "The star sits beside the theme switch." : (on[3] ? "Remove this note from favorites." : "Add this note to favorites.");
        else note=point ? "This button changes the note theme." : "Switch the note to "+(on[4]?"light":"dark")+" mode.";
        return Action.at(point ? Kind.POINT : Kind.CLICK,TARGETS[id],note);
    }

    int hit(Point p) {
        for(int i=0;i<TARGETS.length;i++) if(TARGETS[i].distance(p)<=24) return i;
        return -1;
    }
    void apply(Action a) {
        if(a.kind()==Kind.TYPE) {memo=a.text(); return;}
        if(a.kind()!=Kind.CLICK) return;
        int id=hit(new Point(a.x(),a.y()));
        if(id>=0) on[id]=!on[id];
    }

    BufferedImage render() {
        var image=new BufferedImage(W*2,H*2,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();smooth(g);g.scale(2,2);
        landscape(g);
        boolean dark=on[4];
        Color card=dark?color(0x1d2b37):color(0xfffefa), ink=dark?WHITE:INK,
                muted=dark?color(0xb4c4d1):MUTED, border=dark?color(0x394956):EDGE;
        for(int i=24;i>=1;i--)box(g,210-i,94-i/2,540+2*i,422+i*2,24+i,new Color(11,18,41,3));
        box(g,210,88,540,422,24,card);
        for(int i=0;i<3;i++){g.setColor(color(new int[]{0xff865d,0xffc568,0x6bcba4}[i]));g.fillOval(242+i*20,110,11,11);}
        words(g,"FIELD NOTES",271,164,16,true,muted);
        words(g,"Sunrise hike",269,215,42,true,ink);
        icon(g,on[3]?"starred":"star",650,129,28,on[3]?color(0xfdb632):muted);
        icon(g,dark?"sun":"moon",705,131,24,muted);
        int count=0; for(int i=0;i<3;i++)if(on[i])count++;
        box(g,531,194,155,8,4,border);
        if(count>0)box(g,531,194,155*count/3,8,4,color(0x2f9c7d));
        words(g,count+"/3",693,204,16,true,muted);
        for(int i=0;i<3;i++) {
            int y=TARGETS[i].y;
            line(g,1.1f);g.setColor(border);g.drawLine(271,y-31,692,y-31);
            if(on[i]) {
                box(g,286,y-12,24,24,7,color(0x21886b));icon(g,"check",289,y-9,18,WHITE);
            } else {
                g.setColor(muted);line(g,2);g.drawRoundRect(286,y-12,24,24,12,12);
            }
            words(g,TASKS[i],333,y+8,23,false,on[i]?muted:ink);
            if(on[i])g.drawLine(333,y,333+g.getFontMetrics().stringWidth(TASKS[i]),y);
        }
        g.setClip(264,447,447,46);
        words(g,memo,271,477,18,false,muted);
        g.dispose();return image;
    }

    static void landscape(Graphics2D g) {
        g.setPaint(new LinearGradientPaint(0,0,0,H,new float[]{0,.35f,.59f,1},
            new Color[]{color(0x394481),color(0xb286b1),color(0xffad7a),color(0x44749c)}));
        g.fillRect(0,0,W,H);
        Random random=new Random(49);
        for(int n=0;n<86;n++){
            int x=random.nextInt(W), y=random.nextInt(175);
            g.setColor(new Color(255,248,235,random.nextInt(140)+50));
            g.fillOval(x,y,2,2);
        }
        for(int i=7;i>0;i--){g.setColor(new Color(255,203,136,14));g.fillOval(86-7*i,172-7*i,83+i*14,83+i*14);}
        g.setColor(color(0xffe5a6));g.fillOval(86,172,83,83);
        g.setColor(color(0x93678c));g.fill(path(0,283,42,246,72,271,93,258,165,299,250,254,488,370,692,303,822,212,895,246,960,216,960,430,0,430));
        g.setColor(color(0x534f7d));g.fill(path(0,262,38,281,82,327,145,291,253,361,675,353,772,261,795,278,885,171,960,256,960,423,0,423));
        g.setColor(color(0xe4b5ac));g.fill(path(845,219,885,171,918,208,892,196,884,209,878,199));
        g.setColor(color(0x373d68));g.fill(path(0,313,39,344,99,367,236,393,664,421,774,361,866,321,915,273,960,252,960,460,0,460));
        g.setPaint(new GradientPaint(0,394,color(0xf1a580),0,589,color(0x656795)));g.fillRect(0,394,W,206);
        for(int i=0;i<145;i++){
            int x=random.nextInt(W), y=394+random.nextInt(175);
            g.setColor(new Color(255,221,171,Math.abs(x-120)<52?150:55));g.fillRoundRect(x,y,random.nextInt(47)+6,2,2,2);
        }
        for(int layer=0;layer<2;layer++) {
            g.setColor(color(layer==0?0x293756:0x19263e));
            for(int i=0;i<150;i++) {
                int d=random.nextInt(282);
                int x=random.nextBoolean()?d:W-d;
                int y=399+layer*105+(int)(.49*d)+random.nextInt(31);
                int h=12+random.nextInt((int)(15+Math.max(0,160-d*.82)));
                g.fillRect(x-6,y,13,300);
                for(int k=0;k<5;k++) {
                    double r=h*(.082+k*.024),a=y-h+h*.145*k;
                    g.fill(path(x-r,a+h*.45,x,a,x+r,a+h*.45));
                }
            }
        }
    }
}
