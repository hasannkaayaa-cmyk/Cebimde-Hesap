package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.CustomCategory
import com.example.ui.i18n.LocalAppLanguage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomCategoryDialog(
    kind: String, // "INCOME" or "EXPENSE"
    isRegular: Boolean,
    onDismiss: () -> Unit,
    onSave: (CustomCategory) -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var name by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("CATEGORY") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                if (isEn) "Add Custom Category" else "Yeni Kategori Ekle",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        showError = false
                    },
                    label = { Text(if (isEn) "Category Name" else "Kategori Adı") },
                    singleLine = true,
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(if (isEn) "Please enter a name" else "Lütfen kategori adı yazın") }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_category_name_input")
                )

                Text(
                    text = if (isEn) "Choose Icon" else "Simge Seç",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CategoryIconCatalog.selectableIcons.forEach { (key, spec) ->
                        val selected = selectedIconKey == key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) spec.color.copy(alpha = 0.20f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) spec.color else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIconKey = key }
                                .testTag("custom_category_icon_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = key,
                                    tint = spec.color,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        showError = true
                    } else {
                        onSave(
                            CustomCategory(
                                id = java.util.UUID.randomUUID().toString(),
                                name = trimmed,
                                kind = kind,
                                regular = isRegular,
                                iconKey = selectedIconKey
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("custom_category_save_button")
            ) {
                Text(if (isEn) "Add" else "Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "Vazgeç")
            }
        }
    )
}
