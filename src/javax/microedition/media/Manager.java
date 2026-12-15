package javax.microedition.media;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequencer;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

/** Sound: MIDI music and WAV effects. Other phone formats stay silent. */
public class Manager {
    public static Player createPlayer(InputStream in, String type) throws IOException {
        byte[] data = in.readAllBytes();
        try {
            if (type.contains("midi")) return new Midi(data);
            if (type.contains("wav")) return new Wave(data);
            System.err.println("unsupported sound type: " + type);
        } catch (Exception e) {
            System.err.println("sound (" + type + "): " + e);
        }
        return new Silent();
    }

    private static class Silent implements Player {
        int state = 100;                          // UNREALIZED
        int loops = 1;
        public void realize() { state = 200; }
        public void prefetch() { state = 300; }
        public void start() { state = 400; }
        public void stop() { if (state == 400) state = 300; }
        public void close() { state = 0; }
        public int getState() { return state; }
        public void setLoopCount(int count) { loops = count; }
        public long setMediaTime(long us) { return us; }
    }

    private static final class Midi extends Silent {
        private final Sequencer seq;
        Midi(byte[] data) throws Exception {
            seq = MidiSystem.getSequencer();
            seq.open();
            seq.setSequence(new ByteArrayInputStream(data));
        }
        @Override public void start() {
            seq.setLoopCount(loops < 0 ? Sequencer.LOOP_CONTINUOUSLY : Math.max(0, loops - 1));
            seq.start();
        }
        @Override public void stop() { if (seq.isOpen()) seq.stop(); super.stop(); }
        @Override public void close() { seq.close(); super.close(); }
        @Override public int getState() {
            return !seq.isOpen() ? 0 : seq.isRunning() ? 400 : 300;
        }
        @Override public long setMediaTime(long us) { seq.setMicrosecondPosition(us); return us; }
    }

    private static final class Wave extends Silent {
        private final Clip clip;
        Wave(byte[] data) throws Exception {
            clip = AudioSystem.getClip();
            clip.open(AudioSystem.getAudioInputStream(new ByteArrayInputStream(data)));
        }
        @Override public void start() {
            if (loops < 0) clip.loop(Clip.LOOP_CONTINUOUSLY);
            else clip.loop(Math.max(0, loops - 1));
        }
        @Override public void stop() { clip.stop(); super.stop(); }
        @Override public void close() { clip.close(); super.close(); }
        @Override public int getState() {
            return !clip.isOpen() ? 0 : clip.isRunning() ? 400 : 300;
        }
        @Override public long setMediaTime(long us) { clip.setMicrosecondPosition(us); return us; }
    }
}
