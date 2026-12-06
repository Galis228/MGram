package org.telegram.messenger.video.audio_input;

import androidx.media3.common.C;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.audio.SonicAudioProcessor;

import org.telegram.messenger.FileLog;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;

/**
 * MGram: plays another audio input faster or slower without changing the pitch (Sonic time stretching),
 * for videos sent with a changed speed.
 */
public class SpeedAudioInput extends AudioInput {

    private static final int CHUNK_SHORTS = 4096;

    private final AudioInput source;
    private final float speed;
    private final SonicAudioProcessor sonic = new SonicAudioProcessor();
    private ByteBuffer inBuffer;
    private ShortBuffer out;
    private boolean endQueued, ended;

    public SpeedAudioInput(AudioInput source, float speed) {
        this.source = source;
        this.speed = speed;
        setVolume(source.getVolume());
    }

    @Override
    public long getStartTimeUs() {
        return source.getStartTimeUs();
    }

    @Override
    public long getEndTimeUs() {
        return source.getEndTimeUs();
    }

    @Override
    public long getDurationUs() {
        return (long) (source.getDurationUs() / speed);
    }

    @Override
    public int getSampleRate() {
        return source.getSampleRate();
    }

    @Override
    public int getBitrate() {
        return source.getBitrate();
    }

    @Override
    public int getChannelCount() {
        return source.getChannelCount();
    }

    @Override
    public void setStartTimeUs(long timeUs) {
        source.setStartTimeUs(timeUs);
    }

    @Override
    public void setEndTimeUs(long timeUs) {
        source.setEndTimeUs(timeUs);
    }

    @Override
    public void start(int outputSampleRate, int outputChannelCount) {
        source.start(outputSampleRate, outputChannelCount);
        try {
            sonic.configure(new AudioProcessor.AudioFormat(outputSampleRate, outputChannelCount, C.ENCODING_PCM_16BIT));
            sonic.setSpeed(speed);
            sonic.setPitch(1f);
            sonic.flush();
        } catch (Exception e) {
            FileLog.e(e);
            ended = true;
        }
        inBuffer = ByteBuffer.allocateDirect(CHUNK_SHORTS * 2).order(ByteOrder.LITTLE_ENDIAN);
    }

    private void fill() {
        while ((out == null || !out.hasRemaining()) && !ended) {
            if (source.hasRemaining()) {
                inBuffer.clear();
                int n = 0;
                while (n < CHUNK_SHORTS && source.hasRemaining()) {
                    inBuffer.putShort(source.getNext());
                    n++;
                }
                inBuffer.flip();
                sonic.queueInput(inBuffer);
            } else if (!endQueued) {
                sonic.queueEndOfStream();
                endQueued = true;
            }
            ByteBuffer output = sonic.getOutput();
            if (output.hasRemaining()) {
                out = output.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
            } else if (endQueued && sonic.isEnded()) {
                ended = true;
            }
        }
    }

    @Override
    public boolean hasRemaining() {
        fill();
        return out != null && out.hasRemaining();
    }

    @Override
    public short getNext() {
        fill();
        return out != null && out.hasRemaining() ? out.get() : 0;
    }

    @Override
    public void release() {
        source.release();
        sonic.reset();
    }
}
