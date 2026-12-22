package nimflick;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;

public final class Nimflick {
    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name","Nimflick");
        ImageIO.setUseCache(false);
        SwingUtilities.invokeLater(()->{
            JFrame frame=new JFrame("Nimflick");
            frame.setIconImage(Art.badge(128));
            if(Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE))
                Taskbar.getTaskbar().setIconImage(Art.badge(256));
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            Studio ui=new Studio(frame);frame.setContentPane(ui);
            Rectangle r=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            ui.setPreferredSize(new Dimension(Math.min(1112,r.width-20),Math.min(752,r.height-55)));
            frame.setMinimumSize(new Dimension(900,665));
            frame.pack();frame.setLocationRelativeTo(null);
            if(args.length==1 && args[0].equals("--smoke-test")) {
                try {
                    ui.accept.doClick(0);
                    if(!ui.success)throw new IllegalStateException("Practice step failed.");
                    ui.space.right.doClick(0);
                    if(ui.shot!=null || !ui.guide || ui.practice)throw new IllegalStateException("Desktop startup failed.");
                    System.out.println("PASS  Native window and practice controls");
                    frame.dispose();
                    System.exit(0);
                } catch(Throwable error) {
                    error.printStackTrace();System.exit(1);
                }
            }
            frame.setVisible(true);
        });
    }
}
