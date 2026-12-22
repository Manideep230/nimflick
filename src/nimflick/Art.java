package nimflick;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

/** Small, scalable vector marks. No downloaded assets or icon fonts. */
final class Art {
    static final Color INK = color(0x182528), MUTED = color(0x5a6b6e), PAPER = color(0xf5f6f3),
        EDGE = color(0xdde2de), MINT = color(0xdaf3e8), GREEN = color(0x11684e),
        ORANGE = color(0xff6436), SOFT = color(0xffe7db), WHITE=Color.WHITE;

    static Color color(int rgb) { return new Color(rgb); }
    private static final String FAMILY = System.getProperty("os.name").startsWith("Windows") ? "Segoe UI" : "SansSerif";
    static Font font(int size, boolean bold) { return new Font(FAMILY,bold ? Font.BOLD : Font.PLAIN,size); }
    static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }
    static void line(Graphics2D g,float w) { g.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND)); }
    static Path2D path(double... points) {
        var p=new Path2D.Double();
        p.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2) p.lineTo(points[i],points[i+1]);
        return p;
    }
    static void words(Graphics2D g,String s,int x,int y,int size,boolean bold,Color c) {
        g.setColor(c); g.setFont(font(size,bold)); g.drawString(s,x,y);
    }
    static void box(Graphics2D g,int x,int y,int w,int h,int r,Color c) {
        g.setColor(c); g.fillRoundRect(x,y,w,h,2*r,2*r);
    }
    static void icon(Graphics2D base,String name,double x,double y,double size,Color c) {
        Graphics2D g=(Graphics2D)base.create();
        smooth(g); g.translate(x,y); g.scale(size/24.0,size/24.0); line(g,1.85f); g.setColor(c);
        switch(name) {
            case "logo" -> {
                g.setColor(ORANGE); g.fill(path(1,1,23,9,14,12,8,20));
                g.setColor(INK); g.fill(path(10.8,20,15.1,13.8,21,21,17.5,23,14.3,18));
            }
            case "cursor" -> {
                Path2D p=path(2,1,22,10,14.2,12.1,20,20,16,23,10,15,6.2,21,2,1);
                g.setColor(WHITE); line(g,3); g.draw(p); g.setColor(c); g.fill(p);
            }
            case "target" -> {
                g.drawOval(4,4,16,16); g.drawOval(9,9,6,6);
                g.drawLine(12,1,12,5);g.drawLine(12,19,12,23);g.drawLine(1,12,5,12);g.drawLine(19,12,23,12);
            }
            case "eye" -> { g.draw(new QuadCurve2D.Double(1,12,12,-4,23,12));g.draw(new QuadCurve2D.Double(1,12,12,28,23,12));g.drawOval(9,9,6,6); }
            case "mic" -> {
                g.drawRoundRect(9,2,6,13,6,6);g.drawArc(5,5,14,14,180,180);
                g.drawLine(12,19,12,22);g.drawLine(9,22,15,22);
            }
            case "screen" -> {g.drawRoundRect(2,3,20,14,3,3);g.drawLine(12,17,12,21);g.drawLine(7,21,17,21);}
            case "practice" -> {g.drawRoundRect(3,3,18,18,5,5);g.fill(path(10,7.6,16.8,12,10,16.4));}
            case "arrow" -> {g.drawLine(3,12,20,12);g.draw(path(14,5,21,12,14,19));}
            case "run" -> g.fill(path(6,3,21,12,6,21));
            case "reset" -> {g.drawArc(4,4,16,16,136,294);g.draw(path(3,3,3,9,9,9));}
            case "check" -> {line(g,2.6f);g.draw(path(4,12,10,18,21,6));}
            case "star", "starred" -> {
                Path2D star=path(12,2,15.25,8.4,22.5,9.25,17.2,14.3,18.5,21.5,12,18,5.5,21.5,6.8,14.3,1.5,9.25,8.75,8.4,12,2);
                if(name.equals("starred"))g.fill(star);else g.draw(star);
            }
            case "moon" -> {
                Area a=new Area(new Ellipse2D.Float(2,2,20,20));
                a.subtract(new Area(new Ellipse2D.Float(9,-1,17,17)));g.fill(a);
            }
            case "sun" -> {g.drawOval(7,7,10,10);for(int i=0;i<8;i++){g.rotate(Math.PI/4,12,12);g.drawLine(12,1,12,3);}}
            case "stop" -> g.fillRoundRect(5,5,14,14,3,3);
            case "close" -> {g.drawLine(6,6,18,18);g.drawLine(6,18,18,6);}
            case "lock" -> {g.drawRoundRect(5,10,14,11,3,3);g.drawArc(8,2,8,14,0,180);g.drawLine(12,14,12,17);}
            case "layers" -> {g.draw(path(2,8,12,3,22,8,12,13,2,8)); g.draw(path(2,12,12,17,22,12));g.draw(path(2,16,12,21,22,16));}
            case "help" -> {g.drawOval(2,2,20,20);g.drawArc(9,6,6,6,0,180); g.draw(path(15,9,14,11,12,13,12,14));g.fillOval(11,16,2,2);}
            case "crop" -> {g.draw(path(6,2,6,18,22,18));g.draw(path(2,6,18,6,18,22));}
            case "sliders" -> {g.drawLine(3,7,8,7);g.drawLine(12,7,21,7);g.drawLine(3,17,12,17);g.drawLine(16,17,21,17);g.drawOval(8,5,4,4);g.drawOval(12,15,4,4);}
        }
        g.dispose();
    }

    static BufferedImage badge(int s) {
        BufferedImage img=new BufferedImage(s,s,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=img.createGraphics(); smooth(g);
        box(g,0,0,s,s,s/5,PAPER); icon(g,"logo",s*.12,s*.12,s*.76,INK); g.dispose();return img;
    }
    static void target(Graphics2D g,double x,double y,double pulse) {
        Graphics2D a=(Graphics2D)g.create();
        a.translate(x,y);
        double r=20+pulse*8;
        a.setColor(new Color(255,88,35,45));a.fill(new Ellipse2D.Double(-r,-r,2*r,2*r));
        line(a,5);a.setColor(new Color(255,255,255,215));a.drawOval(-17,-17,34,34);
        line(a,3);a.setColor(ORANGE);a.drawOval(-17,-17,34,34);
        icon(a,"cursor",4,5,24,INK);a.dispose();
    }
}
