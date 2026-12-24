package com.eszter.skiskiski.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun IconAction(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), contentDescription = description)
    }
}

/** How far the lit segment of the [BottomMenu] slopes down. Screens run this far under the menu, to show above the slope. */
val MenuSlope = 10.dp

/**
 * The bottom menu: equal segments of icons, and the one you're on is lit, with its top running gently
 * downhill. Its gradient is strongest along the top edge, to stand apart from the screen.
 */
@Composable
fun BottomMenu(selected: Int, count: Int, content: @Composable RowScope.() -> Unit) {
    val extras = LocalExtraColors.current
    // Slides across when you change tabs.
    val position by animateFloatAsState(selected.toFloat(), label = "piste")
    Row(
        Modifier.fillMaxWidth()
            // Its own layer, so the slope can cut a hole in the menu and not in the screen behind.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .background(Brush.verticalGradient(listOf(extras.menuTop, extras.menuBottom)))
            .windowInsetsPadding(NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Horizontal))
            .drawBehind {
                val width = size.width / count
                piste(position * width, width, extras.menuPick)
            }
            .selectableGroup(),
        content = content,
    )
}

/**
 * The lit segment: level with the top of the menu on its left edge, a little lower on its right.
 * Above the slant the menu is cut away, so the screen behind shows through.
 */
private fun DrawScope.piste(left: Float, width: Float, snow: Color) {
    val right = left + width
    val drop = MenuSlope.toPx()
    drawRect(Color.Black, Offset(left, 0f), Size(width, drop), blendMode = BlendMode.Clear)
    val slope = Path().apply {
        moveTo(left, 0f)
        lineTo(right, drop)
        lineTo(right, size.height)
        lineTo(left, size.height)
        close()
    }
    drawPath(slope, snow)
}

/** One segment of the bottom menu. [BottomMenu] draws the slope behind the one you're on. */
@Composable
fun RowScope.BottomMenuItem(label: String, @DrawableRes icon: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.weight(1f)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .windowInsetsPadding(NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Bottom))
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        // No name on show, so screen readers need it from the picture.
        Icon(
            painterResource(icon),
            contentDescription = label,
            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
        )
    }
}

/** The main button of a screen. */
@Composable
fun InkButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val ink = LocalExtraColors.current.ink
    Button(
        onClick = onClick,
        // At least 56 tall: a shorter button is padded out for touch, and the gradient would show in the padding.
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp)
            .then(if (enabled) Modifier.shadow(3.dp, CircleShape).background(ink) else Modifier),
        enabled = enabled,
        shape = CircleShape,
        // See-through, or the button's own flat colour would cover the gradient.
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        content = content,
    )
}

/** The title bar, with a back arrow on screens opened from a tab. */
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = if (onBack == null) 16.dp else 4.dp, end = 4.dp)
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconAction(com.eszter.skiskiski.R.drawable.ic_back, "Back", onBack)
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f).padding(start = if (onBack == null) 0.dp else 4.dp),
        )
        actions()
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

/** A heavy heading, for lists whose groups need to be easy to tell apart. */
@Composable
fun GroupHeading(text: String, modifier: Modifier = Modifier, top: Dp = 20.dp) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = modifier.fillMaxWidth().padding(top = top, bottom = 4.dp),
    )
}

/**
 * A tappable card with a title, a line underneath and optionally an icon and something on the right.
 * [done] makes the icon square solid.
 */
@Composable
fun ListCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int? = null,
    done: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val side = if (icon == null) 16.dp else 12.dp
    val extras = LocalExtraColors.current
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .background(extras.card)
                .padding(horizontal = side, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                // The title already says what it is, so screen readers skip the picture.
                Box(
                    Modifier.padding(end = 12.dp).size(48.dp).clip(RoundedCornerShape(12.dp))
                        .then(if (done) Modifier.background(extras.ink) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = if (done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailing()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Chips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                // Solid when picked: a pale grey fill is easy to miss.
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

/** A rounded search box with a clear button once something is typed. */
@Composable
fun SearchField(query: String, onQuery: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    Row(
        modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp))
            .background(LocalExtraColors.current.card)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(com.eszter.skiskiski.R.drawable.ic_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            if (query.isEmpty()) {
                Text(
                    placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = placeholder },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            )
        }
        if (query.isNotEmpty()) {
            IconAction(com.eszter.skiskiski.R.drawable.ic_close, "Clear search") { onQuery("") }
        }
    }
}

private val typed = Regex("\\d{0,4}([.,]\\d{0,2})?")

/** − value +. The value can also be typed; tapping it selects it, so typing replaces it. */
@Composable
fun NumberStepper(
    text: String,
    name: String,
    onText: (String) -> Unit,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(LocalExtraColors.current.raised)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton("−", "Less $name") { onStep(-1) }
        var field by remember { mutableStateOf(TextFieldValue(text)) }
        if (field.text != text) field = TextFieldValue(text, TextRange(text.length))
        var focused by remember { mutableStateOf(false) }
        // Selecting after the tap has placed the cursor, or the tap would undo the selection.
        LaunchedEffect(focused) {
            if (focused) field = field.copy(selection = TextRange(0, field.text.length))
        }
        val focus = LocalFocusManager.current
        BasicTextField(
            value = field,
            onValueChange = {
                if (typed.matches(it.text)) {
                    field = it
                    if (it.text != text) onText(it.text)
                }
            },
            modifier = Modifier.weight(1f).onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = name },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        )
        StepButton("+", "More $name") { onStep(1) }
    }
}

/** How tall a [NumberStepper] is, for lining things up beside one. */
val StepperHeight = 52.dp

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(width = 40.dp, height = StepperHeight).clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    }
}
