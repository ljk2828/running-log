package com.example.runninglog

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val model by viewModels<MainViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1B6B4A))) { App(model) }
        }
    }
}

@Composable
private fun App(model: MainViewModel) {
    val context = LocalContext.current
    LaunchedEffect(model.message) {
        model.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            model.message = null
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) model.readScreenshot(uri)
    }
    val draft = model.draft

    model.error?.let { text ->
        AlertDialog(
            onDismissRequest = { model.error = null },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { model.error = null }) { Text("확인") } },
        )
    }

    BackHandler(enabled = draft != null || model.reading) {
        if (model.reading) model.cancelReading() else model.close()
    }

    Scaffold(
        bottomBar = {
            if (draft == null && !model.reading) NavigationBar {
                listOf("🏃" to "기록", "📈" to "추이").forEachIndexed { index, (icon, label) ->
                    NavigationBarItem(
                        selected = model.tab == index,
                        onClick = { model.tab = index },
                        icon = { Text(icon) },
                        label = { Text(label) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (draft == null && !model.reading && model.tab == 0) {
                ExtendedFloatingActionButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("＋ 스크린샷 올리기") }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                model.reading -> Reading(model::cancelReading)
                draft != null -> EditScreen(model, draft)
                model.tab == 0 -> ListScreen(model)
                else -> TrendScreen(model.runs)
            }
        }
    }
}

@Composable
private fun Title(text: String) = Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

@Composable
private fun Reading(onCancel: () -> Unit) {
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text("사진에서 기록을 읽는 중…")
        TextButton(onClick = onCancel) { Text("취소") }
    }
}

@Composable
private fun ListScreen(model: MainViewModel) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            Title("러닝 기록")
        }
        if (model.runs.isEmpty()) item {
            Text("아직 기록이 없습니다.\n아래 버튼으로 러닝 앱이나 워치의 스크린샷을\n올려 주세요.")
        } else {
            item { CommentCard(model) }
            items(model.runs, key = { it.id }) { run -> RunCard(run) { model.edit(run) } }
            item { Spacer(Modifier.height(88.dp)) } // 떠 있는 버튼에 가리지 않게
        }
    }
}

@Composable
private fun CommentCard(model: MainViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("💬 AI 코멘트", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            val failure = model.commentError
            Text(
                text = when {
                    model.commenting -> "생각하는 중… (길면 1분쯤 걸립니다)"
                    failure != null -> "코멘트를 받지 못했습니다. $failure"
                    else -> model.comment ?: "최근 기록을 보고 한두 줄로 알려드려요."
                },
                color = if (failure != null) MaterialTheme.colorScheme.error else Color.Unspecified,
            )
            TextButton(onClick = model::requestComment, enabled = !model.commenting) {
                Text(if (model.comment == null && model.commentError == null) "코멘트 받기" else "다시 받기")
            }
        }
    }
}

@Composable
private fun RunCard(run: Run, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(run.date.toString())
                Text("${formatKm(run.distanceKm)} km", fontWeight = FontWeight.Bold)
            }
            val details = listOfNotNull(
                run.durationSec?.let { "시간 ${formatClock(it)}" },
                run.paceSec?.let { "페이스 ${formatPace(it)}" },
                run.heartRate?.let { "심박 $it" },
                run.cadence?.let { "케이던스 $it" },
            )
            if (details.isNotEmpty()) Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EditScreen(model: MainViewModel, draft: Draft) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Title(if (draft.id == 0L) "읽은 값 확인" else "기록 수정")
        model.photo?.let { bitmap ->
            val image = remember(bitmap) { bitmap.asImageBitmap() }
            Image(image, "올린 스크린샷", Modifier.fillMaxWidth().height(220.dp))
        }
        if (draft.id == 0L) Text("사진에 없는 값은 비워 두었습니다. 틀린 곳은 고쳐 주세요.")

        Field("날짜 (필수, 예: 2026-12-07)", draft.date) { model.draft = draft.copy(date = it) }
        Field("거리 km (필수)", draft.distance, KeyboardType.Decimal) { model.draft = draft.copy(distance = it) }
        Field("시간 (예: 31:10)", draft.duration) { model.draft = draft.copy(duration = it) }
        Field("평균 페이스 (예: 5:59)", draft.pace) { model.draft = draft.copy(pace = it) }
        Field("평균 심박", draft.heartRate, KeyboardType.Number) { model.draft = draft.copy(heartRate = it) }
        Field("케이던스", draft.cadence, KeyboardType.Number) { model.draft = draft.copy(cadence = it) }

        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = model::close, Modifier.weight(1f)) { Text("취소") }
            Button(onClick = model::save, Modifier.weight(1f)) { Text("저장") }
        }
        if (draft.id != 0L) TextButton(onClick = { confirmDelete = true }) {
            Text("이 기록 삭제", color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("삭제할까요?") },
        text = { Text("삭제한 기록은 되돌릴 수 없습니다.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; model.delete(draft.id) }) { Text("삭제") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("취소") } },
    )
}

@Composable
private fun Field(label: String, value: String, type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun Week.label() = "${start.monthValue}/${start.dayOfMonth}"

@Composable
private fun TrendScreen(runs: List<Run>) {
    val weeks = weeklyStats(runs, LocalDate.now())
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Title("주간 추이")
        Text("최근 6주 · 월요일 시작 · 아래 날짜는 그 주의 월요일", style = MaterialTheme.typography.bodySmall)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("주간 거리 (km)", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                DistanceChart(weeks)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("주간 평균 페이스 (1km당)", fontWeight = FontWeight.Bold)
                Text("점이 위에 있을수록 빠름", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                PaceChart(weeks)
            }
        }
    }
}

@Composable
private fun DistanceChart(weeks: List<Week>) {
    val max = weeks.maxOf { it.distanceKm }.coerceAtLeast(1.0)
    val summary = weeks.joinToString { "${it.label()} ${formatKm(it.distanceKm)}km" }
    Row(
        Modifier.fillMaxWidth().height(170.dp).semantics { contentDescription = "주간 거리 그래프: $summary" },
        verticalAlignment = Alignment.Bottom,
    ) {
        weeks.forEach { week ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(formatKm(week.distanceKm), style = MaterialTheme.typography.labelSmall)
                Box(
                    Modifier.width(28.dp)
                        .height((130 * week.distanceKm / max).toFloat().dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                )
                Text(week.label(), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun PaceChart(weeks: List<Week>) {
    val paces = weeks.mapNotNull { it.paceSec }
    if (paces.isEmpty()) {
        Text("시간이나 페이스가 있는 기록이 없습니다.")
        return
    }
    val fastest = paces.min()
    val slowest = paces.max()
    val color = MaterialTheme.colorScheme.primary
    val summary = weeks.joinToString { "${it.label()} ${it.paceSec?.let(::formatPace) ?: "없음"}" }

    Canvas(Modifier.fillMaxWidth().height(130.dp).semantics { contentDescription = "주간 평균 페이스 그래프: $summary" }) {
        val slot = size.width / weeks.size
        val pad = 8.dp.toPx()
        val points = weeks.mapIndexed { index, week ->
            week.paceSec?.let { pace ->
                val ratio = if (slowest == fastest) 0.5f else (pace - fastest).toFloat() / (slowest - fastest)
                Offset(slot * index + slot / 2, pad + ratio * (size.height - pad * 2))
            }
        }
        // 기록이 없는 주는 선을 잇지 않는다.
        points.zipWithNext { a, b -> if (a != null && b != null) drawLine(color, a, b, 3.dp.toPx()) }
        points.filterNotNull().forEach { drawCircle(color, 5.dp.toPx(), it) }
    }
    Row(Modifier.fillMaxWidth()) {
        weeks.forEach { week ->
            Text(
                "${week.paceSec?.let(::formatPace) ?: "-"}\n${week.label()}",
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
