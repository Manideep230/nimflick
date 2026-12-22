package nimflick;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.*;
import static nimflick.Art.*;

final class Widgets {
    static class Panel extends JPanel {
        final int radius;
        Color edge;
        Panel(Color bg, int radius, Color edge) {
            super(null);setOpaque(false);this.radius=radius;this.edge=edge;setBackground(bg);
        }
        @Override protected void paintComponent(Graphics raw) {
            Graphics2D g=(Graphics2D)raw.create();smooth(g);
            box(g,0,0,getWidth(),getHeight(),radius,getBackground());
            if(edge!=null){g.setColor(edge);g.draw(new RoundRectangle2D.Double(.5,.5,getWidth()-1,getHeight()-1,radius*2,radius*2));}
            g.dispose();
        }
    }

    static class Button extends JButton {
        String symbol;
        Color edge;
        int radius=11;
        Button(String title,String symbol,Runnable run) {
            super(title);
            this.symbol=symbol;
            setBorder(null);setOpaque(false);setContentAreaFilled(false);setFocusPainted(false);
            setRolloverEnabled(true);setFont(font(14,true));setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            style(WHITE,INK,EDGE);addActionListener(e->run.run());
        }
        Button hint(String text) {setToolTipText(text);getAccessibleContext().setAccessibleName(text);return this;}
        Button style(Color bg,Color fg,Color stroke) {setBackground(bg);setForeground(fg);edge=stroke;repaint();return this;}
        void active(boolean on) {
            if(on) style(WHITE,INK,EDGE); else style(PAPER,MUTED,null);
        }
        void title(String title,String icon){setText(title);symbol=icon;repaint();}
        @Override protected void paintComponent(Graphics raw) {
            Graphics2D g=(Graphics2D)raw.create();smooth(g);
            Color bg=getBackground(),fg=getForeground();
            if(!isEnabled()){bg=color(0xebece9);fg=color(0x879190);}
            int w=getWidth(),h=getHeight();
            box(g,0,0,w,h,radius,bg);
            if(edge!=null){g.setColor(edge);g.drawRoundRect(0,0,w-1,h-1,2*radius,2*radius);}
            if(isEnabled() && getModel().isRollover())box(g,0,0,w,h,radius,new Color(96,104,104,getModel().isPressed()?65:27));
            if(hasFocus()){line(g,2);g.setColor(ORANGE);g.drawRoundRect(2,2,w-4,h-4,2*radius-2,2*radius-2);}
            int s=h>35?19:16;
            g.setFont(getFont());
            int iconWidth=symbol==null?0:s+(getText().isEmpty()?0:8);
            while(g.getFont().getSize()>10 && g.getFontMetrics().stringWidth(getText())+iconWidth>w-12)
                g.setFont(g.getFont().deriveFont((float)g.getFont().getSize()-1));
            FontMetrics fm=g.getFontMetrics();
            int x=(w-iconWidth-fm.stringWidth(getText()))/2;
            if(symbol!=null)icon(g,symbol,x,(h-s)/2.,s,fg);
            g.setColor(fg);g.drawString(getText(),x+iconWidth,(h+fm.getAscent()-fm.getDescent())/2);g.dispose();
        }
    }

    static class Tabs extends Panel {
        Button left,right;
        Tabs(String a,String ai,Runnable first,String b,String bi,Runnable second) {
            super(PAPER,13,EDGE);
            left=new Button(a,ai,first);right=new Button(b,bi,second);add(left);add(right);
        }
        void choose(boolean first) { left.active(first);right.active(!first); }
        void lock(boolean busy) {left.setEnabled(!busy);right.setEnabled(!busy);}
        @Override public void doLayout() {
            int w=getWidth()/2;left.setBounds(3,3,w-4,getHeight()-6);right.setBounds(w+1,3,w-4,getHeight()-6);
        }
    }

    static class Prompt extends JTextField {
        String placeholder="Ask for a step…";
        Prompt() {
            setOpaque(false);setFont(font(18,false));setForeground(INK);setCaretColor(ORANGE);
            setBorder(BorderFactory.createEmptyBorder(0,3,0,3));
            setSelectionColor(SOFT);setSelectedTextColor(INK);
            getAccessibleContext().setAccessibleName("Your task");
        }
        @Override protected void paintComponent(Graphics raw) {
            super.paintComponent(raw);
            if(getText().isEmpty()) {
                Graphics2D g=(Graphics2D)raw.create();smooth(g);
                words(g,placeholder,3,getHeight()/2+6,17,false,MUTED);g.dispose();
            }
        }
    }

    static void wrap(Graphics2D g,String text,int x,int y,int width,int rows,int size,Color c) {
        g.setFont(font(size,false));g.setColor(c);FontMetrics fm=g.getFontMetrics();
        String rest=text;
        while(!rest.isEmpty() && rows>0){
            int cut=rest.length();
            while(cut>1 && fm.stringWidth(rest.substring(0,cut))>width-4) cut--;
            if(cut<rest.length()){
                int space=rest.lastIndexOf(' ',cut);
                if(space>0)cut=space;
            }
            String part=rest.substring(0,cut);
            rest=rest.substring(cut).stripLeading();
            if (rows==1 && !rest.isEmpty()) part=part.substring(0, Math.max(0,part.length()-2))+"…";
            g.drawString(part,x,y);y+=size+6;rows--;
        }
    }

    static class Zoom extends JComponent {
        BufferedImage img;
        Action step;
        boolean practice;
        @Override protected void paintComponent(Graphics raw) {
            Graphics2D g=(Graphics2D)raw.create();smooth(g);
            int w=getWidth(),h=getHeight();
            g.clip(new RoundRectangle2D.Double(0,0,w,h,24,24));
            g.setColor(PAPER);g.fillRect(0,0,w,h);
            if(step!=null && step.targeted() && img!=null) {
                boolean checklist=practice && step.x()<400;
                double scale=checklist ? Math.min(.53,(w-57)/515.0) : practice?.62:1.52;
                double factor=practice?2:1;
                double markerX=checklist?43:w*.45;
                int dx=(int)Math.round(markerX-step.x()*factor*scale);
                int dy=(int)Math.round(h*.5-step.y()*factor*scale);
                if(checklist) {
                    g.setColor(new Color(img.getRGB(510,560)));g.fillRect(0,0,w,h);
                    Shape old=g.getClip();
                    g.clipRect(0,h/2-23,w,46);
                    g.drawImage(img,dx,dy,(int)Math.round(img.getWidth()*scale),(int)Math.round(img.getHeight()*scale),null);
                    g.setClip(old);
                } else g.drawImage(img,dx,dy,(int)Math.round(img.getWidth()*scale),(int)Math.round(img.getHeight()*scale),null);
                target(g,markerX,h*.5,.1);
            } else {
                for(int x=8;x<w;x+=12) for(int y=7;y<h;y+=12) { g.setColor(color(0xd4dcd9));g.fillOval(x,y,2,2); }
                box(g,w/2-26,h/2-26,52,52,20,WHITE);
                icon(g,step==null?"target":step.kind()==Action.Kind.ANSWER?"eye":"layers",w/2.-14,h/2.-14,28,ORANGE);
            }
            g.setColor(EDGE);g.drawRoundRect(0,0,w-1,h-1,24,24);g.dispose();
        }
    }
}
