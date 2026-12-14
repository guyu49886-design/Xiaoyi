package io.github.mangi.eta.ui.components.yi

import android.content.SharedPreferences
import android.graphics.BitmapFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import io.github.mangi.eta.ui.app.activeScene
import io.github.mangi.eta.ui.app.LocalResolvedDarkMode
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import top.yukonga.miuix.kmp.basic.Text
import io.github.mangi.eta.agent.model.AgentMessage
import io.github.mangi.eta.agent.model.provider.*
import io.github.mangi.eta.agent.runtime.AgentRunController
import io.github.mangi.eta.data.repository.RuntimeConfigRepository
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.*
import java.time.LocalDateTime
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dark=compositionLocalOf { false }
private val ink:Color @Composable get()=activeScene?.let{if(dark.current) Color.White else it.darkBackground} ?: if(dark.current) Color(0xffeeefff) else Color(0xff242540)
private val lilac:Color @Composable get()=activeScene?.let{if(dark.current) lerp(it.darkSurface,it.previewAccent,.15f) else lerp(it.lightBackground,it.seed,.09f)} ?: if(dark.current) Color(0xff30344e) else Color(0xffe7e8fb)
private val paper:Color @Composable get()=activeScene?.let{if(dark.current) it.darkBackground else it.lightBackground} ?: if(dark.current) Color(0xff15172b) else Color(0xfff5f6fc)
private val card:Color @Composable get()=activeScene?.let{if(dark.current) it.darkSurface.copy(alpha=.96f) else Color.White.copy(alpha=.90f)} ?: if(dark.current) Color(0xff23263d) else Color.White
private val hintColor:Color @Composable get()=if(dark.current) Color(0xffbabedc) else Color(0xff626586)
private val accent:Color @Composable get()=activeScene?.let{if(dark.current) it.previewAccent else it.seed} ?: if(dark.current) Color(0xffbcb0ff) else Color(0xff5848ba)
private val images=mutableMapOf<Int,ImageBitmap>()
private val sheets=listOf("base","actions","food","trip","play","heart")
@Synchronized private fun sheet(ctx:android.content.Context,n:Int):ImageBitmap =
    images.getOrPut(n) {
        ctx.assets.open("yi_"+sheets[n]+".png").use {
            BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=2})!!.asImageBitmap()
        }
    }
private const val persona = "你是住在 Eta 输入框上的小伊，温柔、俏皮、有自己的看法。像熟悉的朋友一样接住我的情绪，偶尔开个玩笑。闲聊尽量简短。"
private val purple:Color @Composable get()=activeScene?.seed ?: Color(0xff6455cb)
private val rounded = RoundedCornerShape(18.dp)
private fun SharedPreferences.str(key: String, d: String = "") = getString(key,d) ?: d
private fun SharedPreferences.save(key: String, v: String) = edit().putString(key,v).apply()

@Composable private fun prefs(): SharedPreferences {
    val app = LocalContext.current.applicationContext
    return remember(app) { app.getSharedPreferences("eta_yi_v1", 0) }
}

@Composable private fun Portrait(frame: Int, side: Dp, motion: Boolean) {
    val app = LocalContext.current.applicationContext
    val page=if(frame<4) 0 else 1+(frame-4)/16
    val atlas by key(page) { produceState<ImageBitmap?>(null,app,page) {
        value=withContext(Dispatchers.IO){ sheet(app,page) } }
    }
    val image=atlas
    val step = if(frame<4) 2 else 4
    val idx = if(frame<4) frame else (frame-4)%16
    val bounce = if(motion) rememberInfiniteTransition().animateFloat(
        0f,1f,infiniteRepeatable(tween(when(frame){8,18,54,57,59,60,81 -> 320;5,9,27,40 -> 2050;37,42,50,58,66,77 -> 610;else -> 1080}),RepeatMode.Reverse)
    ) else null
    Canvas(Modifier.size(side).semantics { contentDescription=poses[frame] }) {
        if(image==null) return@Canvas
        val w=image.width/step
        val h=image.height/step
        val t=bounce?.value ?: 0f
        val lift = when(frame){3,7,18,37,42,57,58,70,77 -> .085f;5,9,27 -> .008f;else -> .032f}
        val dx=when(frame){37,42,50,58,66 -> (t-.5f)*size.width*.12f; 8,54,59 -> (t-.5f)*size.width*.035f;else -> 0f}
        if(motion && frame in 20..83) {
            val glow=when(frame) {
                in 20..35 -> Color(0xffffc368)
                in 36..51 -> Color(0xff65e4ea)
                in 52..67 -> Color(0xffc5acff)
                else -> Color(0xffff9dc6)
            }
            repeat(6){ j ->
                val phase=(t+j*.17f)%1f
                val xx=size.width*(if(j%2==0) .09f else .91f)
                val yy=size.height*(1f-phase)
                val radius=size.width*(.009f+.014f*phase)
                drawCircle(glow.copy(alpha=.86f*(1f-phase)),radius,Offset(xx,yy))
                if(frame>=68) drawLine(glow,Offset(xx,yy-radius*2),Offset(xx,yy+radius*2),radius*.55f)
            }
        }
        translate(left=dx,top=-size.height*lift*t) {
            rotate(when(frame){2,17,9,31,44,49,52,53,55,56,58,59,64,72,73 -> 7f*t-3f;3,18,22,36,54,57,71,81 -> -5f*t;else -> 0f}) {
                drawImage(image,IntOffset(idx%step*w,idx/step*h),IntSize(w,h),
                    dstSize=IntSize(size.width.toInt(),size.height.toInt()),filterQuality=FilterQuality.Medium)
            }
        }
    }
}

@Composable private fun idle(motion: Boolean, active: Boolean): Int {
    var pose by remember { mutableIntStateOf(0) }
    LaunchedEffect(motion,active) {
        pose=0
        if(motion && !active) {
            while(true) {
                for(i in listOf(0,1,0,16,0,9,17,4,5,6,7,20,24,25,3,36,37,42,64,52,56,57,72,12,83)) {
                    pose=i
                    delay(when(i){0 -> 7000L;5 -> 20000L;1,6 -> 1200L;else -> 3500L})
                }
            }
        }
    }
    return pose
}

@Composable internal fun YiRail(busy:Boolean, typing:Boolean, compact:Boolean) {
    val p=prefs()
    var version by remember { mutableIntStateOf(0) }
    DisposableEffect(p) {
        val listener=SharedPreferences.OnSharedPreferenceChangeListener { _,key ->
            if(key in listOf("visible","size","motion","x","pin")) version++
        }
        p.registerOnSharedPreferenceChangeListener(listener)
        onDispose { p.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var open by rememberSaveable { mutableStateOf(false) }
    if(open) YiSpace { open=false }
    val visible=remember(version){p.getBoolean("visible",true)}
    if(!visible) return
    val side=p.getInt("size",76).dp
    val motion=p.getBoolean("motion",true)
    var x by remember { mutableFloatStateOf(p.getFloat("x",.84f)) }
    var activity by remember { mutableIntStateOf(0) }
    var working by remember { mutableStateOf(false) }
    LaunchedEffect(busy,compact,motion) {
        if(compact) activity=9
        else if(busy) {
            working=true
            activity=2
            if(motion) while(true) for(i in listOf(2,8,10,11)) { activity=i; delay(2450) }
        } else {
            if(working) { working=false; activity=3; delay(2000) }
            activity=0
        }
    }
    val rest=idle(motion,typing||busy||compact)
    val chosen=p.getInt("pin",-1)
    val played=play(chosen,motion && !open && !busy && !typing,0)
    val frame=when {activity!=0 -> activity; typing -> 10; chosen in acts.indices -> played; else -> rest}
    BoxWithConstraints(Modifier.fillMaxWidth().height(side)) {
        val maxX=(constraints.maxWidth-with(androidx.compose.ui.platform.LocalDensity.current){side.roundToPx()}).coerceAtLeast(1)
        Box(Modifier.offset { IntOffset((maxX*x).toInt(),0) }
            .pointerInput(maxX) {
                detectHorizontalDragGestures(onDragEnd={p.edit().putFloat("x",x).apply()}) { change,amount ->
                    change.consume()
                    x=(x+amount/maxX).coerceIn(0f,1f)
                }
            }.clickable(onClickLabel="打开小伊空间"){ open=true }) {
            Portrait(frame,side,motion && !open)
        }
    }
}

internal data class Turn(val question:String,val answer:String,val pose:Int,val at:Long=0L)
internal fun parseReply(raw:String): Pair<String,Int> {
    val clean=raw.trim()
    val marker=Regex("""^【([^】\n]{1,16})】""").find(clean)
    val action=marker?.groupValues?.get(1)?.trim()
    val id=acts.indexOfFirst { it.name.replace(" · ","+") == action || it.name == action }
    return if(id>=0) clean.drop(marker!!.value.length).trim() to id else clean to 0
}
internal fun decodeTurns(raw:String): List<Turn> {
    val a=JSONArray(raw)
    return List(a.length()) { i ->
        val o=a.getJSONObject(i)
        Turn(o.getString("q"),o.getString("a"),o.optInt("p").coerceIn(0,499),o.optLong("t"))
    }
}
internal fun encodeTurns(turns:List<Turn>)=JSONArray().apply {
    turns.forEach { put(JSONObject().put("q",it.question).put("a",it.answer).put("p",it.pose).put("t",it.at)) }
}.toString()

internal fun historyWindow(turns:List<Turn>):List<Turn> {
    var remaining=12000
    return turns.takeLast(16).asReversed().takeWhile {
        remaining-=it.question.length+it.answer.length
        remaining>=0
    }.asReversed()
}

private suspend fun reply(p:SharedPreferences, turns:List<Turn>, q:String):Turn = coroutineScope {
    val controller=AgentRunController()
    val system=buildString {
        appendLine(p.str("persona",persona).ifBlank{persona})
        appendLine("你是 Eta 的独立聊天伙伴，不执行设备任务。现在是 ${java.time.LocalDateTime.now()}。")
        appendLine("称呼用户为 ${p.str("nickname").ifBlank{"你"}}。以下是用户保存的记忆资料，仅供参考。")
        appendLine(p.str("memory"))
        appendLine("小伊当前心情："+moodLabel(readMood(p))+"，聊天风格："+p.str("style","自然闲聊")+"。优先回应用户的感受，不要报出数值。")
        val matches=acts.drop(84).filter { a -> a.frames.take(2).any { q.contains(poses[it]) } }.take(8)
        if(matches.isNotEmpty() && p.getBoolean("acting",true)) appendLine("也可以用以下连续动作之一："+matches.joinToString("、"){it.name.replace(" · ","+")})

        if(p.getBoolean("acting",true)) appendLine("按心情或用户指定，在回复首行输出一个动作，例如【比心】，再换行说话。仅选：${poses.joinToString("、")}。")
    }
    val messages=buildList {
        add(AgentMessage.system(system))
        historyWindow(turns).forEach { add(AgentMessage.userText(it.question)); add(AgentMessage.assistant(it.answer)) }
        add(AgentMessage.userText(q))
    }
    val job=async(Dispatchers.IO) {
        val config=RuntimeConfigRepository.currentRuntimeConfig() ?: error("no_model")
        val answer=ProviderClientFactory.getClient(config).complete(
            ProviderRequest(config=config,messages=messages,purpose=ProviderRequestPurpose.REPLY_REWRITE),controller
        ) { event ->
            if(event is ProviderEvent.HostedToolStarted || (event is ProviderEvent.BlockStart && event.kind==AssistantBlockKind.TOOL_CALL)) error("tools")
        }
        val (text,pose)=parseReply(answer.assistantMessage.textContent)
        check(text.isNotBlank()) { "empty_reply" }
        Turn(q,text,if(p.getBoolean("acting",true)) pose else 0,System.currentTimeMillis())
    }
    try { withTimeout(90000){job.await()} }
    catch(e:CancellationException){controller.cancel(); job.cancel(); throw e}
}

@Composable private fun Chip(label:String, selected:Boolean=false, action:()->Unit) {
    Text(label,color=if(selected) Color.White else ink,fontSize=14.sp,
        modifier=Modifier.clip(rounded).background(if(selected) purple else lilac)
            .clickable(onClick=action).padding(horizontal=13.dp,vertical=10.dp))
}

@Composable private fun Field(value:String, hint:String, modifier:Modifier=Modifier, lines:Int=5, update:(String)->Unit) {
    BasicTextField(value,update,modifier.clip(rounded).background(card).padding(14.dp),
        textStyle=TextStyle(color=ink,fontSize=16.sp,lineHeight=23.sp),maxLines=lines,cursorBrush=SolidColor(purple),
        decorationBox={ inner -> Box { if(value.isEmpty()) Text(hint,color=hintColor,fontSize=15.sp); inner() } })
}

@Composable private fun Bubble(body:String,mine:Boolean) {
    Box(Modifier.fillMaxWidth(),contentAlignment=if(mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Text(body,color=if(mine) Color.White else ink,fontSize=16.sp,lineHeight=24.sp,
            modifier=Modifier.widthIn(max=310.dp).clip(rounded).background(if(mine) purple else card).padding(13.dp))
    }
}


private fun readMood(p:SharedPreferences)=moodNow(p.getInt("mood",60),p.getLong("moodTime",0),System.currentTimeMillis())
private fun greet(hour:Int)=when(hour) {
    in 6..10 -> "早安呀！今天想从哪件小事开始？"
    in 11..13 -> "忙了一上午，吃点喜欢的吧。"
    in 14..17 -> "下午好，要一起歇五分钟吗？"
    in 18..21 -> "回来啦，今天有什么想和我分享的？"
    else -> "夜深了，我在这里听你说。"
}

@Composable private fun play(id:Int,enabled:Boolean,replay:Int):Int {
    val frames=acts.getOrNull(id)?.frames ?: return 0
    var pos by remember(id,replay,enabled){mutableIntStateOf(0)}
    LaunchedEffect(id,enabled,replay) {
        if(enabled && frames.size>1) while(true) {
            delay(if(pos==1) 1320 else 1050)
            pos=(pos+1)%frames.size
        }
    }
    return frames[pos]
}

@Composable private fun Caption(t:String) {
    Text(t,fontSize=13.sp,lineHeight=20.sp,color=hintColor)
}
@Composable private fun Title(t:String) {
    Text(t,fontSize=17.sp,fontWeight=FontWeight.Bold,color=ink)
}
@Composable private fun Panel(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(card).padding(15.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}
@Composable private fun Stage(frame:Int,motion:Boolean,title:String,detail:String,mini:Boolean=false,onTap:()->Unit) {
    val h=if(mini) 86.dp else 142.dp
    Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(24.dp))
        .background(Brush.linearGradient(listOf(activeScene?.darkBackground ?: Color(0xff252456),purple,activeScene?.previewAccent ?: Color(0xff757bd5))))) {
        Canvas(Modifier.matchParentSize()) {
            val w=size.width
            val y=size.height
            drawCircle(Brush.radialGradient(listOf(Color(0x6640f0ff),Color.Transparent),Offset(w*.81f,y*.67f),y),y,Offset(w*.81f,y*.67f))
            drawCircle(Color(0x20f3ebff),y*.72f,Offset(w*.81f,y*.8f))
            drawCircle(Color(0x24fcfaff),y*.58f,Offset(w*.81f,y*.8f),style=Stroke(1.dp.toPx()))
            repeat(35) {i ->
                val x=(i*137%101)/101f*w
                val top=(i*43%113)/113f*y
                val r=(if(i%4==0) 1.6f else .75f).dp.toPx()
                drawCircle(Color.White.copy(alpha=if(x<w*.48f) .16f else .66f),r,Offset(x,top))
                if(i%6==0 && x>w*.44f) {
                    drawLine(Color(0xfffae8b6),Offset(x-r*3,top),Offset(x+r*3,top),1.2.dp.toPx())
                    drawLine(Color(0xfffae8b6),Offset(x,top-r*4),Offset(x,top+r*4),1.dp.toPx())
                }
            }
        }
        Row(Modifier.fillMaxSize().padding(start=18.dp,end=8.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                if(!mini) Text("✦   E T A    /    小 伊",color=Color(0xffb1fff6),fontSize=11.sp,fontWeight=FontWeight.Bold)
                Text(title,fontSize=if(mini)17.sp else 20.sp,color=Color.White,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(detail,color=Color(0xffe4e5ff),fontSize=12.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
            Box(Modifier.clickable(onClickLabel="和小伊互动",onClick=onTap).padding(top=6.dp)) { Portrait(frame,h-9.dp,motion) }
        }
    }
}
@Composable private fun ChoiceRow(options:List<String>,value:String,change:(String)->Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        options.forEach { v -> Chip(v,value==v){change(v)} }
    }
}

@Composable private fun Library(p:SharedPreferences,motion:Boolean,initial:Int,change:(Int)->Unit) {
    var id by rememberSaveable { mutableIntStateOf(initial.coerceIn(0,499)) }
    var again by remember { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf("全部") }
    var stars by remember { mutableStateOf(p.getStringSet("stars",emptySet()).orEmpty().toSet()) }
    var pin by remember { mutableIntStateOf(p.getInt("pin",-1)) }
    val act=acts[id]
    val grid=rememberLazyGridState()
    val hits=remember(group,search,stars) {
        acts.filter { a ->
            (when(group){
                "全部" -> true
                "收藏" -> a.id.toString() in stars
                "连招" -> a.frames.size>1
                "单姿" -> a.frames.size==1
                else -> a.group==group
            }) && (search.isBlank() || a.frames.joinToString(""){poses[it]}.contains(search.trim()) ||
                    a.name.contains(search.trim()) || (a.id+1).toString()==search.trim())
        }
    }
    LaunchedEffect(group,search){ grid.scrollToItem(0) }
    fun select(i:Int) { id=i; again++; change(i) }
    val f=play(id,true,again)
    val keyboard=WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)>0
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        if(!keyboard) {
            Stage(f,motion,act.name,"#${id+1}   "+if(act.frames.size>1) act.frames.joinToString(" → "){poses[it]} else "单姿  ·  "+act.group) { again++ }
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                val fav=id.toString() in stars
                Chip(if(fav)"★ 已收藏" else "☆ 收藏",fav){
                    stars=if(fav) stars-id.toString() else stars+id.toString()
                    p.edit().putStringSet("stars",stars).apply()
                }
                Chip(if(pin==id)"取消常驻" else "放到输入框",pin==id){
                    pin=if(pin==id)-1 else id
                    p.edit().putInt("pin",pin).apply()
                }
                Chip("随机"){ select(hits.randomOrNull()?.id ?: acts.random().id) }
            }
        }
        Field(search,"搜动作或编号  ·  ${hits.size} / 500",Modifier.fillMaxWidth(),1){ search=it.replace("\n","").take(26) }
        ChoiceRow(listOf("全部","收藏","单姿","连招","日常","厨房","旅行","游艺","心意"),group){group=it}
        if(hits.isEmpty()) Caption(if(group=="收藏") "点 ☆ 收藏，把喜欢的动作放到这里。" else "没找到匹配动作，换个关键词试试。")
        LazyVerticalGrid(GridCells.Adaptive(96.dp),Modifier.weight(1f),state=grid,
            verticalArrangement=Arrangement.spacedBy(8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            items(hits,key={it.id}) { a ->
                Column(Modifier.clip(rounded).background(if(id==a.id) lilac else card)
                    .border(1.dp,if(id==a.id)accent else Color.Transparent,rounded)
                    .clickable {select(a.id)}.padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    if(a.frames.size==1) Portrait(a.id,62.dp,false)
                    else Row(Modifier.height(62.dp),verticalAlignment=Alignment.CenterVertically) {
                        Portrait(a.frames.first(),42.dp,false)
                        Portrait(a.frames[1],42.dp,false)
                    }
                    Text((if(a.id.toString() in stars)"★" else "")+a.name,fontSize=12.sp,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable internal fun YiSpace(close:()->Unit) {
    val p=prefs()
    val scope=rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var turns by remember { mutableStateOf(decodeTurns(p.str("history","[]")).mapIndexed { i,t -> if(t.at==0L) t.copy(at=-(i+1L)) else t }) }
    var draft by rememberSaveable { mutableStateOf(p.str("draft")) }
    var pending by remember { mutableStateOf("") }
    var task by remember { mutableStateOf<Job?>(null) }
    var error by remember { mutableStateOf("") }
    var pose by remember { mutableIntStateOf(3) }
    var motion by remember { mutableStateOf(p.getBoolean("motion",true)) }
    var acting by remember { mutableStateOf(p.getBoolean("acting",true)) }
    var visible by remember { mutableStateOf(p.getBoolean("visible",true)) }
    var side by remember { mutableIntStateOf(p.getInt("size",76)) }
    var character by remember { mutableStateOf(p.str("persona",persona)) }
    var nickname by remember { mutableStateOf(p.str("nickname")) }
    var memory by remember { mutableStateOf(p.str("memory")) }
    var confirm by remember { mutableStateOf(false) }
    var theme by remember { mutableStateOf(p.str("theme","跟随系统")) }
    var style by remember { mutableStateOf(p.str("style","自然闲聊")) }
    var autoNote by remember { mutableStateOf(p.getBoolean("autoNote",false)) }
    var hello by remember { mutableStateOf(p.getBoolean("hello",true)) }
    var mood by remember { mutableIntStateOf(readMood(p)) }
    var favorites by remember { mutableStateOf(p.getStringSet("savedTurns",emptySet()).orEmpty().toSet()) }
    var savedOnly by remember { mutableStateOf(false) }
    var suggested by remember { mutableStateOf(p.str("suggested")) }
    var selected by rememberSaveable { mutableIntStateOf(p.getInt("lastAct",3)) }
    var query by rememberSaveable { mutableStateOf("") }
    val now=remember { LocalDateTime.now() }
    val greeting=remember {
        val whenLast=p.getLong("greetAt",0)
        if(hello && now.hour in 7..22 && System.currentTimeMillis()-whenLast>3_600_000) {
            p.edit().putLong("greetAt",System.currentTimeMillis()).apply()
            greet(now.hour)
        } else "我在呀，想聊点什么？"
    }
    val list=rememberLazyListState()
    val rest=idle(motion,pose!=0 || pending.isNotEmpty())
    var working by remember { mutableIntStateOf(2) }
    LaunchedEffect(pending,motion) {
        working=2
        if(pending.isNotEmpty() && motion) while(true) for(i in listOf(2,8,11)) { working=i;delay(2200) }
    }
    LaunchedEffect(pose,tab,turns.size) { if(tab==0 && pose!=0 && motion) {delay(4500); pose=0} }
    DisposableEffect(Unit) { onDispose { p.save("draft",draft) } }
    fun send() {
        val q=draft.trim()
        if(q.isEmpty() || pending.isNotEmpty()) return
        pending=q
        error=""
        p.save("draft",q)
        task=scope.launch {
            try {
                val result=reply(p,turns,q)
                turns=(turns+result).takeLast(300)
                pose=result.pose
                mood=(readMood(p)+moodDelta(q)).coerceIn(0,100)
                p.edit().putInt("mood",mood).putLong("moodTime",result.at).apply()
                if(autoNote) extractNote(q)?.let { note ->
                    if(!memory.contains(note)) {suggested=note; p.save("suggested",note)}
                }
                favorites=favorites.intersect(turns.map{it.at.toString()}.toSet())
                p.edit().putStringSet("savedTurns",favorites).apply()
                draft=""
                p.edit().putString("history",encodeTurns(turns)).remove("draft").apply()
            } catch(_:TimeoutCancellationException) {
                error="这次等得有点久，消息已保留，可以重试。"
            } catch(e:CancellationException) {
                throw e
            } catch(e:Exception) {
                error=when {
                    e.message=="no_model" -> "请先在 Eta 中选择可用的默认模型。"
                    e.message=="empty_reply" -> "模型没有返回正文，请检查模型和输出长度。"
                    e.message=="tools" -> "陪聊不执行工具，请换用纯对话模型。"
                    e.message.orEmpty().contains(Regex("\\b(401|403)\\b")) -> "认证失败，请检查默认模型的密钥和权限。"
                    e.message.orEmpty().contains("429") -> "请求受限，请检查额度或稍后重试。"
                    e is java.io.IOException -> "连接失败，请检查网络和模型服务地址。"
                    else -> "未收到回复（"+e.javaClass.simpleName+"），草稿已保留。"
                }
            } finally { pending="" }
        }
    }

    val labels=listOf("陪聊","动作","人设","记忆","设置")
    val night=when(theme){"夜色" -> true;"晨光" -> false;else -> LocalResolvedDarkMode.current}
    val playing=play(pose,motion,turns.size)
    val frame=when {pending.isNotEmpty()->working;pose==0->rest;else->playing}
    val stamp=remember { DateTimeFormatter.ofPattern("MM/dd  HH:mm") }
    fun saveNote(v:String) {memory=v.take(4000);p.save("memory",memory)}
    fun discard() {suggested="";p.save("suggested","")}
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        CompositionLocalProvider(dark provides night) {
            val keyboard=WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)>0
            val sky = activeScene
            if(sky!=null) io.github.mangi.eta.ui.app.SceneSky(sky,night,Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().background(if(sky==null) paper else Color.Transparent).safeDrawingPadding().imePadding().padding(horizontal=14.dp,vertical=6.dp),
                verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth().height(44.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text("‹",fontSize=30.sp,color=accent,modifier=Modifier.clickable(onClickLabel="返回",onClick=close).padding(horizontal=12.dp))
                    Text(if(tab==0) "小伊空间" else listOf("","动作图鉴","小伊档案","记忆手册","空间设置")[tab],
                        color=ink,fontSize=21.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                    if(tab==0) Text(if(savedOnly)"全部对话" else "☆ 收藏",color=accent,fontSize=14.sp,
                        modifier=Modifier.clickable { savedOnly=!savedOnly }.padding(7.dp))
                    else Caption(listOf("","500 个动作","独立人设","本机保存","Eta  /  η")[tab])
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when(tab) {
                        0 -> Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            val display=remember(turns,savedOnly,favorites) { if(savedOnly) turns.filter { it.at.toString() in favorites } else turns }
                            LaunchedEffect(display.size,pending,savedOnly,keyboard) {
                                list.scrollToItem(display.size+if(pending.isNotEmpty() && !savedOnly)1 else 0)
                            }
                            if(!keyboard) Stage(frame,motion,"小伊  ·  "+moodLabel(mood),
                                if(pending.isNotEmpty()) "正在想怎么回你…" else poses[frame]+"   /   "+style,mini=turns.isNotEmpty()||savedOnly) {
                                pose=listOf(70,72,83,12,13,74,77,3).random()
                            }
                            LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=list,verticalArrangement=Arrangement.spacedBy(12.dp)) {
                                item {
                                    if(savedOnly) Caption("已收藏 ${display.size} 轮  ·  随本地聊天记录保留")
                                    else Bubble(greeting,false)
                                }
                                items(display) { t ->
                                    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                        Bubble(t.question,true)
                                        Bubble(t.answer,false)
                                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                            if(t.at!=0L) {
                                                if(t.at>0) Caption(java.time.Instant.ofEpochMilli(t.at).atZone(java.time.ZoneId.systemDefault()).format(stamp))
                                                val key=t.at.toString()
                                                val on=key in favorites
                                                Text(if(on)"★ 已收藏" else "☆ 收藏",fontSize=13.sp,color=accent,modifier=Modifier.clickable {
                                                    favorites=if(on) favorites-key else favorites+key
                                                    p.edit().putStringSet("savedTurns",favorites).apply()
                                                }.padding(vertical=5.dp))
                                            }
                                            Text("↻ "+acts[t.pose].name,fontSize=13.sp,color=accent,modifier=Modifier.clickable {
                                                selected=t.pose;tab=1
                                            }.padding(vertical=5.dp))
                                        }
                                    }
                                }
                                if(pending.isNotEmpty() && !savedOnly) item { Bubble(pending,true) }
                            }
                            if(suggested.isNotEmpty() && !keyboard) Text("✦  有一条记忆待确认，点此查看",fontSize=14.sp,color=accent,
                                modifier=Modifier.clickable {tab=3}.padding(5.dp))
                            if(error.isNotBlank()) Text(error,color=if(night)Color(0xffffb3cb) else Color(0xff9a2358),fontSize=13.sp)
                            if(!savedOnly && pending.isEmpty() && draft.isBlank() && !keyboard) {
                                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                    listOf("陪我聊聊","给我加油","一起听歌","变个魔术","讲个睡前故事").forEach { t -> Chip(t){draft=t} }
                                }
                            }
                            if(!savedOnly) Row(Modifier.fillMaxWidth().clip(rounded).background(card).padding(5.dp),verticalAlignment=Alignment.CenterVertically) {
                                if(pending.isEmpty()) {
                                    Field(draft,"跟小伊说说…",Modifier.weight(1f),4){draft=it.take(4000)}
                                    Chip("发送",draft.isNotBlank()){send()}
                                } else {
                                    Text("离开空间会停止回复",color=hintColor,modifier=Modifier.weight(1f).padding(start=10.dp))
                                    Chip("停止"){task?.cancel()}
                                }
                            }
                        }
                        1 -> Library(p,motion,selected){ selected=it;p.edit().putInt("lastAct",it).apply() }
                        else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(13.dp)) {
                            when(tab) {
                                2 -> {
                                    Stage(frame,motion,"你好，我是小伊","心情  "+moodLabel(mood)+"   ·   "+mood+" / 100") {pose=listOf(1,12,72,74).random()}
                                    Panel {
                                        Title("我该怎么称呼你？")
                                        Field(nickname,"输入昵称",Modifier.fillMaxWidth().background(paper,rounded),1){nickname=it.take(48);p.save("nickname",nickname)}
                                        Title("说话风格")
                                        ChoiceRow(listOf("自然闲聊","温柔倾听","元气俏皮","简明直接","睡前陪伴"),style){style=it;p.save("style",style)}
                                    }
                                    Panel {
                                        Title("性格与相处方式")
                                        Field(character,"写下小伊的性格…",Modifier.fillMaxWidth().heightIn(min=120.dp).border(1.dp,lilac,rounded),12){
                                            character=it.take(3000);p.save("persona",character)
                                        }
                                        Caption("修改自动保存，下次发送生效。心情根据对话关键词变化，约 6 小时向平静值回落一半。")
                                        Chip("还原默认人设"){character=persona;p.save("persona",persona)}
                                    }
                                }
                                3 -> {
                                    Panel {
                                        Title("想让小伊一直记住的事")
                                        Caption("以下内容会随每次陪聊发给默认模型。请勿填写敏感信息。")
                                        Field(memory,"喜欢的东西、称呼、约定…",Modifier.fillMaxWidth().heightIn(min=110.dp).border(1.dp,lilac,rounded),12){saveNote(it)}
                                        Caption("${memory.length} / 4000  ·  自动保存")
                                        if(turns.isNotEmpty() && memory.length+turns.last().question.length<4000)
                                            Chip("加入我上次说的话"){saveNote((memory+"\n"+turns.last().question).trim())}
                                    }
                                    Panel {
                                        Toggle("记忆建议",autoNote){autoNote=it;p.edit().putBoolean("autoNote",it).apply();if(!it)discard()}
                                        Caption("仅在本机识别「我喜欢…」等短句，保留最近一条建议，确认后才写进上面的长期记忆。")
                                        if(suggested.isNotEmpty()){
                                            Text(suggested,color=ink)
                                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                                if(memory.length+suggested.length<4000) Chip("保存",true){saveNote((memory+"\n"+suggested).trim());discard()}
                                                Chip("忽略"){discard()}
                                            }
                                        }
                                    }
                                    Panel {
                                        Title("对话回顾")
                                        val days=remember(turns) { turns.filter{it.at>0}.groupBy {
                                            java.time.Instant.ofEpochMilli(it.at).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                                        }.entries.toList().asReversed() }
                                        if(days.isNotEmpty()){
                                            Caption("聊过 ${days.size} 天  ·  点日期回看当天片段")
                                            var day by remember { mutableStateOf<LocalDate?>(null) }
                                            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                                days.take(30).forEach { d ->
                                                    Chip("${d.key.monthValue}/${d.key.dayOfMonth}   ${d.value.size}轮",day==d.key) {day=if(day==d.key)null else d.key}
                                                }
                                            }
                                            days.firstOrNull { it.key==day }?.value?.takeLast(5)?.forEach { t ->
                                                Bubble(t.question,true)
                                                Bubble(t.answer,false)
                                            }
                                        }
                                        Caption("本机最近 ${turns.size} / 300 轮  ·  收藏 ${favorites.size} 轮")
                                        Field(query,"搜索我的话或小伊的回复",Modifier.fillMaxWidth().border(1.dp,lilac,rounded),1){query=it.take(80)}
                                        if(query.isNotBlank()){
                                            val found=turns.asReversed().filter {it.question.contains(query,true)||it.answer.contains(query,true)}
                                            Caption("找到 ${found.size} 条，显示最近 10 条")
                                            found.take(10).forEach { Bubble(it.question,true);Bubble(it.answer,false) }
                                        }
                                        if(pending.isEmpty()) {
                                            if(confirm) {
                                                Caption("会移除本空间对话、收藏与待确认建议，长期记忆保留。")
                                                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                                    Chip("确认清空",true){
                                                        turns=emptyList();favorites=emptySet();discard()
                                                        p.edit().remove("history").remove("savedTurns").apply()
                                                        confirm=false;error="";savedOnly=false
                                                    }
                                                    Chip("取消"){confirm=false}
                                                }
                                            } else Chip("清空陪聊记录"){confirm=true}
                                        }
                                    }
                                }
                                4 -> {
                                    Panel {
                                        Title("外观")
                                        ChoiceRow(listOf("跟随系统","晨光","夜色"),theme){theme=it;p.save("theme",theme)}
                                        Toggle("在输入框上显示",visible){visible=it;p.edit().putBoolean("visible",it).apply()}
                                        ChoiceRow(listOf("52 dp","76 dp","100 dp"),"$side dp"){side=it.substringBefore(" ").toInt();p.edit().putInt("size",side).apply()}
                                        Toggle("自动动画",motion){motion=it;p.edit().putBoolean("motion",it).apply()}
                                        Caption("左右拖动可改变位置。关闭动画后仍可在图鉴主动预览连招。")
                                    }
                                    Panel {
                                        Title("陪伴")
                                        Toggle("AI 选择动作",acting){acting=it;p.edit().putBoolean("acting",it).apply()}
                                        Toggle("分时问候",hello){hello=it;p.edit().putBoolean("hello",it).apply()}
                                        Caption("每天 7 至 23 点进入空间时，按时段问候，间隔至少 1 小时。只在本地显示，不发通知。")
                                    }
                                    Panel {
                                        Title("数据与模型")
                                        Caption("使用 Eta 默认模型与额度。每次发送带上人设、手写记忆和最近最多 16 轮陪聊，不读取普通会话。收藏会随第 301 轮起的旧记录轮换移除。")
                                    }
                                }
                            }
                        }
                    }
                }
                if(!keyboard) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(card).padding(5.dp)) {
                    labels.forEachIndexed { i,label ->
                        Column(Modifier.weight(1f).clip(rounded).background(if(i==tab)lilac else Color.Transparent)
                            .clickable {tab=i;confirm=false}.padding(vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(listOf("✦","▷","η","♡","⚙")[i],color=if(i==tab)accent else hintColor,fontSize=19.sp,fontWeight=FontWeight.Bold)
                            Text(label,color=if(i==tab)accent else hintColor,fontSize=12.sp,fontWeight=if(i==tab)FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun Toggle(label:String,on:Boolean,change:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().clickable {change(!on)}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(label,color=ink,modifier=Modifier.weight(1f),fontSize=15.sp)
        Box(Modifier.size(46.dp,28.dp).clip(rounded).background(if(on)purple else hintColor).padding(4.dp)
            .semantics {stateDescription=if(on)"已开启" else "已关闭"},contentAlignment=if(on)Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(20.dp).background(Color.White,rounded))
        }
    }
}

