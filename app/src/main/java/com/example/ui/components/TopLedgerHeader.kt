package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CurrencyCode
import com.example.data.model.ExchangeRates
import com.example.ui.theme.ControlBorder
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SolidWhite
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun TopLedgerHeader(
    title: String,
    selectedCurrency: CurrencyCode,
    isPrivacyHidden: Boolean,
    isSyncingRates: Boolean,
    onSelectCurrency: (CurrencyCode) -> Unit,
    onOpenEditRates: () -> Unit,
    onTogglePrivacy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ObsidianInk
                )
            }

            // Solid opaque Privacy Toggle (Hide / Show)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isPrivacyHidden) ObsidianInk else SolidWhite,
                border = BorderStroke(1.dp, if (isPrivacyHidden) ObsidianInk else ControlBorder),
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .testTag("privacy_toggle_button")
                    .clickable(onClick = onTogglePrivacy)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isPrivacyHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (isPrivacyHidden) "Show amounts" else "Hide amounts",
                        tint = if (isPrivacyHidden) SolidWhite else ObsidianInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isPrivacyHidden) "Show" else "Hide",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isPrivacyHidden) SolidWhite else ObsidianInk
                    )
                }
            }
        }

        // 1-Tap Currency Switcher (AED | INR | USD) + Small Clean Edit Rate button right next to it
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SolidWhite,
                border = BorderStroke(1.dp, ControlBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CurrencyCode.entries.forEach { currency ->
                        val active = currency == selectedCurrency
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) ObsidianInk else Color.Transparent)
                                .testTag("currency_${currency.code.lowercase()}")
                                .clickable { onSelectCurrency(currency) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currency.code,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) SolidWhite else SlateInk
                            )
                        }
                    }
                }
            }

            // Small clean edit button right next to currency switcher for on-the-spot rate editing
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SolidWhite,
                border = BorderStroke(1.dp, ControlBorder),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("edit_exchange_rate_button")
                    .clickable(onClick = onOpenEditRates)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSyncingRates) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianInk
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit exchange rates",
                            tint = ObsidianInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditExchangeRatesDialog(
    rates: ExchangeRates,
    isSyncing: Boolean,
    onRefreshLive: () -> Unit,
    onSaveManual: (aedToInr: Double, usdToAed: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var aedToInrText by remember(rates) {
        mutableStateOf(String.format(Locale.US, "%.4f", rates.aedToInr))
    }
    var usdToAedText by remember(rates) {
        mutableStateOf(String.format(Locale.US, "%.4f", rates.usdToAed))
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SolidWhite,
            border = BorderStroke(1.dp, ControlBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Exchange Rates",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ObsidianInk
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (rates.isLiveOnline) IncomeGreen else MutedSlate)
                            )
                            Text(
                                text = if (rates.isLiveOnline) {
                                    "Live rate • ${DateUtils.formatTimestamp(rates.updatedAtMillis)}"
                                } else {
                                    "Saved / Manual • ${DateUtils.formatTimestamp(rates.updatedAtMillis)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }
                }

                SolidTextField(
                    value = aedToInrText,
                    onValueChange = {
                        aedToInrText = it
                        errorText = null
                    },
                    label = "1 AED in INR (₹)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("rate_aed_inr_input")
                )

                SolidTextField(
                    value = usdToAedText,
                    onValueChange = {
                        usdToAedText = it
                        errorText = null
                    },
                    label = "1 USD in AED",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("rate_usd_aed_input")
                )

                val parsedInr = aedToInrText.toDoubleOrNull()
                val parsedUsdAed = usdToAedText.toDoubleOrNull()
                if (parsedInr != null && parsedUsdAed != null && parsedInr > 0 && parsedUsdAed > 0) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Implied: 1 USD = ₹%.2f INR",
                            parsedInr * parsedUsdAed
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MutedSlate
                    )
                }

                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                SolidSecondaryButton(
                    text = if (isSyncing) "Fetching live rates..." else "Fetch Live Market Rates",
                    onClick = onRefreshLive,
                    enabled = !isSyncing,
                    icon = Icons.Rounded.Sync,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("refresh_live_rates_button")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MutedSlate)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SolidPrimaryButton(
                        text = "Save Rates",
                        onClick = {
                            val inr = aedToInrText.toDoubleOrNull()
                            val usdAed = usdToAedText.toDoubleOrNull()
                            if (inr == null || inr <= 0.0 || usdAed == null || usdAed <= 0.0) {
                                errorText = "Enter valid positive exchange rates."
                            } else {
                                onSaveManual(inr, usdAed)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.testTag("save_rates_button")
                    )
                }
            }
        }
    }
}
