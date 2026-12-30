package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccountType
import com.example.model.AppLanguage
import com.example.model.FinanceFormatters
import com.example.ui.i18n.localizedLabel

fun accountTypeIcon(type: AccountType): ImageVector = when (type) {
    AccountType.VADESIZ -> Icons.Rounded.AccountBalance
    AccountType.VADELI -> Icons.Rounded.Savings
    AccountType.KREDI_KARTI -> Icons.Rounded.CreditCard
    AccountType.DOVIZ_EMTIA -> Icons.Rounded.CurrencyExchange
    AccountType.YATIRIM -> Icons.Rounded.TrendingUp
}

fun currencyShortLabel(code: String, isEn: Boolean): String = when (code.uppercase()) {
    "TRY", "TL" -> "TRY"
    "USD" -> "USD"
    "EUR" -> "EUR"
    "GBP" -> "GBP"
    "CHF" -> "CHF"
    "JPY" -> "JPY"
    "SAR" -> "SAR"
    "AED" -> "AED"
    "GRAM_ALTIN" -> if (isEn) "Gram Gold" else "Gram Altın"
    "CEYREK_ALTIN" -> if (isEn) "Quarter Gold" else "Çeyrek Altın"
    "YARIM_ALTIN" -> if (isEn) "Half Gold" else "Yarım Altın"
    "TAM_ALTIN" -> if (isEn) "Full Gold" else "Tam Altın"
    "CUMHURIYET_ALTIN" -> if (isEn) "Republic Gold" else "Cumhuriyet"
    "GUMUS" -> if (isEn) "Silver" else "Gümüş"
    "BTC" -> "BTC"
    "ETH" -> "ETH"
    else -> code.replace("_ALTIN", if (isEn) " Gold" else " Altın")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankBrandDropdownField(
    selectedBankName: String,
    isEn: Boolean,
    onSelectBank: (String) -> Unit,
    modifier: Modifier = Modifier,
    banks: List<String> = BankBrandCatalog.presetBanks,
    onSelectOther: (() -> Unit)? = null,
    testTag: String = "bank_brand_dropdown"
) {
    val view = LocalView.current
    var expanded by remember { mutableStateOf(false) }
    val matchedPreset = banks.firstOrNull { it.equals(selectedBankName.trim(), ignoreCase = true) }
    val isCustomOther = selectedBankName.isNotBlank() && matchedPreset == null
    val displayText = when {
        matchedPreset != null -> matchedPreset
        isCustomOther -> selectedBankName.trim()
        else -> if (isEn) "Select Bank" else "Banka Seç"
    }
    val previewBrand = BankBrandCatalog.resolve(
        matchedPreset ?: selectedBankName.ifBlank { if (isEn) "Bank" else "Banka" }
    )
    val activeAccent = MaterialTheme.colorScheme.primary

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            leadingIcon = {
                BankLogoBadge(brand = previewBrand, size = 24.dp)
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .menuAnchor()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            banks.forEach { bName ->
                val brand = BankBrandCatalog.resolve(bName)
                val selected = bName.equals(selectedBankName.trim(), ignoreCase = true)
                DropdownMenuItem(
                    leadingIcon = { BankLogoBadge(brand = brand, size = 26.dp) },
                    text = {
                        Text(
                            text = bName,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    modifier = if (selected) {
                        Modifier.background(activeAccent.copy(alpha = 0.08f))
                    } else Modifier,
                    onClick = {
                        AppHaptics.tick(view)
                        onSelectBank(bName)
                        expanded = false
                    }
                )
            }
            if (onSelectOther != null) {
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    text = {
                        Text(
                            text = if (isEn) "Other / Custom" else "Diğer / Özel",
                            fontWeight = if (isCustomOther) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCustomOther) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingIcon = if (isCustomOther) {
                        {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        AppHaptics.tick(view)
                        onSelectOther()
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountTypeDropdownField(
    selectedType: AccountType,
    lang: AppLanguage,
    onSelectType: (AccountType) -> Unit,
    modifier: Modifier = Modifier,
    types: List<AccountType> = AccountType.entries,
    testTag: String = "account_type_dropdown"
) {
    val view = LocalView.current
    var expanded by remember { mutableStateOf(false) }
    val activeAccent = MaterialTheme.colorScheme.primary

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedType.localizedLabel(lang),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            leadingIcon = {
                Icon(
                    imageVector = accountTypeIcon(selectedType),
                    contentDescription = null,
                    tint = activeAccent,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .menuAnchor()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            types.forEach { t ->
                val selected = t == selectedType
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = accountTypeIcon(t),
                            contentDescription = null,
                            tint = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = {
                        Text(
                            text = t.localizedLabel(lang),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    modifier = if (selected) {
                        Modifier.background(activeAccent.copy(alpha = 0.08f))
                    } else Modifier,
                    onClick = {
                        AppHaptics.tick(view)
                        onSelectType(t)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyDropdownField(
    selectedCurrency: String,
    options: List<String>,
    isEn: Boolean,
    onSelectCurrency: (String) -> Unit,
    modifier: Modifier = Modifier,
    compactDisplay: Boolean = false,
    testTag: String = "currency_dropdown"
) {
    val view = LocalView.current
    var expanded by remember { mutableStateOf(false) }
    val activeAccent = MaterialTheme.colorScheme.primary
    val fieldText = if (compactDisplay) {
        when (selectedCurrency.uppercase()) {
            "TRY", "TL", "USD", "EUR", "GBP", "CHF", "JPY", "SAR", "AED", "BTC", "ETH" -> selectedCurrency.uppercase()
            else -> currencyShortLabel(selectedCurrency, isEn)
        }
    } else {
        currencyShortLabel(selectedCurrency, isEn)
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = fieldText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            leadingIcon = {
                MarketAssetIcon(
                    code = selectedCurrency,
                    shortSymbol = FinanceFormatters.currencySymbol(selectedCurrency),
                    size = 22.dp
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .menuAnchor()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            options.forEach { code ->
                val selected = code.equals(selectedCurrency, ignoreCase = true)
                DropdownMenuItem(
                    leadingIcon = {
                        MarketAssetIcon(
                            code = code,
                            shortSymbol = FinanceFormatters.currencySymbol(code),
                            size = 22.dp
                        )
                    },
                    text = {
                        Text(
                            text = currencyShortLabel(code, isEn),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    modifier = if (selected) {
                        Modifier.background(activeAccent.copy(alpha = 0.08f))
                    } else Modifier,
                    onClick = {
                        AppHaptics.tick(view)
                        onSelectCurrency(code)
                        expanded = false
                    }
                )
            }
        }
    }
}
