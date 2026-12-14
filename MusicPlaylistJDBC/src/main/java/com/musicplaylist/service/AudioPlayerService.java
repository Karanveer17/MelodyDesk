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
    private volatile SourceDataLine activeLine = null;
    private volatile boolean isPlaying = false;
    private volatile boolean isPaused = false;
    private volatile long playbackToken = 0;
    private volatile float currentGain = 0.0f;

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
        SourceDataLine line = this.activeLine;
        if (line != null && line.isOpen()) {
            setLineGain(line, currentGain);
        }
    }

    public synchronized void stopCurrentAudio() {
        playbackToken++;
        isPlaying = false;
        isPaused = false;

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
        if (activeLine != null) {
            try {
                activeLine.stop();
                activeLine.flush();
                activeLine.close();
            } catch (Exception ignored) {
            }
            activeLine = null;
        }
        if (audioThread != null && audioThread.isAlive()) {
            audioThread.interrupt();
            audioThread = null;
        }
    }

    public void playSong(final Song song, final int startSecond, final PlaybackListener listener) {
        if (song == null) return;
        stopCurrentAudio();

        final long myToken;
        synchronized (this) {
            myToken = ++playbackToken;
            isPlaying = true;
            isPaused = false;
        }

        audioThread = new Thread(new Runnable() {
            @Override
            public void run() {
                File localFile = (song.audioPath() != null && !song.audioPath().isBlank()) ? new File(song.audioPath()) : null;
                String fileNameLower = localFile != null ? localFile.getName().toLowerCase() : "";

                if (localFile != null && localFile.exists() && fileNameLower.endsWith(".mp3")) {
                    try {
                        currentAudioStream = new BufferedInputStream(new FileInputStream(localFile));
                        if (startSecond > 0 && song.seconds() > 0) {
                            long totalBytes = localFile.length();
                            long skipBytes = (long) ((double) startSecond / song.seconds() * totalBytes);
                            if (skipBytes > 0) currentAudioStream.skip(skipBytes);
                        }
                        mp3Player = new Player(currentAudioStream);
                        if (listener != null && myToken == playbackToken) {
                            listener.onStatusUpdate("Playing: " + song.title() + " (" + localFile.getName() + ")");
                        }
                        mp3Player.play();
                    } catch (Exception ex) {
                        if (isPlaying && myToken == playbackToken && listener != null) {
                            listener.onPlaybackError("Playback interrupted: " + ex.getMessage());
                        }
                    }
                } else if (localFile != null && localFile.exists() && fileNameLower.endsWith(".wav")) {
                    if (listener != null && myToken == playbackToken) {
                        listener.onStatusUpdate("Playing: " + song.title() + " (" + localFile.getName() + ")");
                    }
                    playWavFile(localFile, startSecond, myToken, listener);
                } else {
                    if (listener != null && myToken == playbackToken) {
                        listener.onStatusUpdate("Playing: " + song.title() + " (Audible Preview Mode • Link MP3 for full track)");
                    }
                    playAudibleTonePattern(song, Math.max(1, song.seconds() - startSecond), myToken, listener);
                }
            }
        }, "AudioPlaybackThread");
        audioThread.setDaemon(true);
        audioThread.start();
    }

    private void playWavFile(File wavFile, int startSecond, long myToken, PlaybackListener listener) {
        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(wavFile)) {
            AudioFormat baseFormat = rawStream.getFormat();
            AudioFormat decodedFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    baseFormat.getChannels(),
                    baseFormat.getChannels() * 2,
                    baseFormat.getSampleRate(),
                    false
            );
            try (AudioInputStream din = AudioSystem.getAudioInputStream(decodedFormat, rawStream)) {
                if (startSecond > 0) {
                    long bytesPerSecond = (long) (decodedFormat.getSampleRate() * decodedFormat.getFrameSize());
                    long bytesToSkip = (bytesPerSecond * startSecond);
                    bytesToSkip -= bytesToSkip % decodedFormat.getFrameSize();
                    while (bytesToSkip > 0) {
                        long skipped = din.skip(bytesToSkip);
                        if (skipped <= 0) break;
                        bytesToSkip -= skipped;
                    }
                }

                DataLine.Info info = new DataLine.Info(SourceDataLine.class, decodedFormat);
                try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
                    activeLine = line;
                    line.open(decodedFormat);
                    line.start();
                    setLineGain(line, currentGain);

                    int frameSize = Math.max(2, decodedFormat.getFrameSize());
                    byte[] buffer = new byte[frameSize * 1024];
                    int bytesRead;
                    while (myToken == playbackToken && (bytesRead = din.read(buffer, 0, buffer.length)) != -1) {
                        while (isPaused && myToken == playbackToken) {
                            try {
                                Thread.sleep(100);
                            } catch (InterruptedException ie) {
                                return;
                            }
                        }
                        if (myToken != playbackToken || !isPlaying) break;
                        int aligned = bytesRead - (bytesRead % frameSize);
                        if (aligned > 0) {
                            line.write(buffer, 0, aligned);
                        }
                    }
                    if (myToken == playbackToken) {
                        line.drain();
                    }
                } finally {
                    if (activeLine != null) activeLine = null;
                }
            }
        } catch (Exception ex) {
            if (isPlaying && myToken == playbackToken && listener != null) {
                listener.onPlaybackError("WAV playback error: " + ex.getMessage());
            }
        }
    }

    public void playAudibleTonePattern(Song song, int durationSeconds, long myToken, PlaybackListener listener) {
        try {
            AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
            if (!AudioSystem.isLineSupported(info)) {
                if (listener != null) {
                    listener.onPlaybackError("Audio output line not supported on this device.");
                }
                return;
            }

            try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
                activeLine = line;
                line.open(format, 8820);
                line.start();
                setLineGain(line, currentGain);

                double[][] progressions = {
                        {261.63, 329.63, 392.00, 523.25, 392.00, 329.63, 349.23, 440.00},
                        {293.66, 369.99, 440.00, 587.33, 440.00, 369.99, 392.00, 493.88},
                        {220.00, 261.63, 329.63, 440.00, 392.00, 329.63, 293.66, 349.23},
                        {246.94, 311.13, 369.99, 493.88, 440.00, 369.99, 329.63, 392.00}
                };
                int seed = Math.abs((song != null ? song.id() : 0));
                double[] chordFreqs = progressions[seed % progressions.length];

                // 2205 samples per 50ms chunk * 2 bytes per 16-bit mono sample = 4410 bytes (valid integer frame count)
                int samplesPerChunk = 2205;
                byte[] buffer = new byte[samplesPerChunk * 2];
                int totalChunks = Math.max(1, durationSeconds) * 20;

                for (int chunk = 0; chunk < totalChunks && isPlaying && myToken == playbackToken; chunk++) {
                    if (isPaused) {
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException ie) {
                            break;
                        }
                        chunk--;
                        continue;
                    }
                    int noteIdx = (chunk / 8) % chordFreqs.length;
                    double freq = chordFreqs[noteIdx];
                    int posInNote = chunk % 8;
                    double volume = 0.35;

                    for (int i = 0; i < samplesPerChunk; i++) {
                        long sampleIndex = (long) chunk * samplesPerChunk + i;
                        double time = sampleIndex / 44100.0;
                        double noteProgress = (posInNote * samplesPerChunk + i) / (double) (8 * samplesPerChunk);
                        double envelope = Math.min(1.0, noteProgress * 12.0) * (1.0 - 0.35 * noteProgress);
                        double sample = (Math.sin(2 * Math.PI * freq * time) * 0.65
                                + Math.sin(2 * Math.PI * (freq * 2) * time) * 0.25
                                + Math.sin(2 * Math.PI * (freq * 0.5) * time) * 0.15) * volume * envelope;
                        short val = (short) Math.max(-32767, Math.min(32767, sample * 32767));
                        buffer[2 * i] = (byte) (val & 0xFF);
                        buffer[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
                    }
                    if (myToken != playbackToken || !isPlaying) break;
                    line.write(buffer, 0, buffer.length);
                }
                if (myToken == playbackToken) {
                    line.drain();
                }
            } finally {
                if (activeLine != null) activeLine = null;
            }
        } catch (Exception ex) {
            if (isPlaying && myToken == playbackToken && listener != null) {
                listener.onPlaybackError("Audio playback error: " + ex.getMessage());
            }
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
        if (activeLine != null) {
            try {
                activeLine.stop();
                activeLine.flush();
                activeLine.close();
            } catch (Exception ignored) {
            }
            activeLine = null;
        }
    }
}
