package com.example.ui.components

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.auth.findActivity
import com.example.model.AppLanguage
import com.example.ui.i18n.LocalAppLanguage

fun launchBiometricPrompt(
    activity: FragmentActivity,
    lang: AppLanguage = AppLanguage.TR,
    title: String? = null,
    subtitle: String? = null,
    negativeButtonText: String? = null,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val isEn = lang == AppLanguage.EN
    val manager = BiometricManager.from(activity)
    val canAuth = manager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
    )
    if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
        onError(
            if (isEn) "No fingerprint or biometric authentication found on device."
            else "Cihazda kayıtlı parmak izi veya biyometrik doğrulama bulunamadı."
        )
        return
    }
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title ?: if (isEn) "Cebimde Hesap Security Check" else "Cebimde Hesap Güvenlik Doğrulaması")
        .setSubtitle(subtitle ?: if (isEn) "Authenticate to view hidden financial data" else "Gizli finansal verileri görüntülemek için doğrulayın")
        .setNegativeButtonText(negativeButtonText ?: if (isEn) "Use PIN" else "Şifre ile Giriş")
        .build()
    prompt.authenticate(info)
}

@Composable
fun SecurityVerifyDialog(
    hasPin: Boolean,
    biometricEnabled: Boolean,
    verifyPin: (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val context = LocalContext.current
    val activity = context.findActivity() as? FragmentActivity
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled && activity != null) {
            kotlinx.coroutines.delay(150L)
            launchBiometricPrompt(
                activity = activity,
                lang = lang,
                negativeButtonText = if (hasPin) (if (isEn) "Use PIN" else "Şifre ile Giriş") else (if (isEn) "Cancel" else "Vazgeç"),
                onSuccess = onVerified,
                onError = { msg -> errorMsg = msg }
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        title = { Text(if (isEn) "Unlock Hidden Content" else "Gizli İçeriği Aç") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasPin) {
                        if (isEn) "Enter your app PIN or use fingerprint to continue."
                        else "Devam etmek için uygulama şifrenizi girin veya parmak izi kullanın."
                    } else {
                        if (isEn) "Verify with your fingerprint."
                        else "Parmak izi ile doğrulayın."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (hasPin) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.take(12); errorMsg = null },
                        label = { Text(if (isEn) "App Password / PIN" else "Uygulama Şifresi / PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (biometricEnabled && activity != null) {
                    OutlinedButton(
                        onClick = {
                            launchBiometricPrompt(
                                activity = activity,
                                lang = lang,
                                negativeButtonText = if (hasPin) (if (isEn) "Use PIN" else "Şifre ile Giriş") else (if (isEn) "Cancel" else "Vazgeç"),
                                onSuccess = onVerified,
                                onError = { errorMsg = it }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (isEn) "Verify with Fingerprint" else "Parmak İzi ile Doğrula")
                    }
                }
            }
        },
        confirmButton = {
            if (hasPin) {
                Button(onClick = {
                    if (verifyPin(pinInput)) onVerified()
                    else errorMsg = if (isEn) "Incorrect PIN, please try again." else "Şifre hatalı, tekrar deneyin."
                }) {
                    Text(if (isEn) "Verify" else "Doğrula")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isEn) "Cancel" else "Vazgeç") }
        }
    )
}

@Composable
fun FullScreenAppLockOverlay(
    hasPin: Boolean,
    biometricEnabled: Boolean,
    verifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val context = LocalContext.current
    val activity = context.findActivity() as? FragmentActivity
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var biometricPromptedThisLock by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(enabled = true) {
        // Prevent dismissing app lock overlay via system Back button
    }

    val triggerBiometric: () -> Unit = {
        if (biometricEnabled && activity != null) {
            errorMsg = null
            launchBiometricPrompt(
                activity = activity,
                lang = lang,
                title = if (isEn) "Cebimde Hesap Locked" else "Cebimde Hesap Kilitli",
                subtitle = if (isEn) "Authenticate with fingerprint to open the app" else "Uygulamayı açmak için parmak izi ile doğrulayın",
                negativeButtonText = if (hasPin) (if (isEn) "Use PIN" else "Şifre ile Giriş") else (if (isEn) "Cancel" else "Vazgeç"),
                onSuccess = onUnlocked,
                onError = { errorMsg = it }
            )
        }
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled && activity != null && !biometricPromptedThisLock) {
            kotlinx.coroutines.delay(250L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) &&
                !biometricPromptedThisLock
            ) {
                biometricPromptedThisLock = true
                triggerBiometric()
            }
        }
    }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner, biometricEnabled) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                biometricEnabled &&
                activity != null &&
                !biometricPromptedThisLock
            ) {
                biometricPromptedThisLock = true
                triggerBiometric()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = if (isEn) "App Locked" else "Uygulama Kilitli",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = if (isEn) "Cebimde Hesap Locked" else "Cebimde Hesap Kilitli",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                if (hasPin) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.take(12); errorMsg = null },
                        label = { Text(if (isEn) "App Password / PIN" else "Uygulama Şifresi / PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_pin_input")
                    )
                    Button(
                        onClick = {
                            if (verifyPin(pinInput)) onUnlocked()
                            else errorMsg = if (isEn) "Incorrect password." else "Hatalı şifre."
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (isEn) "Unlock" else "Kilidi Aç")
                    }
                }
                if (biometricEnabled && activity != null) {
                    OutlinedButton(
                        onClick = { triggerBiometric() },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (isEn) "Use Fingerprint" else "Parmak İzi Kullan")
                    }
                }
                errorMsg?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun BackgroundPrivacyOverlay(
    useFrostedAlpha: Boolean,
    modifier: Modifier = Modifier
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val bgAlpha = if (useFrostedAlpha) 0.94f else 1.0f
    val baseBg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        baseBg.copy(alpha = bgAlpha),
                        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = (bgAlpha + 0.06f).coerceAtMost(1f)),
                        baseBg.copy(alpha = bgAlpha)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("background_privacy_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.CircleShape,
                color = primary.copy(alpha = 0.14f),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = primary.copy(alpha = 0.35f)
                ),
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = if (isEn) "Privacy protection active" else "Gizlilik koruması etkin",
                        tint = primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = "Cebimde Hesap",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isEn) "Hidden for your privacy" else "Gizliliğiniz için içerik gizlendi",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

