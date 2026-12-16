package com.example.crystalplayer;

import android.media.audiofx.Equalizer;
import android.media.audiofx.Virtualizer;

public class AudioEffectsManager {
    private Equalizer equalizer;
    private Virtualizer virtualizer;
    private boolean surroundEnabled, speakersEnabled, trebleEnabled;

    public void attachAudioSession(int sessionId) {
        release();
        try {
            virtualizer = new Virtualizer(0, sessionId);
            equalizer = new Equalizer(0, sessionId);
            applyVirtualizer();
            applyTreble();
        } catch (Exception ignored) { release(); }
    }
    public void set3DSurround(boolean enabled) { surroundEnabled = enabled; applyVirtualizer(); }
    public void set3DSpeakers(boolean enabled) { speakersEnabled = enabled; applyVirtualizer(); }
    public void setTrebleBoost(boolean enabled) { trebleEnabled = enabled; applyTreble(); }

    private void applyVirtualizer() {
        try {
            if (virtualizer == null) return;
            virtualizer.setStrength((short)(speakersEnabled ? 1000 : 780));
            virtualizer.setEnabled(surroundEnabled || speakersEnabled);
        } catch (Exception ignored) { }
    }
    private void applyTreble() {
        try {
            if (equalizer == null) return;
            short bands = equalizer.getNumberOfBands();
            short[] range = equalizer.getBandLevelRange();
            for (short band = 0; band < bands; band++) {
                int center = equalizer.getCenterFreq(band);
                int level = 0;
                if (trebleEnabled && center >= 2000000) level = 650;
                else if (trebleEnabled && center >= 1000000) level = 300;
                level = Math.max(range[0], Math.min(range[1], level));
                equalizer.setBandLevel(band, (short)level);
            }
            equalizer.setEnabled(true);
        } catch (Exception ignored) { }
    }
    public void release() {
        try { if (virtualizer != null) virtualizer.release(); } catch (Exception ignored) { }
        try { if (equalizer != null) equalizer.release(); } catch (Exception ignored) { }
        virtualizer = null; equalizer = null;
    }
}
