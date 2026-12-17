/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.librefit.R

private val Up = Color(0xFF3DDC84)
private val Down = Color(0xFFFF6B6B)

@Composable
fun WorkoutSummaryCard(summary: WorkoutSummary, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = stringResource(R.string.abrafit_results).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    value = "${summary.completedSets}/${summary.totalSets}",
                    label = stringResource(R.string.abrafit_sets),
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    value = summary.totalReps.toString(),
                    label = stringResource(R.string.abrafit_reps),
                    delta = summary.repsChange?.let { if (it >= 0) "+$it" else "$it" },
                    positive = (summary.repsChange ?: 0) >= 0,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    value = summary.volumeChangePercent?.let { if (it >= 0) "+$it%" else "$it%" } ?: "—",
                    label = stringResource(R.string.abrafit_volume_vs_last),
                    valueColor = summary.volumeChangePercent?.let { if (it >= 0) Up else Down },
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    value = summary.records.size.toString(),
                    label = stringResource(R.string.abrafit_records),
                    valueColor = if (summary.records.isNotEmpty()) MaterialTheme.colorScheme.primary else null,
                    modifier = Modifier.weight(1f)
                )
            }

            if (summary.volumeChangePercent == null) {
                Text(
                    stringResource(R.string.abrafit_first_time_routine),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (summary.records.isNotEmpty()) {
                HorizontalDivider()
                Section("🏆  " + stringResource(R.string.abrafit_new_records)) {
                    summary.records.forEach { r ->
                        Text(r.exerciseName, fontWeight = FontWeight.SemiBold)
                        Text(
                            r.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (summary.increaseLoad.isNotEmpty()) {
                HorizontalDivider()
                Section("⬆️  " + stringResource(R.string.abrafit_increase_load)) {
                    summary.increaseLoad.forEach { Text("• $it") }
                    Text(
                        stringResource(R.string.abrafit_increase_load_why),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (summary.belowRange.isNotEmpty()) {
                HorizontalDivider()
                Section("↩️  " + stringResource(R.string.abrafit_below_range)) {
                    summary.belowRange.forEach { Text("• $it") }
                    Text(
                        stringResource(R.string.abrafit_below_range_why),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    delta: String? = null,
    positive: Boolean = true,
    valueColor: Color? = null,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.large)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        if (delta != null) {
            Text(
                delta + " " + stringResource(R.string.abrafit_vs_last),
                style = MaterialTheme.typography.labelSmall,
                color = if (positive) Up else Down
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
