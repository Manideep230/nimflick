package nimflick;

import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.CancellationException;
import javax.swing.*;
import static nimflick.Art.*;

/** One countdown and one capture, guide or input. Never chains actions. */
final class Session {
    private final Studio studio;
    private final DesktopIO.Shot original;
    private final Rectangle area;
    private final Action action;
    private JWindow bar,marker;
    private Timer timer;
    private Thread task;
    private volatile boolean cancelled;
    private boolean finished;
    private int seconds=3;

    Session(Studio studio, DesktopIO.Shot original, Rectangle area, Action action) {
        this.studio=studio;this.original=original;this.area=area;this.action=action;
    }

    void start() {
        try {
            bar=new JWindow();
            bar.setFocusableWindowState(false);bar.setAlwaysOnTop(true);
            String verb=action==null?"Capture":action.kind()==Action.Kind.POINT?"Show marker":action.label();
            var pane=new Widgets.Panel(INK,0,null);
            var label=new JLabel(verb+" in 3s  ·  Switch to your app");
            label.setForeground(WHITE);label.setFont(font(15,true));label.setBounds(18,0,299,58);pane.add(label);
            var stop=new Widgets.Button("Stop","stop",this::cancel).style(SOFT,INK,null);
            stop.setBounds(318,10,91,38);pane.add(stop);bar.setContentPane(pane);
            Rectangle b=GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration().getBounds();
            bar.setBounds(b.x+(b.width-420)/2,b.y+42,420,58);
            studio.window.setVisible(false);bar.setVisible(true);
            timer=new Timer(1000,e->{
                if(--seconds>0){label.setText(verb+" in "+seconds+"s  ·  Switch to your app");return;}
                timer.stop();bar.dispose();dispatch();
            });
            timer.start();
        } catch(Exception e) {done(null,"Could not show the countdown. Check display permissions.",false);}
    }

    private void dispatch() {
        if(action!=null && action.kind()==Action.Kind.POINT){
            try { showMarker(); }
            catch(Exception e){done(null,"Desktop markers need a display that supports overlays.",false);}
            return;
        }
        task=new Thread(()->{
            try {
                Thread.sleep(310); // Let the desktop compositor remove the banner.
                if(cancelled)return;
                var device=new DesktopIO.Native();
                if(action==null){
                    var shot=DesktopIO.capture(device);
                    SwingUtilities.invokeLater(()->done(shot,"",true));
                } else {
                    DesktopIO.perform(device,original,area,action,()->cancelled);
                    SwingUtilities.invokeLater(()->done(null,"Check the result in your app. Capture again to request another step.",true));
                }
            } catch(Exception e) {
                String reason=e instanceof CancellationException || e instanceof IllegalStateException
                    || e instanceof IllegalArgumentException ? e.getMessage() :
                    "Check Screen Recording and Accessibility permissions. No further input will be sent.";
                SwingUtilities.invokeLater(()->done(null,reason,false));
            }
        },"nimflick-desktop");
        task.setDaemon(true);task.start();
    }

    private void showMarker() {
        marker=new JWindow();
        marker.setFocusableWindowState(false);marker.setAlwaysOnTop(true);
        marker.setBackground(new Color(0,0,0,0));
        var surface=new JComponent(){
            @Override protected void paintComponent(Graphics raw){
                Graphics2D g=(Graphics2D)raw.create();smooth(g);target(g,40,40,.85);g.dispose();
            }
        };
        surface.addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){cancel();}
        });
        marker.setContentPane(surface);
        marker.setBounds(action.x()-40,action.y()-40,80,80);marker.setVisible(true);
        timer=new Timer(4000,e->done(null,"Marker cleared. No input was sent.",true));
        timer.setRepeats(false);timer.start();
    }
    void cancel(){
        cancelled=true;
        if(task!=null)task.interrupt();
        done(null,"Countdown or marker cancelled.",false);
    }

    private void done(DesktopIO.Shot shot,String message,boolean ok){
        if(finished)return;
        finished=true;
        if(timer!=null)timer.stop();
        if(marker!=null)marker.dispose();
        if(bar!=null)bar.dispose();
        studio.finishSession(shot,message,ok);
    }
}
