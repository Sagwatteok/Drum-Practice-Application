package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sagwatteok.drumpractice.core.midi.Drum
import io.github.sagwatteok.drumpractice.core.timing.STEPS_PER_BAR
import io.github.sagwatteok.drumpractice.core.timing.STEPS_PER_BEAT

private val scorePaper = Color(0xFFF5F2EA)
private val scoreInk = Color(0xFF222129)
private val scoreStaff = Color(0xFF69666E)
private val scoreBeat = Color(0xFFE8DAEF)
private val scoreCursor = Color(0xFF603A72)

@Composable
fun ExerciseGuide(exercise: PracticeExercise, compact: Boolean = false) {
    val style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    when {
        exercise.sticking != null -> Text(
            if (compact) "R 오른손 · L 왼손 안내" else "R 오른손 · L 왼손 안내 · 채점 항목은 드럼과 타이밍입니다.",
            style = style,
        )
        exercise.notation == ExerciseNotation.FILL -> Text("S 스네어 · T1 높은 탐 · T2 중간 탐 · F 플로어 탐", style = style)
    }
}

@Composable
fun ExerciseScore(state: TransportState, showContext: Boolean, landscape: Boolean) {
    if (showContext) {
        Text(state.exercise.objective)
        ExerciseGuide(state.exercise)
        Text("4/4 · ${repeatDescription(state)}", style = MaterialTheme.typography.bodyMedium)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val bars = state.plan.pattern.bars.indices
        if (landscape || maxWidth >= 600.dp) {
            Column(
                Modifier.fillMaxWidth().heightIn(min = landscapePracticePanelHeight)
                    .background(scorePaper, RoundedCornerShape(10.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(Modifier.fillMaxWidth()) {
                    Text("4/4", Modifier.padding(end = 5.dp), color = scoreInk,
                        style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold)
                    bars.forEach { bar -> LessonMeasure(state, bar, Modifier.weight(1f), sharedPaper = true) }
                }
                if (Drum.CLOSED_HI_HAT in state.exercise.drums) {
                    Text("× 닫힌 하이햇", color = scoreInk, style = MaterialTheme.typography.labelSmall)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bars.forEach { bar -> LessonMeasure(state, bar) }
            }
        }
    }
}

@Composable
private fun LessonMeasure(
    state: TransportState,
    index: Int,
    modifier: Modifier = Modifier,
    sharedPaper: Boolean = false,
) {
    val activeStep = state.position?.takeIf { it.bar == index }?.stepInBar
    val looped = state.plan.repeat && index in state.plan.bars
    val colors = MaterialTheme.colorScheme
    val ink = scoreInk
    val line = scoreStaff
    val beatBackground = scoreBeat
    val cursor = scoreCursor
    val notes = state.plan.pattern.bars[index]
    val exercise = state.exercise
    val outline = when {
        activeStep != null -> cursor
        looped -> colors.secondary
        else -> colors.outlineVariant
    }
    val barLabel = "${index + 1}번 마디"
    val description = notes.mapIndexedNotNull { step, drums ->
        if (drums.isEmpty() && !exercise.showsRest(index, step)) return@mapIndexedNotNull null
        val beat = step / STEPS_PER_BEAT + 1
        val subdivision = if (step % STEPS_PER_BEAT == 0) "${beat}박" else "${beat}박의 앤드"
        val sound = if (drums.isEmpty()) "8분쉼표" else drums.joinToString("과 ") { it.label }
        val hand = when (exercise.sticking?.get(step)) {
            'R' -> ", 오른손"
            'L' -> ", 왼손"
            else -> ""
        }
        "$subdivision $sound$hand"
    }.joinToString(", ")

    val shape = RoundedCornerShape(10.dp)
    val paper = if (sharedPaper) Modifier else Modifier.background(scorePaper, shape).border(1.dp, outline, shape).padding(8.dp)
    Column(modifier.fillMaxWidth().then(paper)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = if (sharedPaper) 6.dp else 0.dp)) {
            Text(barLabel, Modifier.weight(1f), color = scoreInk, style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold)
            if (sharedPaper && activeStep != null) {
                Text("현재 마디", color = cursor, style = MaterialTheme.typography.labelMedium)
            }
        }
        Canvas(
            Modifier.fillMaxWidth().height(if (sharedPaper) 110.dp else 82.dp).semantics {
                contentDescription = "$barLabel 악보. $description"
            },
        ) {
            val cell = size.width / STEPS_PER_BAR
            val top = size.height * 0.35f
            val gap = size.height * 0.10f
            val bottom = top + gap * 4
            val hihatY = top - gap * 0.55f
            val beamY = size.height * 0.07f
            val lowerBeamY = size.height * 0.92f
            val stem = 1.4.dp.toPx()
            val cross = minOf(3.8.dp.toPx(), cell * 0.21f)
            val headWidth = minOf(10.dp.toPx(), cell * 0.48f)
            val headHeight = minOf(6.dp.toPx(), gap * 0.7f)
            fun x(step: Int) = cell * (step + 0.5f)
            fun bodyEighth(step: Int) =
                notes[step].singleOrNull { it != Drum.CLOSED_HI_HAT && exercise.isEighth(index, step, it) }

            if (activeStep != null) {
                val atX = cell * activeStep
                drawRect(beatBackground, Offset(atX, 0f), Size(cell, size.height))
                drawLine(cursor, Offset(atX + 0.5.dp.toPx(), 0f), Offset(atX + 0.5.dp.toPx(), size.height),
                    strokeWidth = 1.5.dp.toPx())
            }
            repeat(5) { staffLine ->
                val y = top + gap * staffLine
                drawLine(line, Offset.Zero.copy(y = y), Offset(size.width, y), 0.75.dp.toPx())
            }
            drawLine(ink, Offset(0f, top), Offset(0f, bottom), stem)
            drawLine(ink, Offset(size.width, top), Offset(size.width, bottom), stem)
            notes.forEachIndexed { step, drums ->
                val noteX = x(step)
                if (Drum.CLOSED_HI_HAT in drums) {
                    drawLine(ink, Offset(noteX - cross, hihatY - cross), Offset(noteX + cross, hihatY + cross), stem)
                    drawLine(ink, Offset(noteX - cross, hihatY + cross), Offset(noteX + cross, hihatY - cross), stem)
                    drawLine(ink, Offset(noteX + cross, hihatY), Offset(noteX + cross, beamY), stem)
                    if (exercise.isEighth(index, step, Drum.CLOSED_HI_HAT) &&
                        step % STEPS_PER_BEAT == 0 && Drum.CLOSED_HI_HAT in notes[step + 1]) {
                        drawLine(ink, Offset(noteX + cross, beamY), Offset(x(step + 1) + cross, beamY), 3.dp.toPx())
                    }
                }
                if (exercise.showsRest(index, step)) {
                    val restY = top + gap * 1.65f
                    val restWidth = minOf(4.dp.toPx(), cell * 0.15f)
                    drawCircle(ink, restWidth * 0.36f, Offset(noteX - restWidth * 0.6f, restY))
                    val rest = Path().apply {
                        moveTo(noteX - restWidth * 0.6f, restY)
                        cubicTo(noteX - restWidth * 0.5f, restY + restWidth, noteX + restWidth * 0.7f,
                            restY + restWidth * 0.35f, noteX + restWidth, restY - restWidth * 0.2f)
                        lineTo(noteX - restWidth * 0.35f, restY + restWidth * 2f)
                    }
                    drawPath(rest, ink, style = Stroke(stem))
                }
                for (drum in drums) {
                    if (drum == Drum.CLOSED_HI_HAT) continue
                    val drumY = top + gap * checkNotNull(drum.staffOffset())
                    drawOval(ink, Offset(noteX - headWidth / 2, drumY - headHeight / 2),
                        Size(headWidth, headHeight))
                    val eighth = exercise.isEighth(index, step, drum)
                    val stemUp = eighth && exercise.showsFillLabels(index)
                    val stemSide = if (stemUp) headWidth / 2 else -headWidth / 2
                    val stemX = noteX + stemSide
                    val stemEnd = when {
                        stemUp -> minOf(drumY, bodyEighth(step xor 1)?.staffOffset()?.let { top + gap * it } ?: drumY) - gap * 1.65f
                        eighth -> lowerBeamY
                        else -> drumY + gap * 1.45f
                    }
                    drawLine(ink, Offset(stemX, drumY), Offset(stemX, stemEnd), stem)
                    if (eighth && bodyEighth(step xor 1) != null) {
                        if (step % STEPS_PER_BEAT == 0) {
                            drawLine(ink, Offset(stemX, stemEnd), Offset(x(step + 1) + stemSide, stemEnd),
                                strokeWidth = 3.dp.toPx())
                        }
                    } else if (eighth) {
                        drawLine(ink, Offset(stemX, stemEnd),
                            Offset(stemX + headWidth * 0.65f, stemEnd + gap * if (stemUp) 0.65f else -0.65f),
                            strokeWidth = 2.dp.toPx())
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            repeat(STEPS_PER_BAR) { step ->
                val current = activeStep == step
                val highlight = if (sharedPaper && current) {
                    Modifier.background(beatBackground).drawBehind {
                        val x = 0.5.dp.toPx()
                        drawLine(cursor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5.dp.toPx())
                    }
                } else Modifier
                Column(Modifier.weight(1f).then(highlight), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (step % STEPS_PER_BEAT == 0) (step / STEPS_PER_BEAT + 1).toString() else "&",
                        textAlign = TextAlign.Center,
                        color = if (current) cursor else ink,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    )
                    val cue = when {
                        exercise.sticking != null -> exercise.sticking[step].toString()
                        exercise.showsFillLabels(index) && step >= 4 ->
                            notes[step].singleOrNull()?.fillLabel().orEmpty()
                        exercise.showsFillLabels(index) -> ""
                        else -> null
                    }
                    if (cue != null) Text(cue.ifEmpty { " " }, color = scoreCursor,
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
