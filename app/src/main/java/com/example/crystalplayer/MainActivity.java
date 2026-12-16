package com.example.crystalplayer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {
    private final ArrayList<Uri> musicUris = new ArrayList<>();
    private final ArrayList<String> musicTitles = new ArrayList<>();
    private RecyclerView recyclerView;
    private MusicAdapter adapter;
    private AudioEffectsManager effectsManager;
    private SeasonalBackground seasonalBg;
    private TextView tvTitle;
    private ImageButton btnPlay, btnPrev, btnNext, btnDrive, btn3D, btnBass, btnCrystal;
    private boolean isPlaying = false;
    private int currentTrack = 0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        seasonalBg = new SeasonalBackground(findViewById(R.id.mainLayout));
        seasonalBg.start();
        effectsManager = new AudioEffectsManager(this);
        initViews();
        checkPermissions();
    }

    private void checkPermissions() {
        String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (ActivityCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{permission}, 100);
        } else loadMusic();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == 100 && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) loadMusic();
        else Toast.makeText(this, "برای نمایش آهنگ‌ها مجوز دسترسی لازم است", Toast.LENGTH_LONG).show();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerView);
        tvTitle = findViewById(R.id.tvTitle);
        btnPlay = findViewById(R.id.btnPlay);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        btnDrive = findViewById(R.id.btnDrive);
        btn3D = findViewById(R.id.btn3D);
        btnBass = findViewById(R.id.btnBass);
        btnCrystal = findViewById(R.id.btnCrystal);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        btnPlay.setOnClickListener(v -> togglePlay());
        btnPrev.setOnClickListener(v -> playPrev());
        btnNext.setOnClickListener(v -> playNext());
        btnDrive.setOnClickListener(v -> toastToggle("حالت رانندگی", effectsManager.toggleDriveMode()));
        btn3D.setOnClickListener(v -> toastToggle("3D Surround", effectsManager.toggle3DSurround()));
        btnBass.setOnClickListener(v -> toastToggle("تقویت بیس", effectsManager.toggleBassBoost()));
        btnCrystal.setOnClickListener(v -> toastToggle("Crystal Audio", effectsManager.toggleCrystalAudio()));
    }

    private void toastToggle(String name, boolean enabled) {
        Toast.makeText(this, name + (enabled ? " فعال شد" : " غیرفعال شد"), Toast.LENGTH_SHORT).show();
    }

    private void loadMusic() {
        musicUris.clear(); musicTitles.clear();
        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE};
        try (Cursor cursor = getContentResolver().query(collection, projection,
                MediaStore.Audio.Media.IS_MUSIC + "!=0", null, MediaStore.Audio.Media.DATE_ADDED + " DESC")) {
            if (cursor != null) while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID));
                musicUris.add(Uri.withAppendedPath(collection, Long.toString(id)));
                musicTitles.add(cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)));
            }
        }
        adapter = new MusicAdapter(musicTitles, this::onMusicClick, this::onFavoriteClick, this::onShareClick);
        recyclerView.setAdapter(adapter);
        if (musicTitles.isEmpty()) Toast.makeText(this, "آهنگی در حافظه پیدا نشد", Toast.LENGTH_LONG).show();
    }

    private void onMusicClick(int position) { currentTrack = position; playTrack(position); }
    private void playTrack(int position) {
        if (musicUris.isEmpty()) return;
        currentTrack = position;
        Intent i = new Intent(this, MusicPlayerService.class).setAction("PLAY").setData(musicUris.get(position));
        startService(i);
        tvTitle.setText(musicTitles.get(position));
        isPlaying = true;
        btnPlay.setImageResource(android.R.drawable.ic_media_pause);
    }
    private void togglePlay() {
        if (musicUris.isEmpty()) return;
        String action = isPlaying ? "PAUSE" : "RESUME";
        startService(new Intent(this, MusicPlayerService.class).setAction(action));
        isPlaying = !isPlaying;
        btnPlay.setImageResource(isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
    }
    private void playNext() { if (!musicUris.isEmpty()) playTrack((currentTrack + 1) % musicUris.size()); }
    private void playPrev() { if (!musicUris.isEmpty()) playTrack((currentTrack - 1 + musicUris.size()) % musicUris.size()); }
    private void onFavoriteClick(int position) {
        getSharedPreferences("favorites", MODE_PRIVATE).edit().putBoolean(musicUris.get(position).toString(), true).apply();
        Toast.makeText(this, "به علاقه‌مندی‌ها اضافه شد", Toast.LENGTH_SHORT).show();
    }
    private void onShareClick(int position) {
        Intent share = new Intent(Intent.ACTION_SEND).setType("audio/*").putExtra(Intent.EXTRA_STREAM, musicUris.get(position));
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(share, "اشتراک‌گذاری آهنگ"));
    }
    @Override protected void onDestroy() {
        super.onDestroy();
        if (seasonalBg != null) seasonalBg.stop();
        if (effectsManager != null) effectsManager.release();
    }
}
