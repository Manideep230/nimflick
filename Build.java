import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.tools.ToolProvider;

/** Standalone JDK build. Run from the repository root with java Build.java [test|preview]. */
public final class Build {
    static final Path out = Path.of("build"), source = Path.of("src");

    public static void main(String[] args) throws Exception {
        String mode=args.length==0 ? "jar" : args[0];
        if(!Set.of("jar","test","preview").contains(mode))
            throw new IllegalArgumentException("Use java Build.java [test|preview]");
        Files.createDirectories(out);
        Path classes=Files.createTempDirectory(out,"compiled-");
        try {
            compile(source,classes,null);
            if(!mode.equals("jar")) {
                Path tests=Files.createTempDirectory(out,"tests-");
                try {
                    compile(Path.of("test"),tests,classes);
                    String exe=System.getProperty("os.name").startsWith("Windows") ? "java.exe":"java";
                    String java=Path.of(System.getProperty("java.home"),"bin",exe).toString();
                    int code=new ProcessBuilder(java,"-Djava.awt.headless=true","-cp",classes+File.pathSeparator+tests,
                        mode.equals("test")?"nimflick.Tests":"nimflick.Render").inheritIO().start().waitFor();
                    if(code!=0)throw new IllegalStateException(mode+" failed");
                } finally {clean(tests);}
            }
            Path target=Files.createDirectories(out.resolve("app")).resolve("Nimflick.jar");
            Manifest mf=new Manifest();
            mf.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION,"1.0");
            mf.getMainAttributes().put(Attributes.Name.MAIN_CLASS,"nimflick.Nimflick");
            try(var jar=new JarOutputStream(Files.newOutputStream(target),mf);var files=Files.walk(classes)){
                for(Path f:files.filter(Files::isRegularFile).sorted().toList()){
                    String entry=classes.relativize(f).toString().replace(File.separatorChar,'/');
                    jar.putNextEntry(new JarEntry(entry));Files.copy(f,jar);jar.closeEntry();
                }
            }
            System.out.println("Built "+target);
        } finally {clean(classes);}
    }
    private static void compile(Path dir,Path dest,Path classPath) throws IOException {
        var compiler=ToolProvider.getSystemJavaCompiler();
        if(compiler==null)throw new IllegalStateException("Install a JDK (17 or newer).");
        var args=new ArrayList<>(List.of("--release","17","-encoding","UTF-8","-d",dest.toString()));
        if(classPath!=null)args.addAll(List.of("-cp",classPath.toString()));
        try(var files=Files.walk(dir)){
            files.filter(f->f.toString().endsWith(".java")).map(Path::toString).sorted().forEach(args::add);
        }
        if(compiler.run(null,null,null,args.toArray(String[]::new))!=0)throw new IllegalStateException("Compilation failed");
    }
    private static void clean(Path tmp) throws IOException {
        if(!tmp.toAbsolutePath().normalize().getParent().equals(out.toAbsolutePath().normalize()))
            throw new IOException("Unexpected output path");
        try(var paths=Files.walk(tmp)){
            for(Path p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);
        }
    }
}
