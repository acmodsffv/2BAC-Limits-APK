package com.ayoub.baclimits.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ayoub.baclimits.data.ExamPaper
import com.ayoub.baclimits.data.ExamSummary
import com.ayoub.baclimits.data.StrategyTool
import com.ayoub.baclimits.ui.BacLimitsUiState
import com.ayoub.baclimits.ui.ExamHubTab
import com.ayoub.baclimits.ui.ExamUiState
import com.ayoub.baclimits.ui.components.ArabicToolGuide
import com.ayoub.baclimits.ui.components.KaTeXFormulaView
import com.ayoub.baclimits.ui.components.ToolHelpDialog
import com.ayoub.baclimits.ui.components.ToolLongPressHint
import com.ayoub.baclimits.ui.i18n.AppStrings
import com.ayoub.baclimits.ui.theme.OledColors

@Composable
fun ExamScreen(
    ui: BacLimitsUiState,
    strings: AppStrings,
    onSelectHubTab: (ExamHubTab) -> Unit,
    onStartExam: (String, String) -> Unit,
    onToggleTool: (String) -> Unit,
    onClearTools: () -> Unit,
    onSubmitAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onFinishExam: () -> Unit,
    onExitExam: () -> Unit,
    onRefreshHub: () -> Unit,
    onOpenFullscreen: (String) -> Unit
) {
    val exam = ui.exam
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bac Arena",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OledColors.TextPrimary
                )
                Text(
                    text = "Timed exams, smart review, formula sheet and XP",
                    style = MaterialTheme.typography.bodySmall,
                    color = OledColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRefreshHub) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh",
                    tint = OledColors.TextSecondary
                )
            }
        }

        if (exam.paper != null) {
            if (exam.isFinished || exam.summary != null) {
                ExamResultView(
                    exam = exam,
                    paper = exam.paper,
                    ui = ui,
                    onStartExam = onStartExam,
                    onExitExam = onExitExam,
                    onOpenFullscreen = onOpenFullscreen
                )
            } else {
                ExamRunnerView(
                    ui = ui,
                    exam = exam,
                    paper = exam.paper,
                    strings = strings,
                    onToggleTool = onToggleTool,
                    onClearTools = onClearTools,
                    onSubmitAnswer = onSubmitAnswer,
                    onNextQuestion = onNextQuestion,
                    onFinishExam = onFinishExam,
                    onOpenFullscreen = onOpenFullscreen
                )
            }
        } else {
            ExamHubTabs(selected = exam.hubTab, onSelect = onSelectHubTab)
            if (exam.error != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = OledColors.RedSoft,
                    border = BorderStroke(1.dp, OledColors.Red.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = exam.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = OledColors.Red,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            when (exam.hubTab) {
                ExamHubTab.Exams -> ExamsTabContent(ui = ui, onStartExam = onStartExam)
                ExamHubTab.Review -> ReviewTabContent(ui = ui, onStartExam = onStartExam, onOpenFullscreen = onOpenFullscreen)
                ExamHubTab.Formulas -> FormulasTabContent(ui = ui, onOpenFullscreen = onOpenFullscreen)
                ExamHubTab.Insights -> InsightsTabContent(ui = ui)
            }
        }
    }
}

@Composable
private fun ExamHubTabs(selected: ExamHubTab, onSelect: (ExamHubTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ExamHubTab.values().forEach { tab ->
            val isSel = tab == selected
            val label = when (tab) {
                ExamHubTab.Exams -> "Exams"
                ExamHubTab.Review -> "Review"
                ExamHubTab.Formulas -> "Formulas"
                ExamHubTab.Insights -> "Insights"
            }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = if (isSel) OledColors.PrimarySoft else OledColors.Surface,
                border = BorderStroke(1.dp, if (isSel) OledColors.Primary else OledColors.Border),
                modifier = Modifier.clickable { onSelect(tab) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isSel) Color(0xFF93C5FD) else OledColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

// ==================== EXAMS TAB ====================

@Composable
private fun ExamsTabContent(ui: BacLimitsUiState, onStartExam: (String, String) -> Unit) {
    val exam = ui.exam
    var chapter by remember { mutableStateOf(if (ui.selectedChapter == "sequences") "sequences" else "limits") }
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Exam chapter:", style = MaterialTheme.typography.labelMedium, color = OledColors.TextSecondary)
            ChapterSelectPill("Limits", chapter == "limits") { chapter = "limits" }
            ChapterSelectPill("Sequences", chapter == "sequences") { chapter = "sequences" }
        }

        if (exam.bestExamScore != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OledColors.AmberSoft,
                border = BorderStroke(1.dp, OledColors.Amber.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = OledColors.Amber, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Best exam score: ${formatScore(exam.bestExamScore)} / 20",
                        style = MaterialTheme.typography.labelMedium,
                        color = OledColors.Amber
                    )
                }
            }
        }

        if (exam.isLoadingPaper) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = OledColors.Primary, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
            }
        } else {
            ExamModeCard(
                title = "Bac Blanc",
                subtitle = "10 questions • 20 minutes • mixed difficulty • scored out of 20",
                accent = OledColors.Primary,
                badge = "Exam",
                actionLabel = "Start Bac Blanc",
                onClick = { onStartExam("bac_blanc", chapter) }
            )
            ExamModeCard(
                title = "Daily Challenge",
                subtitle = "5 questions • 10 minutes • same paper for everyone today",
                accent = OledColors.Teal,
                badge = when {
                    exam.dailyDoneToday && exam.dailyStreak >= 2 -> "Done today ✓ • ${exam.dailyStreak}-day streak"
                    exam.dailyDoneToday -> "Done today ✓"
                    else -> "New today"
                },
                actionLabel = if (exam.dailyDoneToday) "Replay today's paper" else "Start Daily Challenge",
                onClick = { onStartExam("daily", chapter) }
            )
            ExamModeCard(
                title = "Weakness Drill",
                subtitle = "8 questions • 15 minutes • built from your weakest techniques",
                accent = OledColors.Amber,
                badge = "Personal",
                actionLabel = "Drill my weaknesses",
                onClick = { onStartExam("weakness", chapter) }
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = OledColors.Surface,
            border = BorderStroke(1.dp, OledColors.Border)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("How the exam works", style = MaterialTheme.typography.titleMedium, color = OledColors.TextPrimary)
                Text(
                    "Each question asks for the ordered solution plan only — no typing, no final calculation. " +
                        "A correct plan earns the question points. You see the score, per-technique breakdown and your mistakes at the end.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OledColors.TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ChapterSelectPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (selected) OledColors.PrimarySoft else OledColors.Surface,
        border = BorderStroke(1.dp, if (selected) OledColors.Primary else OledColors.Border),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) Color(0xFF93C5FD) else OledColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ExamModeCard(
    title: String,
    subtitle: String,
    accent: Color,
    badge: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = OledColors.Surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = OledColors.TextPrimary)
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OledColors.TextSecondary)
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(actionLabel, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ==================== EXAM RUNNER ====================

@Composable
private fun ExamRunnerView(
    ui: BacLimitsUiState,
    exam: ExamUiState,
    paper: ExamPaper,
    strings: AppStrings,
    onToggleTool: (String) -> Unit,
    onClearTools: () -> Unit,
    onSubmitAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onFinishExam: () -> Unit,
    onOpenFullscreen: (String) -> Unit
) {
    val idx = exam.currentIndex.coerceIn(0, (paper.items.size - 1).coerceAtLeast(0))
    val item = paper.items.getOrNull(idx)
    val exercise = paper.exercises.getOrNull(idx)
    val tools: List<StrategyTool> = ui.toolCatalog[paper.chapter].orEmpty().ifEmpty {
        ui.toolCatalog.values.asSequence().flatten().filter { it.chapter == paper.chapter }.toList()
    }
    val isLast = idx >= paper.items.size - 1
    val answered = exam.lastAnswerCorrect != null
    var helpTool by remember { mutableStateOf<StrategyTool?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Question ${idx + 1} / ${paper.items.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = OledColors.TextPrimary
                )
                Text(
                    text = "${paper.title} • ${formatScore(item?.points ?: 0.0)} pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = OledColors.TextSecondary
                )
            }
            val timerColor = when {
                exam.remainingSec <= 60 -> OledColors.Red
                exam.remainingSec <= 180 -> OledColors.Amber
                else -> OledColors.Teal
            }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = timerColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, timerColor.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(15.dp))
                    Text(formatClock(exam.remainingSec), style = MaterialTheme.typography.labelMedium, color = timerColor, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Question formula card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = OledColors.Surface,
            border = BorderStroke(1.dp, OledColors.BorderStrong)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KaTeXFormulaView(
                    latex = exercise?.fullLimitLatex ?: item?.fullLimitLatex ?: "",
                    modifier = Modifier.fillMaxWidth(),
                    fontPx = 19f,
                    minHeightDp = 66,
                    onTap = { onOpenFullscreen(exercise?.fullLimitLatex ?: item?.fullLimitLatex ?: "") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TagChip(item?.technique ?: "", OledColors.Primary)
                    TagChip("L${item?.difficulty ?: 1}", difficultyColor(item?.difficulty ?: 1))
                }
            }
        }

        if (!answered) {
            // Selected plan bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = OledColors.Surface,
                border = BorderStroke(1.dp, if (exam.selectedTools.isNotEmpty()) OledColors.Primary.copy(alpha = 0.55f) else OledColors.Border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (exam.selectedTools.isEmpty()) "Tap the tools in the correct order" else "Your plan: ${exam.selectedTools.size} step(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (exam.selectedTools.isEmpty()) OledColors.TextMuted else OledColors.TextPrimary
                    )
                    if (exam.selectedTools.isNotEmpty()) {
                        Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClearTools() }.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = OledColors.Red, modifier = Modifier.size(14.dp))
                            Text("Clear", style = MaterialTheme.typography.labelSmall, color = OledColors.Red)
                        }
                    }
                }
            }

            ToolGridForExam(
                tools = tools,
                selectedTools = exam.selectedTools,
                onToggleTool = onToggleTool,
                onToolLongClick = { helpTool = it }
            )
            ToolLongPressHint()

            Button(
                onClick = onSubmitAnswer,
                enabled = exam.selectedTools.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OledColors.Primary,
                    contentColor = Color.White,
                    disabledContainerColor = OledColors.SurfaceHighlight,
                    disabledContentColor = OledColors.TextMuted
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Check my plan", fontWeight = FontWeight.ExtraBold)
            }
        } else {
            val ok = exam.lastAnswerCorrect == true
            val accent = if (ok) OledColors.Green else OledColors.Red
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (ok) OledColors.GreenSoft else OledColors.RedSoft,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (ok) "Correct! +${formatScore(item?.points ?: 0.0)} pts" else "Not this time",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                    }
                    val msg = exam.lastGrade?.message?.get(ui.lang).orEmpty()
                    if (msg.isNotBlank()) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = OledColors.TextPrimary)
                    }
                    if (!ok) {
                        Text("Correct plan:", style = MaterialTheme.typography.labelMedium, color = OledColors.TextSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            exam.lastGrade?.canonicalOrder.orEmpty().forEachIndexed { i, tid ->
                                val tool = tools.firstOrNull { it.id == tid }
                                    ?: ui.toolCatalog.values.asSequence().flatten().firstOrNull { it.id == tid }
                                val col = parseAccentColor(tool?.colorHex ?: "#3B82F6")
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = col.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, col.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "${i + 1}. ${tool?.shortLabel(ui.lang) ?: tid}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OledColors.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Answer: ${item?.answerLatex ?: ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OledColors.TextSecondary
                        )
                    }
                }
            }

            Button(
                onClick = { if (isLast) onFinishExam() else onNextQuestion() },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = if (isLast) "Finish & see score" else "Next question",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Text(
            text = "Answered: ${exam.answers.size} / ${paper.items.size}",
            style = MaterialTheme.typography.labelSmall,
            color = OledColors.TextMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
    }

    val activeHelpTool = helpTool
    if (activeHelpTool != null) {
        val help = ArabicToolGuide.forId(activeHelpTool.id)
        if (help != null) {
            ToolHelpDialog(tool = activeHelpTool, help = help, onDismiss = { helpTool = null })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolGridForExam(
    tools: List<StrategyTool>,
    selectedTools: List<String>,
    onToggleTool: (String) -> Unit,
    onToolLongClick: (StrategyTool) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tools.chunked(2).forEach { rowTools ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowTools.forEach { tool ->
                    val order = selectedTools.indexOf(tool.id).takeIf { it >= 0 }?.plus(1)
                    val accent = parseAccentColor(tool.colorHex)
                    val selected = order != null
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .combinedClickable(
                                onClick = { onToggleTool(tool.id) },
                                onLongClick = { onToolLongClick(tool) }
                            ),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accent.copy(alpha = 0.20f) else OledColors.Surface,
                        border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) accent else OledColors.BorderStrong)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
                            if (order != null) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                        .align(Alignment.TopEnd),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$order", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                                }
                            }
                            Text(
                                text = tool.shortLabel("en"),
                                style = MaterialTheme.typography.labelMedium,
                                color = OledColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.CenterStart).padding(end = if (selected) 20.dp else 4.dp)
                            )
                        }
                    }
                }
                if (rowTools.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TagChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun difficultyColor(difficulty: Int): Color = when (difficulty) {
    1 -> OledColors.Green
    2 -> OledColors.Amber
    else -> OledColors.Red
}

// ==================== EXAM RESULT ====================

@Composable
private fun ExamResultView(
    exam: ExamUiState,
    paper: ExamPaper,
    ui: BacLimitsUiState,
    onStartExam: (String, String) -> Unit,
    onExitExam: () -> Unit,
    onOpenFullscreen: (String) -> Unit
) {
    val summary: ExamSummary? = exam.summary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (summary == null) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = OledColors.Primary, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
            }
            return@Column
        }
        val accent = when {
            summary.scorePct >= 80 -> OledColors.Green
            summary.scorePct >= 50 -> OledColors.Amber
            else -> OledColors.Red
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = OledColors.Surface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when (paper.mode) {
                        "daily" -> "Daily Challenge result"
                        "weakness" -> "Weakness Drill result"
                        else -> "Bac Blanc result"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = OledColors.TextSecondary
                )
                Text(
                    text = "${formatScore(summary.scoreOutOf20)} / 20",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
                Text(
                    text = summary.gradeLabel + " — " + summary.scorePct + "%",
                    style = MaterialTheme.typography.titleMedium,
                    color = OledColors.TextPrimary
                )
                Text(
                    text = summary.verdict,
                    style = MaterialTheme.typography.bodySmall,
                    color = OledColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatChip("${summary.correctCount}/${summary.questionCount} correct", OledColors.Primary)
                    StatChip("${summary.accuracyPct}% accuracy", OledColors.Teal)
                    StatChip(formatClock(summary.totalTimeSec.toInt()), OledColors.Amber)
                }
                if (exam.bestExamScore != null) {
                    Text(
                        text = "Personal best: ${formatScore(exam.bestExamScore)} / 20",
                        style = MaterialTheme.typography.labelSmall,
                        color = OledColors.Amber
                    )
                }
            }
        }

        if (summary.perTechnique.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = OledColors.Surface,
                border = BorderStroke(1.dp, OledColors.Border)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Score by technique", style = MaterialTheme.typography.titleMedium, color = OledColors.TextPrimary)
                    summary.perTechnique.forEach { row ->
                        val col = when {
                            row.pct >= 80 -> OledColors.Green
                            row.pct >= 50 -> OledColors.Amber
                            else -> OledColors.Red
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(row.technique, style = MaterialTheme.typography.labelMedium, color = OledColors.TextPrimary)
                                Text(
                                    "${row.correct}/${row.total} • ${formatScore(row.pointsEarned)}/${formatScore(row.pointsTotal)} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = col
                                )
                            }
                            ProgressBar(pct = row.pct, color = col)
                        }
                    }
                }
            }
        }

        if (summary.mistakes.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = OledColors.Surface,
                border = BorderStroke(1.dp, OledColors.Red.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mistakes to review", style = MaterialTheme.typography.titleMedium, color = OledColors.TextPrimary)
                    summary.mistakes.forEach { m ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenFullscreen(m.fullLimitLatex) }
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                TagChip(m.technique, OledColors.Primary)
                                TagChip("L${m.difficulty}", difficultyColor(m.difficulty))
                                Text(
                                    text = m.subPattern.ifBlank { "-" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OledColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (m.fullLimitLatex.isNotBlank()) {
                                KaTeXFormulaView(
                                    latex = m.fullLimitLatex,
                                    modifier = Modifier.fillMaxWidth(),
                                    fontPx = 15f,
                                    minHeightDp = 44
                                )
                            }
                            Text(
                                text = "Answer: ${m.answerLatex} • seed ${m.seed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OledColors.TextMuted
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onStartExam("bac_blanc", paper.chapter) },
            colors = ButtonDefaults.buttonColors(containerColor = OledColors.Primary, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) { Text("New Bac Blanc", fontWeight = FontWeight.ExtraBold) }

        OutlinedButton(
            onClick = { onStartExam("weakness", paper.chapter) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp),
            border = BorderStroke(1.dp, OledColors.Amber.copy(alpha = 0.6f))
        ) { Text("Drill my weaknesses now", color = OledColors.Amber, fontWeight = FontWeight.Bold) }

        OutlinedButton(
            onClick = onExitExam,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp),
            border = BorderStroke(1.dp, OledColors.Border)
        ) { Text("Back to Bac Arena", color = OledColors.TextSecondary, fontWeight = FontWeight.Bold) }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StatChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ProgressBar(pct: Int, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(OledColors.SurfaceHighlight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth((pct.coerceIn(0, 100)) / 100f)
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(color)
        )
    }
}

// ==================== REVIEW TAB ====================

@Composable
private fun ReviewTabContent(
    ui: BacLimitsUiState,
    onStartExam: (String, String) -> Unit,
    onOpenFullscreen: (String) -> Unit
) {
    val exam = ui.exam
    val plan = exam.reviewPlan
    val autopsy = exam.autopsy
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (exam.hubLoading && plan == null) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = OledColors.Primary, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
            }
            return@Column
        }
        if (plan == null) {
            Text("Review queue is not loaded yet. Tap Refresh.", style = MaterialTheme.typography.bodySmall, color = OledColors.TextSecondary)
            return@Column
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = if (plan.dueCount > 0) OledColors.AmberSoft else OledColors.GreenSoft,
            border = BorderStroke(1.dp, (if (plan.dueCount > 0) OledColors.Amber else OledColors.Green).copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (plan.chapter == "sequences") "Smart Review — Sequences" else "Smart Review — Limits",
                    style = MaterialTheme.typography.titleMedium,
                    color = OledColors.TextPrimary
                )
                Text(plan.summary, style = MaterialTheme.typography.bodySmall, color = OledColors.TextSecondary)
                if (plan.nextReviewInHours != null) {
                    Text(
                        text = "Next scheduled review in ${formatHours(plan.nextReviewInHours)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OledColors.TextMuted
                    )
                }
            }
        }

        if (plan.items.isEmpty()) {
            Text(
                text = "Nothing due. Take a Bac Blanc or start a new technique to build more memory items.",
                style = MaterialTheme.typography.bodySmall,
                color = OledColors.TextSecondary
            )
        } else {
            Button(
                onClick = { onStartExam("weakness", plan.chapter) },
                colors = ButtonDefaults.buttonColors(containerColor = OledColors.Primary, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) { Text("Drill these weaknesses now", fontWeight = FontWeight.ExtraBold) }

            plan.items.forEach { item ->
                val reasonColor = when (item.reasonCode) {
                    "overdue_weak" -> OledColors.Red
                    "overdue" -> OledColors.Amber
                    "recent_mistake" -> OledColors.Amber
                    else -> OledColors.Primary
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = OledColors.Surface,
                    border = BorderStroke(1.dp, reasonColor.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.subPattern.ifBlank { item.technique },
                                style = MaterialTheme.typography.labelMedium,
                                color = OledColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text("${item.masteryPct}%", style = MaterialTheme.typography.labelMedium, color = reasonColor, fontWeight = FontWeight.ExtraBold)
                        }
                        ProgressBar(pct = item.masteryPct, color = reasonColor)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TagChip(item.technique, OledColors.Primary)
                            Text(
                                text = item.reasonText + if (item.overdueHours > 0) " • overdue ${formatHours(item.overdueHours)}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = OledColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (plan.weakTechniques.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = OledColors.Surface,
                border = BorderStroke(1.dp, OledColors.Border)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Weakest techniques", style = MaterialTheme.typography.titleMedium, color = OledColors.TextPrimary)
                    plan.weakTechniques.forEach { w ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(w.technique, style = MaterialTheme.typography.labelMedium, color = OledColors.TextPrimary)
                            Text(
                                text = "${w.masteryPct}% • ${w.recentErrors} recent mistake(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (w.masteryPct < 50) OledColors.Red else OledColors.Amber
                            )
                        }
                    }
                }
            }
        }

        if (autopsy != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = OledColors.Surface,
                border = BorderStroke(1.dp, OledColors.Border)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mistake autopsy", style = MaterialTheme.typography.titleMedium, color = OledColors.TextPrimary)
                    Text(autopsy.headline, style = MaterialTheme.typography.bodySmall, color = OledColors.TextSecondary)
                    if (autopsy.topMistakes.isNotEmpty()) {
                        Text("Repeated mistakes", style = MaterialTheme.typography.labelMedium, color = OledColors.TextSecondary)
                        autopsy.topMistakes.forEach { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = m.subPattern,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OledColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${m.missed} missed • ${m.missRatePct}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OledColors.Red
                                )
                            }
                        }
                    }
                    if (autopsy.toolConfusions.isNotEmpty()) {
                        Text("Confused tools", style = MaterialTheme.typography.labelMedium, color = OledColors.TextSecondary)
                        autopsy.toolConfusions.take(3).forEach { c ->
                            Text(
                                text = "Expected ${c.expectedTool}, you picked ${c.chosenTool} (${c.hits}x)",
                                style = MaterialTheme.typography.labelSmall,
                                color = OledColors.Amber
                            )
                        }
                    }
                    if (autopsy.orderConfusions.isNotEmpty()) {
                        Text("Order mix-ups", style = MaterialTheme.typography.labelMedium, color = OledColors.TextSecondary)
                        autopsy.orderConfusions.take(3).forEach { o ->
                            Text(
                                text = "${o.firstTool} before ${o.secondTool} (${o.hits}x)",
                                style = MaterialTheme.typography.labelSmall,
                                color = OledColors.Amber
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

// ==================== FORMULAS TAB ====================

@Composable
private fun FormulasTabContent(ui: BacLimitsUiState, onOpenFullscreen: (String) -> Unit) {
    val exam = ui.exam
    var filter by remember { mutableStateOf("all") }
    val formulas = exam.formulas.filter { filter == "all" || it.chapter == filter }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChapterSelectPill("All (${exam.formulas.size})", filter == "all") { filter = "all" }
            ChapterSelectPill("Limits", filter == "limits") { filter = "limits" }
            ChapterSelectPill("Sequences", filter == "sequences") { filter = "sequences" }
        }
        if (exam.hubLoading && exam.formulas.isEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = OledColors.Primary, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
            }
            return@Column
        }
        if (exam.formulas.isEmpty()) {
            Text("Formula sheet is not loaded yet. Tap Refresh.", style = MaterialTheme.typography.bodySmall, color = OledColors.TextSecondary)
            return@Column
        }
        formulas.forEach { f ->
            val accent = if (f.chapter == "sequences") OledColors.Teal else OledColors.Primary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFullscreen(f.latex) },
                shape = RoundedCornerShape(16.dp),
                color = OledColors.Surface,
                border = BorderStroke(1.dp, OledColors.Border)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = f.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = OledColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TagChip(f.category, accent)
                    }
                    KaTeXFormulaView(
                        latex = f.latex,
                        modifier = Modifier.fillMaxWidth(),
                        fontPx = 18f,
                        minHeightDp = 54
                    )
                    if (f.note.isNotBlank()) {
                        Text(f.note, style = MaterialTheme.typography.bodySmall, color = OledColors.TextSecondary)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

// ==================== INSIGHTS TAB ====================

@Composable
private fun InsightsTabContent(ui: BacLimitsUiState) {
    val exam = ui.exam
    val insights = exam.insights
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (exam.hubLoading && insights == null) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = OledColors.Primary, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
            }
            return@Column
        }
        if (insights == null) {
            Text("Insights are not loaded yet. Tap Refresh.", style = MaterialTheme.typography.bodySmall, color = OledColors.TextSecondary)
            return@Column
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = OledColors.Surface,
            border = BorderStroke(1.dp, OledColors.Amber.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Level ${insights.level} • ${insights.rank}",
                            style = MaterialTheme.typography.titleLarge,
                            color = OledColors.Amber
                        )
                        Text(
                            text = "${insights.xp} XP total",
                            style = MaterialTheme.typography.labelSmall,
                            color = OledColors.TextSecondary
                        )
                    }
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = OledColors.Amber, modifier = Modifier.size(34.dp))
                }
                ProgressBar(pct = insights.levelProgressPct, color = OledColors.Amber)
                Text(
                    text = "${insights.xpIntoLevel} / ${insights.xpPerLevel} XP • ${insights.xpToNext} XP to level ${insights.level + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = OledColors.TextSecondary
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = OledColors.PrimarySoft,
            border = BorderStroke(1.dp, OledColors.Primary.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Today's prescription", style = MaterialTheme.typography.titleMedium, color = OledColors.TextPrimary)
                Text(insights.prescription, style = MaterialTheme.typography.bodySmall, color = OledColors.TextSecondary)
                Text(
                    text = "${insights.masteredTechniques} mastered techniques • ${insights.attemptedTechniques} explored",
                    style = MaterialTheme.typography.labelSmall,
                    color = OledColors.TextMuted
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = OledColors.Surface,
            border = BorderStroke(1.dp, OledColors.Border)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Achievements (${insights.achievementsUnlocked}/${insights.achievementsTotal})",
                    style = MaterialTheme.typography.titleMedium,
                    color = OledColors.TextPrimary
                )
                insights.achievements.forEach { a ->
                    val col = if (a.unlocked) OledColors.Green else OledColors.TextMuted
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (a.unlocked) OledColors.GreenSoft else OledColors.SurfaceHighlight,
                            border = BorderStroke(1.dp, col.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = if (a.unlocked) a.icon.ifBlank { "★" } else "🔒",
                                fontSize = 16.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = a.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (a.unlocked) OledColors.TextPrimary else OledColors.TextSecondary
                            )
                            Text(
                                text = a.desc,
                                style = MaterialTheme.typography.labelSmall,
                                color = OledColors.TextMuted
                            )
                            if (!a.unlocked && a.target > 0) {
                                ProgressBar(pct = a.progressPct, color = OledColors.Primary)
                                Text("${a.current} / ${a.target}", style = MaterialTheme.typography.labelSmall, color = OledColors.TextMuted)
                            }
                        }
                        if (a.unlocked) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = OledColors.Green, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = OledColors.TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

// ==================== SMALL HELPERS ====================

internal fun formatScore(value: Double): String {
    val rounded = kotlin.math.round(value * 100.0) / 100.0
    return if (rounded == kotlin.math.floor(rounded)) rounded.toInt().toString() else rounded.toString()
}

internal fun formatClock(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val m = s / 60
    val r = s % 60
    return "%d:%02d".format(m, r)
}

internal fun formatHours(hours: Double): String {
    return when {
        hours < 1.0 -> "${(hours * 60).toInt().coerceAtLeast(1)} min"
        hours < 48.0 -> "${kotlin.math.round(hours)} h"
        else -> "${kotlin.math.round(hours / 24.0)} d"
    }
}
