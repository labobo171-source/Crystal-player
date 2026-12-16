package com.example.crystalplayer;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.ArrayList;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends Activity {
    private static final int REQUEST_AUDIO=41;
    private final ArrayList<Track> tracks=new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private int current=-1;
    private TextView nowTitle, playButton;
    private Button surroundButton, speakersButton, trebleButton;
    private boolean surround=false, speakers=false, treble=false;
    private LinearLayout root;
    private int white=Color.WHITE, muted=Color.rgb(166,177,204), accent=Color.rgb(93,220,255);

    static class Track {
        Uri uri; String title, artist;
        Track(Uri u,String t,String a){uri=u;title=t;artist=a;}
        @Override public String toString(){return title;}
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(8,12,29));
        getWindow().setNavigationBarColor(Color.rgb(8,12,29));
        buildUi();
        android.content.SharedPreferences prefs=getSharedPreferences("crystal_audio",MODE_PRIVATE);
        surround=prefs.getBoolean("surround",false);speakers=prefs.getBoolean("speakers",false);treble=prefs.getBoolean("treble",false);
        refreshEffectButtons();
        if(hasAudioPermission()) loadTracks(); else requestAudioPermission();
    }

    private boolean hasAudioPermission(){
        String p=Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_AUDIO:Manifest.permission.READ_EXTERNAL_STORAGE;
        return ContextCompat.checkSelfPermission(this,p)==PackageManager.PERMISSION_GRANTED;
    }
    private void requestAudioPermission(){
        String p=Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_AUDIO:Manifest.permission.READ_EXTERNAL_STORAGE;
        ActivityCompat.requestPermissions(this,new String[]{p},REQUEST_AUDIO);
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){
        super.onRequestPermissionsResult(r,p,g);
        if(r==REQUEST_AUDIO && g.length>0 && g[0]==PackageManager.PERMISSION_GRANTED) loadTracks();
        else Toast.makeText(this,"برای نمایش آهنگ‌ها اجازه دسترسی به فایل‌های صوتی لازم است.",Toast.LENGTH_LONG).show();
    }

    private GradientDrawable bg(int a,int b,int radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});
        d.setCornerRadius(dp(radius)); d.setStroke(dp(1),Color.argb(45,180,210,255)); return d;
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this);
        root=column(); root.setPadding(dp(20),dp(22),dp(20),dp(28));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(8,13,31),Color.rgb(17,25,53),Color.rgb(8,11,25)}));
        scroll.addView(root); setContentView(scroll);

        LinearLayout header=row();
        TextView logo=label("✦",32,accent,true); header.addView(logo,lp(42,48));
        LinearLayout brand=column(); brand.addView(label("CRYSTAL",23,white,true)); brand.addView(label("PREMIUM MUSIC PLAYER",10,muted,true));
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(52),1));
        TextView version=label("3D AUDIO",10,accent,true); version.setPadding(dp(12),dp(8),dp(12),dp(8)); version.setBackground(bg(Color.rgb(21,54,79),Color.rgb(24,36,68),30)); header.addView(version);
        root.addView(header,lp(-1,58));

        TextView welcome=label("صدای موسیقی را متفاوت تجربه کن",18,white,true);
        welcome.setPadding(0,dp(20),0,dp(14)); root.addView(welcome);

        LinearLayout hero=column(); hero.setPadding(dp(18),dp(18),dp(18),dp(18));
        hero.setBackground(bg(Color.rgb(28,53,88),Color.rgb(31,30,70),24));
        TextView disc=label("◉",52,accent,true); disc.setGravity(Gravity.CENTER); hero.addView(disc,lp(-1,84));
        TextView heroTitle=label("YOUR SOUND. YOUR SPACE.",16,white,true); heroTitle.setGravity(Gravity.CENTER); hero.addView(heroTitle);
        TextView heroSub=label("صدای فراگیر • وضوح کریستالی • کنترل کامل",11,muted,false); heroSub.setGravity(Gravity.CENTER); heroSub.setPadding(0,dp(6),0,0); hero.addView(heroSub);
        root.addView(hero,lp(-1,170));

        TextView section=label("تنظیمات صدای حرفه‌ای",16,white,true); section.setPadding(0,dp(22),0,dp(10)); root.addView(section);
        LinearLayout effectsRow=row(); effectsRow.setGravity(Gravity.CENTER); 
        surroundButton=effectButton("3D SURROUND","فراگیر",0);
        speakersButton=effectButton("3D SPEAKERS","فضایی",1);
        trebleButton=effectButton("TREBLE BOOST","صدای زیر",2);
        effectsRow.addView(surroundButton,new LinearLayout.LayoutParams(0,dp(100),1));
        effectsRow.addView(space(8),lp(8,1));
        effectsRow.addView(speakersButton,new LinearLayout.LayoutParams(0,dp(100),1));
        effectsRow.addView(space(8),lp(8,1));
        effectsRow.addView(trebleButton,new LinearLayout.LayoutParams(0,dp(100),1));
        root.addView(effectsRow,lp(-1,100));

        TextView library=label("کتابخانه موسیقی",17,white,true); library.setPadding(0,dp(24),0,dp(10)); root.addView(library);
        nowTitle=label("هنوز آهنگی انتخاب نشده",13,muted,false); nowTitle.setSingleLine(true); nowTitle.setPadding(dp(14),dp(12),dp(14),dp(12)); nowTitle.setBackground(bg(Color.rgb(21,30,56),Color.rgb(19,25,47),14)); root.addView(nowTitle,lp(-1,48));

        LinearLayout controls=row(); controls.setGravity(Gravity.CENTER); controls.setPadding(0,dp(12),0,dp(12));
        Button prev=control("Ⅱ◀"); prev.setOnClickListener(v->playIndex(Math.max(0,current-1)));
        playButton=label("▶",23,white,true); playButton.setGravity(Gravity.CENTER); playButton.setBackground(bg(Color.rgb(24,142,184),Color.rgb(81,83,194),40));
        playButton.setOnClickListener(v->togglePlayback());
        Button next=control("▶Ⅱ"); next.setOnClickListener(v->playIndex(current<0?0:(current+1)%Math.max(1,tracks.size())));
        controls.addView(prev,lp(58,52)); controls.addView(space(22),lp(22,1)); controls.addView(playButton,lp(62,58)); controls.addView(space(22),lp(22,1)); controls.addView(next,lp(58,52));
        root.addView(controls,lp(-1,70));

        ListView list=new ListView(this); list.setDivider(new android.graphics.drawable.ColorDrawable(Color.argb(35,180,200,255))); list.setDividerHeight(dp(1)); list.setBackground(bg(Color.rgb(16,24,47),Color.rgb(13,20,40),16)); list.setPadding(dp(8),dp(5),dp(8),dp(5)); list.setClipToOutline(true);
        adapter=new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,new ArrayList<String>()){
            @Override public View getView(int pos,View cv,ViewGroup parent){
                TextView t=(TextView)super.getView(pos,cv,parent); t.setTextColor(white); t.setTextSize(13); t.setPadding(dp(14),dp(13),dp(14),dp(13)); t.setSingleLine(true); return t;
            }
        };
        list.setAdapter(adapter); list.setOnItemClickListener((a,v,pos,id)->playIndex(pos));
        root.addView(list,lp(-1,300));
        TextView footer=label("CRYSTAL PLAYER  •  PURE SOUND EXPERIENCE",9,muted,true); footer.setGravity(Gravity.CENTER); footer.setPadding(0,dp(20),0,0); root.addView(footer);
    }
    private View space(int w){View v=new View(this);return v;}
    private Button control(String text){
        Button b=new Button(this);b.setText(text);b.setTextColor(white);b.setTextSize(16);b.setAllCaps(false);b.setBackground(bg(Color.rgb(30,43,73),Color.rgb(22,31,56),30));return b;
    }
    private Button effectButton(String title,String subtitle,int type){
        Button b=new Button(this);b.setAllCaps(false);b.setText(title+"\n"+subtitle);b.setTextSize(10);b.setTextColor(muted);b.setPadding(dp(3),dp(5),dp(3),dp(5));b.setBackground(bg(Color.rgb(24,34,61),Color.rgb(18,26,48),16));
        b.setOnClickListener(v->{if(type==0){surround=!surround;sendEffects();}else if(type==1){speakers=!speakers;sendEffects();}else{treble=!treble;sendEffects();}refreshEffectButtons();});
        return b;
    }
    private void refreshEffectButtons(){
        surroundButton.setText("3D SURROUND\n"+(surround?"روشن":"خاموش")); surroundButton.setTextColor(surround?accent:muted); surroundButton.setBackground(bg(surround?Color.rgb(21,69,92):Color.rgb(24,34,61),Color.rgb(18,26,48),16));
        speakersButton.setText("3D SPEAKERS\n"+(speakers?"روشن":"خاموش")); speakersButton.setTextColor(speakers?accent:muted); speakersButton.setBackground(bg(speakers?Color.rgb(21,69,92):Color.rgb(24,34,61),Color.rgb(18,26,48),16));
        trebleButton.setText("TREBLE BOOST\n"+(treble?"روشن":"خاموش")); trebleButton.setTextColor(treble?accent:muted); trebleButton.setBackground(bg(treble?Color.rgb(21,69,92):Color.rgb(24,34,61),Color.rgb(18,26,48),16));
    }
    private void loadTracks(){
        tracks.clear();
        Uri collection=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST};
        try(Cursor c=getContentResolver().query(collection,projection,MediaStore.Audio.Media.IS_MUSIC+"!=0",null,MediaStore.Audio.Media.DATE_ADDED+" DESC")){
            if(c!=null)while(c.moveToNext()){
                long id=c.getLong(0);String title=c.getString(1);String artist=c.getString(2);
                Uri uri=ContentUris.withAppendedId(collection,id);tracks.add(new Track(uri,title==null?"Unknown":title,artist==null?"":artist));
            }
        }catch(Exception e){Toast.makeText(this,"خواندن فایل‌های موسیقی ممکن نشد.",Toast.LENGTH_SHORT).show();}
        adapter.clear();for(Track t:tracks)adapter.add("♫   "+t.title+(t.artist.isEmpty()?"":"   ·   "+t.artist));adapter.notifyDataSetChanged();
        if(tracks.isEmpty())nowTitle.setText("آهنگی در حافظه پیدا نشد");
    }
    private void playIndex(int index){
        if(index<0||index>=tracks.size())return;
        current=index;
        ArrayList<Uri> uris=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
        for(Track t:tracks){uris.add(t.uri);names.add(t.title);}
        Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_PLAY);
        i.putParcelableArrayListExtra("playlist_uris",uris);i.putStringArrayListExtra("playlist_titles",names);
        i.putExtra("playlist_index",index);i.putExtra("surround",surround);i.putExtra("speakers",speakers);i.putExtra("treble",treble);
        ContextCompat.startForegroundService(this,i);
        nowTitle.setText("در حال پخش  •  "+tracks.get(index).title);playButton.setText("Ⅱ");
    }
    private void togglePlayback(){
        if(current<0){if(!tracks.isEmpty())playIndex(0);return;}
        Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_TOGGLE);startService(i);
        playButton.setText(playButton.getText().toString().equals("Ⅱ")?"▶":"Ⅱ");
    }
    private void sendEffects(){
        getSharedPreferences("crystal_audio",MODE_PRIVATE).edit().putBoolean("surround",surround).putBoolean("speakers",speakers).putBoolean("treble",treble).apply();
        Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_EFFECTS);
        i.putExtra("surround",surround);i.putExtra("speakers",speakers);i.putExtra("treble",treble);
        try{startService(i);}catch(Exception ignored){}
    }
    @Override protected void onDestroy(){super.onDestroy();}
}
