package nimflick;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import static nimflick.Art.*;
import static nimflick.Widgets.Button;
import nimflick.Widgets.Panel;
import nimflick.Widgets.Tabs;
import nimflick.Widgets.Prompt;
import nimflick.Widgets.Zoom;

/** Swing state is confined to the event dispatch thread. */
final class Studio extends JPanel {
    final JFrame window;
    final Preview preview;
    final Inspector inspector;
    final Tabs space, mode;
    final Panel compose;
    final Prompt prompt = new Prompt();
    final Button reset, capture, help, settings, find, voice, accept, discard;
    final Button[] suggestions = new Button[3];
    final Button teach, library;
    final java.util.LinkedHashMap<String,Spot> spots=new java.util.LinkedHashMap<>();
    final Zoom zoom = new Zoom();
    boolean practice=true, guide=false, busy, editing, success;
    private Practice demo = new Practice();
    Action step;
    DesktopIO.Shot shot;
    Rectangle area;
    String title="", info="";
    private String model="qwen2.5vl:7b";
    private int version;
    private Thread worker;
    private Mic mic;
    private Session session;
    private final Timer pulse;

    Studio(JFrame owner) {
        super(null);window=owner;setBackground(PAPER);
        preview=new Preview(this);
        space=new Tabs("Practice","practice",()->changeSpace(true),"Desktop","screen",()->changeSpace(false));
        mode=new Tabs("Guide","eye",()->changeMode(true),"Act","target",()->changeMode(false));
        accept=new Button("Run step","run",this::approve).style(INK,WHITE,null);
        discard=new Button("Cancel","close",this::stop);
        inspector=new Inspector();
        compose=new Panel(WHITE,18,EDGE);
        reset=new Button("Reset","reset",this::reset);
        capture=new Button("Capture in 3s","screen",this::capture).style(INK,WHITE,null);
        settings=new Button("","sliders",this::settings).hint("Local model settings");
        help=new Button("","help",this::help).hint("How to use Nimflick");
        voice=new Button("","mic",this::voice).hint("Dictate a task with a local whisper.cpp server");
        find=new Button("Preview","arrow",this::propose).style(INK,WHITE,null);
        for(Component c: new Component[]{preview,space,inspector,compose,help,settings,reset,capture})add(c);
        teach=new Button("Teach spot","target",this::teach).hint("Click a target in the preview, then save its appearance in memory");
        library=new Button("Spots","layers",this::spotsMenu).hint("Use or forget session-only visual bookmarks");
        for(Component c:new Component[]{voice,prompt,find,teach,library})compose.add(c);
        for(int i=0;i<3;i++){
            int index=i;
            Button b=new Button("",null,()->{setPrompt(suggestions[index].getText());propose();});
            b.style(PAPER,MUTED,null);b.setFont(font(13,false));b.radius=15;
            compose.add(b);suggestions[i]=b;
        }
        prompt.addActionListener(e->propose());
        prompt.getDocument().addDocumentListener(new DocumentListener(){
            void update() {
                if(!editing && !busy) idle();
            }
            public void insertUpdate(DocumentEvent e){update();}
            public void removeUpdate(DocumentEvent e){update();}
            public void changedUpdate(DocumentEvent e){update();}
        });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE,0),"stop");
        getActionMap().put("stop",new AbstractAction(){public void actionPerformed(ActionEvent e){stop();}});
        pulse=new Timer(60,e->{
            if(!practice && !busy && shot!=null && shot.expired()){
                clearShot();status("Preview expired","Capture again to see your current display.",false);
            }
            if(isShowing() && step!=null && step.targeted()){
                preview.pulse=(Math.sin(System.nanoTime()/260000000.0)+1)/2;
                Point p=preview.toScreen(step.x(),step.y());preview.repaint(p.x-38,p.y-38,80,80);
            }
        });
        reset();
    }
    @Override public void addNotify(){super.addNotify();if(pulse!=null)pulse.start();}
    @Override public void removeNotify(){pulse.stop();super.removeNotify();}

    private void setPrompt(String s) {
        editing=true;prompt.setText(s);prompt.setCaretPosition(s.length());editing=false;
    }
    private void changeSpace(boolean p) {
        if(busy || practice==p)return;
        spots.clear();practice=p;guide=!p;reset();
    }
    private void changeMode(boolean g) {
        if(busy || guide==g)return;
        guide=g;
        if(practice && !prompt.getText().isBlank())propose();else idle();
    }
    private void clearShot() {
        shot=null;area=null;preview.img=null;preview.start=preview.end=null;
    }
    void reset() {
        if(busy)return;
        clearShot();
        if(practice){
            demo=new Practice();preview.img=demo.render();
            setPrompt("Check off the first task");propose();
        } else {spots.clear();setPrompt("");idle();}
    }
    void idle() {
        if(practice) status("Try a task","Pick a suggestion or type a task, then preview the result.",false);
        else if(shot==null)status("Ready to capture","Hide Nimflick for three seconds and switch to your target app. No model sees this capture yet.",false);
        else status("Select a target","Click a spot to mark it, or drag a region and enter a question for Ollama.",false);
    }
    void status(String heading,String note,boolean ok) {
        step=null;title=heading;info=note;success=ok;sync();
    }
    void present(Action a) {
        step=a;title=a.label();info=a.note();success=false;sync();
    }
    void select(Rectangle selection){
        if(busy || shot==null || !shot.bounds().contains(selection))return;
        area=new Rectangle(selection);
        status("Area selected","Ask Ollama about this region or click inside it to choose your own target.",false);
    }
    void pick(Point p) {
        if(busy)return;
        if(practice){
            int i=demo.hit(p);
            if(i<0) return;
            String cmd=new String[]{"Toggle the camera task","Toggle the map task","Toggle the water task","Toggle star","Switch theme"}[i];
            setPrompt(cmd);propose();return;
        }
        if(shot==null)return;
        if(!area.contains(p)){status("Outside selection","Drag a new area or clear your selection first.",false);return;}
        setPrompt("");
        present(Action.at(guide?Action.Kind.POINT:Action.Kind.CLICK,p,guide?
                "Mark this spot on your display for four seconds. No clicks.":"Move the pointer here and click once. Check the enlarged target."));
    }

    private void teach() {
        if(busy || shot==null || step==null || !step.targeted())return;
        if(spots.size()>=10){status("Limit reached","Forget a spot first. You can keep up to ten.",false);return;}
        try {
            Spot spot=new Spot(shot.image(),area,step.x(),step.y());
            Image icon=spot.thumbnail().getScaledInstance(Spot.W*3,Spot.H*3,Image.SCALE_REPLICATE);
            String name=(String)JOptionPane.showInputDialog(window,
                "Remember this 57 × 37 patch in memory until you clear the session.\nGive it a short name, such as search. Avoid private data.",
                "Teach a spot",JOptionPane.PLAIN_MESSAGE,new ImageIcon(icon),null,"");
            if(name==null || shot==null || shot.expired())return;
            name=name.strip().toLowerCase(java.util.Locale.ROOT);
            if(!name.matches("[a-z0-9][a-z0-9 _-]{0,29}") || spots.containsKey(name))
                throw new IllegalArgumentException("Use a unique name of 1–30 letters, numbers, spaces, dashes or underscores.");
            spots.put(name,spot);
            status("Spot learned","Capture again and ask “find "+name+"” or choose it from Spots. Resized matches show a marker only.",true);
        }catch(IllegalArgumentException e){status("Choose another spot",e.getMessage(),false);}
    }

    private void spotsMenu() {
        JPopupMenu menu=new JPopupMenu();
        spots.forEach((name,spot)->{
            var use=menu.add((guide?"Find ":"Click ")+name);use.setEnabled(shot!=null);
            use.addActionListener(e->{setPrompt((guide?"Find ":"Click ")+name);propose();});
        });
        menu.addSeparator();
        menu.add("Forget all spots").addActionListener(e->{spots.clear();idle();});
        menu.show(library,0,-menu.getPreferredSize().height);
    }

    static String spotName(String task) {
        String text=task.toLowerCase(java.util.Locale.ROOT).strip().replaceFirst("[.!?]+$","").strip();
        for(String prefix:new String[]{"where is ","show me ","locate ","find ","click "})
            if(text.startsWith(prefix))return text.substring(prefix.length()).strip();
        return null;
    }

    private boolean recall(String request) {
        String s=request.toLowerCase(java.util.Locale.ROOT).strip();
        String name=spotName(s);
        if(name==null)return false;
        Spot spot=spots.get(name);
        if(spot==null)return false;
        final var image=shot.image();final Rectangle region=new Rectangle(area);
        boolean click=LocalAI.allowClick(s,guide);
        background("Finding spot","Checking five sizes on this device.",()->spot.locate(image,region),
            match->present(match.propose(name,click)));
        return true;
    }

    void propose() {
        if(busy)return;
        String task=prompt.getText();
        if(task.isBlank()){idle();return;}
        try {
            if(practice){present(demo.plan(task,guide));return;}
            if(shot==null || shot.expired()){clearShot();idle();return;}
            if(recall(task))return;
            Action local=Action.manual(task,area);
            if(local!=null){
                if(guide){status("Guide only","Choose Act to preview typing or scrolling.",false);return;}
                present(local);return;
            }
            if(area.equals(shot.bounds())){
                status("Choose an area","Drag a rectangle around the relevant part of your preview before asking Ollama.",false);
                return;
            }
            if(!confirm("Ask local Ollama?", "Send only the outlined region ("+area.width+" × "+area.height+") and your task\n"
                   +"to "+model+" at 127.0.0.1:11434?\nOnly continue if you trust the running server and model.","Ask Ollama"))return;
            if(shot==null || shot.expired()){clearShot();idle();return;}
            final var image=shot.image();final Rectangle selected=new Rectangle(area);
            final boolean onlyGuide=guide;final String chosen=model;
            background("Reading selection","Waiting for a suggestion from Ollama.",()->LocalAI.propose(chosen,task,image,selected,onlyGuide),this::present);
        } catch(IllegalArgumentException e){status("Check your task",e.getMessage(),false);}
    }

    void approve() {
        if(busy || step==null)return;
        if(step.kind()==Action.Kind.ANSWER){
            var text=new JTextArea(step.note(),6,38);text.setFont(font(16,false));
            text.setLineWrap(true);text.setWrapStyleWord(true);text.setEditable(false);
            text.setCaretPosition(0);
            JOptionPane.showMessageDialog(window,new JScrollPane(text),"Guidance",JOptionPane.PLAIN_MESSAGE);
            return;
        }
        Action approved=step;
        if(practice){
            demo.apply(approved);preview.img=demo.render();
            if(approved.kind()==Action.Kind.POINT) {
                success=true;title="Target marked";info="The orange ring shows the target. Use Act to change the note.";sync();
            } else status("Step complete","Only the practice note changed. Try the next task or switch to Desktop.",true);
            return;
        }
        if(shot==null || shot.expired()){clearShot();idle();return;}
        if(guide && approved.input()){idle();return;}
        if(approved.kind()==Action.Kind.TYPE &&
                !confirm("Check the text and destination", "Type this exact line into the next focused field?\n\n"+lines(approved.text())+
                "\n\nUse a US layout with Caps Lock off. Release modifier keys.\nNever use this in a console or a password field. Focus cannot be verified.","Type in 3s"))return;
        if(shot==null || shot.expired()){clearShot();idle();return;}
        beginSession(approved);
    }

    private static String lines(String s){return s.length()>60?s.substring(0,60)+"\n"+s.substring(60):s;}
    private void capture(){if(!busy && !practice)beginSession(null);}
    private void beginSession(Action action){
        if(window==null)return;
        busy=true;step=null;sync();
        session=new Session(this,shot,area,action);
        session.start();
    }
    void finishSession(DesktopIO.Shot next,String message,boolean ok) {
        session=null;busy=false;clearShot();
        if(next!=null){
            shot=next;area=next.bounds();preview.img=next.image();idle();
        } else status(ok?"Step sent":"Stopped",message,ok);
        if(window!=null){window.setVisible(true);window.toFront();}
    }

    private <T> void background(String heading,String note,Callable<T> call,Consumer<T> complete) {
        int v=++version;
        busy=true;status(heading,note,false);
        worker=new Thread(()->{
            try{
                T result=call.call();
                SwingUtilities.invokeLater(()->{
                    if(v!=version)return;
                    busy=false;worker=null;mic=null;
                    if(!practice && shot!=null && shot.expired()){
                        clearShot();status("Preview expired","Capture again to refresh the target.",false);return;
                    }
                    sync();complete.accept(result);
                });
            } catch(Exception e) {
                SwingUtilities.invokeLater(()->{
                    if(v!=version)return;
                    String reason=mic!=null?"Check microphone permissions and 16 kHz mono input support.":e.getMessage();
                    busy=false;worker=null;mic=null;
                    status("Could not finish", reason==null?"Check local service settings.":reason,false);
                });
            }
        },"nimflick-local");
        worker.setDaemon(true);worker.start();
    }
    private void voice() {
        if(mic!=null){mic.finish();voice.setEnabled(false);return;}
        if(busy)return;
        if(!confirm("Voice input","Record up to 15 seconds from your microphone in memory?\nPress the square to finish. You decide whether to send the clip\nto a local whisper.cpp server for transcription.","Start recording"))return;
        mic=new Mic();
        background("Recording…","Press the square to finish or Cancel to discard. Maximum 15 seconds.",mic::record,wav->{
            if(!confirm("Transcribe clip?", "Send this recording to your local whisper.cpp server at\n127.0.0.1:8080? The transcript will fill the task field.","Transcribe")){idle();return;}
            background("Transcribing…","Waiting for your local speech server.",()->LocalAI.transcribe(wav),text->{
                setPrompt(text);status("Review the text","Edit the transcript if needed. Press Preview when ready.",false);
            });
        });
    }
    void stop() {
        if(session!=null){session.cancel();return;}
        version++;
        if(worker!=null)worker.interrupt();
        if(mic!=null)mic.finish();
        worker=null;mic=null;busy=false;
        if(!practice)clearShot();
        status("Stopped",practice?"The practice note is unchanged.":"The preview was cleared. Capture when ready.",false);
    }

    private boolean confirm(String heading,String text,String ok) {
        Object[] choices={"Cancel",ok};
        return JOptionPane.showOptionDialog(window,text,heading,JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,choices,choices[0])==1;
    }

    private void settings() {
        String value=(String)JOptionPane.showInputDialog(window,
            "Installed Ollama vision model on 127.0.0.1:11434\nUse a local model you trust. This setting lasts until you quit.\n\nVoice uses whisper.cpp at 127.0.0.1:8080.\n\nModel name",
            "Local services",JOptionPane.PLAIN_MESSAGE,null,null,model);
        if(value!=null){
            if(value.strip().matches("[a-zA-Z0-9_./:-]{1,96}") && !value.toLowerCase(java.util.Locale.ROOT).contains("cloud")){
                model=value.strip();idle();
            } else status("Invalid model","Use an installed, local Ollama vision model name.",false);
        }
    }
    private void help() {
        JOptionPane.showMessageDialog(window,"Practice works offline without desktop permissions.\nClick a checkbox in the preview, try a suggestion, or ask to change the theme.\n\n"
            +"In Desktop, choose Capture and switch to the target window. Only the primary display is supported.\n"
            +"Click the preview to choose a target. Guide shows a marker. Act performs one reviewed action.\n"
            +"Drag to limit what you share with a local vision model. Double-check all suggested targets.\n"
            +"Click a target and choose Teach spot. Ask “where is search?” for a spot named search. Resized matches only show markers.\n"
            +"Clear or switching to Practice forgets all spots. Cancel discards the current capture.\n\n"
            +"Act also accepts “scroll up”, “scroll down” and “type Hello” without a model.\n"
            +"Focus the intended text field during the countdown. Use a US layout and release modifier keys.\n"
            +"Cancel with Esc in Nimflick, the floating Stop button, or the top-left screen corner during input.\n\n"
            +"macOS may require Screen Recording, Accessibility, and optionally Microphone permission.\n"
            +"Use system dictation in the task field or set up a local whisper.cpp server for the mic button.",
            "Using Nimflick",JOptionPane.PLAIN_MESSAGE);
    }

    private void sync() {
        space.choose(practice);mode.choose(guide);space.lock(busy);mode.lock(busy);
        help.setEnabled(!busy);settings.setEnabled(!busy);
        capture.setVisible(!practice);capture.setEnabled(!busy);reset.setEnabled(!busy);
        reset.title(practice?"Reset":"Clear",practice?"reset":"close");
        find.setEnabled(!busy && (practice || shot!=null));
        teach.setVisible(!practice);teach.setEnabled(!busy && shot!=null && step!=null && step.targeted());
        library.setVisible(!practice);library.setEnabled(!busy && !spots.isEmpty());
        library.setText("Spots ("+spots.size()+")");
        if(!practice)reset.hint("Clear capture and forget all spots");
        else reset.hint("Reset the practice canvas");
        prompt.setEditable(!busy);voice.setEnabled(!busy || mic!=null);
        voice.title("",mic!=null?"stop":"mic");voice.style(mic!=null?SOFT:PAPER,INK,null);
        prompt.placeholder=practice?"What should change in the note?":"Describe one task, or type a direct command…";
        String[] examples=practice?new String[]{"Star this note","Switch theme","Check the next task"}:
                guide?new String[]{"Where is search?","Find settings","Explain this area"}:
                        new String[]{"Scroll up","Scroll down","Type Hello world"};
        for(int i=0;i<3;i++){
            suggestions[i].setText(examples[i]);suggestions[i].setEnabled(find.isEnabled());
        }
        boolean can=step!=null && !(success && practice);
        accept.setEnabled(can && !busy);
        accept.title(practice?(guide || (step!=null && step.kind()==Action.Kind.POINT)?"Show target":"Run in practice"):
                step==null?"Review a step":step.input()?step.label()+" in 3s":"Show on screen",step!=null && !step.input()?"eye":"run");
        if(step!=null && step.kind()==Action.Kind.ANSWER)accept.title("Read guidance","eye");
        discard.title(busy?"Stop":"Cancel",busy?"stop":"close");discard.setEnabled(busy || step!=null);
        zoom.step=step;zoom.img=preview.img;zoom.practice=practice;
        revalidate();repaint();
    }

    @Override public void doLayout() {
        int w=getWidth(), h=getHeight(),pad=26,sidebar=Math.max(288,Math.min(327,(int)(w*.283)));
        space.setBounds((w-262)/2,16,262,43);
        settings.setBounds(w-pad-90,18,39,39);help.setBounds(w-pad-40,18,39,39);
        int left=w-2*pad-sidebar-20;
        int rightX=w-pad-sidebar;
        preview.setBounds(pad,135,left,h-294);
        inspector.setBounds(rightX,135,sidebar,h-294);
        capture.setBounds(pad+left-158,87,158,35);
        reset.setBounds(pad+left-(practice?91:255),87,91,35);
        compose.setBounds(pad,h-139,w-2*pad,115);
        int cw=compose.getWidth();
        voice.setBounds(16,14,42,42);prompt.setBounds(70,14,cw-238,42);find.setBounds(cw-147,13,131,44);
        teach.setBounds(cw-257,69,124,32);library.setBounds(cw-125,69,109,32);
        int x=17;
        for(Button b:suggestions) {
            int bw=b.getFontMetrics(b.getFont()).stringWidth(b.getText())+28;
            b.setBounds(x,70,bw,30);x+=bw+8;
        }
    }

    @Override protected void paintComponent(Graphics raw) {
        super.paintComponent(raw);
        Graphics2D g=(Graphics2D)raw.create();smooth(g);
        int w=getWidth();
        g.setColor(WHITE);g.fillRect(0,0,w,74);g.setColor(EDGE);g.drawLine(0,74,w,74);
        icon(g,"logo",25,20,34,INK);words(g,"Nimflick",68,46,25,true,INK);
        box(g,w-242,22,107,31,15,MINT);icon(g,"lock",w-231,30,15,GREEN);words(g,"On device",w-211,42,13,true,GREEN);
        String label=practice?"Practice canvas":shot==null?"Primary display":"Screen preview";
        icon(g,practice?"layers":"screen",27,95,21,INK);words(g,label,56,112,19,true,INK);
        if(!practice && shot!=null) {
            String region=area.equals(shot.bounds())?"Drag to select":area.width+" × "+area.height;
            words(g,region,210,111,13,false,MUTED);
        }
        g.dispose();
    }

    final class Inspector extends Panel {
        Inspector(){
            super(WHITE,18,EDGE);
            add(mode);add(zoom);add(accept);add(discard);
        }
        @Override public void doLayout() {
            int w=getWidth(),h=getHeight();
            mode.setBounds(18,18,w-36,43);
            int zoomH=Math.min(134,Math.min((int)(h*.255),h-309));
            boolean small=h<386 || info.length()>94 || step!=null && step.kind()==Action.Kind.TYPE;
            zoom.setVisible(!small);zoomH=small?0:zoomH;
            zoom.setBounds(20,h-zoomH-97,w-40,zoomH);
            accept.setBounds(18,h-66,w-136,47);discard.setBounds(w-110,h-66,92,47);
        }
        @Override protected void paintComponent(Graphics raw) {
            super.paintComponent(raw);
            Graphics2D g=(Graphics2D)raw.create();smooth(g);
            int w=getWidth(),h=getHeight();
            String tag=busy?"IN PROGRESS":success?"DONE":step==null?"WORKSPACE":"STEP PREVIEW";
            Color fg=success?GREEN:step!=null?color(0xb83f19):MUTED;
            g.setColor(success?GREEN:step!=null?ORANGE:MUTED);g.fillOval(22,86,8,8);
            words(g,tag,38,95,12,true,fg);
            if(step!=null && step.targeted() && !practice){
                String point=step.x()+", "+step.y();
                words(g,point,w-22-g.getFontMetrics(font(13,false)).stringWidth(point),95,13,false,MUTED);
            }
            words(g,title,21,132,23,true,INK);
            int bottom=zoom.isVisible()?zoom.getY():h-82;
            int rows=Math.max(2,(bottom-149)/21);
            String text=step!=null && step.kind()==Action.Kind.TYPE ? "“"+step.text()+"”":info;
            int size=text.length()>125 ? 13:15;
            Widgets.wrap(g,text,22,159,w-44,Math.max(rows,(bottom-145)/(size+6)),size,MUTED);
            line(g,1);g.setColor(EDGE);g.drawLine(20,h-82,w-20,h-82);
            g.dispose();
        }
    }
}
