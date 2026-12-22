import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;

/** Build and launch-check a native app image on the current OS with JDK 21. */
public final class Package {
    static final String VERSION = "0.2.0";
    // macOS jpackage requires a positive leading number for CFBundleVersion.
    static final String MAC_BUILD = "2";

    public static void main(String[] args) throws Exception {
        String os=System.getProperty("os.name");
        boolean win=os.startsWith("Windows");
        if(!win && !os.startsWith("Mac"))throw new IllegalStateException("Run on Windows or macOS.");
        Path root=Path.of("build","native");
        if(args.length>0)throw new IllegalArgumentException("Run java Package.java without arguments.");
        if(Files.exists(root.resolve(win?"Nimflick":"Nimflick.app")))
            throw new IllegalStateException("Move your existing build/native app before packaging another copy.");
        Files.createDirectories(root);
        // Some restricted Windows workspaces report a false negative to the packager's access check.
        Path stage=win && !Files.isWritable(root) ? Files.createTempDirectory("nimflick-build-") : root;
        Path icon=Path.of("build",win?"Nimflick.ico":"Nimflick.icns");
        makeIcon(icon,win);
        String tool=Path.of(System.getProperty("java.home"),"bin",win?"jpackage.exe":"jpackage").toString();
        var cmd=new ArrayList<>(List.of(tool,"--name","Nimflick","--type","app-image","--dest",stage.toString(),
                "--input","build/app","--main-jar","Nimflick.jar","--main-class","nimflick.Nimflick",
                "--icon",icon.toString(),"--app-version",win ? VERSION : MAC_BUILD,"--vendor","Nimflick contributors",
                "--add-modules","java.desktop,java.net.http,java.logging,java.naming,jdk.crypto.ec,jdk.charsets"));
        if(!win) cmd.addAll(List.of("--mac-package-identifier","app.nimflick.desktop"));
        run(cmd,300);
        if(!stage.equals(root)){
            try(var files=Files.walk(stage.resolve("Nimflick"))){
                for(Path src:files.toList()){
                    Path dst=root.resolve(stage.relativize(src));
                    if(Files.isDirectory(src))Files.createDirectories(dst);
                    else Files.copy(src,dst);
                }
            }
        }
        if(!win){
            String plist=root.resolve("Nimflick.app/Contents/Info.plist").toString();
            run(List.of("/usr/bin/plutil","-replace","CFBundleShortVersionString","-string",VERSION,plist),30);
            run(List.of("/usr/bin/plutil","-replace","NSMicrophoneUsageDescription","-string",
                "Record a short task for your local transcription server.",plist),30);
            run(List.of("/usr/bin/codesign","--force","--deep","--sign","-",root.resolve("Nimflick.app").toString()),60);
        }
        Path exe=root.resolve(win?"Nimflick/Nimflick.exe":"Nimflick.app/Contents/MacOS/Nimflick");
        run(List.of(exe.toAbsolutePath().toString(),"--smoke-test"),45);
        System.out.println("Packaged launcher passed the window smoke test.");
    }

    static void makeIcon(Path icon,boolean win)throws Exception {
        byte[] png=Files.readAllBytes(Path.of("docs/icon.png"));
        if(win){
            BufferedImage img=ImageIO.read(new ByteArrayInputStream(png));
            var bytes=new ByteArrayOutputStream();
            var small=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=small.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(img,0,0,256,256,null);g.dispose();
            ImageIO.write(small,"png",bytes);png=bytes.toByteArray();
            var buf=ByteBuffer.allocate(png.length+22).order(ByteOrder.LITTLE_ENDIAN);
            buf.putShort((short)0).putShort((short)1).putShort((short)1).putInt(0);
            buf.putShort((short)1).putShort((short)32).putInt(png.length).putInt(22).put(png);
            Files.write(icon,buf.array());
        } else {
            try(var stream=new DataOutputStream(Files.newOutputStream(icon))){
                stream.writeBytes("icns");stream.writeInt(png.length+16);
                stream.writeBytes("ic09");stream.writeInt(png.length+8);stream.write(png);
            }
        }
    }

    static void run(List<String> args,long seconds)throws Exception {
        Process p=new ProcessBuilder(args).inheritIO().start();
        if(!p.waitFor(seconds,TimeUnit.SECONDS)){p.destroyForcibly();throw new IOException("Timeout in "+args.get(0));}
        if(p.exitValue()!=0)throw new IOException("Failure in "+args.get(0));
    }
}
