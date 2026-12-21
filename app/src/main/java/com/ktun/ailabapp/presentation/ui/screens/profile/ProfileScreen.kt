package com.ktun.ailabapp.presentation.ui.screens.profile

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color // ✅ Import added
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.ktun.ailabapp.presentation.ui.components.*
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButton
import com.ktun.ailabapp.presentation.ui.components.buttons.AiLabButtonVariant
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import com.ktun.ailabapp.presentation.ui.screens.announcement.AnnouncementViewModel
import com.ktun.ailabapp.ui.theme.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import androidx.compose.ui.res.vectorResource
import com.ktun.ailabapp.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    announcementViewModel: AnnouncementViewModel,
    onNavigateToHome: () -> Unit = {},
    onNavigateToProjects: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToAdminPanel: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val announcementUiState by announcementViewModel.uiState.collectAsState()
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp

    val unreadCount = remember(announcementUiState.announcements) {
        announcementUiState.announcements.count { !it.isRead }
    }

    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAvatarPicker by remember { mutableStateOf(false) }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var showUpdateEmailDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showUpdatePhoneDialog by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.uploadAndUpdateProfileImage(context, it)
            Toast.makeText(context, "Fotoğraf yükleniyor...", Toast.LENGTH_SHORT).show()
        }
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            pageInfo = "profile-screen",
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { feedback ->
                showFeedbackDialog = false
            }
        )
    }

    if (showLogoutDialog) {
        LogoutDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirm = {
                showLogoutDialog = false
                announcementViewModel.clearAnnouncements()
                viewModel.logout(onSuccess = {
                    Toast.makeText(context, "Çıkış yapıldı", Toast.LENGTH_SHORT).show()
                    onLogout()
                })
            }
        )
    }

    if (showAvatarPicker) {
        AvatarPickerDialog(
            currentAvatarUrl = uiState.profileImageUrl,
            availableAvatars = uiState.defaultAvatars,
            isLoading = uiState.isUploadingImage,
            onDismiss = { showAvatarPicker = false },
            onAvatarSelected = { avatarUrl ->
                viewModel.selectDefaultAvatar(avatarUrl)
                Toast.makeText(context, "Avatar güncelleniyor...", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showPhotoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = { Text("Profil Fotoğrafı Seç") },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            showPhotoSourceDialog = false
                            galleryLauncher.launch("image/*")
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(ImageVector.vectorResource(id = R.drawable.ic_photo_library), contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Galeriden Seç")
                    }

                    TextButton(
                        onClick = {
                            showPhotoSourceDialog = false
                            showAvatarPicker = true
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(ImageVector.vectorResource(id = R.drawable.ic_person_outline), contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hazır Avatar Seç")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoSourceDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showUpdateEmailDialog) {
        UpdateEmailDialog(
            onDismiss = { showUpdateEmailDialog = false },
            onConfirm = { password, newEmail ->
                showUpdateEmailDialog = false
                viewModel.updateEmail(password, newEmail) {
                    Toast.makeText(context, "Yeni adresinize doğrulama e-postası gönderildi. Bağlantıya tıklayınca e-postanız güncellenecek.", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { showChangePasswordDialog = false },
            onConfirm = { oldPass, newPass ->
                showChangePasswordDialog = false
                viewModel.changePassword(oldPass, newPass) {
                    Toast.makeText(context, "Şifreniz başarıyla değiştirildi", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showUpdatePhoneDialog) {
        UpdatePhoneDialog(
            onDismiss = { showUpdatePhoneDialog = false },
            onConfirm = { newPhone ->
                showUpdatePhoneDialog = false
                viewModel.updatePhone(newPhone) {
                    Toast.makeText(context, "Telefon numarası başarıyla güncellendi", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                selectedItem = 3,
                onHomeClick = onNavigateToHome,
                onProjectsClick = onNavigateToProjects,
                onChatClick = onNavigateToChat,
                onProfileClick = onNavigateToProfile,
                unreadAnnouncementCount = unreadCount
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            AiLabTopBar(
                title = "Profilim",
                actions = { DebugButton(onClick = { showFeedbackDialog = true }) }
            )

            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refreshProfile() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (uiState.isLoading && !uiState.isRefreshing) {
                    ProfileScreenSkeleton(screenWidth, screenHeight)
                } else {
                    val shouldAnimate = remember { !viewModel.hasAnimated }
                    LaunchedEffect(Unit) { viewModel.markAnimated() }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(screenWidth * 0.06f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Avatar + isim animasyonu
                        var visibleAvatar by remember { mutableStateOf(!shouldAnimate) }
                        LaunchedEffect(Unit) { if (shouldAnimate) visibleAvatar = true }
                        AnimatedVisibility(
                            visible = visibleAvatar,
                            enter = slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = tween(400, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(400))
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Spacer(modifier = Modifier.height(screenHeight * 0.03f))

                                Box(
                                    modifier = Modifier.size(screenWidth * 0.35f)
                                ) {
                                    if (!uiState.profileImageUrl.isNullOrEmpty()) {
                                        AsyncImage(
                                            model = uiState.profileImageUrl,
                                            contentDescription = "Profil Fotoğrafı",
                                            modifier = Modifier
                                                .size(screenWidth * 0.35f)
                                                .clip(CircleShape)
                                                .border(screenWidth * 0.01f, MaterialTheme.colorScheme.surface, CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(screenWidth * 0.35f)
                                                .clip(CircleShape)
                                                .border(screenWidth * 0.01f, MaterialTheme.colorScheme.surface, CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = ImageVector.vectorResource(id = R.drawable.ic_person_outline),
                                                contentDescription = "Varsayılan Avatar",
                                                modifier = Modifier.size(screenWidth * 0.2f),
                                                tint = AiLabTheme.headlineColor
                                            )
                                        }
                                    }

                                    if (uiState.isUploadingImage) {
                                        Box(
                                            modifier = Modifier
                                                .size(screenWidth * 0.35f)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(screenWidth * 0.1f)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(screenHeight * 0.02f))

                                Text(
                                    text = "${uiState.fullName} ${uiState.surname}".trim(),
                                    fontSize = (screenWidth.value * 0.06f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AiLabTheme.headlineColor
                                )

                                Spacer(modifier = Modifier.height(screenHeight * 0.005f))

                                Text(
                                    text = uiState.email,
                                    fontSize = (screenWidth.value * 0.035f).sp,
                                    color = AiLabTheme.headlineColor.copy(alpha = 0.7f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(screenHeight * 0.03f))

                        // Puan kartı animasyonu
                        var visibleScore by remember { mutableStateOf(!shouldAnimate) }
                        LaunchedEffect(Unit) { if (shouldAnimate) { delay(80L); visibleScore = true } }
                        AnimatedVisibility(
                            visible = visibleScore,
                            enter = slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = tween(400, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(400))
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(screenWidth * 0.04f),
                                elevation = CardDefaults.cardElevation(screenWidth * 0.005f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(screenWidth * 0.05f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = uiState.totalScore.toInt().toString(),
                                        fontSize = (screenWidth.value * 0.12f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AiLabTheme.headlineColor
                                    )
                                    Text(
                                        text = "Puan",
                                        fontSize = (screenWidth.value * 0.04f).sp,
                                        color = AiLabTheme.headlineColor.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(screenHeight * 0.04f))

                        // Menü öğeleri animasyonu
                        val menuItems = mutableListOf(
                            Triple(ImageVector.vectorResource(id = R.drawable.ic_person_outline), "Profil Fotoğrafını Değiştir") { showPhotoSourceDialog = true },
                            Triple(ImageVector.vectorResource(id = R.drawable.ic_mail), "E-posta Adresini Değiştir") { showUpdateEmailDialog = true },
                            Triple(ImageVector.vectorResource(id = R.drawable.ic_lock), "Şifreyi Değiştir") { showChangePasswordDialog = true },
                            Triple(ImageVector.vectorResource(id = R.drawable.ic_call), "Telefon Numarasını Değiştir") { showUpdatePhoneDialog = true },
                            Triple(ImageVector.vectorResource(id = R.drawable.ic_folder_open), "Raporlar", onNavigateToReports)
                        )
                        if (uiState.isAdmin) {
                            menuItems.add(Triple(ImageVector.vectorResource(id = R.drawable.ic_admin_panel_settings), "Admin Panele Git", onNavigateToAdminPanel))
                        }

                        menuItems.forEachIndexed { idx, (icon, text, onClick) ->
                            var visibleItem by remember { mutableStateOf(!shouldAnimate) }
                            LaunchedEffect(Unit) { if (shouldAnimate) { delay((idx + 2) * 80L); visibleItem = true } }
                            AnimatedVisibility(
                                visible = visibleItem,
                                enter = slideInVertically(
                                    initialOffsetY = { it / 2 },
                                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                                ) + fadeIn(tween(400))
                            ) {
                                ProfileMenuItem(
                                    icon = icon,
                                    text = text,
                                    onClick = onClick,
                                    screenWidth = screenWidth,
                                    screenHeight = screenHeight
                                )
                            }
                            if (idx < menuItems.size - 1) {
                                Spacer(modifier = Modifier.height(screenHeight * 0.015f))
                            }
                        }

                        Spacer(modifier = Modifier.height(screenHeight * 0.04f))

                        var visibleLogout by remember { mutableStateOf(!shouldAnimate) }
                        LaunchedEffect(Unit) { if (shouldAnimate) { delay((menuItems.size + 2) * 80L); visibleLogout = true } }
                        AnimatedVisibility(
                            visible = visibleLogout,
                            enter = slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = tween(400, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(400))
                        ) {
                            AiLabButton(
                                text = "Çıkış Yap",
                                onClick = { showLogoutDialog = true },
                                modifier = Modifier.height(screenHeight * 0.07f),
                                variant = AiLabButtonVariant.Danger,
                                leadingIcon = {
                                    Icon(
                                        ImageVector.vectorResource(id = R.drawable.ic_exit_to_app),
                                        contentDescription = null,
                                        modifier = Modifier.size(screenWidth * 0.05f)
                                    )
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(screenHeight * 0.03f))
                    }
                }
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { error ->
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
fun ProfileScreenSkeleton(screenWidth: androidx.compose.ui.unit.Dp, screenHeight: androidx.compose.ui.unit.Dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(screenWidth * 0.06f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(screenHeight * 0.03f))
        ShimmerBox(modifier = Modifier.size(screenWidth * 0.35f), shape = CircleShape)
        Spacer(modifier = Modifier.height(screenHeight * 0.02f))
        ShimmerBox(modifier = Modifier.width(screenWidth * 0.5f).height(AppSpacing.xxl))
        Spacer(modifier = Modifier.height(AppSpacing.sm))
        ShimmerBox(modifier = Modifier.width(screenWidth * 0.3f).height(AppSpacing.lg))
        Spacer(modifier = Modifier.height(screenHeight * 0.03f))
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(screenHeight * 0.15f), shape = RoundedCornerShape(screenWidth * 0.04f))
        Spacer(modifier = Modifier.height(screenHeight * 0.04f))
        repeat(4) {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(AppDimensions.buttonHeightLarge + AppSpacing.xxs), shape = RoundedCornerShape(screenWidth * 0.03f))
            Spacer(modifier = Modifier.height(screenHeight * 0.015f))
        }
    }
}

@Composable
fun ProfileMenuItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
    screenWidth: Dp,
    screenHeight: Dp
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(screenWidth * 0.03f),
        elevation = CardDefaults.cardElevation(AppDimensions.cardElevation)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(screenWidth * 0.04f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = if (isDestructive) MaterialTheme.colorScheme.error else AiLabTheme.headlineColor,
                    modifier = Modifier.size(screenWidth * 0.06f)
                )
                Spacer(modifier = Modifier.width(screenWidth * 0.04f))
                Text(
                    text = text,
                    fontSize = (screenWidth.value * 0.035f).sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDestructive) MaterialTheme.colorScheme.error else AiLabTheme.headlineColor
                )
            }

            Icon(
                imageVector = ImageVector.vectorResource(id = R.drawable.ic_keyboard_arrow_right),
                contentDescription = "Git",
                tint = AiLabTheme.headlineColor.copy(alpha = 0.3f),
                modifier = Modifier.size(screenWidth * 0.05f)
            )
        }
    }
}