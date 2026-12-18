package com.example.crystalplayer

import android.Manifest
import android.content.ContentUris
import android.graphics.BitmapFactory
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

data class Track(val id: Long, val title: String, val artist: String, val uri: android.net.Uri)
data class PlayerTheme(val name:String,val bg:Color,val mid:Color,val surface:Color,val accent:Color,val glow:Color)
private val themes = listOf(
 PlayerTheme("بهار",Color(0xFF061C20),Color(0xFF10443D),Color(0xFF153D3A),Color(0xFF69E6B9),Color(0xFFB8FFE3)),
 PlayerTheme("تابستان",Color(0xFF06172D),Color(0xFF12466A),Color(0xFF173B5B),Color(0xFFFFC45B),Color(0xFFFFE6A4)),
 PlayerTheme("پاییز",Color(0xFF1D0B09),Color(0xFF562719),Color(0xFF432016),Color(0xFFFF8847),Color(0xFFFFC18F)),
 PlayerTheme("زمستان",Color(0xFF061827),Color(0xFF17445D),Color(0xFF183B53),Color(0xFF8DE8FF),Color(0xFFD8F8FF)),
 PlayerTheme("نئون",Color(0xFF0B0820),Color(0xFF292052),Color(0xFF21183E),Color(0xFFB58BFF),Color(0xFFE2C9FF)),
 PlayerTheme("مشکی طلایی",Color(0xFF070707),Color(0xFF29251A),Color(0xFF201E19),Color(0xFFDDB95F),Color(0xFFFFE9A5))
)

class MainActivity:ComponentActivity(){
 private var player:ExoPlayer?=null
 private var tracks by mutableStateOf<List<Track>>(emptyList())
 private var currentIndex by mutableIntStateOf(-1)
 private var artwork by mutableStateOf<android.graphics.Bitmap?>(null)
 private val permissionLauncher=registerForActivityResult(ActivityResultContracts.RequestPermission()){if(it)loadTracks()}
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState); player=ExoPlayer.Builder(this).build()
  val permission=if(Build.VERSION.SDK_INT>=33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
  if(ContextCompat.checkSelfPermission(this,permission)==PackageManager.PERMISSION_GRANTED)loadTracks()
  setContent { CrystalPlayerScreen(tracks,{permissionLauncher.launch(permission)},{playTrack(it)},
   {if(tracks.isNotEmpty())playTrack(if(currentIndex<=0)tracks.lastIndex else currentIndex-1)},
   {if(tracks.isNotEmpty())playTrack(if(currentIndex<0||currentIndex>=tracks.lastIndex)0 else currentIndex+1)},
   {if(player?.isPlaying==true)player?.pause() else player?.play()},player,artwork) }
 }
 private fun loadTracks(){
  val list=mutableListOf<Track>(); val uri=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
  val cols=arrayOf(MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST)
  contentResolver.query(uri,cols,MediaStore.Audio.Media.IS_MUSIC+"!= 0",null,MediaStore.Audio.Media.DATE_ADDED+" DESC")?.use{c->
   val id=c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);val title=c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);val artist=c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
   while(c.moveToNext()){val n=c.getLong(id);list.add(Track(n,c.getString(title)?:"بدون عنوان",c.getString(artist)?:"هنرمند ناشناس",ContentUris.withAppendedId(uri,n)))}
  }; tracks=list
 }
 private fun playTrack(i:Int){
  if(i !in tracks.indices)return
  currentIndex=i
  artwork=try {
   val r=android.media.MediaMetadataRetriever()
   r.setDataSource(this,tracks[i].uri)
   val bytes=r.embeddedPicture
   r.release()
   if(bytes!=null) BitmapFactory.decodeByteArray(bytes,0,bytes.size) else null
  } catch (_:Exception){null}
  player?.apply{setMediaItems(tracks.map{MediaItem.fromUri(it.uri)},i,0);prepare();play()}
 }
 override fun onDestroy(){player?.release();player=null;super.onDestroy()}
}

@Composable
private fun CrystalPlayerScreen(tracks:List<Track>,requestPermission:()->Unit,play:(Int)->Unit,previous:()->Unit,next:()->Unit,toggle:()->Unit,player:ExoPlayer?,artwork:android.graphics.Bitmap?){
 var themeIndex by remember{mutableIntStateOf(3)}
 var tab by remember{mutableStateOf("آهنگ‌ها")}
 var menu by remember{mutableStateOf(false)}
 var title by remember{mutableStateOf("هنوز آهنگی انتخاب نشده")}
 var artist by remember{mutableStateOf("Crystal Player")}
 var playing by remember{mutableStateOf(false)}
 var shuffle by remember{mutableStateOf(false)}
 var repeat by remember{mutableStateOf(false)}
 var favorites by remember{mutableStateOf(setOf<Long>())}
 var clock by remember{mutableStateOf("")};var date by remember{mutableStateOf("")}
 var position by remember{mutableFloatStateOf(0f)}
 var duration by remember{mutableFloatStateOf(0f)}
 val t=themes[themeIndex]
 LaunchedEffect(Unit){while(true){
  playing=player?.isPlaying==true
  val d=player?.duration?:0L
  duration=if(d>0)d.toFloat() else 0f
  position=(player?.currentPosition?:0L).toFloat().coerceIn(0f,if(duration>0)duration else 0f)
  val idx=player?.currentMediaItemIndex?:-1
  if(idx in tracks.indices){title=tracks[idx].title;artist=tracks[idx].artist}
  clock=SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date())
  date=SimpleDateFormat("EEEE d MMMM",Locale("fa")).format(Date())
  delay(500)
 }}
 MaterialTheme(colorScheme=darkColorScheme(primary=t.accent,background=t.bg,surface=t.surface)){
  Box(Modifier.fillMaxSize().background(t.bg)){
   ThemeBackdrop(themeIndex,t)
   Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal=21.dp)){
    Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
     Column{Text("C R Y S T A L",color=t.accent,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp);Text("PLAYER",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp)}
     Column(horizontalAlignment=Alignment.End){Text(clock,color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Bold);Text(date,color=t.accent,fontSize=10.sp)}
     Box{IconButton(onClick={menu=true}){Icon(Icons.Default.Palette,null,tint=t.accent,modifier=Modifier.size(27.dp))};DropdownMenu(menu,{menu=false}){themes.forEachIndexed{i,v->DropdownMenuItem(text={Text(v.name)},onClick={themeIndex=i;menu=false},leadingIcon={Box(Modifier.size(13.dp).clip(CircleShape).background(v.accent))})}}}
    }
    Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center){
     Canvas(Modifier.fillMaxSize()){val c=Offset(size.width/2,size.height/2);val r=minOf(size.width*.35f,size.height*.39f)
      drawCircle(t.accent.copy(alpha=.055f),r*1.48f,c);drawCircle(Brush.radialGradient(listOf(t.glow.copy(alpha=.19f),t.accent.copy(alpha=.06f),Color.Transparent),c,r*1.5f),r*1.5f,c)
      drawCircle(Brush.linearGradient(listOf(t.surface,t.bg)),r,c);drawCircle(t.accent.copy(alpha=.55f),r,c,style=androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
      for(scale in listOf(.84f,.68f,.48f))drawCircle(t.accent.copy(alpha=.14f),r*scale,c,style=androidx.compose.ui.graphics.drawscope.Stroke(1.3f))
     }
     if(artwork!=null) Image(bitmap=artwork!!.asImageBitmap(),contentDescription="کاور آهنگ",contentScale=ContentScale.Crop,modifier=Modifier.size(214.dp).clip(CircleShape)) else CrystalGem(t,Modifier.size(112.dp))
    }
    Text(title,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.CenterHorizontally))
    Text(artist,color=t.accent.copy(alpha=.85f),fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.CenterHorizontally).padding(top=5.dp))
    Column(Modifier.fillMaxWidth().padding(top=7.dp)){
     Slider(value=position,valueRange=0f..(if(duration>0)duration else 1f),onValueChange={position=it},onValueChangeFinished={player?.seekTo(position.toLong())},colors=SliderDefaults.colors(thumbColor=t.glow,activeTrackColor=t.accent,inactiveTrackColor=Color.White.copy(alpha=.22f)),modifier=Modifier.height(22.dp))
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(formatTime(position),color=Color.LightGray,fontSize=10.sp);Text(formatTime(duration),color=Color.LightGray,fontSize=10.sp)}
    }
    Spectrum(t,Modifier.fillMaxWidth().height(43.dp).padding(top=5.dp,bottom=3.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
     IconButton(onClick={shuffle=!shuffle;player?.shuffleModeEnabled=shuffle}){Icon(Icons.Default.Shuffle,null,tint=if(shuffle)t.accent else Color.LightGray,modifier=Modifier.size(20.dp))}
     IconButton(onClick=previous){Icon(Icons.Default.SkipPrevious,null,tint=Color.White,modifier=Modifier.size(32.dp))}
     FilledIconButton(onClick=toggle,modifier=Modifier.size(66.dp),shape=CircleShape,colors=IconButtonDefaults.filledIconButtonColors(containerColor=t.accent,contentColor=t.bg)){Icon(if(playing)Icons.Default.Pause else Icons.Default.PlayArrow,null,modifier=Modifier.size(40.dp))}
     IconButton(onClick=next){Icon(Icons.Default.SkipNext,null,tint=Color.White,modifier=Modifier.size(32.dp))}
     IconButton(onClick={repeat=!repeat;player?.repeatMode=if(repeat)androidx.media3.common.Player.REPEAT_MODE_ALL else androidx.media3.common.Player.REPEAT_MODE_OFF}){Icon(Icons.Default.Repeat,null,tint=if(repeat)t.accent else Color.LightGray,modifier=Modifier.size(20.dp))}
    }
    Row(Modifier.fillMaxWidth().padding(top=8.dp,bottom=4.dp)){listOf("آهنگ‌ها","علاقه‌مندی").forEach{v->Surface(color=if(tab==v)t.accent.copy(alpha=.17f)else Color.Transparent,shape=RoundedCornerShape(24.dp),modifier=Modifier.padding(end=8.dp).clickable{tab=v}){Text(v,color=if(tab==v)t.accent else Color.LightGray,modifier=Modifier.padding(horizontal=17.dp,vertical=9.dp),fontSize=12.sp)}}}
    if(tracks.isEmpty()){Column(Modifier.fillMaxWidth().weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Icon(Icons.Default.LibraryMusic,null,tint=t.accent,modifier=Modifier.size(38.dp));Text("کتابخانه موسیقی",color=Color.White,fontWeight=FontWeight.Bold);Text("برای نمایش آهنگ‌های گوشی دسترسی لازم است.",color=Color.LightGray,fontSize=12.sp);TextButton(onClick=requestPermission){Text("اعطای دسترسی",color=t.accent)}}}
    else{val shown=if(tab=="علاقه‌مندی")tracks.filter{it.id in favorites}else tracks
     LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp),contentPadding=PaddingValues(bottom=12.dp)){
      itemsIndexed(shown,key={_,v->v.id}){_,song->val index=tracks.indexOfFirst{it.id==song.id}
       Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).clickable{title=song.title;artist=song.artist;play(index)}.padding(horizontal=7.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(12.dp)).background(t.accent.copy(alpha=.14f)),contentAlignment=Alignment.Center){Icon(Icons.Default.MusicNote,null,tint=t.accent)}
        Column(Modifier.weight(1f).padding(start=12.dp,end=3.dp)){Text(song.title,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(song.artist,color=Color.LightGray,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)}
        IconButton(onClick={favorites=if(song.id in favorites)favorites-song.id else favorites+song.id}){Icon(if(song.id in favorites)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(song.id in favorites)t.accent else Color.LightGray,modifier=Modifier.size(19.dp))}
        IconButton(onClick={title=song.title;artist=song.artist;play(index)}){Icon(Icons.Default.PlayArrow,null,tint=t.accent,modifier=Modifier.size(24.dp))}
       }
      }
     }
    }
   }
  }
 }
}


@Composable
private fun ThemeBackdrop(themeIndex:Int,t:PlayerTheme){
 Canvas(Modifier.fillMaxSize()){
  val w=size.width;val h=size.height
  drawRect(Brush.verticalGradient(listOf(t.bg,t.mid,t.surface,t.bg)))
  when(themeIndex){
   0->{ // Spring: soft dawn, distant hills and floating leaves
    val sun=Offset(w*.78f,h*.24f);drawCircle(Brush.radialGradient(listOf(Color(0xFFB8FFE3).copy(alpha=.25f),Color(0xFF69E6B9).copy(alpha=.03f),Color.Transparent),sun,w*.34f),w*.34f,sun)
    val hill1=androidx.compose.ui.graphics.Path().apply{moveTo(0f,h*.66f);cubicTo(w*.25f,h*.48f,w*.48f,h*.76f,w*.72f,h*.58f);cubicTo(w*.86f,h*.48f,w*.94f,h*.58f,w,h*.52f);lineTo(w,h);lineTo(0f,h);close()}
    drawPath(hill1,Color(0xFF2D8A70).copy(alpha=.18f))
    for(i in 0..13){val x=w*((i*37%97)/100f);val y=h*((i*23%73)/100f);rotate((i*31%100).toFloat(),Offset(x,y)){drawOval(t.glow.copy(alpha=.16f),Offset(x,y),androidx.compose.ui.geometry.Size(13f,6f));drawLine(t.accent.copy(alpha=.18f),Offset(x-5,y+3),Offset(x+7,y-3),1f)}}
   }
   1->{ // Summer: glowing sun and ocean horizon
    val sun=Offset(w*.5f,h*.34f);drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE6A4).copy(alpha=.3f),Color(0xFFFFC45B).copy(alpha=.08f),Color.Transparent),sun,w*.43f),w*.43f,sun);drawCircle(Color(0xFFFFD477).copy(alpha=.2f),w*.105f,sun)
    for(i in 0..5){val y=h*(.57f+i*.055f);val p=androidx.compose.ui.graphics.Path().apply{moveTo(0f,y);cubicTo(w*.25f,y-18,w*.42f,y+17,w*.66f,y);cubicTo(w*.82f,y-12,w*.9f,y+8,w,y-2)};drawPath(p,Color(0xFF66C9E8).copy(alpha=.15f-i*.012f),style=androidx.compose.ui.graphics.drawscope.Stroke(2f))}
   }
   2->{ // Autumn: ember sky and falling leaves
    val glow=Offset(w*.78f,h*.22f);drawCircle(Brush.radialGradient(listOf(Color(0xFFFFA45C).copy(alpha=.26f),Color.Transparent),glow,w*.4f),w*.4f,glow)
    for(i in 0..20){val x=w*((i*29%101)/100f);val y=h*((i*41%93)/100f);rotate((i*47%160).toFloat(),Offset(x,y)){drawOval(Color(0xFFFFA05A).copy(alpha=.12f),Offset(x,y),androidx.compose.ui.geometry.Size(17f,9f));drawLine(Color(0xFFFFD0A0).copy(alpha=.14f),Offset(x+2,y+7),Offset(x+13,y+1),1f)}}
    val ridge=androidx.compose.ui.graphics.Path().apply{moveTo(0f,h*.76f);lineTo(w*.22f,h*.64f);lineTo(w*.38f,h*.73f);lineTo(w*.61f,h*.59f);lineTo(w*.82f,h*.7f);lineTo(w,h*.61f);lineTo(w,h);lineTo(0f,h);close()};drawPath(ridge,Color(0xFF9A4829).copy(alpha=.16f))
   }
   3->{ // Winter: icy glow and snow crystals
    val glow=Offset(w*.5f,h*.28f);drawCircle(Brush.radialGradient(listOf(Color(0xFFD8F8FF).copy(alpha=.2f),Color.Transparent),glow,w*.5f),w*.5f,glow)
    for(i in 0..35){val x=w*((i*31%101)/100f);val y=h*((i*43%97)/100f);val r=2f+(i%3)*1.5f;drawCircle(Color(0xFFD8F8FF).copy(alpha=.22f),r,Offset(x,y));if(i%4==0){drawLine(t.glow.copy(alpha=.22f),Offset(x-r*3,y),Offset(x+r*3,y),1f);drawLine(t.glow.copy(alpha=.22f),Offset(x,y-r*3),Offset(x,y+r*3),1f)}}
    val mountain=androidx.compose.ui.graphics.Path().apply{moveTo(0f,h*.78f);lineTo(w*.3f,h*.55f);lineTo(w*.42f,h*.68f);lineTo(w*.68f,h*.49f);lineTo(w,h*.75f);lineTo(w,h);lineTo(0f,h);close()};drawPath(mountain,Color(0xFF7CCDE8).copy(alpha=.12f))
   }
   4->{ // Neon: perspective grid and luminous rings
    val center=Offset(w*.5f,h*.38f);for(i in 1..5)drawCircle(t.accent.copy(alpha=.07f-i*.008f),w*(.11f+i*.085f),center,style=androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
    for(i in -6..6){drawLine(t.accent.copy(alpha=.09f),Offset(w*.5f+i*w*.14f,h*.53f),Offset(w*.5f+i*w*.3f,h),1f)}
    for(i in 0..9){val y=h*(.57f+i*.045f);drawLine(t.glow.copy(alpha=.07f),Offset(0f,y),Offset(w,y),1f)}
   }
   else->{ // Black gold: fine metallic arcs and geometric framing
    val center=Offset(w*.5f,h*.36f);for(i in 0..5)drawCircle(t.accent.copy(alpha=.12f-i*.014f),w*(.18f+i*.105f),center,style=androidx.compose.ui.graphics.drawscope.Stroke(1.2f))
    for(i in 0..3){val inset=w*(.07f+i*.045f);drawLine(t.accent.copy(alpha=.12f),Offset(inset,h*.12f),Offset(inset,h*.88f),1f);drawLine(t.accent.copy(alpha=.12f),Offset(w-inset,h*.12f),Offset(w-inset,h*.88f),1f)}
    drawCircle(t.glow.copy(alpha=.12f),w*.06f,Offset(w*.5f,h*.36f))
   }
  }
  for(i in 0..10){val x=w*(i+.5f)/11f;val y=h*(.12f+(i*17%67)/100f);drawCircle(t.glow.copy(alpha=.055f),2f+(i%3),Offset(x,y))}
 }
}

private fun formatTime(ms:Float):String{val sec=(ms/1000).toInt().coerceAtLeast(0);return String.format(Locale.US,"%02d:%02d",sec/60,sec%60)}

@Composable private fun CrystalGem(t:PlayerTheme,m:Modifier){Box(m.clip(CircleShape).background(Brush.radialGradient(listOf(t.glow.copy(alpha=.25f),t.accent.copy(alpha=.1f),t.bg))),contentAlignment=Alignment.Center){Canvas(Modifier.fillMaxSize()){val c=Offset(size.width/2,size.height/2);val r=size.minDimension*.34f;val p=listOf(Offset(c.x,c.y-r),Offset(c.x+r*.72f,c.y-r*.35f),Offset(c.x+r*.72f,c.y+r*.48f),Offset(c.x,c.y+r),Offset(c.x-r*.72f,c.y+r*.48f),Offset(c.x-r*.72f,c.y-r*.35f));for(i in p.indices)drawLine(t.glow.copy(alpha=.9f),p[i],p[(i+1)%p.size],2.5f,cap=StrokeCap.Round);drawLine(Color.White.copy(alpha=.6f),p[0],p[3],1.5f);drawLine(t.accent,p[1],p[4],1.5f);drawCircle(t.accent,4f,c)}}}

@Composable private fun Spectrum(t:PlayerTheme,m:Modifier){val tr= rememberInfiniteTransition(label="spectrum");val phase by tr.animateFloat(0f,(2*PI).toFloat(),infiniteRepeatable(tween(1100,easing=FastOutSlowInEasing),RepeatMode.Restart),label="phase");Canvas(m){val n=44;for(i in 0 until n){val wave=(sin(phase+i*.42f)+1f)/2f;val envelope=.25f+.75f*(1-kotlin.math.abs(i-n/2f)/(n/2f));val h=size.height*(.12f+wave*envelope*.78f);val w=size.width/n*.62f;val x=i*size.width/n+(size.width/n-w)/2;drawRoundRect(Brush.verticalGradient(listOf(t.glow,t.accent.copy(alpha=.42f))),Offset(x,(size.height-h)/2),androidx.compose.ui.geometry.Size(w,h),androidx.compose.ui.geometry.CornerRadius(w))}}}
