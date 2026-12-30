package com.dientuki.blaster

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private const val LONGEST_NUMBER = 9_999
private const val A_YEAR = 365

private val SPANS = mapOf(
    SmartThing.Year to listOf(1980, 1990, 2000, 2010, 2020),
    SmartThing.Added to listOf(7, 30, 90, A_YEAR),
    SmartThing.Times to listOf(1, 5, 10, 20),
    SmartThing.Heard to listOf(7, 30, 90, A_YEAR),
)

// Spec 002, REQ-82
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Text(
                title,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            content()
        }
    }
}

@Composable
private fun SmallHeading(text: Int) {
    Text(
        stringResource(text),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun TwoLineOption(icon: Int, label: String, text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.size(24.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

val SmartExample.title: Int
    get() = when (this) {
        SmartExample.Unheard -> R.string.smart_example_unheard
        SmartExample.Added -> R.string.smart_example_added
        SmartExample.Most -> R.string.smart_example_most
        SmartExample.Favorites -> R.string.smart_example_favorites
    }

private val SmartExample.asks: Int
    get() = when (this) {
        SmartExample.Unheard -> R.string.smart_example_unheard_text
        SmartExample.Added -> R.string.smart_example_added_text
        SmartExample.Most -> R.string.smart_example_most_text
        SmartExample.Favorites -> R.string.smart_example_favorites_text
    }

// Spec 042, REQ-17
@Composable
fun NewPlaylistSheet(onManual: () -> Unit, onSmart: (SmartExample?) -> Unit, onDismiss: () -> Unit) {
    Sheet(stringResource(R.string.smart_new_sheet), onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            TwoLineOption(
                R.drawable.ic_hand,
                stringResource(R.string.smart_kind_manual),
                stringResource(R.string.smart_kind_manual_text),
                onManual,
            )
            TwoLineOption(
                R.drawable.ic_smart,
                stringResource(R.string.smart_kind_smart),
                stringResource(R.string.smart_kind_smart_text),
            ) { onSmart(null) }
            SmallHeading(R.string.smart_examples)
            SmartExample.entries.forEach { example ->
                TwoLineOption(R.drawable.ic_smart, stringResource(example.title), stringResource(example.asks)) {
                    onSmart(example)
                }
            }
        }
    }
}

@Composable
fun ThingSheet(onChoose: (SmartThing) -> Unit, onDismiss: () -> Unit) {
    Sheet(stringResource(R.string.smart_add_rule), onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SmartThing.entries.forEach { thing ->
                Option(thing.icon, stringResource(thing.title)) { onChoose(thing) }
            }
        }
    }
}

// Spec 042, REQ-2 REQ-4 REQ-5 REQ-13
@Composable
fun RuleSheet(
    rule: SmartRule,
    library: Library,
    unknownArtists: Set<String>,
    onDone: (SmartRule) -> Unit,
    onDismiss: () -> Unit,
) {
    val byName = rule.thing == SmartThing.Genre || rule.thing == SmartThing.Artist
    var comparison by rememberSaveable { mutableStateOf(rule.comparison) }
    var number by rememberSaveable { mutableStateOf(rule.number) }
    var ticked by rememberSaveable {
        mutableStateOf(
            ArrayList(
                rule.names.map { name ->
                    // Spec 030, NFR-2
                    if (rule.thing == SmartThing.Artist && name in unknownArtists) library.artist(name)?.name ?: name else name
                }.distinct(),
            ),
        )
    }
    val first = rememberSaveable { ArrayList(ticked) }

    Sheet(stringResource(rule.thing.title), onDismiss) {
        if (rule.thing != SmartThing.Favorite) Comparisons(rule.thing, comparison) { comparison = it }
        when {
            byName -> Names(rule.thing, library, first, ticked, Modifier.weight(1f, fill = false)) { ticked = it }
            rule.thing == SmartThing.Favorite -> Comparisons(rule.thing, comparison) { comparison = it }
            comparison != Comparison.Never -> {
                Stepper(rule.thing, number) { number = it }
                Usual(rule.thing, number) { number = it }
            }
        }
        if (rule.thing == SmartThing.Heard && comparison == Comparison.NotInLast) {
            Text(
                stringResource(R.string.smart_never_included),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.playlist_cancel)) }
            Button(
                onClick = {
                    val counted = !byName && rule.thing != SmartThing.Favorite && comparison != Comparison.Never
                    onDone(
                        SmartRule(
                            rule.thing,
                            comparison,
                            if (counted) number else 0,
                            if (byName) ticked.toList() else emptyList(),
                        ),
                    )
                },
                enabled = !byName || ticked.isNotEmpty(),
            ) {
                Text(stringResource(R.string.smart_done))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Comparisons(thing: SmartThing, chosen: Comparison, onChoose: (Comparison) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
        thing.comparisons.forEachIndexed { at, comparison ->
            SegmentedButton(
                selected = comparison == chosen,
                onClick = { onChoose(comparison) },
                shape = SegmentedButtonDefaults.itemShape(at, thing.comparisons.size),
                icon = {},
            ) {
                Text(stringResource(comparison.title), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Names(
    thing: SmartThing,
    library: Library,
    first: List<String>,
    ticked: ArrayList<String>,
    modifier: Modifier,
    onChange: (ArrayList<String>) -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    val genre = thing == SmartThing.Genre
    val all = remember(library, thing, first) {
        val groups = if (genre) library.genres else library.artists
        val counted = groups.associate { it.name to it.songCount }
        val kept = first.map { it to (counted[it] ?: 0) }
        kept + groups.filterNot { it.name in first }.map { it.name to it.songCount }
    }
    val shown = all.matching(queryOf(typed), { it.first }, { searchable(it.first) })
    OutlinedTextField(
        value = typed,
        onValueChange = { typed = it },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
        placeholder = { Text(stringResource(if (genre) R.string.search_genres else R.string.search_artists)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp)) },
        singleLine = true,
    )
    LazyColumn(modifier.fillMaxWidth()) {
        items(shown, key = { it.first }) { (name, count) ->
            val checked = name in ticked
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(checked, role = Role.Checkbox) { on ->
                        onChange(ArrayList(if (on) ticked + name else ticked - name))
                    }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(
                    pluralStringResource(R.plurals.song_count, count, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun lowest(thing: SmartThing): Int = if (thing == SmartThing.Times) 0 else 1

@Composable
private fun Stepper(thing: SmartThing, number: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Round(R.drawable.ic_minus, R.string.smart_less, number > lowest(thing)) { onChange(number - 1) }
        Row(Modifier.widthIn(min = 110.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
            Text(number.toString(), style = MaterialTheme.typography.headlineMedium)
            val unit = when (thing) {
                SmartThing.Year -> null
                SmartThing.Times -> R.plurals.smart_times_unit
                else -> R.plurals.smart_days
            }
            if (unit != null) {
                Text(
                    " " + pluralStringResource(unit, number),
                    modifier = Modifier.padding(bottom = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Round(R.drawable.ic_add, R.string.smart_more, number < LONGEST_NUMBER) { onChange(number + 1) }
    }
}

@Composable
private fun Round(icon: Int, spoken: Int, enabled: Boolean, onClick: () -> Unit) {
    IconAction(
        icon = icon,
        description = stringResource(spoken),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        enabled = enabled,
        onClick = onClick,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Usual(thing: SmartThing, number: Int, onChange: (Int) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        SPANS.getValue(thing).forEach { span ->
            FilterChip(
                selected = span == number,
                onClick = { onChange(span) },
                label = {
                    val year = span == A_YEAR && thing != SmartThing.Year
                    Text(if (year) stringResource(R.string.smart_a_year) else span.toString())
                },
            )
        }
    }
}

// Spec 042, REQ-6
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderSheet(order: SmartOrder, limit: Int, onChange: (SmartOrder, Int) -> Unit, onDismiss: () -> Unit) {
    Sheet(stringResource(R.string.smart_order_limit), onDismiss) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            SmartOrder.entries.forEach { one ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(one == order, role = Role.RadioButton) { onChange(one, limit) }
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = one == order, onClick = null)
                    Text(stringResource(one.title), style = MaterialTheme.typography.bodyLarge)
                }
            }
            SmallHeading(R.string.smart_limit)
            FlowRow(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SMART_LIMITS.forEach { one ->
                    FilterChip(
                        selected = one == limit,
                        onClick = { onChange(order, one) },
                        label = { Text(if (one == 0) stringResource(R.string.smart_no_limit) else one.toString()) },
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), Alignment.CenterEnd) {
            Button(onClick = onDismiss) { Text(stringResource(R.string.smart_done)) }
        }
    }
}
