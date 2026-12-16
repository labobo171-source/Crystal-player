package com.example.crystalplayer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;

public class MusicPlayerService extends Service {
    private static final String CHANNEL = "crystal_playback";
    private MediaPlayer player;
    private AudioEffectsManager effects;
    @Override public void onCreate() { super.onCreate(); effects = new AudioEffectsManager(this); createChannel(); }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) return START_NOT_STICKY;
        switch (intent.getAction()) {
            case "PLAY": if (intent.getData() != null) play(intent.getData()); break;
            case "PAUSE": if (player != null && player.isPlaying()) player.pause(); break;
            case "RESUME": if (player != null && !player.isPlaying()) player.start(); break;
            case "STOP": stopPlayback(); break;
        }
        if (player != null && player.isPlaying()) startForeground(1, notification());
        return START_STICKY;
    }
    private void play(Uri uri) {
        try {
            stopPlayback();
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setDataSource(this, uri);
            player.setOnPreparedListener(mp -> { mp.start(); effects.attachAudioSession(mp.getAudioSessionId()); startForeground(1, notification()); });
            player.setOnCompletionListener(mp -> { stopPlayback(); stopForeground(true); stopSelf(); });
            player.prepareAsync();
        } catch (Exception e) { stopPlayback(); }
    }
    private Notification notification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        return new NotificationCompat.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Crystal Player").setContentText("در حال پخش موسیقی")
                .setContentIntent(pi).setOngoing(true).setPriority(NotificationCompat.PRIORITY_LOW).build();
    }
    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "پخش موسیقی", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }
    private void stopPlayback() { if (player != null) { try { if (player.isPlaying()) player.stop(); } catch(Exception ignored){} player.release(); player=null; } }
    @Override public void onDestroy() { stopPlayback(); if(effects!=null) effects.release(); stopForeground(true); super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
