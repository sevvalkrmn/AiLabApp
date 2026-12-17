package com.ktun.ailabapp.presentation.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import com.ktun.ailabapp.presentation.ui.components.bounceClick
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.ktun.ailabapp.data.model.Announcement
import com.ktun.ailabapp.data.remote.dto.response.TaskResponse
import com.ktun.ailabapp.presentation.ui.components.BottomNavigationBar
import com.ktun.ailabapp.presentation.ui.components.DebugButton
import com.ktun.ailabapp.presentation.ui.components.FeedbackDialog
import com.ktun.ailabapp.presentation.ui.components.ShimmerBox
import com.ktun.ailabapp.presentation.ui.components.TaskDetailDialog
import com.ktun.ailabapp.presentation.ui.components.navigation.AiLabTopBar
import com.ktun.ailabapp.presentation.ui.screens.announcement.AnnouncementViewModel
import com.ktun.ailabapp.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import androidx.compose.ui.res.vectorResource
import com.ktun.ailabapp.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToHome: () -> Unit = {},
    onNavigateToProjects: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
    announcementViewModel: AnnouncementViewModel,
    notificationTaskId: String? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val announcementUiState by announcementViewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showFeedbackDialog by remember { mutableStateOf(false) }

    if (showFeedbackDialog) {
        FeedbackDialog(
            pageInfo = "home-screen", 
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { feedback ->
                showFeedbackDialog = false
            }
        )
    }

    // Bildirimden gelen task detayini otomatik ac
    LaunchedEffect(notificationTaskId) {
        if (!notificationTaskId.isNullOrEmpty()) {
            viewModel.loadTaskDetail(notificationTaskId)
        }
    }

    // Görev Detay Dialog
    if (uiState.isTaskDetailLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color.White)
        }
    } else if (uiState.selectedTask != null) {
        TaskDetailDialog(
            task = uiState.selectedTask!!,
            onDismiss = { viewModel.clearSelectedTask() }
        )
    }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp

    val unreadCount = remember(announcementUiState.announcements) {
        announcementUiState.announcements.count { !it.isRead }
    }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                selectedItem = 0,
                onHomeClick = { },
                onProjectsClick = onNavigateToProjects,
                onChatClick = onNavigateToChat,
                onProfileClick = onNavigateToProfile,
                unreadAnnouncementCount = unreadCount
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding()) // ✅ Sadece alt boşluğu koru
        ) {
            AiLabTopBar(
                title = "Merhaba, ${"${uiState.user?.fullName ?: ""} ${uiState.user?.surname ?: ""}".trim()}",
                subtitle = uiState.greeting,
                actions = { DebugButton(onClick = { showFeedbackDialog = true }) }
            )

            // ✅ İÇERİK ALANI (Card kaldırıldı, doğrudan akış sağlandı)
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refreshUserData() },
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.isLoading && !uiState.isRefreshing) {
                    HomeScreenSkeleton(screenWidth, screenHeight)
                } else {
                    val cardItems = listOf<@Composable () -> Unit>(
                        {
                            LabOccupancyCard(
                                currentOccupancy = uiState.currentOccupancy,
                                totalCapacity = uiState.totalCapacity,
                                screenWidth = screenWidth,
                                screenHeight = screenHeight
                            )
                        },
                        {
                            ProfileCard(
                                avatarUrl = uiState.user?.profileImageUrl,
                                lastEntryDate = uiState.lastEntryDate,
                                teammatesInside = uiState.teammatesInside,
                                totalTeammates = uiState.totalTeammates,
                                screenWidth = screenWidth,
                                screenHeight = screenHeight
                            )
                        },
                        {
                            CurrentTasksCard(
                                tasks = uiState.currentTasks,
                                onSeeAllClick = onNavigateToProjects,
                                screenWidth = screenWidth,
                                screenHeight = screenHeight
                            )
                        },
                        {
                            RecentAnnouncementsCard(
                                announcements = announcementUiState.announcements,
                                onSeeAllClick = onNavigateToChat,
                                screenWidth = screenWidth,
                                screenHeight = screenHeight
                            )
                        }
                    )

                    val shouldAnimate = remember { !viewModel.hasAnimated }
                    LaunchedEffect(Unit) { viewModel.markAnimated() }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = screenWidth * 0.04f),
                        verticalArrangement = Arrangement.spacedBy(screenHeight * 0.02f),
                        contentPadding = PaddingValues(top = screenHeight * 0.02f, bottom = screenHeight * 0.02f)
                    ) {
                        items(cardItems.size, key = { it }) { index ->
                            var visible by remember { mutableStateOf(!shouldAnimate) }
                            LaunchedEffect(Unit) {
                                if (shouldAnimate) {
                                    kotlinx.coroutines.delay(index * 100L)
                                    visible = true
                                }
                            }
                            Box {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = visible,
                                    enter = slideInVertically(
                                        initialOffsetY = { it / 2 },
                                        animationSpec = androidx.compose.animation.core.tween(
                                            durationMillis = 400,
                                            easing = androidx.compose.animation.core.FastOutSlowInEasing
                                        )
                                    ) + fadeIn(
                                        animationSpec = androidx.compose.animation.core.tween(400)
                                    )
                                ) {
                                    cardItems[index]()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreenSkeleton(screenWidth: Dp, screenHeight: Dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(screenWidth * 0.04f),
        verticalArrangement = Arrangement.spacedBy(screenHeight * 0.02f)
    ) {
        // Lab Occupancy Skeleton
        Column {
            ShimmerBox(modifier = Modifier.width(screenWidth * 0.5f).height(AppSpacing.xl))
            Spacer(modifier = Modifier.height(AppSpacing.sm))
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(screenHeight * 0.031f), shape = RoundedCornerShape(screenWidth * 0.08f))
        }

        // Profile Card Skeleton
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(screenHeight * 0.2f), shape = RoundedCornerShape(screenWidth * 0.04f))

        // Tasks Skeleton
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(screenHeight * 0.3f), shape = RoundedCornerShape(screenWidth * 0.04f))

        // Leaderboard Skeleton
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(screenHeight * 0.25f), shape = RoundedCornerShape(screenWidth * 0.04f))
    }
}

@Composable
fun LabOccupancyCard(currentOccupancy: Int, totalCapacity: Int, screenWidth: Dp, screenHeight: Dp) {
    val progress = if (totalCapacity > 0) (currentOccupancy.toFloat() / totalCapacity.toFloat()).coerceIn(0f, 1f) else 0f
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = screenWidth * 0.02f)) {
        Text(text = "Laboratuvar doluluğu oranı", fontSize = (screenWidth.value * 0.04f).sp, color = AiLabTheme.headlineColor, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = screenHeight * 0.015f).padding(start = screenWidth * 0.02f))
        Box(modifier = Modifier.fillMaxWidth().height(screenHeight * 0.031f).background(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(screenWidth * 0.08f))) {
            Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().background(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(screenWidth * 0.08f)))
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = screenWidth * 0.035f), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "$currentOccupancy", color = MaterialTheme.colorScheme.onPrimary, fontSize = (screenWidth.value * 0.035f).sp, fontWeight = FontWeight.Bold)
                Text(text = "$totalCapacity", color = MaterialTheme.colorScheme.onPrimary, fontSize = (screenWidth.value * 0.035f).sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ProfileCard(avatarUrl: String?, lastEntryDate: String?, teammatesInside: Int, totalTeammates: Int, screenWidth: Dp, screenHeight: Dp) {
    // Koyu temada "Profilim" ekranındaki gibi koyu (surface) zemin kullanılır;
    // yazılar/ikonlar beyaza yakın (onSurface). Açık temada eski dolu-primary
    // kart görünümü aynen korunur.
    val isDark = AiLabTheme.isDark
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary
    val onCard = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    val avatarBg = if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onPrimary
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cardBg), shape = RoundedCornerShape(screenWidth * 0.04f)) {
        Row(modifier = Modifier.fillMaxWidth().padding(screenWidth * 0.04f), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(end = screenWidth * 0.04f)) {
                if (!avatarUrl.isNullOrEmpty()) {
                    AsyncImage(model = avatarUrl, contentDescription = "Profil Fotoğrafı", modifier = Modifier.size(screenWidth * 0.18f).clip(CircleShape).background(avatarBg), contentScale = ContentScale.Crop)
                } else {
                    Box(modifier = Modifier.size(screenWidth * 0.18f).clip(CircleShape).background(avatarBg), contentAlignment = Alignment.Center) {
                        Icon(ImageVector.vectorResource(id = R.drawable.ic_person_outline), contentDescription = null, tint = AiLabTheme.headlineColor, modifier = Modifier.size(screenWidth * 0.1f))
                    }
                }
            }
            Box(modifier = Modifier.width(2.dp).height(screenHeight * 0.12f).background(onCard.copy(alpha = 0.3f)))
            Spacer(modifier = Modifier.width(screenWidth * 0.07f))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(ImageVector.vectorResource(id = R.drawable.ic_calendar_today), contentDescription = null, tint = onCard, modifier = Modifier.size(screenWidth * 0.05f))
                    Spacer(modifier = Modifier.width(screenWidth * 0.02f))
                    Column {
                        Text(text = "Son Giriş Tarihim", fontSize = (screenWidth.value * 0.03f).sp, color = onCard.copy(alpha = 0.8f))
                        val formattedDate = formatDate(lastEntryDate)
                        if (formattedDate.isNotEmpty()) {
                            Text(text = formattedDate, fontSize = (screenWidth.value * 0.04f).sp, fontWeight = FontWeight.Bold, color = onCard)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(screenHeight * 0.015f))
                HorizontalDivider(color = onCard.copy(alpha = 0.3f), thickness = AppDimensions.borderWidth)
                Spacer(modifier = Modifier.height(screenHeight * 0.015f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(ImageVector.vectorResource(id = R.drawable.ic_group), contentDescription = null, tint = onCard, modifier = Modifier.size(screenWidth * 0.05f))
                    Spacer(modifier = Modifier.width(screenWidth * 0.02f))
                    Column {
                        Text(text = "Lab'daki Takım Arkadaşları", fontSize = (screenWidth.value * 0.03f).sp, color = onCard.copy(alpha = 0.8f))
                        Text(text = "$teammatesInside / $totalTeammates", fontSize = (screenWidth.value * 0.04f).sp, fontWeight = FontWeight.Bold, color = onCard)
                    }
                }
            }
        }
    }
}

@Composable
fun CurrentTasksCard(
    tasks: List<TaskResponse>,
    onSeeAllClick: () -> Unit,
    screenWidth: Dp,
    screenHeight: Dp
) {
    val isDark = AiLabTheme.isDark
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary
    val onCard = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    Card(
        modifier = Modifier.fillMaxWidth().bounceClick(onClick = onSeeAllClick),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(screenWidth * 0.04f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(screenWidth * 0.04f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = screenHeight * 0.015f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        ImageVector.vectorResource(id = R.drawable.ic_check_circle),
                        contentDescription = null,
                        tint = onCard,
                        modifier = Modifier.size(screenWidth * 0.045f)
                    )
                    Spacer(modifier = Modifier.width(screenWidth * 0.02f))
                    Text(
                        text = "Güncel Görevler",
                        fontSize = (screenWidth.value * 0.04f).sp,
                        fontWeight = FontWeight.Bold,
                        color = onCard
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Tümünü Gör", fontSize = (screenWidth.value * 0.03f).sp, color = onCard.copy(alpha = 0.8f))
                    Icon(ImageVector.vectorResource(id = R.drawable.ic_keyboard_arrow_right), contentDescription = null, tint = onCard.copy(alpha = 0.8f), modifier = Modifier.size(screenWidth * 0.045f))
                }
            }

            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(screenHeight * 0.145f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Aktif görev yok", fontSize = (screenWidth.value * 0.035f).sp, color = onCard.copy(alpha = 0.7f))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight * 0.145f)
                        .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(screenHeight * 0.01f)
                ) {
                    tasks.forEach { task ->
                        TaskItem(
                            title = task.title,
                            frequency = task.projectName,
                            status = when (task.status) {
                                "InProgress" -> "Devam Ediyor"
                                "Done" -> "Tamamlandı"
                                "Todo" -> "Yapılacak"
                                "Cancelled" -> "İptal Edildi"
                                else -> task.status
                            },
                            statusColor = when (task.status) {
                                "InProgress" -> AiLabTheme.extendedColors.info
                                "Done" -> AiLabTheme.extendedColors.success
                                "Todo" -> AiLabTheme.extendedColors.warning
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            screenWidth = screenWidth,
                            screenHeight = screenHeight
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TaskItem(
    title: String,
    frequency: String,
    status: String,
    statusColor: Color,
    screenWidth: Dp,
    screenHeight: Dp
) {
    // Kart artık koyu temada da "surface" zeminli olduğu için, kart içindeki
    // bu satırın kendi zemini bir ton daha açık (surfaceVariant) olmalı ki
    // kartın içinde ayrı bir öğe olarak fark edilsin.
    val itemBg = if (AiLabTheme.isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(itemBg, RoundedCornerShape(screenWidth * 0.025f))
            .padding(horizontal = screenWidth * 0.025f, vertical = screenWidth * 0.011f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = (screenWidth.value * 0.035f).sp, fontWeight = FontWeight.Bold, color = AiLabTheme.headlineColor, maxLines = 1)
            Text(text = frequency, fontSize = (screenWidth.value * 0.025f).sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Text(text = status, fontSize = (screenWidth.value * 0.025f).sp, fontWeight = FontWeight.Bold, color = statusColor)
    }
}

@Composable
fun RecentAnnouncementsCard(
    announcements: List<Announcement>,
    onSeeAllClick: () -> Unit,
    screenWidth: Dp,
    screenHeight: Dp
) {
    val isDark = AiLabTheme.isDark
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary
    val onCard = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    // Okunmamışlar önce gelsin ki en dikkat gerektirenler ilk bakışta görülsün.
    val recent = remember(announcements) {
        announcements.sortedByDescending { !it.isRead }.take(3)
    }

    Card(
        modifier = Modifier.fillMaxWidth().bounceClick(onClick = onSeeAllClick),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(screenWidth * 0.04f)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(screenWidth * 0.04f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(ImageVector.vectorResource(id = R.drawable.ic_notifications_outline), contentDescription = null, tint = onCard, modifier = Modifier.size(screenWidth * 0.05f))
                    Spacer(modifier = Modifier.width(screenWidth * 0.02f))
                    Text(text = "Son Duyurular", fontSize = (screenWidth.value * 0.04f).sp, fontWeight = FontWeight.Bold, color = onCard)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Tümünü Gör", fontSize = (screenWidth.value * 0.03f).sp, color = onCard.copy(alpha = 0.8f))
                    Icon(ImageVector.vectorResource(id = R.drawable.ic_keyboard_arrow_right), contentDescription = null, tint = onCard.copy(alpha = 0.8f), modifier = Modifier.size(screenWidth * 0.045f))
                }
            }

            Spacer(modifier = Modifier.height(screenHeight * 0.015f))

            // Güncel Görevler kartıyla birebir aynı sabit yükseklik: duyuru
            // sayısı 0-3 arasında değiştikçe kart boyu oynamasın diye.
            if (recent.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(screenHeight * 0.10f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Henüz duyuru yok", fontSize = (screenWidth.value * 0.032f).sp, color = onCard.copy(alpha = 0.7f))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight * 0.10f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(screenHeight * 0.014f)
                ) {
                    recent.forEach { announcement ->
                        AnnouncementPreviewItem(announcement = announcement, onCard = onCard, screenWidth = screenWidth)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementPreviewItem(announcement: Announcement, onCard: Color, screenWidth: Dp) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = screenWidth * 0.018f)
                .size(screenWidth * 0.016f)
                .background(if (!announcement.isRead) onCard else Color.Transparent, CircleShape)
        )
        Spacer(modifier = Modifier.width(screenWidth * 0.02f))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = announcement.title,
                fontSize = (screenWidth.value * 0.033f).sp,
                fontWeight = if (!announcement.isRead) FontWeight.Bold else FontWeight.Medium,
                color = onCard,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = announcement.content,
                fontSize = (screenWidth.value * 0.028f).sp,
                color = onCard.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatDate(isoDate: String?): String {
    if (isoDate.isNullOrEmpty()) return ""
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(isoDate) ?: return ""
        SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(date)
    } catch (e: Exception) { "" }
}
