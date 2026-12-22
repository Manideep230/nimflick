package nimflick;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import static nimflick.Art.*;

final class Preview extends JComponent {
    final Studio studio;
    BufferedImage img;
    Point start, end;
    double pulse;

    Preview(Studio studio) {
        this.studio=studio;
        var listener=new MouseAdapter(){
            @Override public void mousePressed(MouseEvent e) {
                if (studio.busy || img==null || !view().contains(e.getPoint()) || !SwingUtilities.isLeftMouseButton(e)) return;
                start=fromScreen(e.getPoint());end=null;
            }
            @Override public void mouseDragged(MouseEvent e) {
                if(start!=null && !studio.practice && !studio.busy){end=fromScreen(e.getPoint());repaint();}
            }
            @Override public void mouseReleased(MouseEvent e) {
                if(start==null || studio.busy || img==null){start=end=null;return;}
                Point p=fromScreen(e.getPoint());Point origin=start;start=end=null;
                if(!studio.practice && Math.abs(p.x-origin.x)>=24 && Math.abs(p.y-origin.y)>=24){
                    studio.select(new Rectangle(origin).union(new Rectangle(p)));
                } else if(origin.distance(p)<10) studio.pick(p);
                repaint();
            }
        };
        addMouseListener(listener);addMouseMotionListener(listener);
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
    }

    int logicalWidth(){return studio.practice?Practice.W:img.getWidth();}
    int logicalHeight(){return studio.practice?Practice.H:img.getHeight();}
    Rectangle view() {
        if(img==null)return new Rectangle(getWidth(),getHeight());
        double s=Math.min(getWidth()/(double)logicalWidth(),getHeight()/(double)logicalHeight());
        int w=(int)Math.round(logicalWidth()*s),h=(int)Math.round(logicalHeight()*s);
        return new Rectangle((getWidth()-w)/2,(getHeight()-h)/2,w,h);
    }

    Point fromScreen(Point p){
        Rectangle v=view();
        return new Point(Math.min(logicalWidth()-1,Math.max(0,(int)((p.x-v.x)*logicalWidth()/(double)v.width))),
                Math.min(logicalHeight()-1,Math.max(0,(int)((p.y-v.y)*logicalHeight()/(double)v.height))));
    }

    Point toScreen(int x,int y) {
        Rectangle v=view();
        return new Point(v.x+(int)Math.round(x*v.width/(double)logicalWidth()),v.y+(int)Math.round(y*v.height/(double)logicalHeight()));
    }

    @Override protected void paintComponent(Graphics raw) {
        Graphics2D g=(Graphics2D)raw.create();smooth(g);
        Rectangle v=view();
        g.clip(new RoundRectangle2D.Double(v.x,v.y,v.width,v.height,34,34));
        if(img==null) {
            box(g,0,0,v.width,v.height,0,color(0xe7ece9));
            int x=v.width/2,y=v.height/2;
            for(int a=6;a<v.width;a+=20)for(int b=7;b<v.height;b+=20){
                if(Math.abs(a-x)<228 && Math.abs(b-y)<100)continue;
                g.setColor(color(0xcbd5d2));g.fillOval(a,b,2,2);
            }
            box(g,x-35,y-88,70,70,24,WHITE);
            icon(g,"screen",x-18,y-71,36,INK);
            centered(g,"Choose what to show",y+23,24,true,INK);
            centered(g,"Capture your primary display, then drag to select an area.",y+58,15,false,MUTED);
            centered(g,"You review the selection before asking a local model.",y+82,15,false,MUTED);
        } else {
            g.drawImage(img,v.x,v.y,v.width,v.height,null);
            Rectangle r=studio.area;
            if(start!=null && end!=null)r=new Rectangle(start).union(new Rectangle(end));
            if(!studio.practice && r!=null && !r.equals(new Rectangle(logicalWidth(),logicalHeight()))){
                Point a=toScreen(r.x,r.y),b=toScreen(r.x+r.width,r.y+r.height);
                Rectangle box=new Rectangle(a).union(new Rectangle(b));
                Area shade=new Area(v);shade.subtract(new Area(box));g.setColor(new Color(14,25,30,154));g.fill(shade);
                line(g,2);g.setColor(ORANGE);g.draw(box);
            }
            if(studio.step!=null && studio.step.targeted() && start==null){
                Point p=toScreen(studio.step.x(),studio.step.y());
                target(g,p.x,p.y,pulse);
            }
        }
        g.dispose();
    }

    private void centered(Graphics2D g,String text,int y,int size,boolean bold,Color c) {
        int w=g.getFontMetrics(font(size,bold)).stringWidth(text);
        words(g,text,(getWidth()-w)/2,y,size,bold,c);
    }
}
