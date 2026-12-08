package dev.ikna.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ikna.data.repo.StudyStats
import dev.ikna.data.repo.StudyTarget
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Three small factual counts, with context and concrete cards available on request. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IknaStudyStatsContent(snapshot: StudyStats) {
    var days by remember { mutableStateOf(7) }
    var showExplanation by remember { mutableStateOf(false) }
    val period = if (days == 7) snapshot.week else snapshot.month
    val colors = MaterialTheme.colorScheme
    val cardShape = iknaCardShape()
    val controlShape = iknaControlShape()
    val surfaceFill = lerp(colors.background, colors.surfaceVariant, 0.22f)
    val noteFill = lerp(colors.background, colors.surfaceVariant, 0.34f)
    val borderColor = colors.outlineVariant.copy(alpha = 0.50f)
    val hairline = colors.outlineVariant.copy(alpha = 0.34f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                IknaChip(label = S.t("study.001"), selected = days == 7, onClick = { days = 7 })
                IknaChip(label = S.t("study.002"), selected = days == 30, onClick = { days = 30 })
            }
            snapshot.nextDueAt?.let { next ->
                val formatter = remember(S.lang) { DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag(S.lang)) }
                val zone = remember(snapshot.zone) { ZoneId.of(snapshot.zone) }
                Box(
                    modifier = Modifier
                        .clip(controlShape)
                        .background(surfaceFill, controlShape)
                        .border(1.dp, borderColor, controlShape)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = S.t("stats.next") + " " + formatter.format(Instant.ofEpochMilli(next).atZone(zone)),
                        style = iknaNumberStyle(MaterialTheme.typography.labelMedium),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(surfaceFill, cardShape)
                .border(1.dp, borderColor, cardShape)
                .padding(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            if (period.answers == 0) {
                Text(
                    text = S.t("study.017"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth >= 420.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(Space.md),
                        verticalAlignment = Alignment.Top
                    ) {
                        StudyMetric(S.t("study.003"), period.targets, stacked = true, modifier = Modifier.weight(1f))
                        Box(Modifier.width(1.dp).fillMaxHeight().background(hairline))
                        StudyMetric(S.t("study.004"), period.firstRecordedTargets, stacked = true, modifier = Modifier.weight(1f))
                        Box(Modifier.width(1.dp).fillMaxHeight().background(hairline))
                        StudyMetric(S.t("study.005"), period.repeatAnswers, stacked = true, modifier = Modifier.weight(1f))
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        StudyMetric(S.t("study.003"), period.targets)
                        Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
                        StudyMetric(S.t("study.004"), period.firstRecordedTargets)
                        Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
                        StudyMetric(S.t("study.005"), period.repeatAnswers)
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                if (period.repeatAnswers >= 5) {
                    val ratio = (period.recalledRepeatAnswers.toFloat() / period.repeatAnswers.toFloat()).coerceIn(0f, 1f)
                    IknaProgress(fraction = ratio)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (period.repeatAnswers >= 5) {
                            studyText("study.007", "recalled" to period.recalledRepeatAnswers, "total" to period.repeatAnswers)
                        } else {
                            S.t("stats.recall_sample")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(Space.sm))
                    Text(
                        text = studyText("study.006", "count" to period.answers),
                        style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                        color = colors.onSurfaceVariant
                    )
                }
            }

            IknaTextButton(
                label = S.t(if (showExplanation) "study.015" else "study.008"),
                color = colors.onSurfaceVariant,
                horizontalPadding = 0.dp,
                onClick = { showExplanation = !showExplanation }
            )

            if (showExplanation) {
                val zone = remember(snapshot.zone) { ZoneId.of(snapshot.zone) }
                val formatter = remember(S.lang) { DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag(S.lang)) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(controlShape)
                        .background(noteFill, controlShape)
                        .border(1.dp, hairline, controlShape)
                        .padding(Space.md),
                    verticalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    Text(
                        text = studyText(
                            "study.021",
                            "from" to formatter.format(Instant.ofEpochMilli(period.from).atZone(zone)),
                            "to" to formatter.format(Instant.ofEpochMilli(period.until).atZone(zone)),
                            "hour" to snapshot.dayStartHour.toString().padStart(2, '0'),
                            "zone" to snapshot.zone
                        ),
                        style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                        color = colors.onSurfaceVariant
                    )
                    Text(S.t("study.009"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    if (period.unclassifiedAnswers > 0) {
                        Text(
                            text = studyText("study.022", "count" to period.unclassifiedAnswers),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Text(S.t("study.020"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
        }

        key(days) {
            StudyTargetGroup("study.010", "study.011", period.recovered)
            StudyTargetGroup("study.012", "study.013", period.attention)
        }
    }
}

@Composable
private fun StudyMetric(
    label: String,
    count: Int,
    stacked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    if (stacked) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = count.toString(),
                style = iknaNumberStyle(MaterialTheme.typography.headlineSmall, strong = true),
                color = colors.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth().heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.width(Space.md))
            Text(
                text = count.toString(),
                style = iknaNumberStyle(MaterialTheme.typography.titleLarge, strong = true),
                color = colors.onBackground
            )
        }
    }
}

@Composable
private fun StudyTargetGroup(title: String, explanation: String, targets: List<StudyTarget>) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val cardShape = iknaCardShape()
    val badgeShape = iknaCompactShape()
    val surfaceFill = lerp(colors.background, colors.surfaceVariant, 0.22f)
    val badgeFill = lerp(colors.background, colors.surfaceVariant, 0.42f)
    val borderColor = colors.outlineVariant.copy(alpha = 0.50f)
    val hairline = colors.outlineVariant.copy(alpha = 0.34f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(surfaceFill, cardShape)
            .border(1.dp, borderColor, cardShape)
            .padding(horizontal = Space.lg, vertical = Space.md),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Text(
                text = S.t(title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(badgeShape)
                    .background(badgeFill, badgeShape)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = targets.size.toString(),
                    style = iknaNumberStyle(MaterialTheme.typography.labelMedium, strong = true),
                    color = if (targets.isNotEmpty()) colors.primary else colors.onSurfaceVariant
                )
            }
            IknaTextButton(
                label = S.t(if (expanded) "study.015" else "study.014"),
                color = colors.onSurfaceVariant,
                horizontalPadding = 8.dp,
                onClick = { expanded = !expanded }
            )
        }
        if (!expanded) return
        Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
        Text(
            text = S.t(explanation),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        if (targets.isEmpty()) {
            Text(
                text = S.t("study.016"),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
        targets.take(5).forEachIndexed { idx, target ->
            if (idx > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = target.text.ifBlank { S.t("study.018") },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    if (target.language.isNotBlank()) {
                        Text(
                            text = target.language.uppercase(Locale.ROOT),
                            style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                            color = colors.primary
                        )
                    }
                }
                if (target.translation.isNotBlank()) {
                    Text(
                        text = target.translation,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Text(
                    text = studyText("study.023", "misses" to target.misses, "later" to target.laterRecalls),
                    style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                    color = colors.onSurfaceVariant.copy(alpha = 0.80f)
                )
            }
        }
        if (targets.size > 5) {
            Text(
                text = studyText("study.019", "shown" to 5, "total" to targets.size),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
fun IknaStatsLoadFailure(onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(S.t("study.024"), style = MaterialTheme.typography.bodyMedium)
        IknaTextButton(S.t("load.002"), onClick = onRetry)
    }
}

internal fun studyText(key: String, vararg values: Pair<String, Any>): String =
    values.fold(S.t(key)) { result, (name, value) -> result.replace("{$name}", value.toString()) }
