package nimflick;

import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

/** A sequence of real practice states for the README. Does not access the screen. */
final class Demo implements AutoCloseable {
    private final ImageWriter writer=ImageIO.getImageWritersByFormatName("gif").next();
    private final ImageOutputStream out;
    private boolean first=true;
    private Demo()throws IOException {
        out=ImageIO.createImageOutputStream(new File("docs/practice.gif"));
        writer.setOutput(out);writer.prepareWriteSequence(null);
    }
    private void show(Studio studio,int hundredths)throws IOException {
        BufferedImage frame=Render.draw(studio,1112,752);
        var params=writer.getDefaultWriteParam();
        var meta=writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(frame),params);
        String format=meta.getNativeMetadataFormatName();
        var tree=(IIOMetadataNode)meta.getAsTree(format);
        var delay=(IIOMetadataNode)tree.getElementsByTagName("GraphicControlExtension").item(0);
        delay.setAttribute("delayTime",String.valueOf(hundredths));
        delay.setAttribute("disposalMethod","doNotDispose");
        if(first){
            var apps=new IIOMetadataNode("ApplicationExtensions");
            var repeat=new IIOMetadataNode("ApplicationExtension");
            repeat.setAttribute("applicationID","NETSCAPE");repeat.setAttribute("authenticationCode","2.0");
            repeat.setUserObject(new byte[]{1,0,0});
            apps.appendChild(repeat);tree.appendChild(apps);first=false;
        }
        meta.setFromTree(format,tree);
        writer.writeToSequence(new IIOImage(frame,null,meta),params);
    }
    @Override public void close()throws IOException {
        try{writer.endWriteSequence();}finally{writer.dispose();out.close();}
    }
    static void render()throws IOException {
        Studio ui=new Studio(null);
        try(var gif=new Demo()){
            gif.show(ui,190);
            ui.accept.doClick(0);gif.show(ui,125);
            for(int next:new int[]{0,1,2}){
                ui.suggestions[next].doClick(0);gif.show(ui,145);
                ui.accept.doClick(0);gif.show(ui,120);
            }
        }
    }
}
