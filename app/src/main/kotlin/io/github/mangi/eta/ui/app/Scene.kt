package io.github.mangi.eta.ui.app

import androidx.compose.foundation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import top.yukonga.miuix.kmp.basic.Text

internal val activeScene: EtaThemePreset?
    @Composable get() = LocalAppearanceSettings.current.themePreset.definition()

@Composable
internal fun SceneSky(p: EtaThemePreset, night: Boolean, modifier: Modifier = Modifier, reading: Boolean = false, ambient: Boolean = false) {
    val black=night && LocalAppearanceSettings.current.pureBlackEnabled
    val base = if (black) Color.Black else if (night) p.darkBackground else p.lightBackground
    val pulse = if(ambient && !reading) rememberInfiniteTransition(label="sky").animateFloat(
        initialValue=0f,targetValue=1f,animationSpec=infiniteRepeatable(tween(6000),RepeatMode.Reverse),label="glow"
    ) else null
    val light = p.previewAccent
    val index = LocalAppearanceSettings.current.themePreset.ordinal
    Canvas(modifier.background(base)) {
        val w = size.width
        val h = size.height
        val strength = (if (reading) 0.55f else 1f) * (if(black) .55f else 1f)
        val phase = pulse?.value ?: .5f
        fun glow(x: Float, y: Float, radius: Float, c: Color, amount: Float) {
            val at = Offset(w*x, h*y)
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha=amount*strength),c.copy(alpha=0f)),at,radius),radius,at)
        }
        glow(.04f,.03f,w*.88f,p.seed,if(night) .42f else .18f)
        glow(.94f,.65f+phase*.07f,w*.86f,light,if(night) .24f else .48f)
        glow(.23f,.84f,w*.57f,if(night) p.seed else Color.White,if(night) .36f else .74f)
        val ink = if(night) light else p.seed
        val mid = .64f + (index%4)*.045f
        repeat(5) { i ->
            val q=i*.011f
            val curve=Path().apply {
                moveTo(-.05f*w,h*(mid+.06f+q))
                cubicTo(.32f*w,h*(mid-.23f+q*2),.63f*w,h*(mid+.31f-q),1.12f*w,h*(mid-.17f+q))
            }
            drawPath(curve,ink.copy(alpha=(.13f-i*.016f)*strength),style=Stroke(.65.dp.toPx()))
        }
        val radius = minOf(w*.44f,h*.31f)
        drawCircle(ink.copy(alpha=.13f*strength),radius,Offset(w*.78f,h*.65f),style=Stroke(.7.dp.toPx()))
        if(h>w && index in listOf(3,5,8,10)) {
            for (i in 1..3) {
                val a = (.55f+i*1.23f+phase*.13f)
                val dot=Offset(w*.78f+kotlin.math.cos(a)*radius,h*.65f+kotlin.math.sin(a)*radius)
                drawCircle(ink.copy(alpha=.42f*strength),(2+i).dp.toPx(),dot)
                drawCircle(ink.copy(alpha=.24f*strength),(5+i).dp.toPx(),dot,style=Stroke(.6.dp.toPx()))
            }
        }
        repeat(if (h>w) 42 else 16) { i ->
            val x=w*((i*47+index*13)%103)/103f
            val y=h*((i*37+i*i*3+index*7)%113)/113f
            val r=if(i%5==0) 3.dp.toPx() else .95.dp.toPx()
            val c=ink.copy(alpha=(if (night) .50f else .31f)*strength*(if(i%2==0) .4f+.6f*phase else 1f-.6f*phase))
            if (i%5!=0) drawCircle(c,r,Offset(x,y)) else {
                val petal=Path().apply {
                    moveTo(x-r,y); quadraticTo(x,y,x,y-r*1.65f); quadraticTo(x,y,x+r,y)
                    quadraticTo(x,y,x,y+r*1.65f); quadraticTo(x,y,x-r,y)
                }
                drawPath(petal,c)
            }
        }
    }
}

@Composable
internal fun SceneBanner(compact:Boolean=false) {
    val p=activeScene ?: return
    val night=LocalResolvedDarkMode.current
    val name=stringResource(p.name)
    val shape=RoundedCornerShape(22.dp)
    Box(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp)
        .height(if(compact) 98.dp else 122.dp).clip(shape).border(1.dp,p.previewAccent.copy(alpha=.45f),shape)) {
        SceneSky(p,night,Modifier.matchParentSize())
        Image(painterResource(p.artwork),null,Modifier.align(Alignment.CenterEnd).fillMaxWidth(.52f).fillMaxHeight(),
            contentScale=ContentScale.Fit)
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.53f).padding(start=18.dp),
            verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(name.substringBefore(" · "),color=if(night) p.previewAccent else p.seed,
                fontSize=13.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
            Text(name.substringAfter(" · ","Eta"),color=if(night) Color.White else p.darkBackground,
                fontSize=20.sp,fontWeight=FontWeight.Bold,maxLines=1)
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                listOf(p.seed,p.previewAccent,Color.White).forEach {
                    Box(Modifier.size(15.dp,4.dp).background(it,RoundedCornerShape(2.dp)))
                }
            }
        }
    }
}

