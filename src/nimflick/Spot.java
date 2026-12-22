package nimflick;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.CancellationException;

/**
 * One deliberately small in-memory visual bookmark. A strict translation-only
 * match is appropriate for finding an unchanged toolbar icon after a window moves.
 */
final class Spot {
    static final int W=57, H=37;
    private final int[] pixels;
    private final int[] probes=new int[16];

    Spot(BufferedImage frame, Rectangle allowed, int x, int y) {
        Rectangle tile=new Rectangle(x-W/2,y-H/2,W,H);
        if(!allowed.contains(tile) || !new Rectangle(frame.getWidth(),frame.getHeight()).contains(tile))
            throw new IllegalArgumentException("Choose a target away from the edge of the selected area.");
        pixels=frame.getRGB(tile.x,tile.y,W,H,null,0,W);
        // Sample the highest-contrast location in each cell to reject empty patches quickly.
        int[] contrast=new int[16];
        for(int j=0;j<H-1;j++)for(int i=0;i<W-1;i++){
            int cell=4*(j*4/H)+i*4/W, k=j*W+i;
            int diff=Math.max(distance(pixels[k],pixels[k+1]),distance(pixels[k],pixels[k+W]));
            if(diff>contrast[cell]){contrast[cell]=diff;probes[cell]=k;}
        }
        int strong=0;
        for(int c:contrast)if(c>90)strong++;
        if(strong<3)throw new IllegalArgumentException("Choose a distinctive icon with more contrast.");
    }

    BufferedImage thumbnail() {
        var tile=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        tile.setRGB(0,0,W,H,pixels,0,W);
        return tile;
    }

    private static int distance(int a,int b){
        return Math.abs((a&255)-(b&255))+Math.abs(((a>>8)&255)-((b>>8)&255))+Math.abs(((a>>16)&255)-((b>>16)&255));
    }
    Point find(BufferedImage frame, Rectangle region) {
        if(region.width<W || region.height<H || !new Rectangle(frame.getWidth(),frame.getHeight()).contains(region))
            throw new IllegalArgumentException("Choose a larger search area.");
        int stride=region.width;
        int[] data=frame.getRGB(region.x,region.y,stride,region.height,null,0,stride);
        int[] offset=new int[probes.length];
        for(int i=0;i<offset.length;i++)offset[i]=(probes[i]/W)*stride+probes[i]%W;
        int best=Integer.MAX_VALUE, candidates=0;
        Point found=null;
        for(int y=0;y<=region.height-H;y++){
            if(Thread.currentThread().isInterrupted())throw new CancellationException();
            next:for(int x=0;x<=stride-W;x++) {
                int base=y*stride+x;
                int sum=0;
                for(int i=0;i<offset.length;i++){
                    sum+=distance(data[base+offset[i]],pixels[probes[i]]);
                    if(sum>360)continue next;
                }
                if(++candidates>4000)throw new IllegalArgumentException("Too many similar targets. Select a smaller area.");
                int error=0;
                for(int j=0;j<H;j++)for(int i=0;i<W;i++){
                    error+=distance(pixels[j*W+i],data[base+j*stride+i]);
                    if(error>W*H*12)continue next;
                }
                Point p=new Point(region.x+x+W/2,region.y+y+H/2);
                if(found!=null && p.distance(found)>6)
                    throw new IllegalArgumentException("Multiple matches. Drag around just one and retry.");
                if(error<best){found=p;best=error;}
            }
        }
        if(found==null)throw new IllegalArgumentException("No close match. Check the zoom, theme and selected region.");
        return found;
    }
}
