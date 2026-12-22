package nimflick;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.concurrent.CancellationException;
import static nimflick.Action.Kind.*;
import static nimflick.DesktopIO.*;

public final class Tests {
    private static int checks;
    private static void check(boolean condition,String label) {
        if(!condition)throw new AssertionError(label);
        checks++;
    }
    @FunctionalInterface interface Attempt {void run() throws Exception;}
    static void rejects(Class<? extends Exception> type,Attempt test) throws Exception {
        try { test.run(); } catch(Exception e) {
            if(!type.isInstance(e))throw e;
            checks++;return;
        }
        throw new AssertionError("Expected "+type);
    }

    public static void main(String[] args)throws Exception {
        ImageIO.setUseCache(false);
        jsonAndModel();
        localPayload();
        loopback();
        practice();
        matching();
        multiScale();
        desktop();
        SwingUtilities.invokeAndWait(Tests::studio);
        System.out.println("PASS  "+checks+" checks. Synthetic images and input only.");
    }

    static void jsonAndModel()throws Exception {
        String raw="Hi \u0000\t\n\"雪🌱\\";
        check(raw.equals(Json.parse(Json.quote(raw))),"Unicode JSON");
        check(Json.object(Json.parse("{\"a\":[true,null,-1.45e+5,\"\\u0041\"]}")).size()==1,"nested JSON");
        for(String bad:new String[]{"","[1,]","{","null surprise","00","{\"a\":null,\"a\":1}","{\"a\":1,}","[1e]","\"\\u000X\"","[".repeat(40)})
            rejects(IllegalArgumentException.class,()->Json.parse(bad));
        Rectangle r=new Rectangle(101,160,402,311);
        String json="{\"action\":\"click\",\"x\":0,\"y\":1000,\"note\":\"Click here.\"}";
        Action action=Action.fromModel(json,r,false);
        check(action.x()==101 && action.y()==470 && action.kind()==CLICK,"map to crop endpoints");
        check(Action.fromModel(json,r,true).kind()==POINT,"guide overrides click");
        check(Action.fromModel(json.replace("click","answer"),r,false).kind()==ANSWER,"read-only answer");
        rejects(IllegalArgumentException.class,()->Action.fromModel(json.replace("click","answer").replace("1000","1001"),r,true));
        rejects(IllegalArgumentException.class,()->Action.fromModel(json.replace("Click here.","Q".repeat(181)),r,true));
        for(String bad:new String[]{json.replace("1000","1001"),json.replace("1000","-1"),json.replace("1000","1.5"),
                 json.replace("click","shell"), json.replace("click","type"),json.replace("click","scroll"),
                 json.replace("}",",\"key\":\"enter\"}"),json.replace("}",",\"action\":\"answer\"}"),"Text before "+json})
            rejects(IllegalArgumentException.class,()->Action.fromModel(bad,r,false));
    }
    static void localPayload()throws Exception {
        var image=new BufferedImage(1800,980,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();g.setColor(Color.RED);g.fillRect(0,0,1800,980);
        var r=new Rectangle(111,43,1600,800);g.setColor(Color.BLUE);g.fill(r);g.dispose();
        String goal="What does \"Settings\" do?";
        var data=Json.object(Json.parse(LocalAI.payload("qwen2.5vl:7b",goal,image,r,true)));
        var fmt=Json.object(data.get("format"));
        var props=Json.object(fmt.get("properties"));
        check(Boolean.FALSE.equals(fmt.get("additionalProperties")),"exact response schema");
        check(Json.object(props.get("action")).get("enum").equals(java.util.List.of("point","answer")),"Guide schema");
        check(Json.object(props.get("x")).get("maximum").equals(1000L),"coordinate ceiling");
        check(Json.object(props.get("note")).get("maxLength").equals(180L),"bounded message");
        var clickData=Json.object(Json.parse(LocalAI.payload("model","CLICK search",image,new Rectangle(100,200),false)));
        var allowed=Json.object(Json.object(clickData.get("format")).get("properties"));
        check(Json.object(allowed.get("action")).get("enum").equals(java.util.List.of("point","click","answer")),"Act schema");
        check(!LocalAI.allowClick("Click search",true),"no clicks in Guide");
        check(!LocalAI.allowClick("Where do I click?",false),"questions stay read-only");
        String b64=Json.string(((java.util.List<?>)data.get("images")).get(0));
        var cropped=ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(b64)));
        check(cropped.getWidth()==1440 && cropped.getHeight()==720,"bounded image");
        check(cropped.getRGB(0,0)==Color.BLUE.getRGB() && cropped.getRGB(1439,719)==Color.BLUE.getRGB(),"crop only");
        check(Json.string(data.get("prompt")).endsWith(goal),"prompt");
        check(Boolean.FALSE.equals(data.get("stream")),"nonstreaming JSON");
        rejects(IllegalArgumentException.class,()->LocalAI.payload("remote:cloud",goal,image,r,true));
        rejects(IllegalArgumentException.class,()->LocalAI.payload("a",goal,image,new Rectangle(-1,5,50,30),true));
        byte[] clip=Mic.wav(new byte[32000]);
        check(new String(clip,0,4,java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF") && clip.length==32044,"mono WAV");
    }
    static void loopback()throws Exception {
        var server=com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        server.createContext("/api/generate",x->{
            try(x) {
                var request=Json.object(Json.parse(new String(x.getRequestBody().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)));
                if("POST".equals(x.getRequestMethod()) && request.containsKey("images"))calls.incrementAndGet();
                String s="{\"response\":"+Json.quote("{\"action\":\"click\",\"x\":500,\"y\":500,\"note\":\"Look here.\"}")+"}";
                String task=Json.string(request.get("prompt"));
                if(task.endsWith("truncated"))s="{\"done_reason\":\"length\","+s.substring(1);
                byte[] body=s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                x.sendResponseHeaders(200,body.length);x.getResponseBody().write(body);
            }
        });
        server.createContext("/inference",x->{
            try(x) {
                String clip=new String(x.getRequestBody().readAllBytes(),java.nio.charset.StandardCharsets.ISO_8859_1);
                if(clip.contains("name=\"file\"") && clip.contains("RIFF") && clip.contains("audio/wav"))calls.incrementAndGet();
                byte[] body="{\"text\":\"  Find   search. \"}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                x.sendResponseHeaders(200,body.length);x.getResponseBody().write(body);
            }
        });
        server.createContext("/redirect",x->{
            try(x){ x.getRequestBody().readAllBytes();x.getResponseHeaders().add("Location","/inference");x.sendResponseHeaders(307,-1); }
        });
        server.start();
        try{
            int port=server.getAddress().getPort();
            Action a=LocalAI.propose("test","Find search",pattern(140,160),new Rectangle(90,110,101,101),true,port);
            check(a.kind()==POINT && a.x()==140 && a.y()==160,"loopback model response");
            check("Find search.".equals(LocalAI.transcribe(Mic.wav(new byte[16000]),port)),"loopback transcript");
            check(calls.get()==2,"HTTP image and audio bodies");
            var frame=pattern(140,160);var crop=new Rectangle(200,200);
            check(LocalAI.propose("test","Explain",frame,crop,false,port).kind()==POINT,"Act question overrides returned click");
            check(LocalAI.propose("test","Click search",frame,crop,false,port).kind()==CLICK,"explicit click preview");
            rejects(IOException.class,()->LocalAI.propose("test","truncated",frame,crop,false,port));
            rejects(IOException.class,()->LocalAI.post(port,"/redirect","application/json",new byte[0]));
        } finally {server.stop(0);}
    }

    static void practice()throws Exception {
        Practice p=new Practice();
        Action a=p.plan("Check off the first task",false);
        check(a.kind()==CLICK && a.y()==282,"first checkbox");
        p.apply(a);check(p.on[0] && p.plan("Check the camera",false).kind()==ANSWER,"idempotent task");
        p.apply(p.plan("Show me the second task",false));check(!p.on[1],"guide doesn't change state");
        p.apply(p.plan("Check the next task",false));check(p.on[1],"next task");
        p.apply(p.plan("Toggle star",false));check(p.on[3],"star note");
        p.apply(p.plan("Switch theme",false));check(p.on[4],"theme");
        check(p.plan("Do anything",false).kind()==ANSWER,"unknown task");
        check(p.plan("Type Test",true).kind()==ANSWER,"guide forbids typing");
        check(p.plan("Type Test",false).text().equals("Test"),"type case preserved");
        check(p.plan("Check the last task",true).kind()==POINT,"guide");
        check(p.hit(new Point(10,10))==-1,"background");
        for(int c=32;c<=126;c++)check(Keys.stroke((char)c).code()>0,"printable "+c);
        for(String s:new String[]{"type a\nb","type a\tb","type abc\r","type 🏔","type "+"a".repeat(121)})
            rejects(IllegalArgumentException.class,()->Action.manual(s,new Rectangle(23,44)));
    }

    static BufferedImage pattern(int x,int y) {
        BufferedImage frame=new BufferedImage(520,320,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=frame.createGraphics();g.setColor(Color.WHITE);
        g.fillRoundRect(x-19,y-14,38,28,11,11);g.setColor(Color.DARK_GRAY);g.fillOval(x-8,y-8,16,16);
        g.dispose();return frame;
    }
    static void matching()throws Exception {
        Rectangle full=new Rectangle(520,320);
        var initial=pattern(140,160);
        Spot spot=new Spot(initial,full,140,160);
        var moved=pattern(390,210);
        check(spot.find(moved,full).equals(new Point(390,210)),"relocated target");
        rejects(IllegalArgumentException.class,()->spot.find(moved,new Rectangle(220,200)));
        rejects(IllegalArgumentException.class,()->new Spot(initial,full,45,60));
        rejects(IllegalArgumentException.class,()->new Spot(initial,full,0,0));
        var g=moved.createGraphics();g.drawImage(spot.thumbnail(),140-Spot.W/2,160-Spot.H/2,null);g.dispose();
        rejects(IllegalArgumentException.class,()->spot.find(moved,full));
        check(spot.find(moved,new Rectangle(300,130,200,160)).equals(new Point(390,210)),"disambiguated crop");
    }

    static void put(BufferedImage frame, BufferedImage sample, int x, int y,int percent) {
        int w=Math.round(sample.getWidth()*percent/100f),h=Math.round(sample.getHeight()*percent/100f);
        var g=frame.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(sample,x-w/2,y-h/2,w,h,null);g.dispose();
    }

    static void multiScale() throws Exception {
        var screen=new Rectangle(520,320);
        var spot=new Spot(pattern(150,150),screen,150,150);
        var saved=spot.thumbnail();
        for(int pct:new int[]{75,100,125,150,200}) {
            for(Point point:new Point[]{new Point(113,90),new Point(249,200),new Point(445,229)}) {
                var image=new BufferedImage(520,320,BufferedImage.TYPE_INT_RGB);
                put(image,saved,point.x,point.y,pct);
                var match=spot.locate(image,screen);
                check(match.percent()==pct && match.point().equals(point),"relocate "+pct);
                check(match.propose("bold",true).kind()==(pct==100?CLICK:POINT),"only original size clicks");
                check(!match.propose("bold",false).input(),"marker only");
                check(spot.find(image,new Rectangle(point.x-60,point.y-45,120,90)).equals(point),"crop origin");
            }
        }
        // Resize a full screenshot independently. Sampling a crop alone masks
        // half-pixel offsets between a saved patch and the new display grid.
        var source=pattern(144,144);
        var original=new Spot(source,screen,144,144);
        for(int pct:new int[]{75,100,125,150,200}) {
            for(Object filter:new Object[]{RenderingHints.VALUE_INTERPOLATION_BILINEAR,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR}){
                var scaled=new BufferedImage(520*pct/100,320*pct/100,BufferedImage.TYPE_INT_RGB);
                var g=scaled.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,filter);
                g.drawImage(source,0,0,scaled.getWidth(),scaled.getHeight(),null);g.dispose();
                var m=original.locate(scaled,new Rectangle(scaled.getWidth(),scaled.getHeight()));
                int center=144*pct/100;
                check(m.percent()==pct && m.point().distance(center,center)<=1.5,"whole display "+pct+" "+filter);
            }
        }
        var wrongIcon=pattern(144,144);
        var paint=wrongIcon.createGraphics();
        paint.setColor(Color.RED);paint.fillRect(131,131,26,26);paint.dispose();
        rejects(IllegalArgumentException.class,()->original.locate(wrongIcon,screen));
        var duplicate=pattern(120,100);
        put(duplicate,saved,390,160,150);
        rejects(IllegalArgumentException.class,()->spot.locate(duplicate,screen));
        check(spot.locate(duplicate,new Rectangle(250,70,220,200)).percent()==150,"crop excludes original");
        rejects(IllegalArgumentException.class,()->spot.locate(duplicate,new Rectangle(-1,0,160,90)));
        rejects(IllegalArgumentException.class,()->spot.locate(duplicate,new Rectangle(10,10)));
        rejects(IllegalArgumentException.class,()->spot.locate(new BufferedImage(520,320,1),screen));
        Thread.currentThread().interrupt();
        try{rejects(CancellationException.class,()->spot.locate(duplicate,screen));}
        finally{Thread.interrupted();}
        for(String q:new String[]{"Where is New File?","show me new file.","LOCATE NEW FILE","Find new file","Click new file!"})
            check("new file".equals(Studio.spotName(q)),"spot phrase "+q);
        check(Studio.spotName("Type new file")==null,"text stays text");
    }

    static final class Mock implements Device {
        BufferedImage frame=pattern(140,160);
        Point mouse=new Point(100,100);
        int clicks,wheel,typed,moves;
        boolean drag;
        public BufferedImage read(){return frame;}
        public Point mouse(){return new Point(mouse);}
        public void move(int x,int y){mouse=new Point(x+(drag?6:0),y);moves++;}
        public void click(){clicks++;}
        public void wheel(int n){wheel+=n;}
        public void type(Keys.Stroke stroke){typed++;}
    }

    static void desktop()throws Exception {
        Mock dev=new Mock();Shot shot=capture(dev);
        Rectangle full=shot.bounds();
        Action click=Action.at(CLICK,new Point(140,160),"Test.");
        check(!blank(shot.image()),"nonblank");
        check(blank(new BufferedImage(50,20,1)),"blank");
        check(!same(shot.image(),new BufferedImage(12,55,1),click),"display size mismatch");
        rejects(IllegalStateException.class,()->perform(dev,new Shot(dev.frame,System.nanoTime()-LIFETIME),full,click,()->false));
        rejects(IllegalArgumentException.class,()->perform(dev,shot,new Rectangle(20,20),click,()->false));
        rejects(IllegalArgumentException.class,()->perform(dev,shot,full,Action.at(POINT,new Point(140,160),"Guide."),()->false));
        rejects(CancellationException.class,()->perform(dev,shot,full,click,()->true));
        dev.mouse=new Point(2,4);
        rejects(CancellationException.class,()->perform(dev,shot,full,click,()->false));
        dev.mouse=new Point(55,44);dev.frame=pattern(285,140);
        rejects(IllegalStateException.class,()->perform(dev,shot,full,click,()->false));
        check(dev.clicks+dev.moves+dev.typed==0,"reject before input");
        dev.frame=shot.image();dev.drag=true;
        rejects(CancellationException.class,()->perform(dev,shot,full,click,()->false));
        check(dev.clicks==0,"human takeover");
        dev.drag=false;perform(dev,shot,full,click,()->false);
        check(dev.clicks==1 && dev.mouse.equals(new Point(140,160)),"exactly one click");
        perform(dev,shot,full,Action.manual("scroll up",full),()->false);
        check(dev.wheel==-3 && dev.mouse.equals(new Point(260,160)),"scroll center");
        perform(dev,shot,full,Action.manual("type Hi!",full),()->false);
        check(dev.typed==3,"user text only");
        rejects(CancellationException.class,()->perform(dev,shot,full,Action.manual("type test",full),()->dev.typed>=4));
        check(dev.typed==4,"cancel mid-text");
    }

    static void studio() {
        Studio ui=new Studio(null);
        Render.draw(ui,1112,752);
        check(ui.practice && ui.shot==null && ui.step.kind()==CLICK,"safe launch");
        ui.accept.doClick(0);check(ui.success && ui.step==null,"run practice");
        ui.suggestions[1].doClick(0);check(ui.step.kind()==CLICK,"suggestion");
        ui.mode.left.doClick(0);check(ui.step.kind()==POINT,"switch to guide");
        ui.prompt.setText("unknown");check(ui.step==null && !ui.accept.isEnabled(),"edit invalidates proposal");
        ui.space.right.doClick(0);
        check(ui.guide && !ui.practice && ui.shot==null && !ui.find.isEnabled(),"no auto-capture");
        ui.finishSession(new Shot(pattern(140,160),System.nanoTime()),"",true);
        ui.select(new Rectangle(80,80,200,140));ui.pick(new Point(10,10));
        check(ui.step==null,"outside crop");
        ui.pick(new Point(140,160));check(ui.step.kind()==POINT,"manual guide");
        ui.mode.right.doClick(0);ui.pick(new Point(140,160));check(ui.step.kind()==CLICK,"manual click");
        ui.spots.put("home",new Spot(ui.shot.image(),ui.area,140,160));
        ui.stop();check(ui.shot==null && ui.preview.img==null && ui.spots.size()==1,"cancel clears preview");
        ui.reset();check(ui.spots.isEmpty(),"clear forgets spots");
        ui.space.left.doClick(0);Render.draw(ui,904,632);
        check(!ui.zoom.isVisible(),"compact layout");
    }
}
