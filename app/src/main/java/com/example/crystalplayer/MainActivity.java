package com.example.crystalplayer;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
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
import java.util.Random;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends Activity {
    private static final int REQUEST_AUDIO=41;
    private final ArrayList<Track> tracks=new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private int current=-1, themeIndex=0, repeatMode=0;
    private boolean shuffle=false, surround=false, speakers=false, treble=false;
    private TextView nowTitle, nowArtist, playButton, shuffleButton, repeatButton;
    private Button surroundButton, speakersButton, trebleButton;
    private LinearLayout root, effectsRow;
    private ListView list;
    private int white=Color.WHITE, muted=Color.rgb(166,177,204), accent=Color.rgb(70,210,255);
    private final String[] themeNames={"آبی نئونی","بنفش کریستالی","طلایی پریمیوم","طبیعت چهار فصل","فضایی","رز صورتی"};
    private final int[][] palettes={
        {0xFF050B20,0xFF071D42,0xFF102B58,0xFF31D9FF,0xFF83F3FF,0xFF10294B},
        {0xFF090516,0xFF1A0938,0xFF35105C,0xFFB76BFF,0xFFE0B4FF,0xFF291044},
        {0xFF080704,0xFF211707,0xFF49300B,0xFFFFC64D,0xFFFFE6A0,0xFF34230A},
        {0xFF061713,0xFF12352C,0xFF245A47,0xFF73E6B1,0xFFB5F5D6,0xFF183D32},
        {0xFF030817,0xFF071638,0xFF142C5B,0xFF4B9DFF,0xFFB4D8FF,0xFF10234B},
        {0xFF160611,0xFF350D2B,0xFF5B1647,0xFFFF63B5,0xFFFFB5DB,0xFF401332}
    };
    static class Track {
        Uri uri; String title,artist;
        Track(Uri u,String t,String a){uri=u;title=t;artist=a;}
    }

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        android.content.SharedPreferences p=getSharedPreferences("crystal_audio",MODE_PRIVATE);
        themeIndex=p.getInt("theme",0); if(themeIndex<0||themeIndex>=palettes.length)themeIndex=0;
        surround=p.getBoolean("surround",false);speakers=p.getBoolean("speakers",false);treble=p.getBoolean("treble",false);
        shuffle=p.getBoolean("shuffle",false);repeatMode=p.getInt("repeat_mode",0);
        applySystemColors();buildUi();refreshEffectButtons();refreshTransportButtons();
        if(hasAudioPermission())loadTracks();else requestAudioPermission();
    }
    private void applySystemColors(){
        accent=palettes[themeIndex][3];
        getWindow().setStatusBarColor(palettes[themeIndex][0]);
        getWindow().setNavigationBarColor(palettes[themeIndex][0]);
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
        if(r==REQUEST_AUDIO&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)loadTracks();
        else Toast.makeText(this,"برای نمایش آهنگ‌ها اجازه دسترسی به فایل‌های صوتی لازم است.",Toast.LENGTH_LONG).show();
    }
    private int alphaColor(int alpha,int color){return (alpha<<24)|(color&0x00FFFFFF);}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int a,int b,int radius,int stroke){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});
        d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private View gap(int w){return new View(this);}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        root=col();root.setPadding(dp(18),dp(16),dp(18),dp(24));root.setBackground(shape(palettes[themeIndex][0],palettes[themeIndex][1],0,Color.TRANSPARENT));
        scroll.addView(root);setContentView(scroll);

        LinearLayout header=row();
        TextView gem=text("◆",29,accent,true);header.addView(gem,lp(40,48));
        LinearLayout brand=col();brand.addView(text("CRYSTAL PLAYER",20,white,true));brand.addView(text("YOUR SOUND. YOUR SPACE.",9,muted,true));
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(48),1));
        TextView theme=text("✧  تم‌ها",12,accent,true);theme.setGravity(Gravity.CENTER);theme.setPadding(dp(12),dp(10),dp(12),dp(10));
        theme.setBackground(shape(palettes[themeIndex][2],palettes[themeIndex][1],24,accent));theme.setOnClickListener(v->showThemes());header.addView(theme);
        root.addView(header,lp(-1,54));

        LinearLayout hero=col();hero.setGravity(Gravity.CENTER);hero.setPadding(dp(16),dp(18),dp(16),dp(16));
        hero.setBackground(shape(palettes[themeIndex][2],palettes[themeIndex][1],24,alphaColor(110,accent)));
        TextView art=text(themeIndex==2?"♫":themeIndex==3?"❀":themeIndex==5?"✿":"◈",62,accent,true);art.setGravity(Gravity.CENTER);
        art.setBackground(shape(palettes[themeIndex][1],palettes[themeIndex][2],100,alphaColor(130,accent)));hero.addView(art,lp(142,142));
        TextView tagline=text(themeIndex==2?"GOLDEN SOUND EXPERIENCE":themeIndex==3?"NATURE SOUND EXPERIENCE":themeIndex==4?"BEYOND THE STARS":"IMMERSIVE CRYSTAL SOUND",12,white,true);
        tagline.setGravity(Gravity.CENTER);tagline.setPadding(0,dp(16),0,dp(4));hero.addView(tagline);
        TextView sub=text("صدای فراگیر • وضوح کریستالی • کنترل کامل",11,muted,false);hero.addView(sub);
        LinearLayout.LayoutParams hp=lp(-1,230);hp.topMargin=dp(12);root.addView(hero,hp);

        TextView playing=text("NOW PLAYING",11,accent,true);playing.setPadding(dp(2),dp(22),0,dp(8));root.addView(playing);
        nowTitle=text("هنوز آهنگی انتخاب نشده",17,white,true);nowTitle.setGravity(Gravity.CENTER);
        nowArtist=text("کتابخانه موسیقی شما",11,muted,false);nowArtist.setGravity(Gravity.CENTER);
        root.addView(nowTitle,lp(-1,30));root.addView(nowArtist,lp(-1,24));
        TextView progress=text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",10,accent,false);progress.setGravity(Gravity.CENTER);root.addView(progress,lp(-1,22));

        LinearLayout controls=row();controls.setGravity(Gravity.CENTER);controls.setPadding(0,dp(8),0,dp(8));
        shuffleButton=smallTransport("⤨");shuffleButton.setOnClickListener(v->{shuffle=!shuffle;savePlaybackModes();sendPlaybackModes();refreshTransportButtons();});
        Button prev=roundControl("Ⅱ◀");prev.setOnClickListener(v->playIndex(current<=0?0:current-1));
        playButton=roundControl("▶");playButton.setTextSize(25);playButton.setBackground(shape(accent,palettes[themeIndex][4],36,accent));playButton.setOnClickListener(v->togglePlayback());
        Button next=roundControl("▶Ⅱ");next.setOnClickListener(v->nextTrack());
        repeatButton=smallTransport("↻");repeatButton.setOnClickListener(v->{repeatMode=(repeatMode+1)%3;savePlaybackModes();sendPlaybackModes();refreshTransportButtons();});
        controls.addView(shuffleButton,lp(42,48));controls.addView(spaceView(8),lp(8,1));controls.addView(prev,lp(54,54));controls.addView(spaceView(8),lp(8,1));controls.addView(playButton,lp(66,62));controls.addView(spaceView(8),lp(8,1));controls.addView(next,lp(54,54));controls.addView(spaceView(8),lp(8,1));controls.addView(repeatButton,lp(42,48));root.addView(controls,lp(-1,70));

        TextView fx=text("PRO AUDIO ENHANCEMENTS",11,accent,true);fx.setPadding(dp(2),dp(18),0,dp(9));root.addView(fx);
        effectsRow=row();surroundButton=effectButton("3D SURROUND","فراگیر",0);speakersButton=effectButton("3D SPEAKERS","فضایی",1);trebleButton=effectButton("TREBLE BOOST","صدای زیر",2);
        effectsRow.addView(surroundButton,new LinearLayout.LayoutParams(0,dp(76),1));effectsRow.addView(spaceView(7),lp(7,1));effectsRow.addView(speakersButton,new LinearLayout.LayoutParams(0,dp(76),1));effectsRow.addView(spaceView(7),lp(7,1));effectsRow.addView(trebleButton,new LinearLayout.LayoutParams(0,dp(76),1));root.addView(effectsRow,lp(-1,76));

        TextView library=text("کتابخانه موسیقی",17,white,true);library.setPadding(dp(2),dp(22),0,dp(10));root.addView(library);
        list=new ListView(this);list.setDivider(new android.graphics.drawable.ColorDrawable(alphaColor(45,accent)));list.setDividerHeight(dp(1));list.setBackground(shape(palettes[themeIndex][1],palettes[themeIndex][0],18,alphaColor(80,accent)));list.setPadding(dp(8),dp(5),dp(8),dp(5));list.setClipToOutline(true);
        adapter=new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,new ArrayList<String>()){
            @Override public View getView(int pos,View cv,ViewGroup parent){
                TextView t=(TextView)super.getView(pos,cv,parent);t.setTextColor(white);t.setTextSize(13);t.setPadding(dp(14),dp(14),dp(14),dp(14));t.setSingleLine(true);return t;
            }
        };
        list.setAdapter(adapter);list.setOnItemClickListener((a,v,pos,id)->playIndex(pos));root.addView(list,lp(-1,320));
        TextView footer=text("CRYSTAL PLAYER  •  PURE SOUND EXPERIENCE",9,muted,true);footer.setGravity(Gravity.CENTER);footer.setPadding(0,dp(20),0,0);root.addView(footer);
    }
    private View spaceView(int w){return new View(this);}
    private Button roundControl(String s){Button b=new Button(this);b.setText(s);b.setTextColor(white);b.setTextSize(15);b.setAllCaps(false);b.setPadding(0,0,0,0);b.setBackground(shape(palettes[themeIndex][2],palettes[themeIndex][1],40,alphaColor(100,accent)));return b;}
    private TextView smallTransport(String s){TextView b=text(s,21,muted,true);b.setGravity(Gravity.CENTER);b.setBackground(shape(palettes[themeIndex][2],palettes[themeIndex][1],30,alphaColor(75,accent)));return b;}
    private Button effectButton(String title,String subtitle,int type){
        Button b=new Button(this);b.setAllCaps(false);b.setText(title+"\n"+subtitle);b.setTextSize(10);b.setTextColor(muted);b.setPadding(dp(2),dp(4),dp(2),dp(4));b.setBackground(shape(palettes[themeIndex][2],palettes[themeIndex][1],16,alphaColor(75,accent)));
        b.setOnClickListener(v->{if(type==0)surround=!surround;else if(type==1)speakers=!speakers;else treble=!treble;sendEffects();refreshEffectButtons();});return b;
    }
    private void refreshEffectButtons(){
        if(surroundButton==null)return;
        setEffect(surroundButton,"3D SURROUND",surround);setEffect(speakersButton,"3D SPEAKERS",speakers);setEffect(trebleButton,"TREBLE BOOST",treble);
    }
    private void setEffect(Button b,String name,boolean on){b.setText(name+"\n"+(on?"روشن":"خاموش"));b.setTextColor(on?accent:muted);b.setBackground(shape(on?palettes[themeIndex][2]:palettes[themeIndex][1],palettes[themeIndex][0],16,on?accent:alphaColor(75,accent)));}
    private void refreshTransportButtons(){
        if(shuffleButton==null)return;
        shuffleButton.setTextColor(shuffle?accent:muted);shuffleButton.setBackground(shape(shuffle?palettes[themeIndex][2]:palettes[themeIndex][1],palettes[themeIndex][0],30,shuffle?accent:alphaColor(75,accent)));
        repeatButton.setText(repeatMode==2?"↻¹":"↻");repeatButton.setTextColor(repeatMode>0?accent:muted);repeatButton.setBackground(shape(repeatMode>0?palettes[themeIndex][2]:palettes[themeIndex][1],palettes[themeIndex][0],30,repeatMode>0?accent:alphaColor(75,accent)));
    }
    private void showThemes(){
        new AlertDialog.Builder(this).setTitle("انتخاب تم Crystal Player").setSingleChoiceItems(themeNames,themeIndex,(d,which)->{themeIndex=which;getSharedPreferences("crystal_audio",MODE_PRIVATE).edit().putInt("theme",themeIndex).apply();d.dismiss();applySystemColors();buildUi();if(adapter!=null){loadTracks();}refreshEffectButtons();refreshTransportButtons();}).setNegativeButton("بستن",null).show();
    }
    private void savePlaybackModes(){getSharedPreferences("crystal_audio",MODE_PRIVATE).edit().putBoolean("shuffle",shuffle).putInt("repeat_mode",repeatMode).apply();}
    private void sendPlaybackModes(){Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_MODES);i.putExtra("shuffle",shuffle);i.putExtra("repeat_mode",repeatMode);try{startService(i);}catch(Exception ignored){}}
    private void sendEffects(){
        getSharedPreferences("crystal_audio",MODE_PRIVATE).edit().putBoolean("surround",surround).putBoolean("speakers",speakers).putBoolean("treble",treble).apply();
        Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_EFFECTS);i.putExtra("surround",surround);i.putExtra("speakers",speakers);i.putExtra("treble",treble);try{startService(i);}catch(Exception ignored){}
    }
    private void loadTracks(){
        tracks.clear();Uri collection=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST};
        try(Cursor c=getContentResolver().query(collection,projection,MediaStore.Audio.Media.IS_MUSIC+"!=0",null,MediaStore.Audio.Media.DATE_ADDED+" DESC")){
            if(c!=null)while(c.moveToNext()){long id=c.getLong(0);String title=c.getString(1),artist=c.getString(2);tracks.add(new Track(ContentUris.withAppendedId(collection,id),title==null?"Unknown":title,artist==null?"":artist));}
        }catch(Exception e){Toast.makeText(this,"خواندن فایل‌های موسیقی ممکن نشد.",Toast.LENGTH_SHORT).show();}
        adapter.clear();for(Track t:tracks)adapter.add("♫   "+t.title+(t.artist.isEmpty()?"":"   ·   "+t.artist));adapter.notifyDataSetChanged();
        if(tracks.isEmpty()){nowTitle.setText("آهنگی در حافظه پیدا نشد");nowArtist.setText("فایل‌های موسیقی دستگاه");}
    }
    private void playIndex(int index){
        if(index<0||index>=tracks.size())return;current=index;
        ArrayList<Uri> uris=new ArrayList<>();ArrayList<String> names=new ArrayList<>();for(Track t:tracks){uris.add(t.uri);names.add(t.title);}
        Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_PLAY);i.putParcelableArrayListExtra("playlist_uris",uris);i.putStringArrayListExtra("playlist_titles",names);
        i.putExtra("playlist_index",index);i.putExtra("surround",surround);i.putExtra("speakers",speakers);i.putExtra("treble",treble);i.putExtra("shuffle",shuffle);i.putExtra("repeat_mode",repeatMode);
        ContextCompat.startForegroundService(this,i);nowTitle.setText(tracks.get(index).title);nowArtist.setText(tracks.get(index).artist);playButton.setText("Ⅱ");
    }
    private void nextTrack(){if(tracks.isEmpty())return;if(shuffle){int n=tracks.size()==1?current:new Random().nextInt(tracks.size());while(tracks.size()>1&&n==current)n=new Random().nextInt(tracks.size());playIndex(n);}else playIndex(current<0?0:(current+1)%tracks.size());}
    private void togglePlayback(){if(current<0){if(!tracks.isEmpty())playIndex(0);return;}Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_TOGGLE);startService(i);playButton.setText(playButton.getText().toString().equals("Ⅱ")?"▶":"Ⅱ");}
}
