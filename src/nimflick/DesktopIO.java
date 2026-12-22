package nimflick;

import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/** The sole native input boundary. All calls happen off the Swing thread. */
final class DesktopIO {
    static final long LIFETIME = Duration.ofMinutes(3).toNanos();

    record Shot(BufferedImage image, long taken) {
        Rectangle bounds() { return new Rectangle(image.getWidth(), image.getHeight()); }
        boolean expired() { return System.nanoTime() - taken > LIFETIME; }
    }

    interface Device {
        BufferedImage read();
        Point mouse();
        void move(int x, int y);
        void click();
        void wheel(int ticks);
        void type(Keys.Stroke stroke);
    }

    static final class Native implements Device {
        private final GraphicsDevice screen;
        private final Robot robot;
        Native() throws AWTException {
            screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
            robot = new Robot(screen);
        }
        @Override public BufferedImage read() {
            Rectangle b = screen.getDefaultConfiguration().getBounds();
            if (b.x != 0 || b.y != 0) throw new IllegalStateException("Primary display must start at (0, 0).");
            return robot.createScreenCapture(b);
        }
        @Override public Point mouse() {
            PointerInfo p = MouseInfo.getPointerInfo();
            if (p == null || !screen.equals(p.getDevice()))
                throw new CancellationException("Keep the pointer on the primary display.");
            return p.getLocation();
        }
        @Override public void move(int x,int y) { robot.mouseMove(x,y); }
        @Override public void click() {
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            try { robot.delay(30); }
            finally { robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK); }
        }
        @Override public void wheel(int ticks) { robot.mouseWheel(ticks); }
        @Override public void type(Keys.Stroke k) {
            if (k.shift()) robot.keyPress(KeyEvent.VK_SHIFT);
            try {
                robot.keyPress(k.code());
                robot.keyRelease(k.code());
            } finally {
                if (k.shift()) robot.keyRelease(KeyEvent.VK_SHIFT);
            }
        }
    }

    static Shot capture(Device dev) {
        var frame = dev.read();
        if (blank(frame)) throw new IllegalStateException("Blank capture. Check screen recording access and try again.");
        return new Shot(frame,System.nanoTime());
    }

    static boolean blank(BufferedImage img) {
        int first = img.getRGB(0,0);
        for (int y=0;y<img.getHeight();y+=9)
            for (int x=0;x<img.getWidth();x+=9)
                if (img.getRGB(x,y) != first) return false;
        return true;
    }

    // Compare a whole-screen grid and a denser patch at the intended target.
    // This is only a visual guard. It cannot prove window or field identity.
    static boolean same(BufferedImage before, BufferedImage now, Action a) {
        int w=before.getWidth(), h=before.getHeight();
        if (w!=now.getWidth() || h!=now.getHeight()) return false;
        if (difference(before,now,new Rectangle(w,h),6) > (a.kind()==Action.Kind.TYPE ? .002 : .018)) return false;
        if (!a.targeted()) return true;
        Rectangle patch = new Rectangle(a.x()-32,a.y()-25,65,51).intersection(new Rectangle(w,h));
        return !patch.isEmpty() && difference(before,now,patch,1) < .04;
    }

    private static double difference(BufferedImage a, BufferedImage b, Rectangle area, int step) {
        int changed=0, count=0;
        for (int y=area.y;y<area.y+area.height;y+=step)
            for (int x=area.x;x<area.x+area.width;x+=step) {
                int p=a.getRGB(x,y), q=b.getRGB(x,y);
                count++;
                if (Math.abs((p&255)-(q&255)) + Math.abs(((p>>8)&255)-((q>>8)&255))
                    + Math.abs(((p>>16)&255)-((q>>16)&255)) > 72) changed++;
            }
        return changed/(double)Math.max(count,1);
    }

    static void check(Point p, Point anchor, BooleanSupplier stopped) {
        if (stopped.getAsBoolean() || Thread.currentThread().isInterrupted()
                || (p.x < 6 && p.y < 6) || (anchor != null && anchor.distance(p)>3))
            throw new CancellationException("Pointer moved or stop requested. Step interrupted.");
    }

    static void perform(Device dev, Shot shot, Rectangle area, Action a, BooleanSupplier stopped) throws InterruptedException {
        if (!a.input() || !shot.bounds().contains(area) || area.isEmpty())
            throw new IllegalArgumentException("Invalid step.");
        if (a.targeted() && (!area.contains(a.x(),a.y()) || (a.x()<6 && a.y()<6)))
            throw new IllegalArgumentException("Target outside selection or in stop corner.");
        if (shot.expired()) throw new IllegalStateException("Preview expired. Capture again.");
        Point start = dev.mouse();
        check(start,null,stopped);
        if (!same(shot.image(),dev.read(),a))
            throw new IllegalStateException("Screen changed. Capture again before continuing.");
        check(dev.mouse(),start,stopped);
        if (a.kind() == Action.Kind.TYPE) {
            for (char c : a.text().toCharArray()) {
                check(dev.mouse(),start,stopped);
                dev.type(Keys.stroke(c));
                Thread.sleep(35);
            }
            return;
        }
        dev.move(a.x(),a.y());
        Point target = new Point(a.x(),a.y());
        for (int i=0;i<6;i++) {
            Thread.sleep(30);
            check(dev.mouse(),target,stopped);
        }
        if (a.kind()==Action.Kind.CLICK) dev.click();
        else dev.wheel(a.kind()==Action.Kind.UP ? -3 : 3);
    }
}
