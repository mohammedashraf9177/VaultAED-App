package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ControlBorder
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.GlassCardFillStrong
import com.example.ui.theme.GlassRimLight
import com.example.ui.theme.GlassRimShadow
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MistSurface
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SolidWhite
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TransferIndigo

/**
 * Minimalist Liquid Glass translucent card with luminous specular top rim
 * and subtle frosted depth.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.verticalGradient(
        colors = if (strong) {
            listOf(Color(0xEBFFFFFF), GlassCardFillStrong)
        } else {
            listOf(Color(0xD9FFFFFF), GlassCardFill)
        }
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(GlassRimLight, GlassRimShadow)
    )

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color(0x1A0F172A),
                spotColor = Color(0x1A0F172A)
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .then(clickMod)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Displays any monetary amount with tabular numerals and one-tap Privacy blur.
 * Uses native RenderEffect blur on Android 12+ and an opaque frosted privacy mask on API 24-30
 * so balances are always genuinely obscured on every Android version.
 */
@Composable
fun PrivacyAmountText(
    text: String,
    isHidden: Boolean,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = ObsidianInk,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    if (!isHidden) {
        Text(
            text = text,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Text(
            text = text,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = color.copy(alpha = 0.85f),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.blur(12.dp)
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MistSurface)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "••••••",
                style = style,
                color = MutedSlate,
                maxLines = 1
            )
        }
    }
}

/**
 * Solid high-contrast opaque primary CTA button (Obsidian ink on light glass UI).
 */
@Composable
fun SolidPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = ObsidianInk,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = SolidWhite,
            disabledContainerColor = ControlBorder,
            disabledContentColor = MutedSlate
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/**
 * Solid opaque secondary outlined button for crisp contrast on frosted glass.
 */
@Composable
fun SolidSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = ObsidianInk,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ControlBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SolidWhite,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Solid opaque text field with crisp border and zero glass bleed-through for effortless reading.
 */
@Composable
fun SolidTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    prefix: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        placeholder = placeholder?.let {
            { Text(it, style = MaterialTheme.typography.bodyMedium, color = MutedSlate) }
        },
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        prefix = prefix,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = ObsidianInk,
            fontFeatureSettings = "tnum"
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SolidWhite,
            unfocusedContainerColor = SolidWhite,
            disabledContainerColor = MistSurface,
            focusedBorderColor = ObsidianInk,
            unfocusedBorderColor = ControlBorder,
            focusedLabelColor = ObsidianInk,
            unfocusedLabelColor = MutedSlate,
            cursorColor = ObsidianInk
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Solid opaque segmented control with crisp active pill.
 */
@Composable
fun <T> SolidSegmentedControl(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = ObsidianInk
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SolidWhite,
        border = BorderStroke(1.dp, ControlBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) activeColor else Color.Transparent)
                        .clickable { onSelect(option) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelFor(option),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) SolidWhite else SlateInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Solid opaque clickable field for selecting an exact calendar date.
 */
@Composable
fun SolidDateSelectorField(
    label: String,
    formattedDate: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "date_selector"
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SolidWhite,
        border = BorderStroke(1.dp, ControlBorder),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = ObsidianInk
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = "Select date",
                tint = ObsidianInk,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearLedgerDatePickerDialog(
    initialEpochDay: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = initialEpochDay * 86_400_000L
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis ?: initialMillis
                    onDateSelected(millis / 86_400_000L)
                    onDismiss()
                }
            ) {
                Text("Select", fontWeight = FontWeight.SemiBold, color = ObsidianInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSlate)
            }
        }
    ) {
        DatePicker(state = state)
    }
}

@Composable
fun CategoryIconBadge(
    category: String,
    size: Dp = 40.dp
) {
    val (icon, tint) = categoryVisual(category)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = category,
            tint = tint,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

fun categoryVisual(category: String): Pair<ImageVector, Color> = when (category) {
    "Food & Dining" -> Icons.Rounded.Fastfood to ExpenseCoral
    "Groceries" -> Icons.Rounded.LocalGroceryStore to IncomeGreen
    "Transport" -> Icons.Rounded.DirectionsTransit to SavingsBlue
    "Bills & Recharge" -> Icons.Rounded.ReceiptLong to AmberWarning
    "Shopping" -> Icons.Rounded.ShoppingBag to TransferIndigo
    "Health" -> Icons.Rounded.Favorite to ExpenseCoral
    "Housing" -> Icons.Rounded.Home to SlateInk
    "Entertainment" -> Icons.Rounded.Movie to TransferIndigo
    "Salary" -> Icons.Rounded.Work to IncomeGreen
    "Freelance" -> Icons.Rounded.Payments to TealAccent
    "Refund" -> Icons.Rounded.AccountBalanceWallet to IncomeGreen
    "Savings" -> Icons.Rounded.Savings to SavingsBlue
    "Transfer" -> Icons.AutoMirrored.Rounded.CompareArrows to TransferIndigo
    "Card" -> Icons.Rounded.CreditCard to ObsidianInk
    "Cash" -> Icons.Rounded.AccountBalanceWallet to IncomeGreen
    else -> Icons.Rounded.AccountBalance to MutedSlate
}
