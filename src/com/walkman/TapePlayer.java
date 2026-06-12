package com.walkman;

import javax.sound.sampled.*;
import java.io.File;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The tape transport. Streams the cassette's songs through
 * javax.sound.sampled. MP3 is decoded transparently by the bundled MP3 SPI;
 * WAV/AIFF/AU are handled by the JDK natively.
 *
 * The deck only ever plays songs from the cassette that is loaded; there is
 * no way to play an arbitrary file. Stop, Rewind and Fast-Forward all act on
 * the loaded tape.
 */
public class TapePlayer {

    /** UI hook fired (on the EDT) when the tape needs the deck to react. */
    public interface Listener {
        default void onTrackChanged() {}
        default void onStateChanged() {}
        default void onEndOfTape()    {}
    }

    private Cassette cassette;
    private Listener listener = new Listener() {};

    // playback session
    private Thread worker;
    private SourceDataLine line;
    private AudioInputStream pcmStream;

    private final AtomicBoolean stopFlag  = new AtomicBoolean(false);
    private volatile boolean paused  = false;
    private volatile boolean playing = false;
    private final Object pauseLock = new Object();

    /** -1 = rewinding, +1 = fast-forwarding, 0 = none (drives reel animation). */
    private volatile int winding = 0;

    private volatile double durationSeconds = 0;

    public void setListener(Listener l) { this.listener = (l == null) ? new Listener() {} : l; }

    /** Load a different tape into the deck (stops whatever was playing). */
    public void loadCassette(Cassette c) {
        stop();
        this.cassette = c;
        durationSeconds = 0;
        fire(Fire.TRACK);
    }

    public Cassette getCassette() { return cassette; }

    // ----------------------------------------------------------- transport

    /** START key: play, or resume from pause, or restart a finished tape. */
    public synchronized void play() {
        if (cassette == null || cassette.isEmpty()) return;
        if (paused) { resume(); return; }
        if (playing) return;                 // already rolling
        startSession(cassette.getCurrentIndex(), 0);
    }

    /** START key when already playing: pause the tape (head stays put). */
    public synchronized void pause() {
        if (playing && !paused) {
            paused = true;
            if (line != null) line.stop();
            fire(Fire.STATE);
        }
    }

    private synchronized void resume() {
        if (playing && paused) {
            paused = false;
            if (line != null) line.start();
            synchronized (pauseLock) { pauseLock.notifyAll(); }
            fire(Fire.STATE);
        }
    }

    /** Convenience for a single Play/Pause key. */
    public synchronized void togglePlayPause() {
        if (playing && !paused) pause();
        else play();
    }

    /** STOP key: halt the tape and park the head at the start of the song. */
    public synchronized void stop() {
        endSession();
        fire(Fire.STATE);
    }

    /**
     * REWIND key: if we're more than a few seconds into the song, snap back
     * to the start of the current song; otherwise jump to the previous song.
     * A brief backward winding animation plays either way.
     */
    public synchronized void rewind() {
        if (cassette == null || cassette.isEmpty()) return;
        boolean wasPlaying = playing && !paused;
        double pos = getElapsedSeconds();
        int target = cassette.getCurrentIndex();
        if (pos <= 3.0 && target > 0) target--;
        endSession();
        windAnimation(-1);
        cassette.setCurrentIndex(target);
        fire(Fire.TRACK);
        if (wasPlaying) startSession(target, 0);
    }

    /** FAST-FORWARD key: jump to the next song with a forward winding flourish. */
    public synchronized void fastForward() {
        if (cassette == null || cassette.isEmpty()) return;
        boolean wasPlaying = playing && !paused;
        int target = cassette.getCurrentIndex();
        if (target < cassette.size() - 1) {
            target++;
        } else {
            // at the end of the tape: just wind to the end and stop
            endSession();
            windAnimation(+1);
            fire(Fire.STATE);
            return;
        }
        endSession();
        windAnimation(+1);
        cassette.setCurrentIndex(target);
        fire(Fire.TRACK);
        if (wasPlaying) startSession(target, 0);
    }

    /** Skip directly to a song index (used by the playlist), then play. */
    public synchronized void playIndex(int idx) {
        if (cassette == null || idx < 0 || idx >= cassette.size()) return;
        endSession();
        cassette.setCurrentIndex(idx);
        fire(Fire.TRACK);
        startSession(idx, 0);
    }

    // ----------------------------------------------------- session control

    private void startSession(int index, int unused) {
        cassette.setCurrentIndex(index);
        final File file = cassette.currentFile();
        if (file == null || !file.exists()) {
            fire(Fire.STATE);
            return;
        }
        stopFlag.set(false);
        paused = false;
        playing = true;
        fire(Fire.TRACK);

        worker = new Thread(() -> runPlayback(file), "tape-worker");
        worker.setDaemon(true);
        worker.start();
        fire(Fire.STATE);
    }

    private void runPlayback(File file) {
        SourceDataLine localLine = null;
        AudioInputStream din = null;
        try {
            AudioInputStream in = AudioSystem.getAudioInputStream(file);
            AudioFormat base = in.getFormat();
            AudioFormat target = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    base.getSampleRate() > 0 ? base.getSampleRate() : 44100f,
                    16, base.getChannels() > 0 ? base.getChannels() : 2,
                    (base.getChannels() > 0 ? base.getChannels() : 2) * 2,
                    base.getSampleRate() > 0 ? base.getSampleRate() : 44100f,
                    false);
            din = AudioSystem.getAudioInputStream(target, in);
            pcmStream = din;

            durationSeconds = readDuration(file, target, din);

            DataLine.Info info = new DataLine.Info(SourceDataLine.class, target);
            localLine = (SourceDataLine) AudioSystem.getLine(info);
            localLine.open(target);
            localLine.start();
            this.line = localLine;

            byte[] buf = new byte[8192];
            int n;
            while (!stopFlag.get() && (n = din.read(buf, 0, buf.length)) != -1) {
                // honour pause
                synchronized (pauseLock) {
                    while (paused && !stopFlag.get()) {
                        try { pauseLock.wait(120); } catch (InterruptedException ignored) {}
                    }
                }
                if (stopFlag.get()) break;
                if (n > 0) localLine.write(buf, 0, n);
            }

            if (!stopFlag.get()) {
                localLine.drain();
            }
        } catch (Exception e) {
            System.err.println("Playback error: " + e.getMessage());
        } finally {
            boolean ranToEnd = !stopFlag.get();
            try { if (localLine != null) { localLine.stop(); localLine.close(); } } catch (Exception ignored) {}
            try { if (din != null) din.close(); } catch (Exception ignored) {}
            this.line = null;
            this.pcmStream = null;
            playing = false;
            paused  = false;
            if (ranToEnd) {
                javax.swing.SwingUtilities.invokeLater(this::advanceAtEnd);
            }
        }
    }

    /** A song finished on its own: roll on to the next, or stop at tape end. */
    private synchronized void advanceAtEnd() {
        if (cassette == null) return;
        int idx = cassette.getCurrentIndex();
        if (idx < cassette.size() - 1) {
            startSession(idx + 1, 0);
        } else {
            playing = false;
            fire(Fire.STATE);
            fire(Fire.END);
        }
    }

    private void endSession() {
        stopFlag.set(true);
        paused = false;
        synchronized (pauseLock) { pauseLock.notifyAll(); }
        Thread w = worker;
        SourceDataLine l = line;
        if (l != null) { try { l.stop(); l.flush(); } catch (Exception ignored) {} }
        if (w != null && w != Thread.currentThread()) {
            try { w.join(400); } catch (InterruptedException ignored) {}
        }
        worker = null;
        playing = false;
        paused  = false;
    }

    private double readDuration(File file, AudioFormat pcm, AudioInputStream din) {
        // MP3 SPI exposes a "duration" property (microseconds) on the file format.
        try {
            AudioFileFormat aff = AudioSystem.getAudioFileFormat(file);
            Map<String, Object> props = aff.properties();
            if (props != null && props.get("duration") instanceof Long) {
                return ((Long) props.get("duration")) / 1_000_000.0;
            }
        } catch (Exception ignored) {}
        // WAV/AIFF: frames / frameRate.
        long frames = din.getFrameLength();
        if (frames > 0 && pcm.getFrameRate() > 0) {
            return frames / (double) pcm.getFrameRate();
        }
        return 0;
    }

    // -------------------------------------------------- winding animation

    private void windAnimation(int dir) {
        winding = dir;
        // a short flourish; cleared by a daemon timer so the reels settle
        Thread t = new Thread(() -> {
            try { Thread.sleep(550); } catch (InterruptedException ignored) {}
            winding = 0;
            fire(Fire.STATE);
        }, "wind-flourish");
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------ getters

    public boolean isPlaying() { return playing && !paused; }
    public boolean isPaused()  { return paused; }
    public boolean isStopped() { return !playing; }
    public int     getWinding(){ return winding; }

    public double getElapsedSeconds() {
        SourceDataLine l = line;
        if (l != null) return l.getMicrosecondPosition() / 1_000_000.0;
        return 0;
    }

    public double getDurationSeconds() { return durationSeconds; }

    public String getCurrentDisplayName() {
        return cassette == null ? "" : cassette.currentDisplayName();
    }

    public int getIndex() { return cassette == null ? 0 : cassette.getCurrentIndex(); }
    public int getCount() { return cassette == null ? 0 : cassette.size(); }

    // --------------------------------------------------------- fire helper

    private enum Fire { TRACK, STATE, END }

    private void fire(Fire f) {
        Runnable r = () -> {
            switch (f) {
                case TRACK: listener.onTrackChanged(); break;
                case STATE: listener.onStateChanged(); break;
                case END:   listener.onEndOfTape();    break;
            }
        };
        if (javax.swing.SwingUtilities.isEventDispatchThread()) r.run();
        else javax.swing.SwingUtilities.invokeLater(r);
    }
}
