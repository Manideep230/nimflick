package nimflick;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;
import static nimflick.Art.*;

/** Reuse the practice scene and app mark for the repository and link preview. */
final class Brand {
    static void render() throws IOException {
        ImageIO.write(draw(false), "png", new File("docs/banner.png"));
        ImageIO.write(draw(true), "png", new File("docs/social.png"));
        var sky=new BufferedImage(Practice.W,Practice.H,BufferedImage.TYPE_INT_RGB);
        var g=sky.createGraphics();
        smooth(g);Practice.landscape(g);g.dispose();
        ImageIO.write(sky,"png",new File("docs/sunset.png"));
    }

    private static BufferedImage draw(boolean social) {
        int width = social ? 1280 : 1680;
        int height = social ? 640 : 374;
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        smooth(g);
        Color night = color(0x171f39);
        g.setColor(night);
        g.fillRect(0,0,width,height);

        Graphics2D sky = (Graphics2D) g.create();
        sky.translate(width, social ? -7 : -106);
        sky.scale(-1.22, 1.22);
        Practice.landscape(sky);
        sky.dispose();

        g.setPaint(new GradientPaint(social ? 565 : width-880,0,night,width-300,0,new Color(23,31,57,0)));
        g.fillRect(0,0,width,height);
        Random rng = new Random(34);
        for (int i=0; i<85; i++) {
            int x = rng.nextInt(width-420), y = rng.nextInt(height);
            if (x<760 && y>45 && y<height-58) continue;
            g.setColor(new Color(255,255,255,rng.nextInt(125)+50));
            g.fillOval(x,y,i%8==0?3:2,2);
        }

        int x = social ? 82 : 92, y = social ? 222 : 78;
        box(g,x,y,122,122,32,PAPER);
        icon(g,"logo",x+17,y+17,88,INK);
        words(g,"Nimflick",x+152,y+101,122,true,WHITE);
        words(g,"Point once. Find it again.",x+2,y+202,49,false,color(0xe2e8fc));
        if (social) words(g,"A desktop assistant for Windows and macOS",x+3,y+275,28,false,color(0xaab7da));

        int sx = width-155, sy = social ? 253 : 154;
        g.setColor(new Color(255,255,255,170));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0,
                new float[]{4,13},0));
        var trail = new Path2D.Double();
        trail.moveTo(sx-354,sy+127);
        trail.curveTo(sx-206,sy+187,sx-174,sy+14,sx-293,sy+24);
        trail.curveTo(sx-380,sy+24,sx-294,sy+204,sx-21,sy+30);
        g.draw(trail);
        g.setColor(WHITE);
        line(g,3);
        g.drawOval(sx-69,sy-69,138,138);
        icon(g,"cursor",sx-10,sy+1,65,INK);
        g.dispose();
        return image;
    }
}
