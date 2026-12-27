package com.eszter.skiskiski.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.ui.unit.sp
import com.eszter.skiskiski.logic.DotPattern

@Composable
fun IconAction(icon: DotPattern, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        DotIcon(icon, description)
    }
}

/**
 * The bottom menu: equal segments of icons, and the one you're on is lit. Its gradient is strongest along
 * the top edge, to stand apart from the screen.
 */
@Composable
fun BottomMenu(selected: Int, count: Int, content: @Composable RowScope.() -> Unit) {
    val extras = LocalExtraColors.current
    // Slides across when you change tabs.
    val position by animateFloatAsState(selected.toFloat(), label = "lit segment")
    Row(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(extras.menuTop, extras.menuBottom)))
            .windowInsetsPadding(NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Horizontal))
            .drawBehind {
                val width = size.width / count
                drawRect(extras.menuPick, Offset(position * width, 0f), Size(width, size.height))
            }
            .selectableGroup(),
        content = content,
    )
}

/** One segment of the bottom menu. [BottomMenu] draws the light behind the one you're on. */
@Composable
fun RowScope.BottomMenuItem(label: String, icon: DotPattern, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.weight(1f)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .windowInsetsPadding(NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Bottom))
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        // No name on show, so screen readers need it from the picture.
        DotIcon(
            icon,
            label,
            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
        )
    }
}

/** The colour of the dots round a button, paler when it can't be pressed. */
@Composable
private fun buttonDots(enabled: Boolean) =
    SolidColor(if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant)

/** The main button of a screen: a solid pill inside an outline of dots. */
@Composable
fun InkButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val ink = LocalExtraColors.current.ink
    val off = SolidColor(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().wholeDots()
            .dotOutline(
                if (enabled) ink else buttonDots(false),
                pill = true,
                fill = if (enabled) ink else off,
                how = DotFill.INSET,
            )
            // Material pads anything under 48 tall for touch, and the dots would go round the padding.
            .heightIn(min = 60.dp),
        enabled = enabled,
        shape = CircleShape,
        // See-through, or the button's own flat colour would cover the gradient and the gap.
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        ),
        content = content,
    )
}

/** Every other button: a pill outlined in dots. */
@Composable
fun PlainButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        // At least 48 tall, for the same reason as InkButton.
        modifier = modifier.wholeDots().dotOutline(buttonDots(enabled), pill = true).heightIn(min = 48.dp),
        enabled = enabled,
        shape = CircleShape,
        border = null,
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
        if (onBack != null) IconAction(DotIcons.back, "Back", onBack)
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f).padding(start = if (onBack == null) 0.dp else 4.dp).onMatrix(text = true),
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
        modifier = modifier.fillMaxWidth().padding(top = top, bottom = 4.dp).onMatrix(text = true),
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
                    Modifier.padding(end = 12.dp).size(48.dp).clip(AppCorner)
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
    val solid = SolidColor(MaterialTheme.colorScheme.primary)
    // Without Material's padding for touch, which the dots would go round. The space between rows makes up for it.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FlowRow(
            Modifier.padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            options.forEach { option ->
                val picked = option == selected
                FilterChip(
                    selected = picked,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) },
                    // Solid when picked: a pale grey fill is easy to miss.
                    modifier = Modifier.wholeDots()
                        .dotOutline(
                            if (picked) solid else buttonDots(true),
                            pill = true,
                            fill = if (picked) solid else null,
                            how = DotFill.INSET,
                        )
                        .heightIn(min = 36.dp),
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color.Transparent,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    border = null,
                )
            }
        }
    }
}

/** A box to type words in, with its [label] inside. [error] is shown underneath when there is one. */
@Composable
fun TextBox(value: String, onValue: (String) -> Unit, label: String, error: String? = null) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    Column {
        TextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.fillMaxWidth().wholeDots()
                .dotOutline(
                    SolidColor(if (focused || error != null) colors.onSurface else colors.outline),
                    pill = false,
                    fill = LocalExtraColors.current.raised,
                )
                .onFocusChanged { focused = it.isFocused },
            label = { Text(label) },
            singleLine = true,
            isError = error != null,
            shape = RectangleShape,
            // Material's own box and underline are left out, as the dots replace them.
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                errorContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
            ),
        )
        if (error != null) {
            Text(
                error,
                Modifier.padding(start = 16.dp, top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** A search box with a clear button once something is typed. [snow] lies on top of it. */
@Composable
fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    placeholder: String,
    snow: SnowBank,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    Row(
        // The snow is drawn over the outline, so the lowest flakes take the place of its top dots.
        modifier.fillMaxWidth().height(dotSpan(19)).wholeDots().snowLayer(snow)
            .dotOutline(
                SolidColor(MaterialTheme.colorScheme.outline),
                pill = false,
                fill = LocalExtraColors.current.card,
            )
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DotIcon(
            DotIcons.search,
            description = null,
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
            IconAction(DotIcons.close, "Clear search") { onQuery("") }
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
        modifier.height(StepperHeight).wholeDots().dotOutline(
            SolidColor(MaterialTheme.colorScheme.outline),
            pill = false,
            fill = LocalExtraColors.current.raised,
        ),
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
            // Not the dot font: it is wider, and too broken up to read at a glance mid-set.
            textStyle = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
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
val StepperHeight: Dp
    @Composable get() = dotSpan(20)

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(width = 40.dp, height = StepperHeight).clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, Modifier.onMatrix(text = true), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    }
}
