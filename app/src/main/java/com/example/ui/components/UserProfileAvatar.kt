package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import java.io.File

/**
 * Displays the user's avatar:
 * - Google Sign-In users automatically show their Google account photo.
 * - Normal email login or local/guest users show their custom Photo Picker image (if set),
 *   with an optional camera badge to add or change it.
 */
@Composable
fun UserProfileAvatar(
    googlePhotoUrl: String?,
    localPhotoPath: String,
    displayName: String,
    size: Dp = 64.dp,
    editable: Boolean = false,
    onEditClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val context = LocalContext.current
    val localFile = remember(localPhotoPath) {
        localPhotoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }
    val effectiveModel: Any? = when {
        !googlePhotoUrl.isNullOrBlank() -> googlePhotoUrl
        localFile != null -> localFile
        else -> null
    }
    val initials = remember(displayName) {
        displayName.trim()
            .split("\\s+".toRegex())
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
            .joinToString("")
    }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (editable && onEditClick != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable { onEditClick() }
                        .testTag("profile_avatar_edit_button")
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxSize()
        ) {
            if (effectiveModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(effectiveModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = if (isEn) "Profile photo" else "Profil fotoğrafı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    if (initials.isNotBlank()) {
                        Text(
                            text = initials,
                            style = if (size >= 56.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = if (isEn) "Profile avatar" else "Profil resmi",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(size * 0.52f)
                        )
                    }
                }
            }
        }

        if (editable && onEditClick != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.36f).coerceIn(20.dp, 26.dp))
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(2.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = if (isEn) "Change profile photo" else "Profil fotoğrafı değiştir",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}
