package io.github.sagwatteok.drumpractice.feature.practice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sagwatteok.drumpractice.core.midi.Drum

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
        exercise.notation == ExerciseNotation.GHOST_GROOVE -> Text("(●) 스네어 고스트 노트", style = style)
        exercise.pattern.stepsPerBeat == 3 -> Text("3 셋잇단음표 · 점은 박 안의 나머지 두 위치", style = style)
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
                Modifier.fillMaxWidth().heightIn(min = 164.dp)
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
    val cursor = scoreCursor
    val notes = state.plan.pattern.bars[index]
    val exercise = state.exercise
    val stepsPerBeat = exercise.pattern.stepsPerBeat
    val tripletMark = rememberTripletMark(stepsPerBeat, preview = false)
    val outline = when {
        activeStep != null -> cursor
        looped -> colors.secondary
        else -> colors.outlineVariant
    }
    val barLabel = "${index + 1}번 마디"
    val description = notes.mapIndexedNotNull { step, drums ->
        val quarterRest = exercise.showsQuarterRest(index, step)
        if (drums.isEmpty() && !quarterRest && !exercise.showsRest(index, step)) return@mapIndexedNotNull null
        val subdivision = beatDescription(step, stepsPerBeat)
        val sound = when {
            quarterRest -> "4분쉼표"
            drums.isEmpty() -> "8분쉼표"
            else -> drums.joinToString(", ") { drum ->
                if (drum == Drum.SNARE && exercise.isGhostSnare(index, step)) "스네어 고스트 노트" else drum.label
            }
        }
        val hand = when (exercise.sticking?.getOrNull(step)) {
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
            Modifier.fillMaxWidth().height(if (sharedPaper) 86.dp else 82.dp).semantics {
                contentDescription = "$barLabel 악보. $description"
            },
        ) {
            drawLessonNotation(exercise, index, activeStep, tripletMark = tripletMark)
        }
        Row(Modifier.fillMaxWidth()) {
            notes.indices.forEach { step ->
                val current = activeStep == step
                val highlight = if (sharedPaper && current) {
                    Modifier.background(scoreBeat).drawBehind {
                        val x = 0.5.dp.toPx()
                        drawLine(cursor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5.dp.toPx())
                    }
                } else Modifier
                Column(Modifier.weight(1f).then(highlight), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stepLabel(step, stepsPerBeat),
                        textAlign = TextAlign.Center,
                        color = if (current) cursor else ink,
                        style = if (stepsPerBeat == 2) MaterialTheme.typography.labelMedium
                            else MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    )
                    val cue = when {
                        exercise.sticking != null -> exercise.sticking.getOrNull(step)?.toString()
                        exercise.showsFillLabels(index) && step >= stepsPerBeat * 2 ->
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

@Composable
internal fun ExerciseNotationPreview(exercise: PracticeExercise) {
    val fill = exercise.category == ExerciseCategory.FILLS
    val tripletMark = rememberTripletMark(exercise.pattern.stepsPerBeat, preview = true)
    Box(
        Modifier.fillMaxWidth().height(if (fill) 52.dp else 104.dp)
            .background(scorePaper, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.fillMaxWidth()) {
            for (bar in exercise.pattern.bars.indices) {
                Canvas(Modifier.weight(1f).height(if (fill) 34.dp else 40.dp)) {
                    drawLessonNotation(exercise, bar, scale = 0.58f, tripletMark = tripletMark)
                }
            }
        }
    }
}

private fun stepLabel(step: Int, stepsPerBeat: Int): String {
    val subdivision = step % stepsPerBeat
    if (subdivision == 0) return (step / stepsPerBeat + 1).toString()
    return when (stepsPerBeat) {
        3 -> "·"
        4 -> when (subdivision) {
            1 -> "e"
            2 -> "&"
            else -> "a"
        }
        else -> "&"
    }
}

private fun beatDescription(step: Int, stepsPerBeat: Int): String {
    val beat = "${step / stepsPerBeat + 1}박"
    val subdivision = step % stepsPerBeat
    return when {
        subdivision == 0 -> beat
        stepsPerBeat == 3 -> "$beat 셋잇단음표 ${subdivision + 1}번째"
        stepLabel(step, stepsPerBeat) == "&" -> "${beat}의 앤드"
        else -> "${beat}의 ${stepLabel(step, stepsPerBeat)}"
    }
}

@Composable
private fun rememberTripletMark(stepsPerBeat: Int, preview: Boolean): TextLayoutResult? =
    if (stepsPerBeat == 3) {
        rememberTextMeasurer().measure(
            "3",
            style = TextStyle(color = scoreInk, fontSize = if (preview) 7.sp else 10.sp,
                fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    } else null

private fun DrawScope.drawLessonNotation(
    exercise: PracticeExercise,
    index: Int,
    activeStep: Int? = null,
    scale: Float = 1f,
    tripletMark: TextLayoutResult? = null,
) {
    val notes = exercise.pattern.bars[index]
    val stepsPerBeat = exercise.pattern.stepsPerBeat
    val ink = scoreInk
    fun scaled(value: Float) = value.dp.toPx() * scale

    val cell = size.width / exercise.pattern.stepsPerBar
    val top = size.height * if (stepsPerBeat == 3) 0.41f else 0.35f
    val gap = size.height * 0.10f
    val bottom = top + gap * 4
    val hihatY = top - gap * 0.55f
    val beamY = size.height * if (stepsPerBeat == 3) 0.27f else 0.07f
    val lowerBeamY = size.height * 0.92f
    val stem = scaled(1.4f)
    val cross = minOf(scaled(3.8f), cell * 0.21f)
    val headWidth = minOf(scaled(10f), cell * 0.48f)
    val headHeight = minOf(scaled(6f), gap * 0.7f)
    val bodyStemsUp = exercise.notation == ExerciseNotation.SIXTEENTH_FILL && index == 0
    val bodyStemOffset = if (bodyStemsUp) headWidth / 2 else -headWidth / 2
    val bodyBeamY = if (bodyStemsUp) size.height * 0.17f else lowerBeamY
    val bodyBeamGap = if (bodyStemsUp) scaled(2.8f) else -scaled(2.8f)
    fun x(step: Int) = cell * (step + 0.5f)
    fun bodyEighth(step: Int) =
        notes[step].singleOrNull { it != Drum.CLOSED_HI_HAT && exercise.isEighth(index, step, it) }
    fun beamCount(step: Int, drum: Drum): Int = when {
        exercise.isSixteenth(index, step, drum) -> 2
        exercise.isEighth(index, step, drum) -> 1
        else -> 0
    }

    if (activeStep != null) {
        val atX = cell * activeStep
        drawRect(scoreBeat, Offset(atX, 0f), Size(cell, size.height))
        drawLine(scoreCursor, Offset(atX + scaled(0.5f), 0f), Offset(atX + scaled(0.5f), size.height),
            strokeWidth = scaled(1.5f))
    }
    repeat(5) { staffLine ->
        val y = top + gap * staffLine
        drawLine(scoreStaff, Offset.Zero.copy(y = y), Offset(size.width, y), scaled(0.75f))
    }
    drawLine(ink, Offset(0f, top), Offset(0f, bottom), stem)
    drawLine(ink, Offset(size.width, top), Offset(size.width, bottom), stem)
    if (stepsPerBeat > 2) {
        val hatBeams = notes.mapIndexed { step, drums ->
            if (Drum.CLOSED_HI_HAT in drums) beamCount(step, Drum.CLOSED_HI_HAT) else 0
        }
        val bodyBeams = notes.mapIndexed { step, drums ->
            (drums - Drum.CLOSED_HI_HAT - Drum.CRASH).maxOfOrNull { beamCount(step, it) } ?: 0
        }
        drawSubdivisionBeams(
            hatBeams, stepsPerBeat, cell, cross, beamY, scaled(2.2f), scaled(2.8f), tripletMark,
        )
        drawSubdivisionBeams(
            bodyBeams, stepsPerBeat, cell, bodyStemOffset, bodyBeamY, scaled(2.2f), bodyBeamGap,
        )
    }
    notes.forEachIndexed { step, drums ->
        val noteX = x(step)
        if (Drum.CLOSED_HI_HAT in drums) {
            drawCrossHead(noteX, hihatY, cross, stem)
            drawLine(ink, Offset(noteX + cross, hihatY), Offset(noteX + cross, beamY), stem)
            if (stepsPerBeat == 2 && exercise.isEighth(index, step, Drum.CLOSED_HI_HAT) &&
                step % stepsPerBeat == 0 && Drum.CLOSED_HI_HAT in notes[step + 1]) {
                drawLine(ink, Offset(noteX + cross, beamY), Offset(x(step + 1) + cross, beamY), scaled(3f))
            }
        }
        if (exercise.showsQuarterRest(index, step)) {
            drawQuarterRest(noteX + cell * (stepsPerBeat - 1) / 2, top + gap * 1.65f, gap, stem)
        } else if (exercise.showsRest(index, step)) {
            val restY = top + gap * 1.65f
            val restWidth = minOf(scaled(4f), cell * 0.15f)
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
            if (drum == Drum.CRASH) {
                drawCrossHead(noteX, drumY, cross, stem)
                drawLine(ink, Offset(noteX + cross, drumY), Offset(noteX + cross, beamY), stem)
                continue
            }
            drawOval(ink, Offset(noteX - headWidth / 2, drumY - headHeight / 2),
                Size(headWidth, headHeight))
            if (drum == Drum.SNARE && exercise.isGhostSnare(index, step)) {
                drawGhostParentheses(noteX, drumY, headWidth, headHeight, cell, stem)
            }
            if (stepsPerBeat > 2) {
                val stemX = noteX + bodyStemOffset
                val stemEnd = if (beamCount(step, drum) > 0) bodyBeamY else drumY + gap * 1.45f
                drawLine(ink, Offset(stemX, drumY), Offset(stemX, stemEnd), stem)
                continue
            }
            val eighth = exercise.isEighth(index, step, drum)
            val stemUp = eighth && exercise.category == ExerciseCategory.FILLS
            val stemSide = if (stemUp) headWidth / 2 else -headWidth / 2
            val stemX = noteX + stemSide
            val stemEnd = when {
                stemUp -> minOf(drumY, bodyEighth(step xor 1)?.staffOffset()?.let { top + gap * it } ?: drumY) - gap * 1.65f
                eighth -> lowerBeamY
                else -> drumY + gap * 1.45f
            }
            drawLine(ink, Offset(stemX, drumY), Offset(stemX, stemEnd), stem)
            if (eighth && bodyEighth(step xor 1) != null) {
                if (step % stepsPerBeat == 0) {
                    drawLine(ink, Offset(stemX, stemEnd), Offset(x(step + 1) + stemSide, stemEnd),
                        strokeWidth = scaled(3f))
                }
            } else if (eighth) {
                drawLine(ink, Offset(stemX, stemEnd),
                    Offset(stemX + headWidth * 0.65f, stemEnd + gap * if (stemUp) 0.65f else -0.65f),
                    strokeWidth = scaled(2f))
            }
        }
    }
}

private fun DrawScope.drawSubdivisionBeams(
    beams: List<Int>,
    stepsPerBeat: Int,
    cell: Float,
    stemOffset: Float,
    beamY: Float,
    beamWidth: Float,
    beamGap: Float,
    tripletMark: TextLayoutResult? = null,
) {
    fun stemX(step: Int) = cell * (step + 0.5f) + stemOffset
    for (beatStart in beams.indices step stepsPerBeat) {
        val beat = beatStart until beatStart + stepsPerBeat
        val beamCount = beat.maxOf { beams[it] }
        if (beamCount == 0) continue
        val stepGap = if (beamCount == 2) 1 else 2
        repeat(beamCount) { beam ->
            val y = beamY + beam * beamGap
            val steps = beat.filter { beams[it] > beam }
            steps.forEach { step ->
                val next = steps.firstOrNull { it > step }
                val previous = steps.lastOrNull { it < step }
                val connectsForward = next != null && next - step <= stepGap
                val connectsBackward = previous != null && step - previous <= stepGap
                val x = stemX(step)
                if (connectsForward && next != null) {
                    drawLine(scoreInk, Offset(x, y), Offset(stemX(next), y), beamWidth)
                } else if (!connectsBackward) {
                    val flagLength = cell * if (step == beat.last) -0.38f else 0.38f
                    drawLine(scoreInk, Offset(x, y), Offset(x + flagLength, y + beamGap), beamWidth)
                }
            }
        }
        if (tripletMark != null) {
            val left = stemX(beatStart)
            val right = stemX(beatStart + stepsPerBeat - 1)
            val middle = (left + right) / 2f
            val bracketY = beamY - beamGap * 2.6f
            val textWidth = tripletMark.size.width
            val textLeft = middle - textWidth / 2f
            val textRight = middle + textWidth / 2f
            val stroke = beamWidth * 0.42f
            if (textLeft - stroke > left && textRight + stroke < right) {
                drawLine(scoreInk, Offset(left, bracketY), Offset(textLeft - stroke, bracketY), stroke)
                drawLine(scoreInk, Offset(textRight + stroke, bracketY), Offset(right, bracketY), stroke)
                drawLine(scoreInk, Offset(left, bracketY), Offset(left, bracketY + beamGap * 0.5f), stroke)
                drawLine(scoreInk, Offset(right, bracketY), Offset(right, bracketY + beamGap * 0.5f), stroke)
            }
            drawText(tripletMark, topLeft = Offset(textLeft, (bracketY - tripletMark.size.height / 2f).coerceAtLeast(0f)))
        }
    }
}

private fun DrawScope.drawCrossHead(x: Float, y: Float, radius: Float, stem: Float) {
    drawLine(scoreInk, Offset(x - radius, y - radius), Offset(x + radius, y + radius), stem)
    drawLine(scoreInk, Offset(x - radius, y + radius), Offset(x + radius, y - radius), stem)
}

private fun DrawScope.drawQuarterRest(x: Float, y: Float, gap: Float, stem: Float) {
    val rest = Path().apply {
        moveTo(x - gap * 0.4f, y - gap * 1.25f)
        lineTo(x + gap * 0.47f, y - gap * 0.32f)
        lineTo(x - gap * 0.36f, y + gap * 0.18f)
        lineTo(x + gap * 0.4f, y + gap * 0.66f)
        cubicTo(x - gap * 0.6f, y + gap * 0.33f,
            x - gap * 0.64f, y + gap * 1.0f, x + gap * 0.12f, y + gap * 1.36f)
    }
    drawPath(rest, scoreInk, style = Stroke(stem * 1.15f))
}

private fun DrawScope.drawGhostParentheses(
    x: Float,
    y: Float,
    headWidth: Float,
    headHeight: Float,
    cell: Float,
    stem: Float,
) {
    val halfWidth = minOf(headWidth * 0.68f, cell * 0.36f)
    val halfHeight = headHeight * 0.85f
    val bend = minOf(headWidth * 0.24f, cell * 0.1f)
    val parentheses = Path().apply {
        moveTo(x - halfWidth, y - halfHeight)
        cubicTo(x - halfWidth - bend, y - halfHeight * 0.45f,
            x - halfWidth - bend, y + halfHeight * 0.45f, x - halfWidth, y + halfHeight)
        moveTo(x + halfWidth, y - halfHeight)
        cubicTo(x + halfWidth + bend, y - halfHeight * 0.45f,
            x + halfWidth + bend, y + halfHeight * 0.45f, x + halfWidth, y + halfHeight)
    }
    drawPath(parentheses, scoreInk, style = Stroke(stem * 0.75f))
}
