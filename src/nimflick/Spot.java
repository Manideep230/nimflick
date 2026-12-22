package nimflick;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.concurrent.CancellationException;

/** One in-memory visual bookmark. Resized matches can only show a marker. */
final class Spot {
    static final int W=57, H=37;
    private static final int[] SCALES={100,75,125,150,200};
    private final int[] pixels;

    Spot(BufferedImage frame, Rectangle allowed, int x, int y) {
        Rectangle tile=new Rectangle(x-W/2,y-H/2,W,H);
        if(!allowed.contains(tile) || !new Rectangle(frame.getWidth(),frame.getHeight()).contains(tile))
            throw new IllegalArgumentException("Choose a target away from the edge of the selected area.");
        pixels=frame.getRGB(tile.x,tile.y,W,H,null,0,W);
        if(new Template(pixels,W,H).probes.length<6)
            throw new IllegalArgumentException("Choose a distinctive icon with more contrast.");
    }

    BufferedImage thumbnail() {
        var tile=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        tile.setRGB(0,0,W,H,pixels,0,W);
        return tile;
    }

    private static int distance(int a,int b){
        return Math.abs((a&255)-(b&255))+Math.abs(((a>>8)&255)-((b>>8)&255))+Math.abs(((a>>16)&255)-((b>>16)&255));
    }

    // Keep both sides of an edge. Sampling just the background can make a blank
    // area look like thousands of candidates. Visit the strongest edges first.
    private static final class Template {
        final int w,h;
        final int[] rgb,probes;
        final int anchor, other, minContrast, scaledLimit;
        Template(int[] rgb,int w,int h) {
            this.w=w;this.h=h;this.rgb=rgb;
            // A wide, high-contrast pair filters solid backgrounds before the
            // more tolerant scale check. Bound its error by the tile's own detail.
            int a=0,b=0,spread=0,r=0,g=0,blue=0;
            for(int k=0;k<rgb.length;k++){
                int color=rgb[k];
                r+=(color>>16)&255;g+=(color>>8)&255;blue+=color&255;
                if(k%w>=w-4 || k/w>=h-4)continue;
                int end=distance(color,rgb[k+4])>distance(color,rgb[k+4*w])?k+4:k+4*w;
                int span=distance(color,rgb[end]);
                if(span>spread){a=k;b=end;spread=span;}
            }
            anchor=a;other=b;minContrast=spread/3;
            int mean=((r/rgb.length)<<16)|((g/rgb.length)<<8)|(blue/rgb.length);
            int variation=0;
            for(int color:rgb)variation+=distance(color,mean);
            scaledLimit=Math.min(w*h*36,variation/4);
            int[] contrast=new int[16],first=new int[16],second=new int[16];
            for(int j=0;j<h-1;j++)for(int i=0;i<w-1;i++){
                int cell=4*(j*4/h)+i*4/w, k=j*w+i;
                int right=distance(rgb[k],rgb[k+1]),down=distance(rgb[k],rgb[k+w]);
                if(Math.max(right,down)>contrast[cell]){
                    contrast[cell]=Math.max(right,down);
                    first[cell]=k;second[cell]=k+(right>down?1:w);
                }
            }
            var cells=new ArrayList<Integer>();
            for(int i=0;i<16;i++)if(contrast[i]>90)cells.add(i);
            cells.sort((i,j)->Integer.compare(contrast[j],contrast[i]));
            probes=new int[cells.size()*2];
            int n=0;
            for(int c:cells){probes[n++]=first[c];probes[n++]=second[c];}
        }
    }

    private Template template(int percent) {
        if(percent==100)return new Template(pixels,W,H);
        int w=Math.round(W*percent/100f),h=Math.round(H*percent/100f);
        var scaled=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        var g=scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(thumbnail(),0,0,w,h,null);g.dispose();
        return new Template(scaled.getRGB(0,0,w,h,null,0,w),w,h);
    }

    record Match(int x,int y,int percent) {
        Point point(){return new Point(x,y);}
        Action propose(String name,boolean click){
            if(percent!=100)
                return Action.at(Action.Kind.POINT,point(),"Possible “"+name+"” at "+percent+"% size. Marker only. Check before teaching it again.");
            return Action.at(click?Action.Kind.CLICK:Action.Kind.POINT,point(),"Found “"+name+"” at original size. Verify the highlighted target.");
        }
    }

    Point find(BufferedImage frame, Rectangle region){return locate(frame,region).point();}

    Match locate(BufferedImage frame, Rectangle region) {
        if(region.width<Math.round(W*.75f) || region.height<Math.round(H*.75f) ||
                !new Rectangle(frame.getWidth(),frame.getHeight()).contains(region))
            throw new IllegalArgumentException("Choose a larger search area.");
        int stride=region.width;
        int[] data=frame.getRGB(region.x,region.y,stride,region.height,null,0,stride);
        double best=Double.POSITIVE_INFINITY;
        Match found=null;
        int minX=stride,minY=region.height,maxX=-1,maxY=-1;
        for(int percent:SCALES){
            Template t=template(percent);
            if(t.w>stride || t.h>region.height || t.probes.length<6)continue;
            int[] offset=new int[t.probes.length];
            for(int i=0;i<offset.length;i++)offset[i]=(t.probes[i]/t.w)*stride+t.probes[i]%t.w;
            int candidates=0,limit=percent==100?t.w*t.h*12:t.scaledLimit;
            int budget=percent==100?Math.min(360,t.probes.length*24):t.probes.length*245;
            int a=(t.anchor/t.w)*stride+t.anchor%t.w;
            int b=(t.other/t.w)*stride+t.other%t.w;
            for(int y=0;y<=region.height-t.h;y++){
                if(Thread.currentThread().isInterrupted())throw new CancellationException();
                next:for(int x=0;x<=stride-t.w;x++) {
                    int base=y*stride+x;
                    if(percent!=100 && distance(data[base+a],data[base+b])<t.minContrast)continue;
                    int sum=0;
                    for(int i=0;i<offset.length;i++){
                        sum+=distance(data[base+offset[i]],t.rgb[t.probes[i]]);
                        if(sum>budget)continue next;
                    }
                    if(++candidates>(percent==100?4000:500000))
                        throw new IllegalArgumentException("Too many similar targets. Select a smaller area.");
                    int error=0;
                    for(int j=0;j<t.h;j++)for(int i=0;i<t.w;i++){
                        error+=distance(t.rgb[j*t.w+i],data[base+j*stride+i]);
                        if(error>limit)continue next;
                    }
                    // Check every scale for duplicates, even after a perfect match.
                    int cx=x+t.w/2,cy=y+t.h/2;
                    minX=Math.min(minX,cx);maxX=Math.max(maxX,cx);
                    minY=Math.min(minY,cy);maxY=Math.max(maxY,cy);
                    if(Math.hypot(maxX-minX,maxY-minY)>6)
                        throw new IllegalArgumentException("Multiple matches. Drag around just one and retry.");
                    double mean=error/(double)(t.w*t.h);
                    if(mean<best){
                        found=new Match(region.x+cx,region.y+cy,percent);best=mean;
                    }
                }
            }
        }
        if(found==null)throw new IllegalArgumentException("No close match. Check the zoom, theme and selected region.");
        return found;
    }
}
