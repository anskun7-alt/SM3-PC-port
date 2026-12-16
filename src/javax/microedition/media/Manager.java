package javax.microedition.media;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Receiver;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Synthesizer;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.BooleanControl;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/**
 * Sound: MIDI music and WAV effects. Other phone formats stay silent.
 * Music and effects each have their own loudness, 0 to 10 (see pc.Options).
 */
public class Manager {
    public static Player createPlayer(InputStream in, String type) throws IOException {
        byte[] data = in.readAllBytes();
        if (Boolean.getBoolean("sm3.mute")) return new Silent();   // java -Dsm3.mute=true
        try {
            Silent p = null;
            if (type.contains("midi")) p = midi(data);
            else if (type.contains("wav")) p = new Wave(data);
            else pc.Home.log("sound: a kind this PC version does not play: " + type);
            if (p != null) {
                synchronized (LIVE) { LIVE.add(new WeakReference<>(p)); }
                return p;
            }
        } catch (Exception | LinkageError e) {
            pc.Home.log("sound (" + type + ")", e);
        }
        return new Silent();
    }

    private static final List<WeakReference<Silent>> LIVE = new ArrayList<>();

    /** The loudness in the options was changed: everything that can sound takes the new one. */
    public static void volumeChanged() {
        synchronized (LIVE) {
            for (Iterator<WeakReference<Silent>> i = LIVE.iterator(); i.hasNext(); ) {
                Silent p = i.next().get();
                if (p == null || p.state == 0) i.remove();
                else try { p.loudness(); } catch (RuntimeException e) { /* that one keeps its loudness */ }
            }
        }
    }

    private static class Silent implements Player {
        volatile int state = 100;                 // UNREALIZED
        int loops = 1;
        public void realize() { state = 200; }
        public void prefetch() { state = 300; }
        public void start() { state = 400; }
        public void stop() { if (state == 400) state = 300; }
        public void close() { state = 0; }
        public int getState() { return state; }
        public void setLoopCount(int count) { loops = count; }
        public long setMediaTime(long us) { return us; }
        void loudness() { }
    }

    // ---- music -----------------------------------------------------------------------------------

    private static boolean plainMusic;            // the loudness could not be set up: music plays as it always did

    private static Silent midi(byte[] data) throws Exception {
        if (!plainMusic) {
            try {
                return new Midi(data, true);
            } catch (Exception | LinkageError e) {
                plainMusic = true;
                pc.Home.log("music: its loudness cannot be changed on this PC", e);
            }
        }
        return new Midi(data, false);
    }

    private static final class Midi extends Silent {
        private final Sequencer seq;
        private final Synthesizer synth;                     // null: no loudness (the old way)
        private final Receiver out;
        private final int[] asked = new int[16];             // the loudness the tune itself set for each of its 16 voices

        Midi(byte[] data, boolean withLoudness) throws Exception {
            java.util.Arrays.fill(asked, 100);
            if (withLoudness) {
                // the tune's notes go to the PC's music maker by way of "voice", which turns them down
                Synthesizer s = MidiSystem.getSynthesizer();
                Sequencer q = null;
                try {
                    s.open();
                    out = s.getReceiver();
                    q = MidiSystem.getSequencer(false);
                    q.open();
                    q.getTransmitter().setReceiver(new Receiver() {
                        @Override public void send(MidiMessage m, long time) {
                            // the tune sets the loudness of a voice: it is kept, and passed on turned down
                            if (m instanceof ShortMessage) {
                                ShortMessage sm = (ShortMessage) m;
                                if (sm.getCommand() == ShortMessage.CONTROL_CHANGE && sm.getData1() == 7) {
                                    asked[sm.getChannel() & 15] = sm.getData2();
                                    voice(sm.getChannel() & 15, time);
                                    return;
                                }
                            }
                            out.send(m, time);
                        }
                        @Override public void close() { }
                    });
                    q.setSequence(new ByteArrayInputStream(data));
                } catch (Exception | LinkageError e) {
                    try { if (q != null) q.close(); } catch (RuntimeException ignored) { }
                    try { s.close(); } catch (RuntimeException ignored) { }
                    throw e;
                }
                synth = s;
                seq = q;
            } else {
                synth = null;
                out = null;
                seq = MidiSystem.getSequencer();
                seq.open();
                seq.setSequence(new ByteArrayInputStream(data));
            }
        }

        private void voice(int channel, long time) {
            try {
                int v = Math.max(0, Math.min(127, asked[channel] * pc.Options.music / 10));
                out.send(new ShortMessage(ShortMessage.CONTROL_CHANGE, channel, 7, v), time);
            } catch (Exception e) {
                // that voice keeps its loudness
            }
        }

        @Override void loudness() {
            if (out != null) for (int c = 0; c < 16; c++) voice(c, -1);
        }

        @Override public void start() {
            loudness();
            seq.setLoopCount(loops < 0 ? Sequencer.LOOP_CONTINUOUSLY : Math.max(0, loops - 1));
            seq.start();
            state = 400;
        }
        @Override public void stop() { if (seq.isOpen()) seq.stop(); super.stop(); }
        @Override public void close() {
            seq.close();
            if (synth != null) synth.close();
            super.close();
        }
        @Override public int getState() {
            return !seq.isOpen() ? 0 : seq.isRunning() ? 400 : 300;
        }
        @Override public long setMediaTime(long us) { seq.setMicrosecondPosition(us); return us; }
    }

    // ---- effects ---------------------------------------------------------------------------------

    private static final class Wave extends Silent {
        private final Clip clip;
        Wave(byte[] data) throws Exception {
            clip = AudioSystem.getClip();
            clip.open(AudioSystem.getAudioInputStream(new ByteArrayInputStream(data)));
        }
        @Override void loudness() {
            int v = pc.Options.effects;
            try {
                if (clip.isControlSupported(BooleanControl.Type.MUTE)) {
                    ((BooleanControl) clip.getControl(BooleanControl.Type.MUTE)).setValue(v <= 0);
                }
                if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                    float db = v <= 0 ? gain.getMinimum() : (float) (20 * Math.log10(v / 10.0));
                    gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
                }
            } catch (RuntimeException e) {
                // this PC's sound has no loudness control: effects play as they are
            }
        }
        @Override public void start() {
            loudness();
            if (loops < 0) clip.loop(Clip.LOOP_CONTINUOUSLY);
            else clip.loop(Math.max(0, loops - 1));
            state = 400;
        }
        @Override public void stop() { clip.stop(); super.stop(); }
        @Override public void close() { clip.close(); super.close(); }
        @Override public int getState() {
            return !clip.isOpen() ? 0 : clip.isRunning() ? 400 : 300;
        }
        @Override public long setMediaTime(long us) { clip.setMicrosecondPosition(us); return us; }
    }
}
