package com.seveneightsix.glassos

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private data class AppEntry(val packageName:String,val activityName:String,val label:String,val icon:Bitmap)
private data class Palette(val name:String,val base:Color,val accent:Color,val glow:Color,val text:Color)
private data class AppFolder(val name:String,val packages:Set<String>)

private val themes=listOf(
 Palette("Ruby",Color(0xFF170912),Color(0xFFE52B55),Color(0xFFFFB8C7),Color(0xFFFFF7F8)),
 Palette("Sapphire",Color(0xFF071321),Color(0xFF398BDF),Color(0xFFB6DDFF),Color(0xFFF2F8FF)),
 Palette("Emerald",Color(0xFF071711),Color(0xFF28A879),Color(0xFFB1F2D8),Color(0xFFF1FFF8)),
 Palette("Amethyst",Color(0xFF140C20),Color(0xFF9861D9),Color(0xFFE0C5FF),Color(0xFFFBF5FF)),
 Palette("Champagne",Color(0xFF1B140B),Color(0xFFC49A55),Color(0xFFFFE4B2),Color(0xFFFFFAF0)),
 Palette("Graphite",Color(0xFF0B0D11),Color(0xFF8995A5),Color(0xFFE0E7F0),Color(0xFFF7F9FC))
)
private val wallpapers=listOf(
 listOf(Color(0xFF21102D),Color(0xFF080B17)),
 listOf(Color(0xFF0B3140),Color(0xFF071321)),
 listOf(Color(0xFF38220D),Color(0xFF100D0A)),
 listOf(Color(0xFF153A2D),Color(0xFF071711)),
 listOf(Color(0xFF3B1425),Color(0xFF170912))
)

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  enableEdgeToEdge()
  val maxRate=if(android.os.Build.VERSION.SDK_INT>=23) windowManager.defaultDisplay.supportedModes.maxOfOrNull{it.refreshRate}?:60f else 60f
  window.attributes=window.attributes.apply{preferredRefreshRate=maxRate}
  setContent{GlassLauncher()}
 }
}

@Composable private fun GlassLauncher(){
 val context=LocalContext.current
 val prefs=remember{context.getSharedPreferences("768_glass_settings",0)}
 var apps by remember{mutableStateOf<List<AppEntry>>(emptyList())}
 var query by remember{mutableStateOf("")}
 var vertical by remember{mutableStateOf(prefs.getBoolean("vertical",true))}
 var themeIndex by remember{mutableIntStateOf(prefs.getInt("theme",0).coerceIn(themes.indices))}
 var wallpaperIndex by remember{mutableIntStateOf(prefs.getInt("wallpaper",0).coerceIn(wallpapers.indices))}
 var iconStyle by remember{mutableIntStateOf(prefs.getInt("iconStyle",0).coerceIn(0,2))}
 var transparency by remember{mutableFloatStateOf(prefs.getFloat("glass",0.14f).coerceIn(.06f,.28f))}
 var iconScale by remember{mutableFloatStateOf(prefs.getFloat("iconScale",1f).coerceIn(.8f,1.3f))}
 var use24Hour by remember{mutableStateOf(prefs.getBoolean("clock24",false))}
 var showSeconds by remember{mutableStateOf(prefs.getBoolean("seconds",false))}
 var settingsOpen by remember{mutableStateOf(false)}
 var themesOpen by remember{mutableStateOf(false)}
 var clockExpanded by remember{mutableStateOf(false)}
 var clockNow by remember{mutableStateOf(LocalDateTime.now())}
 var selectedFolder by remember{mutableStateOf<String?>(null)}
 var folderDraft by remember{mutableStateOf("")}
 var createFolderOpen by remember{mutableStateOf(false)}
 var folders by remember{mutableStateOf<List<AppFolder>>(emptyList())}
 var recentPackages by remember{mutableStateOf(prefs.getString("recent","")!!.split("|").filter{it.isNotBlank()})}
 var addToFolderPackage by remember{mutableStateOf<String?>(null)}
 var gesturesEnabled by remember{mutableStateOf(prefs.getBoolean("gestures",true))}
 val p=themes[themeIndex]
 val glass=Color.White.copy(alpha=transparency)
 val save:(String,Any)->Unit={key,value->
  prefs.edit().apply{
   when(value){is Int->putInt(key,value);is Boolean->putBoolean(key,value);is Float->putFloat(key,value);is String->putString(key,value)}
  }.apply()
 }
 LaunchedEffect(Unit){
  apps=withContext(Dispatchers.IO){
   @Suppress("DEPRECATION")
   context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
    .asSequence().filter{it.activityInfo.packageName!=context.packageName}
    .distinctBy{it.activityInfo.packageName}
    .map{a->AppEntry(a.activityInfo.packageName,a.activityInfo.name,a.loadLabel(context.packageManager).toString(),a.loadIcon(context.packageManager).let{d->
     val bmp=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);val canvas=Canvas(bmp)
     d.setBounds(0,0,96,96);d.draw(canvas);bmp
    })}
    .sortedBy{it.label.lowercase()}.toList()
  }
 }
 LaunchedEffect(Unit){while(true){clockNow=LocalDateTime.now();delay(1000)}}
 val shown=remember(apps,query,selectedFolder,folders){
  val base=if(selectedFolder==null) apps else apps.filter{it.packageName in (folders.find{f->f.name==selectedFolder}?.packages?:emptySet())}
  base.filter{it.label.contains(query,true)}.sortedBy{it.label.lowercase()}
 }
 MaterialTheme{
  Box(Modifier.fillMaxSize().background(Brush.linearGradient(wallpapers[wallpaperIndex]+listOf(p.base,p.base))).pointerInput(gesturesEnabled){
   if(gesturesEnabled) detectTapGestures(onDoubleTap={clockExpanded=true},onLongPress={settingsOpen=true})
  }){
   Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal=16.dp,vertical=9.dp)){
    Row(Modifier.fillMaxWidth().padding(vertical=7.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
     Text("768 / GLASS",color=p.text,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
     Text("${apps.size} APPS",color=p.glow,fontSize=9.sp,letterSpacing=1.5.sp)
    }
    // Interactive clock dashboard: tap to open the expanded clock.
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(Brush.linearGradient(listOf(glass,p.accent.copy(alpha=.12f),Color.White.copy(alpha=.035f)))).border(1.dp,Color.White.copy(alpha=.25f),RoundedCornerShape(25.dp)).clickable{clockExpanded=true}.padding(17.dp).animateContentSize(spring(stiffness=Spring.StiffnessMediumLow))){
     Text("GOOD ${when(clockNow.hour){in 5..11->"MORNING";in 12..16->"AFTERNOON";in 17..20->"EVENING";else->"NIGHT"}}",color=p.glow,fontSize=9.sp,letterSpacing=2.sp)
     Text(clockText(clockNow,use24Hour,showSeconds),color=p.text,fontSize=38.sp,fontWeight=FontWeight.ExtraLight,letterSpacing=1.sp)
     Text(clockNow.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),color=p.glow,fontSize=11.sp)
     Text("Tap clock to expand  •  Double-tap background for clock",color=p.glow.copy(alpha=.75f),fontSize=9.sp)
    }
    Row(Modifier.fillMaxWidth().padding(top=14.dp,bottom=7.dp),verticalAlignment=Alignment.CenterVertically){
     Text(if(selectedFolder==null)"Apps" else selectedFolder!!,color=p.text,fontSize=27.sp,fontWeight=FontWeight.Light,modifier=Modifier.weight(1f))
     GlassPill(if(vertical)"List" else "Swipe",p){vertical=!vertical;save("vertical",vertical)}
     Spacer(Modifier.width(6.dp))
     GlassPill("Settings",p){settingsOpen=true}
    }
    if(themesOpen){
     LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=5.dp)){
      items(themes){t->Column(Modifier.clip(RoundedCornerShape(14.dp)).background(glass).border(1.dp,if(t.name==p.name)t.glow else Color.White.copy(alpha=.2f),RoundedCornerShape(14.dp)).clickable{themeIndex=themes.indexOf(t);save("theme",themeIndex)}.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){
       Box(Modifier.size(23.dp).background(Brush.linearGradient(listOf(t.glow,t.accent,t.base)),CircleShape))
       Spacer(Modifier.height(5.dp));Text(t.name,color=p.text,fontSize=9.sp)
      }}
     }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(glass).border(1.dp,Color.White.copy(alpha=.22f),RoundedCornerShape(16.dp)).padding(horizontal=12.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
     Text("⌕",color=p.glow,fontSize=22.sp)
     BasicTextField(value=query,onValueChange={query=it},singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=p.text,fontSize=14.sp),modifier=Modifier.weight(1f),decorationBox={inner->Box{if(query.isEmpty())Text("Search apps instantly",color=p.glow.copy(alpha=.7f),fontSize=13.sp);inner()}})
     if(query.isNotEmpty()) Text("×",color=p.glow,fontSize=20.sp,modifier=Modifier.clickable{query=""}.padding(start=8.dp))
    }
    Row(Modifier.fillMaxWidth().padding(top=9.dp,bottom=7.dp).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
     GlassPill("All",p){selectedFolder=null}
     recentPackages.take(5).mapNotNull{pkg->apps.find{it.packageName==pkg}}.forEach{app->GlassPill("Recent: ${app.label.take(10)}",p){query=app.label;selectedFolder=null}}
     folders.forEach{folder->GlassPill(folder.name,p){selectedFolder=if(selectedFolder==folder.name)null else folder.name}}
     GlassPill("+ Folder",p){createFolderOpen=true}
    }
    Spacer(Modifier.height(3.dp))
    if(vertical){
     LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(7.dp),contentPadding=PaddingValues(bottom=24.dp)){
      items(shown,key={it.packageName},contentType={"glass-app-row"}){app->
       AppRowGlass(app,p,glass,iconScale,iconStyle,{openApp(context,app);recentPackages=(listOf(app.packageName)+recentPackages.filterNot{it==app.packageName}).take(12);save("recent",recentPackages.joinToString("|"))},{addToFolderPackage=app.packageName})
      }
     }
    }else{
     LazyRow(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=24.dp)){
      items(shown,key={it.packageName},contentType={"glass-app-tile"}){app->
       AppTileGlass(app,p,glass,iconScale,iconStyle,{openApp(context,app);recentPackages=(listOf(app.packageName)+recentPackages.filterNot{it==app.packageName}).take(12);save("recent",recentPackages.joinToString("|"))},{addToFolderPackage=app.packageName})
      }
     }
    }
   }
   AnimatedVisibility(clockExpanded,modifier=Modifier.fillMaxSize()){
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.base.copy(alpha=.98f),p.accent.copy(alpha=.35f),p.base))).clickable{clockExpanded=false},contentAlignment=Alignment.Center){
     Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.padding(24.dp)){
      Text("768 GLASS CLOCK",color=p.glow,fontSize=11.sp,letterSpacing=3.sp)
      Text(clockText(clockNow,use24Hour,showSeconds),color=p.text,fontSize=62.sp,fontWeight=FontWeight.ExtraLight,textAlign=TextAlign.Center)
      Text(clockNow.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),color=p.glow,fontSize=14.sp)
      Spacer(Modifier.height(24.dp));GlassPill("Clock settings",p){settingsOpen=true}
      Spacer(Modifier.height(10.dp));Text("Tap anywhere to close",color=p.glow.copy(alpha=.7f),fontSize=10.sp)
     }
    }
   }
  }
 }
 if(settingsOpen){
  AlertDialog(onDismissRequest={settingsOpen=false},containerColor=p.base,title={Text("768 Glass Studio",color=p.text)},text={
   Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Text("PREMIUM THEMES",color=p.glow,fontSize=10.sp,letterSpacing=1.5.sp)
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){themes.forEachIndexed{i,t->Box(Modifier.size(30.dp).clip(CircleShape).background(Brush.linearGradient(listOf(t.glow,t.accent,t.base))).border(2.dp,if(themeIndex==i)Color.White else Color.Transparent,CircleShape).clickable{themeIndex=i;save("theme",i)})}}
    Text("WALLPAPER STUDIO",color=p.glow,fontSize=10.sp,letterSpacing=1.5.sp)
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){wallpapers.forEachIndexed{i,w->Box(Modifier.size(42.dp,30.dp).clip(RoundedCornerShape(9.dp)).background(Brush.linearGradient(w)).border(2.dp,if(wallpaperIndex==i)Color.White else Color.Transparent,RoundedCornerShape(9.dp)).clickable{wallpaperIndex=i;save("wallpaper",i)})}}
    Text("ICON PACK",color=p.glow,fontSize=10.sp,letterSpacing=1.5.sp)
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Original","Glass tint","Mono").forEachIndexed{i,s->GlassPill(if(iconStyle==i)"✓ $s" else s,p){iconStyle=i;save("iconStyle",i)}}}
    Text("Glass transparency  ${(transparency*100).toInt()}%",color=p.text,fontSize=12.sp)
    Slider(value=transparency,onValueChange={transparency=it;save("glass",it)},valueRange=.06f.. .28f)
    Text("Icon scale  ${(iconScale*100).toInt()}%",color=p.text,fontSize=12.sp)
    Slider(value=iconScale,onValueChange={iconScale=it;save("iconScale",it)},valueRange=.8f..1.3f)
    SettingSwitch("24-hour clock",use24Hour,p){use24Hour=it;save("clock24",it)}
    SettingSwitch("Show seconds",showSeconds,p){showSeconds=it;save("seconds",it)}
    SettingSwitch("Double-tap clock / long-press settings",gesturesEnabled,p){gesturesEnabled=it;save("gestures",it)}
    Text("APP FOLDERS",color=p.glow,fontSize=10.sp,letterSpacing=1.5.sp)
    Text("Create a folder, select it above, then long-press an app to add it.",color=p.text,fontSize=11.sp)
    TextButton(onClick={settingsOpen=false;createFolderOpen=true}){Text("Create app folder",color=p.glow)}
   }
  },confirmButton={TextButton(onClick={settingsOpen=false}){Text("Done",color=p.glow)}},dismissButton={TextButton(onClick={themesOpen=!themesOpen}){Text("Quick themes",color=p.glow)}})
 }
 if(createFolderOpen){
  AlertDialog(onDismissRequest={createFolderOpen=false},containerColor=p.base,title={Text("New app folder",color=p.text)},text={
   Column{Text("Give your folder a name.",color=p.glow,fontSize=12.sp);Spacer(Modifier.height(8.dp));BasicTextField(value=folderDraft,onValueChange={folderDraft=it},singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=p.text),modifier=Modifier.fillMaxWidth().background(glass,RoundedCornerShape(10.dp)).padding(12.dp))}
  },confirmButton={TextButton(onClick={if(folderDraft.isNotBlank()){folders=folders+AppFolder(folderDraft.trim(),emptySet());selectedFolder=folderDraft.trim();folderDraft="";createFolderOpen=false}}){Text("Create",color=p.glow)}},dismissButton={TextButton(onClick={createFolderOpen=false}){Text("Cancel",color=p.glow)}})
 }
 if(addToFolderPackage!=null){
  AlertDialog(onDismissRequest={addToFolderPackage=null},containerColor=p.base,title={Text("Add app to folder",color=p.text)},text={
   Column{if(folders.isEmpty())Text("Create a folder first in Settings.",color=p.glow,fontSize=12.sp) else folders.forEach{folder->Text(folder.name,color=p.text,modifier=Modifier.fillMaxWidth().clickable{
    folders=folders.map{f->if(f.name==folder.name)f.copy(packages=f.packages+addToFolderPackage!!)else f};selectedFolder=folder.name;addToFolderPackage=null
   }.padding(12.dp))}}
  },confirmButton={TextButton(onClick={addToFolderPackage=null}){Text("Close",color=p.glow)}})
 }
}

private fun clockText(time:LocalDateTime,use24:Boolean,seconds:Boolean):String{
 val pattern=if(use24){if(seconds)"HH:mm:ss" else "HH:mm"}else{if(seconds)"hh:mm:ss a" else "hh:mm a"}
 return time.format(DateTimeFormatter.ofPattern(pattern))
}
private fun openApp(c:android.content.Context,a:AppEntry){
 val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(ComponentName(a.packageName,a.activityName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
 val opts=ActivityOptions.makeCustomAnimation(c,android.R.anim.fade_in,android.R.anim.fade_out).toBundle()
 runCatching{c.startActivity(i,opts)}
}
@Composable private fun GlassPill(label:String,p:Palette,onClick:()->Unit){
 Text(label,color=p.text,fontSize=10.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha=.10f)).border(1.dp,p.glow.copy(alpha=.45f),RoundedCornerShape(30.dp)).clickable(onClick=onClick).padding(horizontal=11.dp,vertical=8.dp))
}
@Composable private fun SettingSwitch(label:String,checked:Boolean,p:Palette,onChange:(Boolean)->Unit){
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,color=p.text,fontSize=12.sp,modifier=Modifier.weight(1f));Switch(checked=checked,onCheckedChange=onChange)}
}
@Composable private fun AppRowGlass(a:AppEntry,p:Palette,glass:Color,scale:Float,style:Int,onClick:()->Unit,onLongClick:()->Unit){
 Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Brush.horizontalGradient(listOf(glass,p.accent.copy(alpha=.10f),Color.White.copy(alpha=.035f)))).border(1.dp,Color.White.copy(alpha=.24f),RoundedCornerShape(17.dp)).combinedClickable(onClick=onClick,onLongClick=onLongClick).padding(horizontal=12.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
  Image(bitmap=a.icon.asImageBitmap(),contentDescription=a.label,modifier=Modifier.size((39*scale).dp),colorFilter=if(style==2)ColorFilter.tint(p.glow)else if(style==1)ColorFilter.tint(p.accent.copy(alpha=.8f))else null)
  Spacer(Modifier.width(13.dp));Text(a.label,color=p.text,fontSize=13.sp,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f));Text("⋯",color=p.glow,fontSize=19.sp)
 }
}
@Composable private fun AppTileGlass(a:AppEntry,p:Palette,glass:Color,scale:Float,style:Int,onClick:()->Unit,onLongClick:()->Unit){
 Column(Modifier.width(94.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(glass,p.accent.copy(alpha=.15f),p.base.copy(alpha=.65f)))).border(1.dp,Brush.linearGradient(listOf(Color.White.copy(alpha=.75f),p.glow.copy(alpha=.4f),Color.White.copy(alpha=.15f))),RoundedCornerShape(20.dp)).combinedClickable(onClick=onClick,onLongClick=onLongClick).padding(horizontal=5.dp,vertical=15.dp),horizontalAlignment=Alignment.CenterHorizontally){
  Image(bitmap=a.icon.asImageBitmap(),contentDescription=a.label,modifier=Modifier.size((45*scale).dp),colorFilter=if(style==2)ColorFilter.tint(p.glow)else if(style==1)ColorFilter.tint(p.accent.copy(alpha=.8f))else null)
  Spacer(Modifier.height(8.dp));Text(a.label,color=p.text,fontSize=10.sp,maxLines=2,textAlign=TextAlign.Center)
 }
}
