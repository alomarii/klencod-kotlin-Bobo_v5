package com.omari.bobo

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Velocity
import androidx.core.content.ContextCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { BoboScreen() } }
    }
}

@Composable
fun ActionBtn(icon: String, title: String, active: Boolean = false, onClick: () -> Unit) {
    Column(
        Modifier.width(62.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(46.dp).clip(CircleShape).background(if (active) Color(0xFFFFD43B) else Color(0xFFF1ECFF)),
            contentAlignment = Alignment.Center
        ) { Text(icon, fontSize = 22.sp) }
        Text(title, fontSize = 11.sp, color = Color(0xFF3A2A66), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun BoboScreen() {
    val ctx = LocalContext.current
    val voice = remember { Voice(ctx) }
    val stage = remember {
        Stage(voice).also { st ->
            Save.load(ctx, st)
            st.onChange = { Save.save(ctx, st) }
        }
    }
    val haptic = LocalHapticFeedback.current
    val tm = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    var frame by remember { mutableLongStateOf(0L) }
    var hint by remember { mutableStateOf(true) }
    var talkJob by remember { mutableStateOf<Job?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf(false) }
    var show3d by remember { mutableStateOf(false) }

    fun startEcho() {
        talkJob?.cancel()
        voice.stop()
        stage.enableParty(false)
        hint = false
        stage.startEcho { heard ->
            if (!heard) notice = "لم أسمعك، جرّب مرة أخرى وتكلّم بصوت أعلى"
        }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startEcho() else notice = "اسمح باستخدام الميكروفون حتى يسمعك الأصدقاء"
    }

    DisposableEffect(Unit) {
        onDispose {
            Music.stop()
            Music.release()
            voice.shutdown()
            stage.echo.release()
            Save.save(ctx, stage)
        }
    }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(3500)
            notice = null
        }
    }

    LaunchedEffect(Unit) {
        for (p in stage.pets) {
            p.haptic = { s ->
                haptic.performHapticFeedback(
                    if (s == 1) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                )
            }
        }
        var last = 0L
        while (true) {
            withFrameNanos { t ->
                if (last != 0L) stage.step((t - last) / 1_000_000_000f)
                last = t
                frame = t
            }
        }
    }
    LaunchedEffect(Unit) {
        delay(9000)
        hint = false
    }

    if (show3d) {
        androidx.activity.compose.BackHandler { show3d = false }
        Bear3DScreen { show3d = false }
        return
    }

    if (renaming) {
        val names = remember { stage.pets.map { mutableStateOf(it.name) } }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("أسماء الأصدقاء") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    stage.pets.forEachIndexed { i, p ->
                        OutlinedTextField(
                            value = names[i].value,
                            onValueChange = { names[i].value = it.take(Save.MAX_NAME) },
                            label = { Text(p.sp.nameAr) },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    stage.pets.forEachIndexed { i, p ->
                        val n = names[i].value.trim()
                        p.name = if (n.isEmpty()) p.sp.nameAr else n
                    }
                    Save.save(ctx, stage)
                    renaming = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("إلغاء") } }
        )
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { stage.resize(it.width.toFloat(), it.height.toFloat()) }
                .pointerInput(stage) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        hint = false
                        val downPos = down.position
                        if (stage.touchToy(downPos.x, downPos.y)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            return@awaitEachGesture
                        }
                        val pet = stage.pick(downPos.x, downPos.y)

                        // لمس مكان فارغ: الأقرب يقفز نحوه
                        if (pet == null) {
                            val near = stage.nearest(downPos.x)
                            near?.look(downPos.x, downPos.y)
                            var moved = false
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                near?.look(ch.position.x, ch.position.y)
                                if ((ch.position - downPos).getDistance() > viewConfiguration.touchSlop) moved = true
                                if (!ch.pressed) {
                                    if (!moved) near?.callTo(ch.position.x)
                                    break
                                }
                            }
                            return@awaitEachGesture
                        }

                        pet.look(downPos.x, downPos.y)
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, downPos)
                        val t0 = System.currentTimeMillis()
                        var grabbed = false
                        var petting = false

                        while (true) {
                            val ev = withTimeoutOrNull(60L) { awaitPointerEvent() }
                            if (ev == null) {
                                if (!grabbed && !petting && System.currentTimeMillis() - t0 > 450) {
                                    petting = true
                                    pet.startPetting()
                                }
                                continue
                            }
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                when {
                                    grabbed -> pet.release(tracker.calculateVelocity())
                                    petting -> pet.stopPetting()
                                    else -> pet.tap(downPos.x, downPos.y)
                                }
                                break
                            }
                            tracker.addPosition(ch.uptimeMillis, ch.position)
                            pet.look(ch.position.x, ch.position.y)
                            if (!grabbed && !petting &&
                                (ch.position - downPos).getDistance() > viewConfiguration.touchSlop
                            ) {
                                grabbed = true
                                pet.grab(downPos.x, downPos.y)
                            }
                            if (grabbed) pet.dragTo(ch.position.x, ch.position.y)
                            ch.consume()
                        }
                        if (pet.held) pet.release(Velocity.Zero)
                        if (pet.petting) pet.stopPetting()
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE") val tick = frame
                drawWorld(stage, tm)
            }
        }

        Column(
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp, start = 12.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stage.pets.forEach { p ->
                    val on = p.idx in stage.picked
                    Text(
                        (if (on) "✓ " else "") + p.name,
                        color = if (on) Color.White else Color(0xFF3A2A66),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(if (on) p.sp.dark else Color(0xE6FFFFFF))
                            .clickable { talkJob?.cancel(); stage.toggle(p.idx) }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
            Text(
                "🧊 دبدوب 3D", color = Color(0xFF3A2A66), fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFFD43B))
                    .clickable {
                        talkJob?.cancel(); voice.stop(); stage.echo.cancel(); stage.enableParty(false)
                        show3d = true
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (hint) Text("اختر أصدقاءك، ثم المسهم والعب معهم", color = Color(0xFF3A2A66), fontSize = 13.sp)
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val echoState = stage.echo.state
            val msg = when {
                echoState == EchoState.LISTENING -> "أنا أسمعك… قل شيئاً!"
                echoState == EchoState.PLAYING -> "اسمع كيف يقلدونك!"
                else -> notice
            }
            if (msg != null) {
                Text(
                    msg,
                    color = Color(0xFF3A2A66),
                    fontSize = 15.sp,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xDDFFFFFF))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            Column(
                Modifier.clip(RoundedCornerShape(28.dp)).background(Color(0xF2FFFFFF)).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row {
                    ActionBtn("⚽", "كرة") { stage.throwBall() }
                    ActionBtn("🫧", "فقاعات") { stage.blowBubbles() }
                    ActionBtn("🤸", "شقلبة") { stage.active.forEach { it.flip() } }
                    ActionBtn("🍎", "أطعمهم") { stage.dropFood() }
                    ActionBtn("🎵", "رقص", stage.party) { stage.enableParty(!stage.party) }
                }
                Row {
                    ActionBtn("🎤", "قلّدني", echoState != EchoState.IDLE) {
                        when {
                            stage.echo.state != EchoState.IDLE -> stage.echo.cancel()
                            ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED -> startEcho()
                            else -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                    ActionBtn("💬", "حوار") {
                        stage.echo.cancel()
                        if (talkJob?.isActive == true) {
                            talkJob?.cancel()
                            voice.stop()
                        } else talkJob = scope.launch { stage.runDialogue() }
                    }
                    ActionBtn("👑", "قبعات") { stage.cycleHats() }
                    ActionBtn("✏️", "الأسماء") { renaming = true }
                    ActionBtn(if (voice.enabled) "🔊" else "🔇", "الصوت") {
                        voice.enabled = !voice.enabled
                        if (!voice.enabled) voice.stop()
                    }
                }
            }
            Text(
                "برمجة: محمد عبدالله العمري",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}