// screens/admin/users/UserDetailBottomSheet.kt

package com.ktun.ailabapp.presentation.ui.screens.admin.users

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.ktun.ailabapp.data.model.User
import com.ktun.ailabapp.presentation.ui.screens.admin.users.profile.UpdateProfileImageDialog
import com.ktun.ailabapp.presentation.ui.screens.admin.users.score.AdjustScoreDialog
import com.ktun.ailabapp.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailBottomSheet(
    user: User,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit,
    onSendAnnouncement: (String, String) -> Unit,
    onManageRoles: (String) -> Unit,
    onViewTaskHistory: (String, String) -> Unit,
    onImageUpdated: () -> Unit = {},
    onScoreUpdated: () -> Unit = {},
    onProjectClick: (String) -> Unit = {},
    onRfidClick: (String) -> Unit = {},
    onDeleteClick: (String) -> Unit = {}, // ✅ YENİ PARAMETRE
    onUserUpdated: () -> Unit = {}
) {
    // ✅ STATE TANIMLA
    var showAdjustScoreDialog by remember { mutableStateOf(false) }
    var showUpdateImageDialog by remember { mutableStateOf(false) }
    var showEditInfoDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showCardDialog by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }
    var showRolesDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            UserInfoCard(user = user)
            Spacer(modifier = Modifier.height(16.dp))

            LabInfoSection(user = user)
            Spacer(modifier = Modifier.height(16.dp))

            RolesSection(user = user)
            Spacer(modifier = Modifier.height(16.dp))

            ProjectsSection(user = user, onProjectClick = onProjectClick)
            Spacer(modifier = Modifier.height(16.dp))

            ActionButtonsSection(
                onSendAnnouncement = {
                    onSendAnnouncement(user.id, user.fullName)
                },
                onSendNotification = {
                    onManageRoles(user.id)
                },
                onViewProfile = {
                    showAdjustScoreDialog = true
                },
                onViewActivity = {
                    onViewTaskHistory(user.id, user.fullName)
                    onDismiss()
                },
                onEditPhoto = {
                    showUpdateImageDialog = true
                },
                onChangeRFID = {
                    onRfidClick(user.id)
                },
                onChangeStatus = { showStatusDialog = true },
                onEditInfo = { showEditInfoDialog = true },
                onRegisterCard = { showCardDialog = true },
                onLabStats = { showStatsDialog = true },
                onSystemRoles = { showRolesDialog = true },
                onDeleteAccount = {
                    onDeleteClick(user.id) // ✅ BAĞLA
                }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // ✅ Dialog
    if (showAdjustScoreDialog) {
        AdjustScoreDialog(
            userId = user.id,
            userName = user.fullName,
            currentScore = user.points ?: 0.0,
            onDismiss = {
                showAdjustScoreDialog = false
                onScoreUpdated()
            }
        )
    }

    if (showEditInfoDialog) {
        EditUserInfoDialog(user = user, onDismiss = { showEditInfoDialog = false }, onSaved = onUserUpdated)
    }
    if (showStatusDialog) {
        UserStatusDialog(user = user, onDismiss = { showStatusDialog = false }, onSaved = onUserUpdated)
    }
    if (showCardDialog) {
        RegisterCardDialog(user = user, onDismiss = { showCardDialog = false })
    }
    if (showRolesDialog) {
        UserRolesDialog(user = user, onDismiss = { showRolesDialog = false }, onChanged = onUserUpdated)
    }
    if (showStatsDialog) {
        UserLabStatsDialog(user = user, onDismiss = { showStatsDialog = false })
    }

    if (showUpdateImageDialog) {
        UpdateProfileImageDialog(
            userId = user.id,
            userName = user.fullName,
            currentImageUrl = user.profileImageUrl,
            onDismiss = {
                showUpdateImageDialog = false
                onImageUpdated()
            }
        )
    }
}

@Composable
private fun UserInfoCard(user: User) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BackgroundLight,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile Image
            AsyncImage(
                model = user.profileImageUrl ?: "https://ui-avatars.com/api/?name=${user.fullName}&background=1A237E&color=fff",
                contentDescription = "Profil resmi",
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .border(2.dp, PrimaryBlue, CircleShape),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(16.dp))

            // User Info
            Column {
                InfoRow(label = "Email", value = user.email)
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(label = "Phone", value = user.phoneNumber ?: "N/A")
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(label = "Student ID", value = user.studentNumber ?: "N/A")
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(label = "Username", value = user.username ?: "N/A")
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(
                    label = "Status",
                    value = when (user.status) {
                        1 -> "Pasif"
                        2 -> "Askıda"
                        3 -> "Onay bekliyor"
                        else -> "Aktif"
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                InfoRow(label = "Point", value = "${user.points ?: 0.0}")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row {
        Text(
            text = "$label: ",
            fontSize = 12.sp,
            color = TextGray,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            fontSize = 12.sp,
            color = PrimaryBlue,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun LabInfoSection(user: User) {
    Column {
        Text(
            text = "Lab's Son Giriş:",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryBlue
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = user.lastLabEntry ?: "Henüz giriş yapılmadı",
            fontSize = 12.sp,
            color = TextGray
        )
    }
}

@Composable
private fun RolesSection(user: User) {
    Column {
        Text(
            text = "Roles:",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryBlue
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (user.roles.isNullOrEmpty()) {
            Text(
                text = "Rol atanmamış",
                fontSize = 12.sp,
                color = TextGray
            )
        } else {
            Text(
                text = user.roles.joinToString(", "),
                fontSize = 12.sp,
                color = TextGray
            )
        }
    }
}

@Composable
private fun ProjectsSection(
    user: User,
    onProjectClick: (String) -> Unit
) {
    Column {
        Text(
            text = "Projects:",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryBlue
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (user.projects.isNullOrEmpty()) {
            Text(
                text = "Henüz proje ataması yapılmamış",
                fontSize = 12.sp,
                color = TextGray
            )
        } else {
            user.projects.forEach { project ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onProjectClick(project.id) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "• ${project.name}",
                        fontSize = 12.sp,
                        color = TextGray,
                        modifier = Modifier.weight(1f)
                    )

                    project.role?.let { role ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (role.equals("Captain", ignoreCase = true)) {
                                Gold.copy(alpha = 0.2f)
                            } else {
                                BorderGray
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (role.equals("Captain", ignoreCase = true)) {
                                    Gold
                                } else {
                                    TextGray.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Text(
                                text = if (role.equals("Captain", ignoreCase = true)) "Kaptan" else "Üye",
                                fontSize = 10.sp,
                                color = if (role.equals("Captain", ignoreCase = true)) {
                                    CaptainGold
                                } else {
                                    TextGray
                                },
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (project != user.projects.last()) {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionButtonsSection(
    onSendAnnouncement: () -> Unit,
    onSendNotification: () -> Unit,
    onViewProfile: () -> Unit,
    onEditPhoto: () -> Unit,
    onViewActivity: () -> Unit,
    onChangeRFID: () -> Unit,
    onChangeStatus: () -> Unit,
    onEditInfo: () -> Unit,
    onRegisterCard: () -> Unit,
    onLabStats: () -> Unit,
    onSystemRoles: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton(
                text = "Özel Duyuru Gönder",
                onClick = onSendAnnouncement,
                modifier = Modifier.weight(1f)
            )
            ActionButton(
                text = "Kaptan Değişimi Yap",
                onClick = onSendNotification,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton(
                text = "Puan Ekle / Azalt",
                onClick = onViewProfile,
                modifier = Modifier.weight(1f)
            )
            ActionButton(
                text = "Profil Fotoğrafını Değiştir",
                onClick = onEditPhoto,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton(
                text = "Görev Geçmişini Görüntüle",
                onClick = onViewActivity,
                modifier = Modifier.weight(1f)
            )
            ActionButton(
                text = "RFID Kart Kayıt Yap",
                onClick = onChangeRFID,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3b: bilgi düzenleme + kart/istatistik
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton(
                text = "Bilgileri Düzenle",
                onClick = onEditInfo,
                modifier = Modifier.weight(1f)
            )
            ActionButton(
                text = "Kartı Elle Tanımla",
                onClick = onRegisterCard,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton(
                text = "Lab İstatistiği",
                onClick = onLabStats,
                modifier = Modifier.weight(1f)
            )
            ActionButton(
                text = "Sistem Rollerini Yönet",
                onClick = onSystemRoles,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 4
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton(
                text = "Hesap Durumunu Değiştir",
                onClick = onChangeStatus,
                modifier = Modifier.weight(1f),
                color = WarningOrange
            )
            ActionButton(
                text = "Sistemden Sil",
                onClick = onDeleteAccount,
                modifier = Modifier.weight(1f),
                color = ErrorRed
            )
        }
    }
}

@Composable
private fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = PrimaryBlue
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, color),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = color
        )
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            lineHeight = 14.sp
        )
    }
}
