package nimflick;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;

/** Regenerate the README preview from the actual practice UI, without screen access. */
public final class Render {
    static void layout(Container c) {
        c.doLayout();
        for(Component child:c.getComponents()) if(child instanceof Container k)layout(k);
    }

    static BufferedImage draw(Studio studio,int w,int h) {
        studio.setSize(w,h);layout(studio);
        BufferedImage out=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=out.createGraphics();
        Art.smooth(g);studio.printAll(g);g.dispose();return out;
    }

    public static void main(String[] args) throws Exception {
        ImageIO.setUseCache(false);
        Files.createDirectories(Path.of("docs"));
        SwingUtilities.invokeAndWait(()->{
            Studio s=new Studio(null);
            try{
                ImageIO.write(draw(s,1112,752),"png",new File("docs/preview.png"));
                s.accept.doClick(0);s.suggestions[1].doClick(0);s.accept.doClick(0);s.suggestions[0].doClick(0);
                ImageIO.write(draw(s,904,632),"png",new File("build/compact.png"));
                s.space.right.doClick(0);
                ImageIO.write(draw(s,1112,752),"png",new File("build/desktop.png"));
                ImageIO.write(Art.badge(512),"png",new File("docs/icon.png"));
                Demo.render();
                Brand.render();
            }catch(IOException e){throw new UncheckedIOException(e);}
        });
    }
}
