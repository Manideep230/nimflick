package nimflick;

import javax.sound.sampled.*;
import java.io.*;
import java.util.concurrent.CancellationException;

final class Mic {
    static final AudioFormat FORMAT = new AudioFormat(16000,16,1,true,false);
    static final int MAX_SECONDS = 15;
    private volatile boolean stopped;
    private volatile TargetDataLine live;

    void finish() {
        stopped = true;
        TargetDataLine line = live;
        if (line != null) line.close();
    }

    byte[] record() throws Exception {
        var samples = new ByteArrayOutputStream();
        try (TargetDataLine line = AudioSystem.getTargetDataLine(FORMAT)) {
            line.open(FORMAT);
            line.start();
            live = line;
            byte[] block = new byte[1600];
            while (!stopped && samples.size() < MAX_SECONDS*32000) {
                if (Thread.interrupted()) throw new CancellationException();
                int n = line.read(block,0,block.length);
                if (n <= 0) break;
                samples.write(block,0,n);
            }
        } finally { live = null; }
        if (samples.size() < 6400) throw new IOException("Recording too short. Try again.");
        return wav(samples.toByteArray());
    }

    static byte[] wav(byte[] pcm) throws IOException {
        try (var input = new AudioInputStream(new ByteArrayInputStream(pcm),FORMAT,pcm.length/2)) {
            var out = new ByteArrayOutputStream();
            AudioSystem.write(input,AudioFileFormat.Type.WAVE,out);
            return out.toByteArray();
        }
    }
}
