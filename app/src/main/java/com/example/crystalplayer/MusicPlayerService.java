package com.example.crystalplayer;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.*;
import androidx.core.app.NotificationCompat;
import java.util.ArrayList;

public class MusicPlayerService extends Service {
    public static final String ACTION_PLAY="crystal.PLAY", ACTION_TOGGLE="crystal.TOGGLE",
        ACTION_NEXT="crystal.NEXT", ACTION_PREVIOUS="crystal.PREVIOUS",
        ACTION_EFFECTS="crystal.EFFECTS", ACTION_STOP="crystal.STOP";
    public static final String EXTRA_URI="track_uri", EXTRA_TITLE="track_title";
    private static final String CHANNEL="crystal_playback";
    private static final int NOTIFICATION_ID=73;
    private MediaPlayer player;
    private AudioEffectsManager effects;
    private ArrayList<Uri> playlist=new ArrayList<>();
    private ArrayList<String> titles=new ArrayList<>();
    private int index=-1;
    private String currentTitle="Crystal Player";
    private boolean surround,speakers,treble;

    @Override public void onCreate(){super.onCreate();effects=new AudioEffectsManager();createChannel();}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null)return START_NOT_STICKY;
        String action=intent.getAction();
        if(ACTION_PLAY.equals(action)){
            ArrayList<Uri> u=intent.getParcelableArrayListExtra("playlist_uris");
            ArrayList<String> t=intent.getStringArrayListExtra("playlist_titles");
            if(u!=null)playlist=u;if(t!=null)titles=t;
            index=intent.getIntExtra("playlist_index",0);
            surround=intent.getBooleanExtra("surround",surround);
            speakers=intent.getBooleanExtra("speakers",speakers);
            treble=intent.getBooleanExtra("treble",treble);
            startForeground(NOTIFICATION_ID,buildNotification(false));
            playCurrent();
        }else if(ACTION_TOGGLE.equals(action)){
            if(player!=null){if(player.isPlaying()){player.pause();updateNotification();}else{player.start();updateNotification();}}
        }else if(ACTION_NEXT.equals(action)){skip(1);}
        else if(ACTION_PREVIOUS.equals(action)){skip(-1);}
        else if(ACTION_EFFECTS.equals(action)){
            surround=intent.getBooleanExtra("surround",surround);
            speakers=intent.getBooleanExtra("speakers",speakers);
            treble=intent.getBooleanExtra("treble",treble);
            applyEffects();
        }else if(ACTION_STOP.equals(action)){stopPlayback();}
        return START_STICKY;
    }

    private void playCurrent(){
        if(index<0||index>=playlist.size()){stopPlayback();return;}
        releasePlayer();
        Uri uri=playlist.get(index);
        currentTitle=index<titles.size()?titles.get(index):"Unknown track";
        player=new MediaPlayer();
        try{
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
            player.setDataSource(this,uri);
            player.setOnPreparedListener(mp->{mp.start();effects.attachAudioSession(mp.getAudioSessionId());applyEffects();updateNotification();});
            player.setOnCompletionListener(mp->{if(index+1<playlist.size()){index++;playCurrent();}else{stopPlayback();}});
            player.setOnErrorListener((mp,what,extra)->{stopPlayback();return true;});
            player.prepareAsync();
        }catch(Exception e){stopPlayback();}
    }
    private void skip(int step){
        if(playlist.isEmpty())return;
        if(step<0)index=Math.max(0,index-1);else index=(index+1)%playlist.size();
        playCurrent();
    }
    private void applyEffects(){
        // Effect settings are applied to the active media session.
        if(player!=null)effects.attachAudioSession(player.getAudioSessionId());
        effects.set3DSurround(surround);
        effects.set3DSpeakers(speakers);
        effects.setTrebleBoost(treble);
    }
    private void createChannel(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel(CHANNEL,"Crystal Player playback",NotificationManager.IMPORTANCE_LOW);
            c.setDescription("Music playback controls");c.setShowBadge(false);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }
    private PendingIntent actionIntent(String action,int request){
        Intent i=new Intent(this,MusicPlayerService.class);i.setAction(action);
        int flags=PendingIntent.FLAG_UPDATE_CURRENT;
        if(Build.VERSION.SDK_INT>=23)flags|=PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getService(this,request,i,flags);
    }
    private Notification buildNotification(boolean playing){
        Intent open=new Intent(this,MainActivity.class);
        int flags=PendingIntent.FLAG_UPDATE_CURRENT;
        if(Build.VERSION.SDK_INT>=23)flags|=PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content=PendingIntent.getActivity(this,90,open,flags);
        NotificationCompat.Builder b=new NotificationCompat.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Crystal Player")
            .setContentText(currentTitle)
            .setContentIntent(content)
            .setColor(Color.rgb(65,190,230))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(playing)
            .addAction(android.R.drawable.ic_media_previous,"Previous",actionIntent(ACTION_PREVIOUS,91))
            .addAction(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing?"Pause":"Play",actionIntent(ACTION_TOGGLE,92))
            .addAction(android.R.drawable.ic_media_next,"Next",actionIntent(ACTION_NEXT,93))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Close",actionIntent(ACTION_STOP,94));
        return b.build();
    }
    private void updateNotification(){
        boolean playing=player!=null&&player.isPlaying();
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID,buildNotification(playing));
    }
    private void stopPlayback(){
        releasePlayer();
        stopForeground(true);
        stopSelf();
    }
    private void releasePlayer(){
        if(player!=null){try{player.setOnCompletionListener(null);player.stop();}catch(Exception ignored){}try{player.release();}catch(Exception ignored){}player=null;}
        if(effects!=null)effects.release();
    }
    @Override public void onDestroy(){releasePlayer();super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
