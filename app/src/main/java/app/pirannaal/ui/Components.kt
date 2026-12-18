package app.pirannaal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pirannaal.R
import app.pirannaal.ui.theme.LocalWorld

/** Readable ink on a pigment: lime on dark pigments, soot on light ones. */
fun inkOn(c: Color): Color = if (c.luminance() > 0.5f) Color(0xFF161311) else Color(0xFFF7F5EF)

/**
 * A person's mark: their pigment held inside a soot contour, with their initial.
 * A pirannaal (star day) carries a turmeric diamond at the shoulder.
 */
@Composable
fun EventBadge(color: Int, initial: String, pirannaal: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val pig = Color(color)
    val contour = LocalWorld.current.contour
    val style = when {
        size >= 56.dp -> MaterialTheme.typography.headlineMedium
        size >= 40.dp -> MaterialTheme.typography.titleLarge
        else -> MaterialTheme.typography.titleSmall
    }
    Box(modifier.size(size)) {
        Box(
            Modifier.size(size).clip(CircleShape).background(pig).border(if (size >= 40.dp) 2.dp else 1.5.dp, contour, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(initial, color = inkOn(pig), style = style, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        if (pirannaal) StarDiamond(size * 0.40f, Modifier.align(Alignment.TopEnd).offset(x = size * 0.10f, y = -size * 0.08f))
    }
}

/** The star-day mark: a turmeric diamond with a soot contour. */
@Composable
fun StarDiamond(size: Dp, modifier: Modifier = Modifier) {
    val w = LocalWorld.current
    Canvas(modifier.size(size)) {
        val c = this.size.width / 2f
        val r = c * 0.92f
        val p = Path().apply { moveTo(c, c - r); lineTo(c + r, c); lineTo(c, c + r); lineTo(c - r, c); close() }
        drawPath(p, Color(0xFFDFA32A))
        drawPath(p, w.contour, style = Stroke(width = this.size.width * 0.13f))
    }
}

/** The green shell bar used by every secondary screen. */
@Composable
fun ShellTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val w = LocalWorld.current
    Surface(color = w.shell, contentColor = w.onShell) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp).padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            else Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = w.shellAccent, maxLines = 1)
            }
            MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = w.onShell)) { actions() }
        }
    }
}

@Composable
fun BackTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    ShellTopBar(title, onBack, actions = { actions() })
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, container: Color = LocalWorld.current.panel, content: @Composable () -> Unit) {
    Panel(modifier, container) { content() }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 6.dp),
    )
}

@Composable
fun SettingItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) { Spacer(Modifier.width(12.dp)); trailing() }
    }
}

@Composable
fun SwitchItem(title: String, subtitle: String? = null, checked: Boolean, icon: ImageVector? = null, onChange: (Boolean) -> Unit) {
    SettingItem(title, subtitle, icon, onClick = { onChange(!checked) }) {
        Switch(checked = checked, onCheckedChange = onChange)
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

/** Pigment swatches, each held in a soot contour like the badges. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatches(colors: List<Int>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val contour = LocalWorld.current.contour
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (c in colors) {
            val sel = c == selected
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable { onSelect(c) },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(44.dp)) {
                    val r = size.minDimension / 2f
                    drawCircle(Color(c), radius = r * (if (sel) 0.74f else 0.86f))
                    drawCircle(contour, radius = r * (if (sel) 0.74f else 0.86f), style = Stroke(width = 3f))
                    if (sel) drawCircle(contour, radius = r * 0.96f, center = Offset(r, r), style = Stroke(width = 5f))
                }
                if (sel) Icon(Icons.Rounded.Check, null, tint = inkOn(Color(c)), modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** A panel on the ground: white (or soot in dark) with a hairline edge. */
@Composable
fun Panel(modifier: Modifier = Modifier, container: Color = LocalWorld.current.panel, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(container)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .padding(18.dp),
        content = content,
    )
}

@Composable
fun PanelTitle(text: String, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null) {
    Row(modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (leading != null) { leading(); Spacer(Modifier.width(8.dp)) }
        Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}
