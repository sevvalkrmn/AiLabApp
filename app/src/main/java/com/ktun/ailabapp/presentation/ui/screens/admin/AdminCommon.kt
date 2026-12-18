package com.ktun.ailabapp.presentation.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.ktun.ailabapp.ui.theme.AiLabTheme
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Yükleniyor / hata / boş durumlarını tek yerde gösteren ortak kutu. */
@Composable
fun AdminStateBox(
    isLoading: Boolean,
    errorMessage: String?,
    isEmpty: Boolean,
    emptyText: String,
    onRetry: () -> Unit,
    content: @Composable () -> Unit
) {
    when {
        isLoading && isEmpty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        errorMessage != null && isEmpty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                Button(onClick = onRetry) { Text("Tekrar Dene") }
            }
        }
        isEmpty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> content()
    }
}

/** Tek seferlik mesajı Toast olarak gösterip temizler. */
@Composable
fun AdminMessageToast(message: String?, onShown: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(message) {
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            onShown()
        }
    }
}

/**
 * Koyu temada ana renk (lacivert) zeminle aynı tona yaklaştığı için varsayılan TextButton okunmuyor;
 * içerik rengini yüzey üstü renge sabitler.
 */
@Composable
fun AdminTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        ),
        content = content
    )
}

/**
 * Koyu temada odaklanan alanın çerçeve/etiket rengi (varsayılan: ana renk = lacivert) okunmuyordu;
 * burada koyu temada vurgu rengine, açık temada ana renge bağlanır.
 */
@Composable
fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = if (AiLabTheme.isDark) AiLabTheme.extendedColors.focusAccent else MaterialTheme.colorScheme.primary,
    focusedLabelColor = if (AiLabTheme.isDark) AiLabTheme.extendedColors.focusAccent else MaterialTheme.colorScheme.primary,
    cursorColor = if (AiLabTheme.isDark) AiLabTheme.extendedColors.focusAccent else MaterialTheme.colorScheme.primary
)
