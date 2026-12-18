package com.ktun.ailabapp.presentation.ui.screens.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ktun.ailabapp.R
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButton
import com.ktun.ailabapp.ui.theme.AppSpacing
import com.ktun.ailabapp.util.BlockedReason

/**
 * Hesap aktif olmadığı için giriş yapılamadığında gösterilen bilgi ekranı
 * (onay bekliyor / devre dışı / yetkisiz). Oturum açılmamıştır.
 */
@Composable
fun AccountStatusScreen(
    reason: BlockedReason,
    onBackToLogin: () -> Unit
) {
    val (title, description) = when (reason) {
        BlockedReason.PENDING ->
            "Onay Bekleniyor" to
                "Hesabınız oluşturuldu, ancak henüz bir yönetici tarafından onaylanmadı. " +
                "Onaylandığında aynı e-posta ve şifreyle giriş yapabilirsiniz."
        BlockedReason.INACTIVE ->
            "Hesap Devre Dışı" to
                "Hesabınız şu anda devre dışı. Bunun bir hata olduğunu düşünüyorsanız " +
                "lütfen laboratuvar yöneticisiyle iletişime geçin."
        BlockedReason.FORBIDDEN ->
            "Giriş Yapılamadı" to
                "Bu hesapla giriş yapma yetkiniz yok. Lütfen laboratuvar yöneticisiyle iletişime geçin."
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppSpacing.xxxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            AiLabButton(
                text = "Giriş Ekranına Dön",
                onClick = onBackToLogin
            )
        }
    }
}
