package app.pirannaal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pirannaal.R
import app.pirannaal.ui.theme.LocalWorld
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import app.pirannaal.data.Photos

/** Readable ink on a fill: white on dark fills, near-black on light ones. */
fun inkOn(c: Color): Color = if (c.luminance() > 0.5f) Color(0xFF111113) else Color(0xFFFFFFFF)

/**
 * A person's mark: their initial on a graphite disc. The colour field is ignored; people are told apart by
 * name and initial, not by colour. A pirannaal (star day) is tinted with the colourway and carries a
 * small diamond at the shoulder, so the difference is a shape as well as a colour.
 */
@Composable
fun EventBadge(
    @Suppress("UNUSED_PARAMETER") color: Int,
    initial: String,
    pirannaal: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    /** The person's id, to show their photo if they have one; 0 for the initial only. */
    photoOf: Long = 0L,
) {
    val w = LocalWorld.current
    val style = when {
        size >= 56.dp -> MaterialTheme.typography.headlineMedium
        size >= 40.dp -> MaterialTheme.typography.titleLarge
        else -> MaterialTheme.typography.titleSmall
    }
    val photo = rememberPhoto(photoOf, small = size < 56.dp)
    Box(modifier.size(size)) {
        Box(
            Modifier.size(size).clip(CircleShape).background(if (pirannaal) w.accent.copy(alpha = if (w.dark) 0.22f else 0.13f) else w.tileHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) Image(photo, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            else Text(initial, color = if (pirannaal) w.accent else w.ink, style = style, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        // The diamond overlaps the disc's shoulder; a thin cut in the colour of whatever the badge sits on
        // separates the two, so it reads as a notch, never as an outline.
        if (pirannaal) StarDiamond(
            size * 0.30f, Modifier.align(Alignment.TopEnd).offset(x = size * 0.02f, y = -size * 0.02f),
            cut = LocalSurface.current ?: w.ground,
        )
    }
}

/**
 * A person's photo, or null while it loads or if they have none. Decoded off the main thread once and
 * then served from memory; a changed photo has a new key, so every badge showing it picks it up.
 */
@Composable
fun rememberPhoto(id: Long, small: Boolean): ImageBitmap? {
    if (id == 0L) return null
    val versions by Photos.ids.collectAsState()
    val version = versions[id] ?: return null
    val ctx = LocalContext.current
    val key = Photos.key(id, version, small)
    val photo = remember(key) { mutableStateOf(Photos.cached(key)) }
    LaunchedEffect(key) { if (photo.value == null) photo.value = Photos.load(ctx, id, version, small) }
    return photo.value
}

/**
 * The colour of the surface the content sits on, where it is not the ground: a tile, a panel, a sheet.
 * Marks that cut themselves out of their surface (the star diamond on a badge) read it.
 */
val LocalSurface = compositionLocalOf<Color?> { null }

/** The star-day mark: a small diamond in the colourway. [cut], when given, rings it in that colour. */
@Composable
fun StarDiamond(size: Dp, modifier: Modifier = Modifier, cut: Color? = null) {
    val w = LocalWorld.current
    Canvas(modifier.size(size)) {
        val c = this.size.width / 2f
        val r = c * 0.86f
        val p = Path().apply { moveTo(c, c - r); lineTo(c + r, c); lineTo(c, c + r); lineTo(c - r, c); close() }
        if (cut != null) drawPath(p, cut, style = Stroke(width = this.size.width * 0.22f))
        drawPath(p, w.accent)
    }
}

/**
 * A count and its unit on one baseline ("138 days"). The unit stays beside the count only while the count
 * keeps at least four-fifths of its size there; otherwise the unit goes under the count, which keeps its full
 * size. The count shrinks further only when even a line of its own is too narrow (very large text), so it is
 * never cut.
 */
@Composable
fun CountLine(count: String, countStyle: TextStyle, unit: String?, unitStyle: TextStyle, color: Color, modifier: Modifier = Modifier, unitColor: Color = color) {
    val measurer = rememberTextMeasurer()
    val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
    val policy = remember(count, countStyle, unit, unitStyle, measurer, gap) { CountLinePolicy(count, countStyle, unit, unitStyle, measurer, gap) }
    Layout(modifier = modifier, measurePolicy = policy, content = {
        BasicText(
            count, maxLines = 1, style = countStyle.copy(color = color),
            autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = countStyle.fontSize, stepSize = 1.sp),
        )
        if (unit != null) BasicText(unit, maxLines = 1, softWrap = false, style = unitStyle.copy(color = unitColor))
    })
}

/**
 * [CountLine]'s layout. Sizes come from the text itself, not from the children: a pass that sizes tiles to a
 * shared height asks for intrinsic sizes, and a shrink-to-fit text reports those at its smallest size, which
 * left the lit tile too short for its caption. Here every pass (measure or intrinsic) answers the same way.
 */
private class CountLinePolicy(
    private val count: String, private val countStyle: TextStyle,
    private val unit: String?, private val unitStyle: TextStyle,
    private val measurer: TextMeasurer, private val gap: Int,
) : MeasurePolicy {
    private val full by lazy { measurer.measure(count, countStyle, maxLines = 1, softWrap = false).size }
    private val unitSize by lazy { unit?.let { measurer.measure(it, unitStyle, maxLines = 1, softWrap = false).size } ?: IntSize.Zero }

    private fun beside(maxWidth: Int) = unit == null || maxWidth == Constraints.Infinity || full.width * 0.8f + gap + unitSize.width <= maxWidth

    private fun heightFor(width: Int) = if (beside(width)) maxOf(full.height, unitSize.height) else full.height + unitSize.height

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val c = constraints
        val beside = beside(c.maxWidth)
        val unitP = measurables.getOrNull(1)?.measure(Constraints(maxWidth = c.maxWidth))
        val countMax = if (beside && unitP != null && c.hasBoundedWidth) c.maxWidth - gap - unitSize.width else c.maxWidth
        val countP = measurables[0].measure(Constraints(maxWidth = countMax))
        return when {
            unitP == null -> layout(countP.width, countP.height) { countP.place(0, 0) }
            beside -> {
                val cb = countP[FirstBaseline]; val ub = unitP[FirstBaseline]
                val unitY = if (cb == AlignmentLine.Unspecified || ub == AlignmentLine.Unspecified) countP.height - unitP.height else cb - ub
                layout(countP.width + gap + unitP.width, maxOf(countP.height, unitY + unitP.height)) {
                    countP.place(0, 0); unitP.place(countP.width + gap, unitY)
                }
            }
            else -> layout(maxOf(countP.width, unitP.width), countP.height + unitP.height) {
                countP.place(0, 0); unitP.place(0, countP.height)
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = heightFor(width)
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = heightFor(width)
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = maxOf(full.width, unitSize.width)
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) =
        full.width + if (unit != null) gap + unitSize.width else 0
}

/**
 * A chosen state (a selected segment or chip, a call to action inside a card): the colourway as a tint on the
 * tile, with its label in the colourway, so what is chosen reads in colour, not by a checkmark alone.
 */
@Composable
fun chosenContainer(): Color {
    val w = LocalWorld.current
    return lerp(w.tile, w.accent, if (w.dark) 0.22f else 0.16f)
}

/** Readable text on a solid mark in the colourway: black or white, whichever stands out more. */
fun onAccent(c: Color): Color = if (c.luminance() > 0.18f) Color(0xFF000000) else Color(0xFFFFFFFF)

/** Switches without the outline when off: a quiet grey track, like every other control on a tile. */
@Composable
fun switchColors(): SwitchColors {
    val w = LocalWorld.current
    return SwitchDefaults.colors(
        uncheckedThumbColor = if (w.dark) w.ink else Color.White,
        uncheckedTrackColor = w.faint,
        uncheckedBorderColor = Color.Transparent,
        checkedBorderColor = Color.Transparent,
    )
}

/** The top bar of every secondary screen: on the stage itself, no coloured band. */
@Composable
fun ShellTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val w = LocalWorld.current
    Surface(color = w.ground, contentColor = w.ink) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp).padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
            else Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = w.muted, maxLines = 1)
            }
            actions()
        }
    }
}

@Composable
fun BackTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    ShellTopBar(title, onBack, actions = { actions() })
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, container: Color = LocalWorld.current.tile, content: @Composable () -> Unit) {
    Panel(modifier, container) { content() }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = LocalWorld.current.muted,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 6.dp),
    )
}

@Composable
fun SettingItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    inset: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    SettingRow(title, subtitle, icon, inset, if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier, trailing)
}

/**
 * A setting with a switch. The whole row is one control that reads its title and state aloud; the switch
 * only shows the state.
 */
@Composable
fun SwitchItem(title: String, subtitle: String? = null, checked: Boolean, icon: ImageVector? = null, inset: Boolean = false, onChange: (Boolean) -> Unit) {
    SettingRow(title, subtitle, icon, inset, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange)) {
        Switch(checked = checked, onCheckedChange = null, colors = switchColors())
    }
}

/**
 * [inset] keeps the icon's column empty in a list where other rows have icons, so every title starts on
 * the same line.
 */
@Composable
private fun SettingRow(title: String, subtitle: String?, icon: ImageVector?, inset: Boolean, interaction: Modifier, trailing: (@Composable () -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(interaction)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = LocalWorld.current.muted, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(18.dp))
        } else if (inset) Spacer(Modifier.width(40.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) { Spacer(Modifier.width(12.dp)); trailing() }
    }
}

/**
 * A checkbox row; the whole row toggles it. [start] is the space before the box: list rows sit in from
 * the screen edge, rows inside a card line up with the card's own icons.
 */
@Composable
fun CheckboxRow(title: String, subtitle: String?, checked: Boolean, modifier: Modifier = Modifier, start: Dp = 24.dp, onToggle: () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = start, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T, onDismiss: () -> Unit, subtitles: Map<T, String> = emptyMap(), onSelect: (T) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(options) { (value, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(selected = value == selected, role = Role.RadioButton) { onSelect(value); onDismiss() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            subtitles[value]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Colour swatches; the chosen one is ringed in ink. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatches(colors: List<Int>, selected: Int, names: List<String>, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val ink = LocalWorld.current.ink
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((i, c) in colors.withIndex()) {
            val sel = c == selected
            Box(
                Modifier.size(48.dp).clip(CircleShape).selectable(selected = sel, role = Role.RadioButton) { onSelect(c) }
                    .semantics { names.getOrNull(i)?.let { contentDescription = it } },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(44.dp)) {
                    val r = size.minDimension / 2f
                    drawCircle(Color(c), radius = r * (if (sel) 0.72f else 0.86f))
                    if (sel) drawCircle(ink, radius = r * 0.95f, center = Offset(r, r), style = Stroke(width = 2.dp.toPx()))
                }
                if (sel) Icon(Icons.Outlined.Check, null, tint = inkOn(Color(c)), modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** A graphite tile on the stage. No edge: it is told apart from the ground by its tone alone. */
@Composable
fun Panel(modifier: Modifier = Modifier, container: Color = LocalWorld.current.tile, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalSurface provides container) {
        Column(
            modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(container)
                .padding(18.dp),
            content = content,
        )
    }
}

@Composable
fun PanelTitle(text: String, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null) {
    Row(modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (leading != null) { leading(); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.titleSmall, color = LocalWorld.current.muted)
    }
}

/** Text fields are graphite plates, not outlined boxes: the field is a layer, like every other surface. */
val FieldShape = RoundedCornerShape(16.dp)

@Composable
fun fieldColors(container: Color = LocalWorld.current.tile): TextFieldColors {
    val w = LocalWorld.current
    return TextFieldDefaults.colors(
        focusedContainerColor = container, unfocusedContainerColor = container,
        disabledContainerColor = container, errorContainerColor = container,
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        cursorColor = w.accent, focusedLabelColor = w.accent, unfocusedLabelColor = w.muted,
        focusedLeadingIconColor = w.muted, unfocusedLeadingIconColor = w.muted,
        focusedTrailingIconColor = w.muted, unfocusedTrailingIconColor = w.muted,
        focusedSupportingTextColor = w.muted, unfocusedSupportingTextColor = w.muted,
    )
}
