package com.musicplaylist.service;

import com.musicplaylist.model.Song;
import javazoom.jl.player.Player;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

public class AudioPlayerService {

    public interface PlaybackListener {
        void onStatusUpdate(String status);
        void onPlaybackError(String error);
    }

    private Thread audioThread = null;
    private Player mp3Player = null;
    private InputStream currentAudioStream = null;
    private boolean isPlaying = false;
    private boolean isPaused = false;
    private float currentGain = 0.0f;

    public boolean isPlaying() {
        return isPlaying;
    }

    public void setPlaying(boolean playing) {
        this.isPlaying = playing;
    }

    public boolean isPaused() {
        return isPaused;
    }

    public void setPaused(boolean paused) {
        this.isPaused = paused;
    }

    public float getCurrentGain() {
        return currentGain;
    }

    public void setCurrentGain(float currentGain) {
        this.currentGain = currentGain;
    }

    public void stopCurrentAudio() {
        if (mp3Player != null) {
            try {
                mp3Player.close();
            } catch (Exception ignored) {
            }
            mp3Player = null;
        }
        if (currentAudioStream != null) {
            try {
                currentAudioStream.close();
            } catch (Exception ignored) {
            }
            currentAudioStream = null;
        }
        if (audioThread != null && audioThread.isAlive()) {
            audioThread.interrupt();
            audioThread = null;
        }
        isPlaying = false;
        isPaused = false;
    }

    public void playSong(final Song song, final int startSecond, final PlaybackListener listener) {
        if (song == null) return;
        stopCurrentAudio();

        isPlaying = true;
        isPaused = false;

        audioThread = new Thread(new Runnable() {
            @Override
            public void run() {
                File localFile = (song.audioPath() != null) ? new File(song.audioPath()) : null;
                if (localFile != null && localFile.exists() && localFile.getName().toLowerCase().endsWith(".mp3")) {
                    try {
                        currentAudioStream = new BufferedInputStream(new FileInputStream(localFile));
                        if (startSecond > 0 && song.seconds() > 0) {
                            long totalBytes = localFile.length();
                            long skipBytes = (long) ((double) startSecond / song.seconds() * totalBytes);
                            if (skipBytes > 0) currentAudioStream.skip(skipBytes);
                        }
                        mp3Player = new Player(currentAudioStream);
                        if (listener != null) {
                            listener.onStatusUpdate("Playing: " + song.title() + " (" + localFile.getName() + ")");
                        }
                        mp3Player.play();
                    } catch (Exception ex) {
                        if (isPlaying && listener != null) {
                            listener.onPlaybackError("Playback interrupted: " + ex.getMessage());
                        }
                    }
                } else {
                    if (listener != null) {
                        listener.onStatusUpdate("Playing: " + song.title() + " (Audible Preview Mode • Link MP3 for full track)");
                    }
                    playAudibleTonePattern(song.seconds() - startSecond);
                }
            }
        }, "AudioPlaybackThread");
        audioThread.setDaemon(true);
        audioThread.start();
    }

    public void playAudibleTonePattern(int durationSeconds) {
        try {
            AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
            if (!AudioSystem.isLineSupported(info)) return;

            try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
                line.open(format, 4410);
                line.start();
                setLineGain(line, currentGain);

                double[] chordFreqs = {261.63, 329.63, 392.00, 440.00, 349.23, 392.00, 523.25};
                byte[] buffer = new byte[2205];
                int totalChunks = durationSeconds * 20;

                for (int chunk = 0; chunk < totalChunks && isPlaying; chunk++) {
                    if (isPaused) {
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException ie) {
                            break;
                        }
                        chunk--;
                        continue;
                    }
                    double freq = chordFreqs[(chunk / 16) % chordFreqs.length];
                    double volume = 0.20;
                    for (int i = 0; i < buffer.length / 2; i++) {
                        double time = (chunk * buffer.length / 2 + i) / 44100.0;
                        double sample = (Math.sin(2 * Math.PI * freq * time) * 0.7
                                + Math.sin(2 * Math.PI * (freq * 2) * time) * 0.2
                                + Math.sin(2 * Math.PI * (freq * 3) * time) * 0.1) * volume;
                        short val = (short) (sample * 32767);
                        buffer[2 * i] = (byte) (val & 0xFF);
                        buffer[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
                    }
                    line.write(buffer, 0, buffer.length);
                }
                line.drain();
            }
        } catch (Exception ignored) {
        }
    }

    public void setLineGain(SourceDataLine line, float gainDb) {
        try {
            if (line.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl control = (FloatControl) line.getControl(FloatControl.Type.MASTER_GAIN);
                float val = Math.max(control.getMinimum(), Math.min(gainDb, control.getMaximum()));
                control.setValue(val);
            }
        } catch (Exception ignored) {
        }
    }

    public void closeMp3Player() {
        if (mp3Player != null) {
            try {
                mp3Player.close();
            } catch (Exception ignored) {
            }
            mp3Player = null;
        }
    }
}
