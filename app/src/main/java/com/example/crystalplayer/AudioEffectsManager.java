package com.example.crystalplayer;

import android.content.Context;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.Virtualizer;

public class AudioEffectsManager {
    private Equalizer eq; private BassBoost bass; private Virtualizer virtualizer;
    private boolean drive, surround, boosted, crystal;
    public AudioEffectsManager(Context context) {}
    public void attachAudioSession(int id) {
        release();
        try { eq=new Equalizer(0,id); eq.setEnabled(true); bass=new BassBoost(0,id); virtualizer=new Virtualizer(0,id); apply(); }
        catch(Exception ignored) { release(); }
    }
    private void apply() {
        try {
            if (bass!=null) { bass.setStrength((short)1000); bass.setEnabled(boosted); }
            if (virtualizer!=null) { virtualizer.setStrength((short)1000); virtualizer.setEnabled(surround); }
            if (eq!=null) {
                short n=eq.getNumberOfBands();
                for(short i=0;i<n;i++) {
                    int level=0;
                    if(drive) level=(i<n/2 ? 250 : 400);
                    if(crystal) level=(i==0 || i==n-1 ? 500 : 150);
                    short[] range=eq.getBandLevelRange();
                    level=Math.max(range[0],Math.min(range[1],level));
                    eq.setBandLevel(i,(short)level);
                }
            }
        } catch(Exception ignored) {}
    }
    public boolean toggleDriveMode(){drive=!drive; crystal=false; apply(); return drive;}
    public boolean toggle3DSurround(){surround=!surround; apply(); return surround;}
    public boolean toggleBassBoost(){boosted=!boosted; apply(); return boosted;}
    public boolean toggleCrystalAudio(){crystal=!crystal; drive=false; apply(); return crystal;}
    public void release(){ try{if(eq!=null)eq.release();}catch(Exception ignored){} try{if(bass!=null)bass.release();}catch(Exception ignored){} try{if(virtualizer!=null)virtualizer.release();}catch(Exception ignored){} eq=null;bass=null;virtualizer=null; }
}
