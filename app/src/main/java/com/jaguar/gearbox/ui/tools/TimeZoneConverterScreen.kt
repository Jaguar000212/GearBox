package com.jaguar.gearbox.ui.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.data.parseTimeZoneSnapshot
import com.jaguar.gearbox.logic.CONVERSION_ZONE_IDS
import com.jaguar.gearbox.logic.TimeZoneConversionError
import com.jaguar.gearbox.logic.TimeZoneConversionResult
import com.jaguar.gearbox.logic.conversionLocalText
import com.jaguar.gearbox.logic.convertTimeZone
import com.jaguar.gearbox.logic.parseConversionDate
import com.jaguar.gearbox.logic.parseConversionTime
import com.jaguar.gearbox.logic.resolveTimeZoneSource
import com.jaguar.gearbox.logic.validConversionZone
import com.jaguar.gearbox.ui.components.AdaptiveToolLayout
import com.jaguar.gearbox.ui.components.CompactChoiceSelector
import com.jaguar.gearbox.ui.components.InstrumentReadout
import com.jaguar.gearbox.ui.components.ToolActions
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberToolHistory
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TimeZoneConverterScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val initialDate = remember {
        LocalDate.now(java.time.ZoneOffset.UTC)
            .coerceIn(LocalDate.of(1900, 1, 1), LocalDate.of(2100, 12, 31)).toString()
    }
    var date by rememberSaveable { mutableStateOf(initialDate) }
    var time by rememberSaveable { mutableStateOf("12:00") }
    var sourceZone by rememberSaveable { mutableStateOf("UTC") }
    var targetZone by rememberSaveable { mutableStateOf("UTC") }
    var sourceOffset by rememberSaveable { mutableStateOf("AUTO") }
    var result by remember { mutableStateOf<TimeZoneConversionResult?>(null) }
    var restoreError by remember { mutableStateOf(false) }
    val source = resolveTimeZoneSource(date, time, sourceZone)
    val inputs = mapOf(
        "date" to date,
        "time" to time,
        "sourceZone" to sourceZone,
        "targetZone" to targetZone,
        "sourceOffset" to sourceOffset
    )

    fun edited(resetOffset: Boolean = false) {
        result = null; restoreError = false; if (resetOffset) sourceOffset = "AUTO"
    }

    fun restore(values: Map<String, String>, completed: Boolean = false) {
        val saved = parseTimeZoneSnapshot(values)
        if (saved == null) {
            restoreError = true; return
        }
        date = saved.date; time = saved.time; sourceZone = saved.sourceZone; targetZone =
            saved.targetZone; sourceOffset = saved.sourceOffset
        edited()
        if (completed) result = convertTimeZone(date, time, sourceZone, targetZone, sourceOffset)
    }

    val output = result?.takeIf { it.error == null }?.let {
        val from = requireNotNull(it.source);
        val to = requireNotNull(it.target)
        context.getString(
            R.string.zone_output, conversionLocalText(from), from.zone.id, from.offset.id,
            conversionLocalText(to), to.zone.id, to.offset.id, from.toInstant().toString()
        )
    }
    val history =
        rememberToolHistory(
            route = Tools.ROUTE_TIME_ZONE_CONVERTER,
            inputs = inputs,
            output = output,
            modeInputs = if (validConversionZone(sourceZone) && validConversionZone(targetZone)) mapOf(
                "sourceZone" to sourceZone,
                "targetZone" to targetZone
            ) else emptyMap(),
            onRestore = { restore(it) },
            onRestoreLastResult = { restore(it, completed = true) },
            onRestoreMode = { values ->
                val from = values["sourceZone"];
                val to = values["targetZone"]
                if (from != null && to != null && validConversionZone(from) && validConversionZone(
                        to
                    )
                ) {
                    sourceZone = from; targetZone = to; edited(resetOffset = true)
                }
            },
            resultRequiresExplicitAction = true,
            restoredResultRequiresExplicitAction = { false })
    val canConvert = source.error == null && validConversionZone(targetZone) &&
            ((source.offsets.size == 1 && sourceOffset == "AUTO") || (source.offsets.size == 2 && source.offsets.any { it.id == sourceOffset }))
    ToolScaffold(
        stringResource(R.string.zone_converter_title),
        Tools.byRoute(Tools.ROUTE_TIME_ZONE_CONVERTER)!!.icon,
        onNavigateBack,
        history = history
    ) {
        AdaptiveToolLayout(input = {
            Text(stringResource(R.string.zone_intro), style = MaterialTheme.typography.bodyMedium)
            ConversionZoneField(sourceZone, { sourceZone = it; edited(true) }, R.string.zone_source)
            ConversionZoneField(targetZone, { targetZone = it; edited() }, R.string.zone_target)
            OutlinedTextField(
                date,
                { date = it; edited(true) },
                label = { Text(stringResource(R.string.zone_date)) },
                singleLine = true,
                isError = parseConversionDate(date) == null,
                supportingText = { if (parseConversionDate(date) == null) Text(stringResource(R.string.zone_date_error)) },
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(
                onClick = {
                    date = LocalDate.now(ZoneId.of(sourceZone))
                        .coerceIn(LocalDate.of(1900, 1, 1), LocalDate.of(2100, 12, 31)).toString()
                    edited(true)
                },
                enabled = validConversionZone(sourceZone)
            ) { Text(stringResource(R.string.zone_today)) }
            OutlinedTextField(
                time,
                { time = it; edited(true) },
                label = { Text(stringResource(R.string.zone_time)) },
                singleLine = true,
                isError = parseConversionTime(time) == null,
                supportingText = { if (parseConversionTime(time) == null) Text(stringResource(R.string.zone_time_error)) },
                modifier = Modifier.fillMaxWidth()
            )
            if (source.error == TimeZoneConversionError.GAP) Text(
                stringResource(R.string.zone_gap_error),
                color = MaterialTheme.colorScheme.error
            )
            if (source.offsets.size == 2) {
                Text(stringResource(R.string.zone_overlap_error))
                CompactChoiceSelector(
                    stringResource(R.string.zone_offset),
                    sourceOffset,
                    listOf("AUTO") + source.offsets.map { it.id },
                    {
                        when (it) {
                            "AUTO" -> context.getString(R.string.zone_choose_offset)
                            source.offsets.first().id -> context.getString(
                                R.string.zone_first_occurrence,
                                it
                            )

                            else -> context.getString(R.string.zone_second_occurrence, it)
                        }
                    },
                    { sourceOffset = it; edited() })
            }
            Button(
                enabled = canConvert,
                onClick = {
                    result = convertTimeZone(
                        date,
                        time,
                        sourceZone,
                        targetZone,
                        sourceOffset
                    ); restoreError = false
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.zone_convert)) }
            result?.error?.let {
                Text(
                    stringResource(
                        when (it) {
                            TimeZoneConversionError.INVALID_DATE -> R.string.zone_date_error
                            TimeZoneConversionError.INVALID_TIME -> R.string.zone_time_error
                            TimeZoneConversionError.INVALID_ZONE -> R.string.zone_id_error
                            TimeZoneConversionError.GAP -> R.string.zone_gap_error
                            TimeZoneConversionError.OVERLAP_CHOICE_REQUIRED -> R.string.zone_overlap_error
                            TimeZoneConversionError.INVALID_OFFSET -> R.string.zone_offset_error
                            TimeZoneConversionError.OUT_OF_RANGE -> R.string.zone_range_error
                        }
                    ), color = MaterialTheme.colorScheme.error
                )
            }
            if (restoreError) Text(
                stringResource(R.string.zone_restore_error),
                color = MaterialTheme.colorScheme.error
            )
        }, result = {
            Text(
                stringResource(R.string.zone_result_heading),
                style = MaterialTheme.typography.titleLarge
            )
            if (output != null) {
                val converted = requireNotNull(result)
                val from = requireNotNull(converted.source)
                val to = requireNotNull(converted.target)
                val dayLabel = when {
                    to.toLocalDate() == from.toLocalDate() -> R.string.zone_same_day
                    to.toLocalDate() == from.toLocalDate().plusDays(1) -> R.string.zone_next_day
                    to.toLocalDate() == from.toLocalDate()
                        .minusDays(1) -> R.string.zone_previous_day

                    else -> R.string.zone_different_day
                }
                InstrumentReadout(
                    label = stringResource(R.string.zone_destination, cityLabel(to.zone.id), stringResource(dayLabel)),
                    value = to.format(DateTimeFormatter.ofPattern(if (to.second == 0) "HH:mm" else "HH:mm:ss")),
                    status = to.toLocalDate().toString()
                ) {
                    SelectionContainer { Text(output, style = MaterialTheme.typography.bodyMedium) }
                }
            } else Text(stringResource(R.string.zone_empty))
            ToolActions(
                onCopy = {
                    output?.let {
                        context.copyToClipboard(
                            context.getString(R.string.zone_converter_title),
                            it
                        )
                    }
                },
                onShare = { output?.let { context.shareText(it) } },
                onClear = { date = initialDate; time = "12:00"; edited(true) },
                resultEnabled = output != null,
                clearEnabled = date != initialDate || time != "12:00" || sourceOffset != "AUTO" || result != null
            )
        })
        ToolReferenceFooter(
            R.string.zone_rules,
            R.string.zone_restore
        )

    }
}

private val commonConversionZones = listOf(
    "UTC", "Asia/Kolkata", "Europe/London", "America/New_York", "America/Los_Angeles",
    "Europe/Paris", "Asia/Dubai", "Asia/Singapore", "Asia/Tokyo", "Australia/Sydney",
)

private fun cityLabel(id: String): String = id.substringAfterLast('/').replace('_', ' ')

@Composable
private fun ConversionZoneField(value: String, onChange: (String) -> Unit, label: Int) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val title = stringResource(label)
    val selection = stringResource(R.string.shared_label_value, title, cityLabel(value))
    OutlinedButton(
        onClick = { query = ""; showPicker = true },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(selection)
    }
    if (showPicker) {
        val choices = remember(query) {
            val term = query.trim().replace('_', ' ')
            if (term.isEmpty()) commonConversionZones.filter(::validConversionZone)
            else (commonConversionZones.filter(::validConversionZone) + CONVERSION_ZONE_IDS).distinct()
                .filter {
                    cityLabel(it).contains(term, ignoreCase = true) || it.replace('_', ' ')
                        .contains(term, ignoreCase = true)
                }
                .sortedBy {
                    if (cityLabel(it).equals(term, ignoreCase = true) ||
                        it.replace('_', ' ').equals(term, ignoreCase = true)
                    ) 0 else 1
                }
                .take(12)
        }
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(title) },
            text = {
                Column {
                    OutlinedTextField(
                        query,
                        { query = it },
                        label = { Text(stringResource(R.string.zone_search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (choices.isEmpty()) Text(stringResource(R.string.zone_no_matches))
                    else Column(
                        Modifier
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        choices.forEach { candidate ->
                            TextButton(onClick = {
                                if (candidate != value) onChange(candidate)
                                showPicker = false
                            }, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(cityLabel(candidate))
                                    if (candidate != cityLabel(candidate)) {
                                        Text(candidate, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPicker = false
                }) { Text(stringResource(R.string.zone_close_picker)) }
            },
        )
    }
}
