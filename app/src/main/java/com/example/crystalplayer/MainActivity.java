package com.example.crystalplayer;

import android.Manifest;\nimport android.media.audiofx.Visualizer;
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
    int progress=0;\n    SpectrumView spectrum; Visualizer audioVisualizer; int visualizerSession=-1; boolean errorShown=false; static final int REQ_VISUALIZER=77;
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
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ&&g.length>0&&g[0]==0)loadTracks();\n        if(r==REQ_VISUALIZER&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVisualizerIfNeeded();}
    void colors(){accent=palette[theme][3];bg=palette[theme][0];panel=palette[theme][1];glow=palette[theme][4];getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);getWindow().getDecorView().setSystemUiVisibility(0);}
    int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    GradientDrawable rounded(int c1,int c2,int radius,int stroke){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c1,c2});d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
    TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}

    TextView iconView(String name,int size,boolean active){return new ProIcon(this,name,size,active);}
    class ProIcon extends TextView{
        String name; int iconSize; boolean active; Paint q=new Paint(Paint.ANTI_ALIAS_FLAG);
        ProIcon(Context c,String n,int z,boolean on){super(c);name=n;iconSize=z;active=on;setGravity(Gravity.CENTER);setTextColor(Color.TRANSPARENT);setBackgroundColor(Color.TRANSPARENT);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void setIconName(String n){name=n;invalidate();} void setActive(boolean on){active=on;invalidate();}
        void ring(Canvas c,float x,float y,float r,int color,float width){q.setShader(null);q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(width);q.setColor(color);c.drawCircle(x,y,r,q);}
        void ln(Canvas c,float x,float y,float X,float Y){c.drawLine(x,y,X,Y,q);}
        void path(Canvas c,float... xy){Path p=new Path();p.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i],xy[i+1]);c.drawPath(p,q);}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),x=w/2f,y=h/2f,r=Math.min(w,h)*.405f;int edge=active?glow:accent;
            q.setStyle(Paint.Style.FILL);q.setShader(new RadialGradient(x,y,r*1.5f,new int[]{alpha(edge,active?115:65),alpha(edge,active?38:20),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r*1.5f,q);q.setShader(null);
            q.setShader(new LinearGradient(x-r,y-r,x+r,y+r,new int[]{alpha(Color.WHITE,active?230:145),alpha(edge,active?245:190),alpha(palette[theme][2],255),alpha(bg,255)},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,q);q.setShader(null);
            ring(c,x,y,r,alpha(edge,245),Math.max(dp(1.8f),r*.075f));ring(c,x,y,r*.91f,alpha(Color.WHITE,active?205:130),Math.max(dp(1),r*.027f));
            q.setStyle(Paint.Style.FILL);q.setShader(new RadialGradient(x-r*.28f,y-r*.38f,r*1.45f,new int[]{alpha(active?glow:accent,active?250:190),alpha(palette[theme][2],245),alpha(bg,255)},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r*.82f,q);q.setShader(null);
            ring(c,x,y,r*.82f,alpha(edge,active?255:195),Math.max(dp(1.2f),r*.045f));
            q.setStyle(Paint.Style.STROKE);q.setStrokeCap(Paint.Cap.ROUND);q.setStrokeWidth(Math.max(dp(1.2f),r*.055f));q.setShader(new LinearGradient(x-r*.65f,y-r*.8f,x+r*.65f,y+r*.8f,new int[]{alpha(Color.WHITE,active?235:155),alpha(edge,115),alpha(Color.WHITE,35)},null,Shader.TileMode.CLAMP));c.drawArc(x-r*.76f,y-r*.76f,x+r*.76f,y+r*.76f,205,130,false,q);q.setShader(null);
            q.setStyle(Paint.Style.FILL);q.setShader(new LinearGradient(x,y-r*.8f,x,y+r*.85f,new int[]{alpha(Color.WHITE,active?100:48),Color.TRANSPARENT,alpha(edge,active?65:30)},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r*.73f,q);q.setShader(null);
            c.save();c.translate(x,y);float s=(name.equals("play")||name.equals("pause"))?r*.66f/24f:r*.57f/24f;c.scale(s,s);
            q.setShader(null);q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(3.8f);q.setStrokeCap(Paint.Cap.ROUND);q.setStrokeJoin(Paint.Join.ROUND);q.setColor(Color.WHITE);
            switch(name){
                case "play":q.setStyle(Paint.Style.FILL);path(c,-8,-14,15,0,-8,14,-8,-14);break;
                case "pause":ln(c,-7,-13,-7,13);ln(c,7,-13,7,13);break;
                case "previous":ln(c,-11,-13,-11,13);path(c,10,-13,-5,0,10,13);break;
                case "next":ln(c,11,-13,11,13);path(c,-10,-13,5,0,-10,13);break;
                case "shuffle":path(c,-14,-9,-8,-9,8,9,14,9);path(c,7,3,14,9,7,15);path(c,-14,9,-8,9,-1,3);path(c,7,-15,14,-9,7,-3);break;
                case "repeat":path(c,10,-5,10,-11,4,-11);path(c,4,-11,-10,-11,-10,-3);path(c,-10,5,-10,11,-4,11);path(c,-4,11,10,11,10,3);path(c,5,-1,10,-5,14,-1);path(c,-5,1,-10,5,-14,1);break;
                case "repeatone":path(c,10,-5,10,-11,4,-11);path(c,4,-11,-10,-11,-10,-3);path(c,-10,5,-10,11,-4,11);path(c,-4,11,10,11,10,3);ln(c,0,-5,0,5);ln(c,-3,-2,0,-5);ln(c,0,-5,3,-2);break;
                case "settings":for(int k=0;k<8;k++){double a=k*Math.PI/4;ln(c,(float)Math.cos(a)*9,(float)Math.sin(a)*9,(float)Math.cos(a)*14,(float)Math.sin(a)*14);}q.setStyle(Paint.Style.FILL);c.drawCircle(0,0,7,q);q.setColor(bg);c.drawCircle(0,0,3,q);break;
                case "library":c.drawRoundRect(-12,-13,12,13,3,3,q);ln(c,-6,-6,7,-6);ln(c,-6,0,7,0);ln(c,-6,6,3,6);break;
                case "music":path(c,2,-13,12,-16,12,8);c.drawCircle(-5,9,6,q);c.drawCircle(7,7,5,q);break;
                case "heart":Path heart=new Path();heart.moveTo(0,13);heart.cubicTo(-22,0,-14,-15,-4,-10);heart.cubicTo(0,-8,0,-5,0,-5);heart.cubicTo(8,-17,22,-5,14,5);heart.close();c.drawPath(heart,q);break;
                case "share":path(c,-10,0,10,-10);path(c,-10,0,10,10);c.drawCircle(-12,0,4,q);c.drawCircle(12,-12,4,q);c.drawCircle(12,12,4,q);break;
                case "playlist":c.drawRoundRect(-13,-12,13,12,3,3,q);ln(c,-7,-5,7,-5);ln(c,-7,0,7,0);ln(c,-7,5,3,5);break;
                case "more":q.setStyle(Paint.Style.FILL);for(int z=-10;z<=10;z+=10)c.drawCircle(z,0,3,q);break;
                case "surround":c.drawCircle(0,0,12,q);c.drawCircle(0,0,7,q);c.drawCircle(0,0,2,q);break;
                case "speakers":c.drawArc(-14,-14,14,14,-55,110,false,q);c.drawArc(-9,-9,9,9,-55,110,false,q);c.drawCircle(-8,0,2,q);break;
                case "treble":path(c,-12,9,-5,-9,1,5,7,-13,13,9);break;
                case "favorite":c.drawCircle(0,0,12,q);c.drawCircle(0,0,5,q);break;
                case "arrow":path(c,-8,-12,4,0,-8,12);break;
                default:c.drawCircle(0,0,10,q);
            }
            c.restore();q.setShader(null);q.setStyle(Paint.Style.FILL);
        }
    }
    void buildShell(){
        shell=vertical();GradientDrawable pageBg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{bg,palette[theme][1],bg});shell.setBackground(pageBg);setContentView(shell);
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
        TextView settings=iconView("settings",44,true);settings.setGravity(Gravity.CENTER);settings.setOnClickListener(v->showScreen(3));h.addView(settings,lp(42,44));content.addView(h);
    }
    void showScreen(int which){
        screen=which;content.removeAllViews();nav.removeAllViews();
        String[] names={"کتابخانه","در حال پخش","علاقه‌مندی","تنظیمات"};String[] icons={"library","music","heart","settings"};
        for(int i=0;i<4;i++){final int ix=i;LinearLayout item=vertical();item.setGravity(Gravity.CENTER);TextView ic=iconView(icons[i],38,i==which);ic.setGravity(Gravity.CENTER);TextView tx=label(names[i],10,i==which?glow:0xFF9AA9C1,i==which);tx.setGravity(Gravity.CENTER);item.addView(ic);item.addView(tx);item.setOnClickListener(v->showScreen(ix));nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));}
        header();
        if(which==1)buildPlayerPage();
        else if(which==0)buildLibraryPage(false);
        else if(which==2)buildLibraryPage(true);
        else buildSettingsPage();
    }
    void section(String s){TextView t=label(s,13,accent,true);t.setPadding(dp(3),dp(18),0,dp(9));content.addView(t);}
    void buildPlayerPage(){
        FrameLayout hero=new FrameLayout(this);int heroStart=theme==5?0xFF3E0B32:palette[theme][1];int heroMid=theme==5?0xFF74164F:palette[theme][2];int heroEnd=theme==5?0xFF4B103D:palette[theme][1];GradientDrawable heroBg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{heroStart,heroMid,heroEnd});heroBg.setCornerRadius(dp(25));heroBg.setStroke(dp(1),alpha(accent,190));hero.setBackground(heroBg);hero.setClipToOutline(true);
        ArtView art=new ArtView(this,theme);hero.addView(art,new FrameLayout.LayoutParams(-1,-1));\n        spectrum=new SpectrumView(this,theme);FrameLayout.LayoutParams vp=new FrameLayout.LayoutParams(-1,dp(76),Gravity.BOTTOM);vp.bottomMargin=dp(49);hero.addView(spectrum,vp);
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);GradientDrawable coverFrame=new GradientDrawable();coverFrame.setShape(GradientDrawable.OVAL);coverFrame.setColor(bg);coverFrame.setStroke(dp(3),glow);cover.setBackground(coverFrame);cover.setClipToOutline(true);cover.setImageDrawable(current>=0&&current<tracks.size()?getAlbumArt(tracks.get(current).album):rounded(palette[theme][2],panel,100,alpha(accent,180)));if(current>=0&&current<tracks.size()){cover.setTag(tracks.get(current).album);loadAlbumArt(tracks.get(current).album,cover);}FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(160),dp(160),Gravity.TOP|Gravity.CENTER_HORIZONTAL);cp.topMargin=dp(28);cover.setElevation(dp(10));hero.addView(cover,cp);
        LinearLayout info=vertical();info.setGravity(Gravity.CENTER);TextView tagline=label("IMMERSIVE CRYSTAL SOUND",11,glow,true);tagline.setGravity(Gravity.CENTER);TextView sub=label("صدای فراگیر • وضوح کریستالی",10,0xFFB8C6D9,false);sub.setGravity(Gravity.CENTER);
        info.addView(tagline);info.addView(sub);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(-1,dp(44),Gravity.BOTTOM);ip.bottomMargin=dp(7);hero.addView(info,ip);
        LinearLayout.LayoutParams hp=lp(-1,252);hp.topMargin=dp(5);content.addView(hero,hp);
        buildThemeGallery();
        section("NOW PLAYING");
        title=label(current>=0&&current<tracks.size()?tracks.get(current).title:"هنوز آهنگی انتخاب نشده",18,Color.WHITE,true);title.setGravity(Gravity.CENTER);content.addView(title,lp(-1,34));
        artist=label(current>=0&&current<tracks.size()?tracks.get(current).artist:"کتابخانه موسیقی شما",12,0xFFB5C2D7,false);artist.setGravity(Gravity.CENTER);content.addView(artist,lp(-1,25));
        LinearLayout times=horizontal();timeNow=label("00:00",10,glow,false);timeEnd=label(current>=0&&current<tracks.size()?duration(tracks.get(current).duration):"00:00",10,glow,false);times.addView(timeNow);times.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));times.addView(timeEnd);content.addView(times);
        seek=new SeekBar(this);seek.setMax(current>=0&&current<tracks.size()?(int)Math.max(1,tracks.get(current).duration/1000):100);seek.setProgress(progress);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));seek.setThumbTintList(android.content.res.ColorStateList.valueOf(glow));seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){Intent i=new Intent(MainActivity.this,MusicPlayerService.class);i.setAction("crystal.SEEK");i.putExtra("position",s.getProgress()*1000);startService(i);}public void onProgressChanged(SeekBar s,int p,boolean u){if(u)timeNow.setText(duration(p*1000L));}});content.addView(seek,lp(-1,28));
        LinearLayout controls=horizontal();controls.setGravity(Gravity.CENTER);controls.setPadding(0,dp(6),0,dp(13));
        shuffleBtn=control("shuffle",shuffle,48);shuffleBtn.setOnClickListener(v->{shuffle=!shuffle;saveModes();sendModes();refreshModeButtons();});
        TextView prev=control("previous",false,52);prev.setOnClickListener(v->skipFromUi(-1));
        play=control(playing?"pause":"play",true,66);play.setTextSize(25);play.setOnClickListener(v->{if(current<0){if(!tracks.isEmpty())playTrack(0);return;}command(MusicPlayerService.ACTION_TOGGLE);playing=!playing;((ProIcon)play).setIconName(playing?"pause":"play");});
        TextView next=control("next",false,52);next.setOnClickListener(v->skipFromUi(1));
        repeatBtn=control(repeat==2?"repeatone":"repeat",repeat>0,48);repeatBtn.setOnClickListener(v->{repeat=(repeat+1)%3;saveModes();sendModes();refreshModeButtons();});
        controls.addView(shuffleBtn,lp(58,60));spacer(4,controls);controls.addView(prev,lp(62,64));spacer(4,controls);controls.addView(play,lp(88,90));spacer(4,controls);controls.addView(next,lp(62,64));spacer(4,controls);controls.addView(repeatBtn,lp(58,60));content.addView(controls);
        section("PRO AUDIO ENHANCEMENTS");
        LinearLayout fx=horizontal();String[] fxn={"3D SURROUND","3D SPEAKERS","TREBLE BOOST"};boolean[] states={surround,speakers,treble};String[] fxi={"surround","speakers","treble"};
        for(int i=0;i<3;i++){final int n=i;LinearLayout item=vertical();item.setGravity(Gravity.CENTER);TextView ic=iconView(fxi[i],36,states[i]);ic.setGravity(Gravity.CENTER);ic.setElevation(dp(5));ic.setTranslationZ(dp(3));TextView tx=label(fxn[i],9,Color.WHITE,true);tx.setGravity(Gravity.CENTER);TextView st=label(states[i]?"روشن":"خاموش",9,0xFFB5C2D7,false);st.setGravity(Gravity.CENTER);item.addView(ic,lp(-1,42));item.addView(tx,lp(-1,17));item.addView(st,lp(-1,16));item.setPadding(0,dp(3),0,dp(3));item.setOnClickListener(v->{if(n==0)surround=!surround;else if(n==1)speakers=!speakers;else treble=!treble;saveEffects();sendEffects();showScreen(1);});fx.addView(item,new LinearLayout.LayoutParams(0,dp(76),1));if(i<2)spacer(7,fx);}content.addView(fx);
        LinearLayout shortcuts=horizontal();String[] quick={"heart","playlist","share","more"};String[] quickLabels={"علاقه‌مندی","فهرست پخش","اشتراک‌گذاری","بیشتر"};for(int i=0;i<4;i++){final int n=i;LinearLayout q=vertical();q.setGravity(Gravity.CENTER);TextView qi=iconView(quick[i],36,true);qi.setElevation(dp(5));qi.setTranslationZ(dp(3));q.addView(qi,lp(-1,42));TextView ql=label(quickLabels[i],9,glow,true);ql.setGravity(Gravity.CENTER);q.addView(ql,lp(-1,17));q.setOnClickListener(v->{if(n==0)showScreen(2);else if(n==1)showScreen(0);else if(n==2)shareCurrent();else showScreen(3);});LinearLayout.LayoutParams qlp=new LinearLayout.LayoutParams(0,dp(62),1);if(i>0)qlp.leftMargin=dp(5);shortcuts.addView(q,qlp);}LinearLayout.LayoutParams slp=lp(-1,54);slp.topMargin=dp(12);content.addView(shortcuts,slp);
        section("UP NEXT");buildTrackRows(tracks.subList(0,Math.min(5,tracks.size())));
        handler.removeCallbacks(tick);handler.post(tick);
    }

    void buildThemeGallery(){
        section("CHOOSE YOUR CRYSTAL THEME");
        HorizontalScrollView strip=new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout row=horizontal();
        row.setPadding(dp(2),dp(2),dp(8),dp(5));
        for(int i=0;i<themeNames.length;i++){
            final int choice=i;
            LinearLayout card=vertical();
            card.setGravity(Gravity.CENTER);
            card.setPadding(dp(5),dp(5),dp(5),dp(5));
            card.setBackground(rounded(alpha(palette[i][1],245),palette[i][0],15,alpha(palette[i][3],i==theme?230:105)));
            FrameLayout preview=new FrameLayout(this);
            preview.setBackground(rounded(palette[i][0],palette[i][2],10,alpha(palette[i][4],130)));
            preview.setClipToOutline(true);
            preview.addView(new ArtView(this,i),new FrameLayout.LayoutParams(-1,-1));
            card.addView(preview,lp(104,57));
            TextView name=label(themeNames[i],10,i==theme?palette[i][4]:Color.WHITE,true);
            name.setGravity(Gravity.CENTER);
            card.addView(name,lp(108,24));
            TextView state=label(i==theme?"✓ انتخاب‌شده":"انتخاب تم",8,palette[i][4],i==theme);
            state.setGravity(Gravity.CENTER);
            card.addView(state,lp(108,17));
            LinearLayout.LayoutParams cp=lp(118,105);
            cp.rightMargin=dp(7);
            row.addView(card,cp);
            card.setOnClickListener(v->{
                if(theme!=choice){
                    theme=choice;
                    getSharedPreferences(PREF,0).edit().putInt("theme",theme).apply();
                    colors();
                    showScreen(1);
                }
            });
        }
        strip.addView(row);
        LinearLayout.LayoutParams sp=lp(-1,112);
        sp.bottomMargin=dp(2);
        content.addView(strip,sp);
    }

    void spacer(int w,LinearLayout row){View v=new View(this);row.addView(v,lp(w,1));}
    TextView control(String s,boolean active,int size){return new ProIcon(this,s,size,active);}
    void refreshModeButtons(){if(shuffleBtn!=null){((ProIcon)shuffleBtn).setActive(shuffle);}if(repeatBtn!=null){((ProIcon)repeatBtn).setIconName(repeat==2?"repeatone":"repeat");((ProIcon)repeatBtn).setActive(repeat>0);}}
    Runnable tick=new Runnable(){public void run(){if(screen==1&&current>=0&&current<tracks.size()&&playing){startVisualizerIfNeeded();int max=seek==null?Integer.MAX_VALUE:seek.getMax();if(progress<max)progress++;if(seek!=null)seek.setProgress(Math.min(progress,max));if(timeNow!=null)timeNow.setText(duration(progress*1000L));}if(!errorShown&&!MusicPlayerService.lastPlaybackError.isEmpty()){errorShown=true;Toast.makeText(MainActivity.this,MusicPlayerService.lastPlaybackError,Toast.LENGTH_LONG).show();playing=false;if(play instanceof ProIcon)((ProIcon)play).setIconName("play");}handler.postDelayed(this,1000);}};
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
            TextView fav=iconView("heart",36,isFav(t));fav.setGravity(Gravity.CENTER);fav.setOnClickListener(v->{toggleFav(t);((ProIcon)fav).setActive(isFav(t));});r.addView(fav,lp(38,48));
            TextView share=iconView("share",34,true);share.setGravity(Gravity.CENTER);share.setOnClickListener(v->shareTrack(t));r.addView(share,lp(34,48));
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
    void settingRow(String a,String b,Runnable action){LinearLayout r=horizontal();r.setPadding(dp(14),dp(13),dp(14),dp(13));r.setBackground(rounded(panel,bg,15,alpha(accent,75)));LinearLayout c=vertical();c.addView(label(a,14,Color.WHITE,true));c.addView(label(b,10,0xFFABB8CB,false));r.addView(c,new LinearLayout.LayoutParams(0,-2,1));r.addView(iconView("arrow",30,false));r.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=lp(-1,65);p.bottomMargin=dp(8);content.addView(r,p);}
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
    void playTrack(int i){if(i<0||i>=tracks.size())return;current=i;progress=0;playing=true;errorShown=false;MusicPlayerService.lastPlaybackError="";ArrayList<Uri> uris=new ArrayList<>(tracks.size());ArrayList<String> names=new ArrayList<>(tracks.size());for(Track t:tracks){uris.add(t.uri);names.add(t.title);}MusicPlayerService.setPendingPlaylist(uris,names);Intent in=new Intent(this,MusicPlayerService.class);in.setAction(MusicPlayerService.ACTION_PLAY);in.putExtra("playlist_index",i);in.putExtra("surround",surround);in.putExtra("speakers",speakers);in.putExtra("treble",treble);in.putExtra("shuffle",shuffle);in.putExtra("repeat_mode",repeat);ContextCompat.startForegroundService(this,in);showScreen(1);if(Build.VERSION.SDK_INT>=23&&ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.RECORD_AUDIO},REQ_VISUALIZER);}
    void command(String action){Intent i=new Intent(this,MusicPlayerService.class);i.setAction(action);try{startService(i);}catch(Exception e){if(current>=0)playTrack(current);}}\n    void skipFromUi(int step){if(tracks.isEmpty())return;if(current<0){playTrack(0);return;}int target;if(shuffle&&tracks.size()>1){Random r=new Random();do{target=r.nextInt(tracks.size());}while(target==current);}else target=(current+step+tracks.size())%tracks.size();playTrack(target);}\n    void startVisualizerIfNeeded(){if(Build.VERSION.SDK_INT<19||Build.VERSION.SDK_INT>=23&&ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)return;int session=MusicPlayerService.activeAudioSessionId;if(session<=0||session==visualizerSession)return;stopVisualizer();try{audioVisualizer=new Visualizer(session);audioVisualizer.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);audioVisualizer.setDataCaptureListener(new Visualizer.OnDataCaptureListener(){public void onWaveFormDataCapture(Visualizer v,byte[] w,int rate){}public void onFftDataCapture(Visualizer v,byte[] fft,int rate){if(spectrum!=null)spectrum.setFft(fft);}},Visualizer.getMaxCaptureRate()/2,false,true);audioVisualizer.setEnabled(true);visualizerSession=session;}catch(Exception e){stopVisualizer();}}\n    void stopVisualizer(){if(audioVisualizer!=null){try{audioVisualizer.setEnabled(false);audioVisualizer.release();}catch(Exception ignored){}audioVisualizer=null;}visualizerSession=-1;}
    void saveModes(){getSharedPreferences(PREF,0).edit().putBoolean("shuffle",shuffle).putInt("repeat_mode",repeat).apply();}
    void sendModes(){Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_MODES);i.putExtra("shuffle",shuffle);i.putExtra("repeat_mode",repeat);try{startService(i);}catch(Exception e){}}
    void saveEffects(){getSharedPreferences(PREF,0).edit().putBoolean("surround",surround).putBoolean("speakers",speakers).putBoolean("treble",treble).apply();sendEffects();}
    void sendEffects(){Intent i=new Intent(this,MusicPlayerService.class);i.setAction(MusicPlayerService.ACTION_EFFECTS);i.putExtra("surround",surround);i.putExtra("speakers",speakers);i.putExtra("treble",treble);try{startService(i);}catch(Exception e){}}
    void shareTrack(Track t){Intent i=new Intent(Intent.ACTION_SEND);i.setType("audio/*");i.putExtra(Intent.EXTRA_STREAM,t.uri);i.putExtra(Intent.EXTRA_TEXT,t.title+" - "+t.artist);startActivity(Intent.createChooser(i,"اشتراک‌گذاری آهنگ"));}
    void shareCurrent(){if(current>=0&&current<tracks.size())shareTrack(tracks.get(current));}
    String duration(long ms){long s=Math.max(0,ms/1000);return String.format(java.util.Locale.US,"%02d:%02d",s/60,s%60);}
    @Override protected void onDestroy(){handler.removeCallbacks(tick);stopVisualizer();io.shutdown();super.onDestroy();}

    class SpectrumView extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final int style;byte[] fft=new byte[0];long frame=0;
        SpectrumView(Context c,int s){super(c);style=s;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void setFft(byte[] data){fft=data==null?new byte[0]:data.clone();postInvalidate();}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;int bars=48;float gap=dp(2),bw=(w-gap*(bars-1))/bars;int color=palette[style][3],light=palette[style][4];for(int i=0;i<bars;i++){float mag=0;if(fft.length>2){int bin=Math.min(fft.length-2,2+(int)(Math.pow(i/(float)bars,1.7)*fft.length*.45));mag=(float)(Math.hypot(fft[bin],fft[bin+1])/128.0);}else mag=.05f;float envelope=Math.min(1f,mag*1.35f);float wave=(float)(.08+Math.abs(Math.sin((frame+i*.7)*.12))*.07);float barH=Math.max(dp(4),h*(.12f+envelope*.78f+wave));float x=i*(bw+gap),top=h-barH;paint.setShader(new LinearGradient(x,top,x,h,new int[]{light,color,alpha(color,75)},null,Shader.TileMode.CLAMP));canvas.drawRoundRect(x,top,x+bw,h,dp(3),dp(3),paint);paint.setShader(null);if(i%4==0){paint.setColor(alpha(light,120));canvas.drawCircle(x+bw/2,Math.max(dp(2),top-dp(3)),dp(1.3f),paint);}}frame++;postInvalidateDelayed(45);}
    }
\n    class ArtView extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int style;
        ArtView(Context c,int s){super(c);style=s;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        int withAlpha(int color,int a){return (color&0x00ffffff)|(Math.max(0,Math.min(255,a))<<24);}
        void fill(Canvas c,int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);}
        void stroke(int color,float width){p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);p.setStrokeCap(Paint.Cap.ROUND);}
        void glow(Canvas c,float x,float y,float radius,int color,int alpha){
            p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x,y,radius,new int[]{withAlpha(color,alpha),withAlpha(color,alpha/3),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,radius,p);p.setShader(null);
        }
        void line(Canvas c,float x1,float y1,float x2,float y2,int color,float width){
            stroke(color,width);c.drawLine(x1,y1,x2,y2,p);
        }
        void crystal(Canvas c,float x,float y,float size,int color){
            Path q=new Path();q.moveTo(x,y-size);q.lineTo(x+size*.38f,y-size*.25f);q.lineTo(x+size*.25f,y+size);q.lineTo(x-size*.25f,y+size);q.lineTo(x-size*.38f,y-size*.25f);q.close();
            p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(x-size*.3f,y-size,x+size*.3f,y+size,new int[]{withAlpha(glow,210),withAlpha(color,100),withAlpha(accent,180)},null,Shader.TileMode.CLAMP));c.drawPath(q,p);p.setShader(null);
            stroke(withAlpha(glow,220),dp(1));c.drawPath(q,p);line(c,x,y-size,x,y+size,withAlpha(Color.WHITE,150),dp(1));
        }
        void tree(Canvas c,float x,float base,float scale,int color){
            fill(c,color);p.setStrokeWidth(dp(3)*scale);c.drawRect(x-dp(2)*scale,base-dp(34)*scale,x+dp(2)*scale,base,p);
            for(int j=0;j<4;j++){float yy=base-dp(22+j*11)*scale;Path leaf=new Path();leaf.moveTo(x,yy-dp(19)*scale);leaf.lineTo(x-dp(13-j*2)*scale,yy+dp(3)*scale);leaf.lineTo(x+dp(13-j*2)*scale,yy+dp(3)*scale);leaf.close();c.drawPath(leaf,p);}
        }
        void rose(Canvas c,float x,float y,float r){
            glow(c,x,y,r*1.7f,accent,75);
            for(int k=0;k<3;k++){p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x-r*.15f,y-r*.2f,r,new int[]{withAlpha(0xFFFFB4D9,230),withAlpha(0xFFE51C79,210),withAlpha(0xFF690B42,245)},null,Shader.TileMode.CLAMP));c.save();c.rotate(k*60,x,y);RectF oval=new RectF(x-r*.58f,y-r*.9f,x+r*.58f,y+r*.48f);c.drawOval(oval,p);c.restore();p.setShader(null);}
            stroke(withAlpha(0xFFFFC4E2,200),dp(1));c.drawCircle(x,y,r*.2f,p);
        }
        protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight(),cx=w*.5f,cy=h*.43f;
            int a=accent,l=glow;
            int top=palette[style][0],mid=palette[style][1],bottom=palette[style][2];
            p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,w,h,new int[]{top,mid,bottom,top},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);
            glow(c,cx,cy,Math.max(w,h)*.62f,a,55);
            if(style==0){
                // Neon blue: flowing energy ribbons and an illuminated equalizer skyline.
                for(int k=0;k<8;k++){Path wave=new Path();float base=h*(.68f+k*.018f);for(int x=0;x<=w;x+=dp(4)){float xx=x;float yy=(float)(base+Math.sin(x*.018+k*.55)*dp(12+k*2)+Math.sin(x*.043+k)*dp(5));if(x==0)wave.moveTo(xx,yy);else wave.lineTo(xx,yy);}stroke(withAlpha(k%2==0?l:a,150-k*12),dp(1.2f+k*.12f));c.drawPath(wave,p);}
                for(int i=0;i<34;i++){float x=w*(i+.5f)/34f;float bar=dp(8+(i*17%27));glow(c,x,h*.76f,dp(14),a,65);fill(c,withAlpha(l,170));c.drawRoundRect(x-dp(1.3f),h*.76f-bar,x+dp(1.3f),h*.76f,dp(2),dp(2),p);}
                for(int i=0;i<42;i++){float x=(i*79%Math.max(1,(int)w)),y=(i*43%Math.max(1,(int)h));fill(c,withAlpha(l,100+(i*13)%130));c.drawCircle(x,y,dp(1+i%2),p);}
            }else if(style==1){
                // Crystal violet: faceted crystal clusters on both sides.
                for(int i=0;i<5;i++){stroke(withAlpha(l,90-i*12),dp(1));c.drawCircle(cx,cy,dp(75+i*17),p);}
                crystal(c,w*.12f,h*.73f,dp(38),a);crystal(c,w*.22f,h*.78f,dp(26),l);crystal(c,w*.82f,h*.75f,dp(43),a);crystal(c,w*.9f,h*.8f,dp(25),l);
                for(int i=0;i<28;i++){float x=(i*67%Math.max(1,(int)w)),y=(i*41%Math.max(1,(int)h));glow(c,x,y,dp(7),l,60);fill(c,withAlpha(l,150));c.drawCircle(x,y,dp(1.4f),p);}
            }else if(style==2){
                // Premium gold: layered metallic light trails and warm sparks.
                for(int k=0;k<7;k++){Path ribbon=new Path();float yy=h*(.59f+k*.025f);ribbon.moveTo(-dp(12),yy);ribbon.cubicTo(w*.22f,yy-dp(75+k*5),w*.55f,yy+dp(75+k*3),w+dp(12),yy-dp(18));stroke(withAlpha(k%2==0?l:a,155-k*14),dp(1.5f+k*.25f));c.drawPath(ribbon,p);}
                for(int i=0;i<5;i++){RectF oval=new RectF(cx-w*.48f+i*dp(8),cy-h*.12f-i*dp(7),cx+w*.48f-i*dp(8),cy+h*.12f+i*dp(7));stroke(withAlpha(l,100-i*12),dp(1));c.drawOval(oval,p);}
                for(int i=0;i<70;i++){float x=(i*97%Math.max(1,(int)w)),y=(i*61%Math.max(1,(int)h));fill(c,withAlpha(l,45+(i*13)%150));c.drawCircle(x,y,dp(1+i%2),p);}
            }else if(style==3){
                // Nature: sunlit canopy, layered forest, waterfall and river.
                glow(c,w*.78f,h*.19f,w*.28f,0xFFFFD66B,150);fill(c,withAlpha(0xFFFFE7A0,220));c.drawCircle(w*.78f,h*.19f,dp(19),p);
                Path canopy=new Path();canopy.moveTo(0,h*.48f);canopy.cubicTo(w*.18f,h*.23f,w*.32f,h*.45f,w*.48f,h*.35f);canopy.cubicTo(w*.68f,h*.17f,w*.84f,h*.35f,w,h*.2f);canopy.lineTo(w,0);canopy.lineTo(0,0);canopy.close();fill(c,withAlpha(0xFF123D27,230));c.drawPath(canopy,p);
                Path hills=new Path();hills.moveTo(0,h*.72f);hills.cubicTo(w*.2f,h*.48f,w*.35f,h*.8f,w*.53f,h*.58f);hills.cubicTo(w*.7f,h*.38f,w*.84f,h*.65f,w,h*.47f);hills.lineTo(w,h);hills.lineTo(0,h);hills.close();fill(c,withAlpha(0xFF0B3C2A,235));c.drawPath(hills,p);
                Path fall=new Path();fall.moveTo(w*.53f,h*.48f);fall.cubicTo(w*.49f,h*.64f,w*.57f,h*.71f,w*.48f,h*.82f);fall.lineTo(w*.66f,h);fall.cubicTo(w*.62f,h*.77f,w*.7f,h*.64f,w*.62f,h*.48f);fall.close();p.setShader(new LinearGradient(w*.5f,h*.5f,w*.66f,h,0xCCB7FFF0,0x2270DDBB,Shader.TileMode.CLAMP));c.drawPath(fall,p);p.setShader(null);
                for(int i=0;i<7;i++){float x=w*(.04f+i*.145f);tree(c,x,h*.77f,0.65f+(i%3)*.18f,withAlpha(i%2==0?0xFF092C20:0xFF175238,245));}
                for(int i=0;i<22;i++){float x=(i*73%Math.max(1,(int)w)),y=(i*47%Math.max(1,(int)(h*.48f)));glow(c,x,y,dp(8),0xFFFFD66B,45);}
            }else if(style==4){
                // Space: star field, planets, and spiral galaxies.
                Random rnd=new Random(73);for(int i=0;i<115;i++){float x=rnd.nextFloat()*w,y=rnd.nextFloat()*h;float rr=dp(.6f+rnd.nextFloat()*1.7f);glow(c,x,y,rr*5,l,55);fill(c,withAlpha(i%5==0?0xFFFFD7FF:0xFFE2E9FF,120+rnd.nextInt(130)));c.drawCircle(x,y,rr,p);}
                glow(c,w*.82f,h*.25f,dp(57),0xFF8A49FF,105);p.setShader(new RadialGradient(w*.82f,h*.25f,dp(35),new int[]{0xFFFFC9FF,0xFF8D42E8,0xFF29135E,Color.TRANSPARENT},null,Shader.TileMode.CLAMP));c.drawCircle(w*.82f,h*.25f,dp(35),p);p.setShader(null);
                stroke(withAlpha(0xFFB88CFF,180),dp(2));c.drawOval(new RectF(w*.69f,h*.20f,w*.95f,h*.30f),p);
                glow(c,w*.16f,h*.65f,dp(40),0xFF397EFF,100);fill(c,0xFF132D72);c.drawCircle(w*.16f,h*.65f,dp(19),p);stroke(withAlpha(0xFF78BFFF,170),dp(1));c.drawCircle(w*.16f,h*.65f,dp(19),p);
                for(int g=0;g<2;g++){float gx=g==0?w*.28f:w*.78f,gy=g==0?h*.4f:h*.73f;for(int k=0;k<4;k++){stroke(withAlpha(k%2==0?0xFFB77AFF:0xFF65A9FF,115-k*18),dp(1.2f));c.save();c.rotate(k*23,gx,gy);c.drawOval(new RectF(gx-dp(28+k*4),gy-dp(9+k*2),gx+dp(28+k*4),gy+dp(9+k*2)),p);c.restore();}}
            }else{
                // Rose pink: large blooming roses, drifting petals and silk-like ribbons.
                for(int k=0;k<5;k++){Path ribbon=new Path();ribbon.moveTo(-dp(10),h*(.62f+k*.035f));ribbon.cubicTo(w*.25f,h*(.42f+k*.03f),w*.65f,h*(.86f-k*.02f),w+dp(10),h*(.53f+k*.025f));stroke(withAlpha(k%2==0?l:a,125-k*14),dp(1.4f+k*.2f));c.drawPath(ribbon,p);}
                rose(c,w*.13f,h*.74f,dp(24));rose(c,w*.88f,h*.72f,dp(32));rose(c,w*.78f,h*.23f,dp(18));
                for(int i=0;i<25;i++){float x=(i*59%Math.max(1,(int)w)),y=(i*83%Math.max(1,(int)h));c.save();c.rotate(i*29,x,y);fill(c,withAlpha(i%2==0?0xFFFF70B9:0xFFFFB4D9,155));RectF petal=new RectF(x-dp(3),y-dp(6),x+dp(3),y+dp(6));c.drawOval(petal,p);c.restore();}
            }
            // Shared luminous circular frame behind the album artwork.
            float radius=Math.min(w,h)*.36f;
            glow(c,cx,cy,radius+dp(8),accent,38);
            stroke(withAlpha(glow,205),dp(1.5f));c.drawCircle(cx,cy,radius,p);
            stroke(withAlpha(accent,130),dp(1));c.drawCircle(cx,cy,radius+dp(7),p);
            for(int i=0;i<32;i++){double ang=i*Math.PI*2/32;float x=cx+(float)Math.cos(ang)*(radius+dp(8)),y=cy+(float)Math.sin(ang)*(radius+dp(8));fill(c,withAlpha(glow,100+(i%4)*25));c.drawCircle(x,y,dp(i%4==0?2:1),p);}
            p.setShader(null);p.setStyle(Paint.Style.FILL);
        }
    }
}
