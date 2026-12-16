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
import java.util.Random;

public class MusicPlayerService extends Service {
    // Foreground playback engine for the redesigned Crystal Player interface.
    public static final String ACTION_PLAY="crystal.PLAY", ACTION_TOGGLE="crystal.TOGGLE",
        ACTION_NEXT="crystal.NEXT", ACTION_PREVIOUS="crystal.PREVIOUS",
        ACTION_EFFECTS="crystal.EFFECTS", ACTION_STOP="crystal.STOP", ACTION_MODES="crystal.MODES", ACTION_SEEK="crystal.SEEK";
    private static final String CHANNEL="crystal_playback";
    private static final int NOTIFICATION_ID=73;
    private MediaPlayer player;
    public static volatile int activeAudioSessionId=0;
    public static volatile String lastPlaybackError="";
    private static volatile ArrayList<Uri> pendingUris;
    private static volatile ArrayList<String> pendingTitles;
    public static void setPendingPlaylist(ArrayList<Uri> uris,ArrayList<String> names){pendingUris=new ArrayList<>(uris);pendingTitles=new ArrayList<>(names);}
    private static synchronized ArrayList<Uri> takePendingUris(){ArrayList<Uri> v=pendingUris;pendingUris=null;return v;}
    private static synchronized ArrayList<String> takePendingTitles(){ArrayList<String> v=pendingTitles;pendingTitles=null;return v;}
    private AudioEffectsManager effects;
    private ArrayList<Uri> playlist=new ArrayList<>();
    private ArrayList<String> titles=new ArrayList<>();
    private int index=-1,repeatMode=0;
    private boolean shuffle=false,surround,speakers,treble;
    private String currentTitle="Crystal Player";

    @Override public void onCreate(){super.onCreate();effects=new AudioEffectsManager();createChannel();}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null)return START_NOT_STICKY;
        try {
        String action=intent.getAction();
        if(ACTION_PLAY.equals(action)){
            ArrayList<Uri> u=takePendingUris();
            ArrayList<String> t=takePendingTitles();
            if(u==null)u=intent.getParcelableArrayListExtra("playlist_uris");
            if(t==null)t=intent.getStringArrayListExtra("playlist_titles");
            if(u!=null)playlist=u;if(t!=null)titles=t;index=intent.getIntExtra("playlist_index",0);
            surround=intent.getBooleanExtra("surround",surround);speakers=intent.getBooleanExtra("speakers",speakers);treble=intent.getBooleanExtra("treble",treble);
            shuffle=intent.getBooleanExtra("shuffle",shuffle);repeatMode=intent.getIntExtra("repeat_mode",repeatMode);
            startForeground(NOTIFICATION_ID,buildNotification(false));playCurrent();
        }else if(ACTION_TOGGLE.equals(action)){
            if(player!=null){if(player.isPlaying()){player.pause();updateNotification();}else{try{player.start();updateNotification();}catch(RuntimeException e){playCurrent();}}}else if(!playlist.isEmpty()){startForeground(NOTIFICATION_ID,buildNotification(false));playCurrent();}
        }else if(ACTION_NEXT.equals(action)){skip(1);}
        else if(ACTION_PREVIOUS.equals(action)){skip(-1);}
        else if(ACTION_EFFECTS.equals(action)){
            surround=intent.getBooleanExtra("surround",surround);speakers=intent.getBooleanExtra("speakers",speakers);treble=intent.getBooleanExtra("treble",treble);applyEffects();
        }else if(ACTION_MODES.equals(action)){
            shuffle=intent.getBooleanExtra("shuffle",shuffle);repeatMode=intent.getIntExtra("repeat_mode",repeatMode);
        }else if(ACTION_SEEK.equals(action)){if(player!=null){try{player.seekTo(intent.getIntExtra("position",0));}catch(Exception ignored){}}}else if(ACTION_STOP.equals(action)){stopPlayback();}
        return START_STICKY;
        } catch (RuntimeException e) {
            stopPlayback();
            return START_NOT_STICKY;
        }
    }
    private int nextIndex(){
        if(playlist.isEmpty())return -1;
        if(shuffle&&playlist.size()>1){int n=index;while(n==index)n=new Random().nextInt(playlist.size());return n;}
        return index+1<playlist.size()?index+1:(repeatMode==1?0:-1);
    }
    private void playCurrent(){
        if(index<0||index>=playlist.size()){stopPlayback();return;}
        releasePlayer();Uri uri=playlist.get(index);currentTitle=index<titles.size()?titles.get(index):"Unknown track";
        player=new MediaPlayer();
        try{
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);player.setDataSource(this,uri);
            player.setOnPreparedListener(mp->{try{if(player==mp){activeAudioSessionId=mp.getAudioSessionId();mp.start();applyEffects();updateNotification();}}catch(RuntimeException e){reportPlaybackError("پخش آهنگ آغاز نشد: "+e.getMessage());stopPlayback();}});
            player.setOnCompletionListener(mp->{if(player!=mp)return;try{if(repeatMode==2){playCurrent();return;}int n=nextIndex();if(n>=0){index=n;playCurrent();}else stopPlayback();}catch(RuntimeException e){stopPlayback();}});
            player.setOnErrorListener((mp,what,extra)->{if(player==mp){reportPlaybackError("خطای پخش رسانه (کد "+what+"، جزئیات "+extra+")");stopPlayback();}return true;});player.prepareAsync();
        }catch(Exception e){reportPlaybackError("خطا در آماده‌سازی آهنگ: "+e.getMessage());stopPlayback();}
    }
    private void reportPlaybackError(String message){lastPlaybackError=message==null?"خطای ناشناخته در پخش":message;}
    private void skip(int step){
        if(playlist.isEmpty())return;
        if(step<0)index=Math.max(0,index-1);
        else {int n;if(shuffle&&playlist.size()>1){n=index;while(n==index)n=new Random().nextInt(playlist.size());}else n=index+1<playlist.size()?index+1:(repeatMode==1?0:0);index=n; }
        playCurrent();
    }
    private void applyEffects(){
        if(player!=null)effects.attachAudioSession(player.getAudioSessionId());
        effects.set3DSurround(surround);effects.set3DSpeakers(speakers);effects.setTrebleBoost(treble);
    }
    private void createChannel(){
        if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(CHANNEL,"Crystal Player playback",NotificationManager.IMPORTANCE_LOW);c.setDescription("Music playback controls");c.setShowBadge(false);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}
    }
    private PendingIntent actionIntent(String action,int request){
        Intent i=new Intent(this,MusicPlayerService.class);i.setAction(action);int flags=PendingIntent.FLAG_UPDATE_CURRENT;if(Build.VERSION.SDK_INT>=23)flags|=PendingIntent.FLAG_IMMUTABLE;return PendingIntent.getService(this,request,i,flags);
    }
    private Notification buildNotification(boolean playing){
        Intent open=new Intent(this,MainActivity.class);int flags=PendingIntent.FLAG_UPDATE_CURRENT;if(Build.VERSION.SDK_INT>=23)flags|=PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content=PendingIntent.getActivity(this,90,open,flags);
        return new NotificationCompat.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Crystal Player").setContentText(currentTitle).setContentIntent(content)
            .setColor(Color.rgb(65,190,230)).setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setOnlyAlertOnce(true).setOngoing(playing)
            .addAction(android.R.drawable.ic_media_previous,"Previous",actionIntent(ACTION_PREVIOUS,91))
            .addAction(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing?"Pause":"Play",actionIntent(ACTION_TOGGLE,92))
            .addAction(android.R.drawable.ic_media_next,"Next",actionIntent(ACTION_NEXT,93)).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Close",actionIntent(ACTION_STOP,94)).build();
    }
    private void updateNotification(){boolean playing=player!=null&&player.isPlaying();((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID,buildNotification(playing));}
    private void stopPlayback(){releasePlayer();stopForeground(true);stopSelf();}
    private void releasePlayer(){MediaPlayer old=player;player=null;activeAudioSessionId=0;if(old!=null){try{old.setOnPreparedListener(null);old.setOnCompletionListener(null);old.setOnErrorListener(null);}catch(RuntimeException ignored){}try{old.reset();}catch(RuntimeException ignored){}try{old.release();}catch(RuntimeException ignored){}}if(effects!=null)try{effects.release();}catch(RuntimeException ignored){}}
    @Override public void onDestroy(){releasePlayer();super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
