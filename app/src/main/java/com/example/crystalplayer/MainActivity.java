package com.example.crystalplayer;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    static final int REQ=41;
    static final String PREF="crystal_audio";
    final ArrayList<Track> tracks=new ArrayList<>(), favorites=new ArrayList<>();
    final ArrayList<Integer> favoriteIds=new ArrayList<>();
    final String[] themeNames={"آبی نئونی","بنفش کریستالی","طلایی پریمیوم","طبیعت چهار فصل","فضایی","رز صورتی"};
    final int[][] palette={
        {0xFF030916,0xFF071A37,0xFF123B70,0xFF12CFFF,0xFF9AF4FF,0xFF06254B},
        {0xFF080312,0xFF1A0735,0xFF37106B,0xFFB65CFF,0xFFE2B5FF,0xFF27094D},
        {0xFF080704,0xFF1C1508,0xFF45300C,0xFFFFC94F,0xFFFFE6A0,0xFF332308},
        {0xFF061712,0xFF10372B,0xFF28644A,0xFF70E6B1,0xFFC1F7D9,0xFF174334},
        {0xFF020714,0xFF061735,0xFF102E63,0xFF42A5FF,0xFFB8E3FF,0xFF0B2654},
        {0xFF140510,0xFF320B29,0xFF5C1648,0xFFFF55B3,0xFFFFB8DF,0xFF3D1030}
    };
    int theme=0, current=-1, repeat=0, screen=0, accent, bg, panel, glow;
    boolean shuffle=false, playing=false, surround=false, speakers=false, treble=false;
    LinearLayout shell, content, nav;
    TextView title, artist, timeNow, timeEnd, play, shuffleBtn, repeatBtn;
    SeekBar seek;
    ImageView cover;
    TextView[] effectButtons=new TextView[3];
    Handler handler=new Handler();
    final ExecutorService io=Executors.newSingleThreadExecutor();
    final HashMap<Long,Drawable> artCache=new HashMap<>();
    final HashSet<Long> artLoading=new HashSet<>();
    int progress=0;
    static class Track {
        long id,album,duration; Uri uri; String title,artist;
        Track(long i,long al,long du,Uri u,String t,String ar){id=i;album=al;duration=du;uri=u;title=t;artist=ar;}
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        android.content.SharedPreferences p=getSharedPreferences(PREF,0);
        theme=p.getInt("theme",0);if(theme<0||theme>5)theme=0;
        shuffle=p.getBoolean("shuffle",false);repeat=p.getInt("repeat_mode",0);
        surround=p.getBoolean("surround",false);speakers=p.getBoolean("speakers",false);treble=p.getBoolean("treble",false);
        for(int id:p.getString("favorites","").isEmpty()?new int[0]:parseIds(p.getString("favorites","")))favoriteIds.add(id);
        colors();buildShell();
        if(hasPermission())loadTracks();else ActivityCompat.requestPermissions(this,new String[]{Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_AUDIO:Manifest.permission.READ_EXTERNAL_STORAGE},REQ);
    }
    int[] parseIds(String s){String[] a=s.split(",");int[] r=new int[a.length];for(int i=0;i<a.length;i++)try{r[i]=Integer.parseInt(a[i]);}catch(Exception e){r[i]=-1;}return r;}
    boolean hasPermission(){return ContextCompat.checkSelfPermission(this,Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_AUDIO:Manifest.permission.READ_EXTERNAL_STORAGE)==PackageManager.PERMISSION_GRANTED;}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ&&g.length>0&&g[0]==0)loadTracks();}
    void colors(){accent=palette[theme][3];bg=palette[theme][0];panel=palette[theme][1];glow=palette[theme][4];getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);getWindow().getDecorView().setSystemUiVisibility(0);}
    int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    GradientDrawable rounded(int c1,int c2,int radius,int stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c1,c2});d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
    TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    void buildShell(){
        shell=vertical();shell.setBackgroundColor(bg);setContentView(shell);
        content=vertical();ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.addView(content);
        shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=horizontal();nav.setPadding(dp(6),dp(8),dp(6),dp(7));nav.setBackground(rounded(panel,bg,20,alpha(accent,95)));
        shell.addView(nav,lp(-1,66));showScreen(1);
    }
    int alpha(int c,int a){return (a<<24)|(c&0xffffff);}
    void header(){
        LinearLayout h=horizontal();h.setPadding(dp(4),dp(8),dp(4),dp(14));
        TextView gem=label("◆",29,accent,true);h.addView(gem,lp(42,44));
        LinearLayout brand=vertical();brand.addView(label("Crystal Player",21,glow,true));brand.addView(label("YOUR SOUND. YOUR SPACE.",9,0xFFB9C8DC,true));
        h.addView(brand,new LinearLayout.LayoutParams(0,dp(45),1));
        TextView settings=label("⚙",26,glow,true);settings.setGravity(Gravity.CENTER);settings.setOnClickListener(v->showScreen(3));h.addView(settings,lp(42,44));content.addView(h);
    }
    void showScreen(int which){
        screen=which;content.removeAllViews();nav.removeAllViews();
        String[] names={"کتابخانه","در حال پخش","علاقه‌مندی","تنظیمات"};String[] icons={"▤","♫","♡","⚙"};
        for(int i=0;i<4;i++){final int ix=i;LinearLayout item=vertical();item.setGravity(Gravity.CENTER);TextView ic=label(icons[i],21,i==which?accent:0xFF9AA9C1,true);ic.setGravity(Gravity.CENTER);TextView tx=label(names[i],10,i==which?glow:0xFF9AA9C1,i==which);tx.setGravity(Gravity.CENTER);item.addView(ic);item.addView(tx);item.setOnClickListener(v->showScreen(ix));nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));}
        header();
        if(which==1)buildPlayerPage();
        else if(which==0)buildLibraryPage(false);
        else if(which==2)buildLibraryPage(true);
        else buildSettingsPage();
    }
    void section(String s){TextView t=label(s,13,accent,true);t.setPadding(dp(3),dp(18),0,dp(9));content.addView(t);}
    void buildPlayerPage(){
        FrameLayout hero=new FrameLayout(this);int heroStart=theme==5?0xFF3E0B32:palette[theme][1];int heroMid=theme==5?0xFF74164F:palette[theme][2];int heroEnd=theme==5?0xFF4B103D:palette[theme][1];GradientDrawable heroBg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{heroStart,heroMid,heroEnd});heroBg.setCornerRadius(dp(25));heroBg.setStroke(dp(1),alpha(accent,190));hero.setBackground(heroBg);hero.setClipToOutline(true);
        ArtView art=new ArtView(this,theme);hero.addView(art,new FrameLayout.LayoutParams(-1,-1));
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setBackground(rounded(bg,bg,100,alpha(glow,180)));cover.setImageDrawable(current>=0&&current<tracks.size()?getAlbumArt(tracks.get(current).album):rounded(palette[theme][2],panel,100,alpha(accent,180)));if(current>=0&&current<tracks.size()){cover.setTag(tracks.get(current).album);loadAlbumArt(tracks.get(current).album,cover);}FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(160),dp(160),Gravity.TOP|Gravity.CENTER_HORIZONTAL);cp.topMargin=dp(28);cover.setElevation(dp(8));hero.addView(cover,cp);
        LinearLayout info=vertical();info.setGravity(Gravity.CENTER);TextView tagline=label("IMMERSIVE CRYSTAL SOUND",11,glow,true);tagline.setGravity(Gravity.CENTER);TextView sub=label("صدای فراگیر • وضوح کریستالی",10,0xFFB8C6D9,false);sub.setGravity(Gravity.CENTER);
        info.addView(tagline);info.addView(sub);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(-1,dp(44),Gravity.BOTTOM);ip.bottomMargin=dp(7);hero.addView(info,ip);
        LinearLayout.LayoutParams hp=lp(-1,252);hp.topMargin=dp(5);content.addView(hero,hp);
        section("NOW PLAYING");
        title=label(current>=0&&current<tracks.size()?tracks.get(current).title:"هنوز آهنگی انتخاب نشده",18,Color.WHITE,true);title.setGravity(Gravity.CENTER);content.addView(title,lp(-1,34));
        artist=label(current>=0&&current<tracks.size()?tracks.get(current).artist:"کتابخانه موسیقی شما",12,0xFFB5C2D7,false);artist.setGravity(Gravity.CENTER);content.addView(artist,lp(-1,25));
        LinearLayout times=horizontal();timeNow=label("00:00",10,glow,false);timeEnd=label(current>=0&&current<tracks.size()?duration(tracks.get(current).duration):"00:00",10,glow,false);times.addView(timeNow);times.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));times.addView(timeEnd);content.addView(times);
        seek=new SeekBar(this);seek.setMax(current>=0&&current<tracks.size()?(int)Math.max(1,tracks.get(current).duration/1000):100);seek.setProgress(progress);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));seek.setThumbTintList(android.content.res.ColorStateList.valueOf(glow));seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){Intent i=new Intent(MainActivity.this,MusicPlayerService.class);i.setAction("crystal.SEEK");i.putExtra("position",s.getProgress()*1000);startService(i);}public void onProgressChanged(SeekBar s,int p,boolean u){if(u)timeNow.setText(duration(p*1000L));}});content.addView(seek,lp(-1,28));
        LinearLayout controls=horizontal();controls.setGravity(Gravity.CENTER);controls.setPadding(0,dp(6),0,dp(13));
        shuffleBtn=control("⤨",shuffle,48);shuffleBtn.setOnClickListener(v->{shuffle=!shuffle;saveModes();sendModes();refreshModeButtons();});
        TextView prev=control("◀▮",false,52);prev.setOnClickListener(v->command(MusicPlayerService.ACTION_PREVIOUS));
        play=control(playing?"Ⅱ":"▶",true,66);play.setTextSize(25);play.setOnClickListener(v->{if(current<0){if(!tracks.isEmpty())playTrack(0);return;}command(MusicPlayerService.ACTION_TOGGLE);playing=!playing;play.setText(playing?"Ⅱ":"▶");});
        TextView next=control("▮▶",false,52);next.setOnClickListener(v->command(MusicPlayerService.ACTION_NEXT));
        repeatBtn=control(repeat==2?"↻¹":"↻",repeat>0,48);repeatBtn.setOnClickListener(v->{repeat=(repeat+1)%3;saveModes();sendModes();refreshModeButtons();});
        controls.addView(shuffleBtn,lp(48,50));spacer(5,controls);controls.addView(prev,lp(52,52));spacer(5,controls);controls.addView(play,lp(66,66));spacer(5,controls);controls.addView(next,lp(52,52));spacer(5,controls);controls.addView(repeatBtn,lp(48,50));content.addView(controls);
        section("PRO AUDIO ENHANCEMENTS");
        LinearLayout fx=horizontal();String[] fxn={"3D SURROUND","3D SPEAKERS","TREBLE BOOST"};boolean[] states={surround,speakers,treble};String[] fxi={"◉","◖))","▥"};
        for(int i=0;i<3;i++){final int n=i;LinearLayout card=vertical();card.setGravity(Gravity.CENTER);card.setBackground(rounded(panel,bg,16,alpha(accent,100)));TextView ic=label(fxi[i],23,states[i]?glow:accent,true);ic.setGravity(Gravity.CENTER);TextView tx=label(fxn[i],9,Color.WHITE,true);tx.setGravity(Gravity.CENTER);TextView st=label(states[i]?"روشن":"خاموش",9,0xFFB5C2D7,false);st.setGravity(Gravity.CENTER);card.addView(ic);card.addView(tx);card.addView(st);card.setOnClickListener(v->{if(n==0)surround=!surround;else if(n==1)speakers=!speakers;else treble=!treble;saveEffects();sendEffects();showScreen(1);});fx.addView(card,new LinearLayout.LayoutParams(0,dp(76),1));if(i<2)spacer(7,fx);}content.addView(fx);
        LinearLayout shortcuts=horizontal();String[] quick={"♡\nعلاقه‌مندی","☷\nفهرست پخش","↗\nاشتراک‌گذاری","•••\nبیشتر"};for(int i=0;i<4;i++){final int n=i;TextView q=label(quick[i],11,glow,true);q.setGravity(Gravity.CENTER);q.setBackground(rounded(panel,bg,13,alpha(accent,65)));q.setOnClickListener(v->{if(n==0)showScreen(2);else if(n==1)showScreen(0);else if(n==2)shareCurrent();else showScreen(3);});LinearLayout.LayoutParams qlp=new LinearLayout.LayoutParams(0,dp(54),1);if(i>0)qlp.leftMargin=dp(5);shortcuts.addView(q,qlp);}LinearLayout.LayoutParams slp=lp(-1,54);slp.topMargin=dp(12);content.addView(shortcuts,slp);
        section("UP NEXT");buildTrackRows(tracks.subList(0,Math.min(5,tracks.size())));
        handler.removeCallbacks(tick);handler.post(tick);
    }
    void spacer(int w,LinearLayout row){View v=new View(this);row.addView(v,lp(w,1));}
    TextView control(String s,boolean active,int size){TextView t=label(s,size==66?27:21,active?glow:Color.WHITE,true);t.setGravity(Gravity.CENTER);t.setBackground(rounded(active?accent:panel,bg,50,active?glow:alpha(accent,150)));return t;}
    void refreshModeButtons(){if(shuffleBtn!=null){shuffleBtn.setTextColor(shuffle?glow:Color.WHITE);shuffleBtn.setBackground(rounded(shuffle?accent:panel,bg,50,alpha(glow,180)));}if(repeatBtn!=null){repeatBtn.setText(repeat==2?"↻¹":"↻");repeatBtn.setTextColor(repeat>0?glow:Color.WHITE);repeatBtn.setBackground(rounded(repeat>0?accent:panel,bg,50,alpha(glow,180)));}}
    Runnable tick=new Runnable(){public void run(){if(screen==1&&current>=0&&current<tracks.size()&&playing){int max=seek==null?Integer.MAX_VALUE:seek.getMax();if(progress<max)progress++;if(seek!=null)seek.setProgress(Math.min(progress,max));if(timeNow!=null)timeNow.setText(duration(progress*1000L));}handler.postDelayed(this,1000);}};
    void buildLibraryPage(boolean onlyFavorites){
        TextView h=label(onlyFavorites?"علاقه‌مندی‌های من":"کتابخانه موسیقی",22,Color.WHITE,true);h.setPadding(0,dp(12),0,dp(8));content.addView(h);
        TextView count=label((onlyFavorites?favorites.size():tracks.size())+" آهنگ",11,accent,false);content.addView(count);
        ScrollView sc=new ScrollView(this);LinearLayout rows=vertical();rows.setPadding(0,dp(10),0,dp(18));ArrayList<Track> data=onlyFavorites?favorites:tracks;buildTrackRows(data,rows);sc.addView(rows);content.addView(sc,lp(-1,-2));
    }
    void buildTrackRows(List<Track> data){LinearLayout rows=vertical();buildTrackRows(data,rows);content.addView(rows);}
    void buildTrackRows(List<Track> data,LinearLayout rows){
        for(Track t:data){LinearLayout r=horizontal();r.setPadding(dp(10),dp(8),dp(8),dp(8));r.setBackground(rounded(alpha(panel,220),bg,13,alpha(accent,45)));
            ImageView thumb=new ImageView(this);thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);thumb.setTag(t.album);thumb.setImageDrawable(getAlbumArt(t.album));thumb.setBackground(rounded(panel,palette[theme][2],9,alpha(accent,100)));loadAlbumArt(t.album,thumb);r.addView(thumb,lp(48,48));
            LinearLayout meta=vertical();meta.setPadding(dp(10),0,dp(4),0);TextView n=label(t.title,12,Color.WHITE,true);TextView ar=label(t.artist,10,0xFFABB8CB,false);n.setSingleLine(true);ar.setSingleLine(true);meta.addView(n);meta.addView(ar);r.addView(meta,new LinearLayout.LayoutParams(0,dp(48),1));
            TextView fav=label(isFav(t)?"♥":"♡",22,isFav(t)?accent:0xFFCAD4E4,true);fav.setGravity(Gravity.CENTER);fav.setOnClickListener(v->{toggleFav(t);fav.setText(isFav(t)?"♥":"♡");fav.setTextColor(isFav(t)?accent:Color.WHITE);});r.addView(fav,lp(38,48));
            TextView share=label("↗",19,glow,true);share.setGravity(Gravity.CENTER);share.setOnClickListener(v->shareTrack(t));r.addView(share,lp(34,48));
            r.setOnClickListener(v->{int ix=tracks.indexOf(t);if(ix>=0)playTrack(ix);});LinearLayout.LayoutParams rp=lp(-1,66);rp.bottomMargin=dp(7);rows.addView(r,rp);
        }
    }
    boolean isFav(Track t){return favoriteIds.contains((int)t.id);}
    void toggleFav(Track t){if(isFav(t))favoriteIds.remove((Integer)(int)t.id);else favoriteIds.add((int)t.id);favorites.clear();for(Track item:tracks)if(isFav(item))favorites.add(item);StringBuilder s=new StringBuilder();for(int id:favoriteIds){if(s.length()>0)s.append(",");s.append(id);}getSharedPreferences(PREF,0).edit().putString("favorites",s.toString()).apply();}
    void buildSettingsPage(){
        TextView h=label("تنظیمات",22,Color.WHITE,true);h.setPadding(0,dp(12),0,dp(16));content.addView(h);
        settingRow("انتخاب ظاهر برنامه","۶ تم تصویری اختصاصی",()->showThemeDialog());
        settingRow("3D Surround",surround?"روشن":"خاموش",()->{surround=!surround;saveEffects();showScreen(3);});
        settingRow("3D Speakers",speakers?"روشن":"خاموش",()->{speakers=!speakers;saveEffects();showScreen(3);});
        settingRow("Treble Boost",treble?"روشن":"خاموش",()->{treble=!treble;saveEffects();showScreen(3);});
        settingRow("حالت تصادفی",shuffle?"روشن":"خاموش",()->{shuffle=!shuffle;saveModes();showScreen(3);});
        settingRow("تکرار",repeat==0?"خاموش":repeat==1?"تکرار فهرست":"تکرار آهنگ",()->{repeat=(repeat+1)%3;saveModes();showScreen(3);});
        settingRow("درباره Crystal Player","YOUR SOUND. YOUR SPACE.",()->new AlertDialog.Builder(this).setMessage("Crystal Player • Music experience").setPositiveButton("باشه",null).show());
    }
    void settingRow(String a,String b,Runnable action){LinearLayout r=horizontal();r.setPadding(dp(14),dp(13),dp(14),dp(13));r.setBackground(rounded(panel,bg,15,alpha(accent,75)));LinearLayout c=vertical();c.addView(label(a,14,Color.WHITE,true));c.addView(label(b,10,0xFFABB8CB,false));r.addView(c,new LinearLayout.LayoutParams(0,-2,1));r.addView(label("›",24,accent,true));r.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=lp(-1,65);p.bottomMargin=dp(8);content.addView(r,p);}
    void showThemeDialog(){new AlertDialog.Builder(this).setTitle("انتخاب تم").setSingleChoiceItems(themeNames,theme,(d,w)->{theme=w;getSharedPreferences(PREF,0).edit().putInt("theme",theme).apply();d.dismiss();colors();showScreen(screen);}).setNegativeButton("بستن",null).show();}
    void loadTracks(){
        io.execute(()->{
            ArrayList<Track> found=new ArrayList<>();
            String[] p={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.ALBUM_ID,MediaStore.Audio.Media.DURATION,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST};
            try(Cursor cur=getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,p,MediaStore.Audio.Media.IS_MUSIC+"!=0",null,MediaStore.Audio.Media.DATE_ADDED+" DESC")){
                if(cur!=null)while(cur.moveToNext()){long id=cur.getLong(0),al=cur.getLong(1),du=cur.getLong(2);String name=cur.getString(3),ar=cur.getString(4);found.add(new Track(id,al,du,ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,id),name==null?"Unknown":name,ar==null?"Unknown artist":ar));}
            }catch(Exception ignored){}
            handler.post(()->{tracks.clear();tracks.addAll(found);favorites.clear();for(Track t:tracks)if(isFav(t))favorites.add(t);if(!isFinishing()&&(screen==0||screen==2))showScreen(screen);});
        });
    }
    Drawable getAlbumArt(long album){Drawable d=artCache.get(album);return d!=null?d:rounded(palette[theme][2],panel,12,alpha(accent,120));}
    void loadAlbumArt(long album,ImageView target){
        if(artCache.containsKey(album)){target.setImageDrawable(artCache.get(album));return;}
        if(!artLoading.add(album))return;
        io.execute(()->{Drawable d=null;try{Uri u=ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"),album);try(InputStream in=getContentResolver().openInputStream(u)){if(in!=null)d=Drawable.createFromStream(in,null);}}catch(Exception ignored){}
            Drawable result=d;handler.post(()->{artLoading.remove(album);if(result!=null)artCache.put(album,result);Object tag=target.getTag();if(tag instanceof Long&&((Long)tag).longValue()==album&&result!=null)target.setImageDrawable(result);});
        });
    }
    void playTrack(int i){if(i<0||i>=tracks.size())return;current=i;progress=0;playing=true;ArrayList<Uri> uris=new ArrayList<>(tracks.size());ArrayList<String> names=new ArrayList<>(tracks.size());for(Track t:tracks){uris.add(t.uri);names.add(t.title);}MusicPlayerService.setPendingPlaylist(uris,names);Intent in=new Intent(this,MusicPlayerService.class);in.setAction(MusicPlayerService.ACTION_PLAY);in.putExtra("playlist_index",i);in.putExtra("surround",surround);in.putExtra("speakers",speakers);in.putExtra("treble",treble);in.putExtra("shuffle",shuffle);in.putExtra("repeat_mode",repeat);ContextCompat.startForegroundService(this,in);showScreen(1);}
    void command(String action){Intent i=new Intent(this,MusicPlayerService.class);i.setAction(action);startService(i);}
    void saveModes(){getSharedPreferences(PREF,0).edit().putBoolean("shuffle",shuffle).putInt("repeat_mode",repeat).apply();}
    void sendModes(){Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_MODES);i.putExtra("shuffle",shuffle);i.putExtra("repeat_mode",repeat);try{startService(i);}catch(Exception e){}}
    void saveEffects(){getSharedPreferences(PREF,0).edit().putBoolean("surround",surround).putBoolean("speakers",speakers).putBoolean("treble",treble).apply();sendEffects();}
    void sendEffects(){Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_EFFECTS);i.putExtra("surround",surround);i.putExtra("speakers",speakers);i.putExtra("treble",treble);try{startService(i);}catch(Exception e){}}
    void shareTrack(Track t){Intent i=new Intent(Intent.ACTION_SEND);i.setType("audio/*");i.putExtra(Intent.EXTRA_STREAM,t.uri);i.putExtra(Intent.EXTRA_TEXT,t.title+" - "+t.artist);startActivity(Intent.createChooser(i,"اشتراک‌گذاری آهنگ"));}
    void shareCurrent(){if(current>=0&&current<tracks.size())shareTrack(tracks.get(current));}
    String duration(long ms){long s=Math.max(0,ms/1000);return String.format(java.util.Locale.US,"%02d:%02d",s/60,s%60);}
    @Override protected void onDestroy(){handler.removeCallbacks(tick);io.shutdown();super.onDestroy();}
    class ArtView extends View{
        Paint p=new Paint(3);int style;
        ArtView(Context c,int s){super(c);style=s;}
        void color(int value){p.setColor(value);p.setShader(null);}
        protected void onDraw(Canvas c){
            super.onDraw(c);
            float w=getWidth(),h=getHeight(),cx=w/2,cy=h*.43f;
            int a=accent,l=glow;
            RadialGradient halo=new RadialGradient(cx,cy,w*.72f,new int[]{alpha(l,115),alpha(a,48),Color.TRANSPARENT},null,Shader.TileMode.CLAMP);
            p.setShader(halo);c.drawRect(0,0,w,h,p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
            if(style==0){
                for(int k=0;k<7;k++){p.setStrokeWidth(dp(1.2f+k*.16f));p.setColor(alpha(k%2==0?l:a,100-k*8));Path wave=new Path();for(int x=0;x<=w;x+=dp(5)){float y=(float)(h*.69+Math.sin(x*.018+k*.72)*dp(12+k*3)+Math.sin(x*.039+k)*dp(5));if(x==0)wave.moveTo(x,y);else wave.lineTo(x,y);}c.drawPath(wave,p);}
                p.setStyle(Paint.Style.FILL);for(int i=0;i<58;i++){float x=(i*73%Math.max(1,(int)w)),y=(i*47%Math.max(1,(int)(h*.8f)));p.setColor(alpha(l,70+(i*19)%150));c.drawCircle(x,y,dp(1+(i%3)*.45f),p);}
            }else if(style==1){
                p.setStrokeWidth(dp(1.4f));for(int i=0;i<9;i++){float r=dp(18+i*13);p.setColor(alpha(i%2==0?l:a,150-i*9));c.drawCircle(cx,cy,r,p);}
                p.setStyle(Paint.Style.FILL);for(int i=0;i<18;i++){float x=cx+(float)Math.cos(i*2.4)*dp(28+i%4*22),y=cy+(float)Math.sin(i*2.4)*dp(22+i%5*15);p.setColor(alpha(l,110));c.drawCircle(x,y,dp(2+i%3),p);}
            }else if(style==2){
                for(int i=0;i<9;i++){p.setStrokeWidth(dp(2));p.setColor(alpha(i%2==0?l:a,150-i*10));RectF r=new RectF(cx-w*.48f+i*dp(8),cy-h*.13f-i*dp(7),cx+w*.48f-i*dp(8),cy+h*.13f+i*dp(7));c.drawOval(r,p);}
                p.setStyle(Paint.Style.FILL);for(int i=0;i<70;i++){float x=(i*97%Math.max(1,(int)w)),y=(i*61%Math.max(1,(int)h));p.setColor(alpha(l,35+(i*13)%130));c.drawCircle(x,y,dp(1+(i%3)),p);}
            }else if(style==3){
                p.setStyle(Paint.Style.FILL);p.setColor(alpha(a,105));Path hill=new Path();hill.moveTo(0,h*.78f);hill.cubicTo(w*.2f,h*.34f,w*.34f,h*.85f,w*.52f,h*.58f);hill.cubicTo(w*.7f,h*.28f,w*.82f,h*.62f,w,h*.4f);hill.lineTo(w,h);hill.lineTo(0,h);hill.close();c.drawPath(hill,p);
                p.setColor(alpha(l,75));Path river=new Path();river.moveTo(w*.43f,h);river.cubicTo(w*.58f,h*.83f,w*.38f,h*.75f,w*.58f,h*.56f);river.cubicTo(w*.7f,h*.42f,w*.67f,h*.35f,w*.72f,h*.25f);river.cubicTo(w*.55f,h*.56f,w*.62f,h*.7f,w*.49f,h);river.close();c.drawPath(river,p);
                p.setStrokeWidth(dp(2));p.setStyle(Paint.Style.STROKE);for(int i=0;i<8;i++){float x=w*(.08f+i*.12f);p.setColor(alpha(l,90));c.drawLine(x,h*.25f,x+dp(8),h*.12f,p);}
            }else if(style==4){
                p.setStyle(Paint.Style.FILL);Random r=new Random(19);for(int i=0;i<110;i++){float x=r.nextFloat()*w,y=r.nextFloat()*h*.9f;p.setColor(alpha(i%4==0?l:a,65+r.nextInt(160)));c.drawCircle(x,y,dp(.8f+r.nextFloat()*1.8f),p);}
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1.5f));for(int i=0;i<5;i++){p.setColor(alpha(l,115-i*12));c.drawOval(new RectF(cx-w*.42f+i*dp(9),cy-h*.16f-i*dp(7),cx+w*.42f-i*dp(9),cy+h*.16f+i*dp(7)),p);}
            }else{
                p.setStyle(Paint.Style.STROKE);for(int i=0;i<6;i++){p.setStrokeWidth(dp(2));p.setColor(alpha(i%2==0?l:a,145-i*13));Path petal=new Path();petal.moveTo(cx,cy);petal.cubicTo(cx-dp(56+i*5),cy-dp(52+i*7),cx-dp(12),cy-dp(92+i*8),cx,cy);petal.cubicTo(cx+dp(12),cy-dp(92+i*8),cx+dp(56+i*5),cy-dp(52+i*7),cx,cy);c.save();c.rotate(i*60,cx,cy);c.drawPath(petal,p);c.restore();}
                p.setStyle(Paint.Style.FILL);p.setColor(alpha(l,130));c.drawCircle(cx,cy,dp(8),p);
                p.setColor(alpha(a,90));for(int i=0;i<42;i++){float x=(i*83%Math.max(1,(int)w)),y=(i*59%Math.max(1,(int)h));c.drawCircle(x,y,dp(1+i%2),p);}
            }
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1.2f));p.setColor(alpha(l,170));c.drawCircle(cx,cy,Math.min(w,h)*.36f,p);p.setColor(alpha(a,110));c.drawCircle(cx,cy,Math.min(w,h)*.40f,p);
            p.setStyle(Paint.Style.FILL);
        }
    }
}
