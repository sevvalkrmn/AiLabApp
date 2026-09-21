package com.ktun.ailabapp.presentation.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ktun.ailabapp.ui.theme.AppCustomShapes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.ktun.ailabapp.R

@Composable
fun BottomNavigationBar(
    selectedItem: Int = 0,
    onHomeClick: () -> Unit = {},
    onProjectsClick: () -> Unit = {},
    onChatClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    unreadAnnouncementCount: Int = 0
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = AppCustomShapes.bottomNav,
            shadowElevation = 16.dp
        ) {
            NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp
            ) {
                // MD3 resmi navigasyon deseni: seçili sekme dolu (Filled),
                // seçili olmayanlar çizgili (Outlined) ikon kullanır.
                val items = listOf(
                    NavItem(ImageVector.vectorResource(id = R.drawable.ic_home_outline), ImageVector.vectorResource(id = R.drawable.ic_home_filled), "Ana Sayfa", 0, { if (selectedItem != 0) onHomeClick() }),
                    NavItem(ImageVector.vectorResource(id = R.drawable.ic_folder_open), ImageVector.vectorResource(id = R.drawable.ic_folder_open_filled), "Projeler", 1, { if (selectedItem != 1) onProjectsClick() }),
                    NavItem(ImageVector.vectorResource(id = R.drawable.ic_notifications_outline), ImageVector.vectorResource(id = R.drawable.ic_notifications_filled), "Duyurular", 2, onChatClick),
                    NavItem(ImageVector.vectorResource(id = R.drawable.ic_person_outline), ImageVector.vectorResource(id = R.drawable.ic_person_filled), "Profil", 3, { if (selectedItem != 3) onProfileClick() })
                )

                items.forEach { item ->
                    val isSelected = selectedItem == item.index
                    val icon = if (isSelected) item.filledIcon else item.outlinedIcon
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.2f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "iconScale"
                    )
                    val iconSize by animateDpAsState(
                        targetValue = if (isSelected) 28.dp else 25.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "iconSize"
                    )

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = item.onClick,
                        icon = {
                            // Gösterge dairesi/kutusu yok — sadece boyut (22dp→28dp)
                            // ve outlined→filled ikon değişimiyle "seçili" hissi veriliyor.
                            if (item.index == 2) {
                                BadgeIcon(
                                    icon = icon,
                                    contentDescription = item.label,
                                    badgeCount = unreadAnnouncementCount,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                           else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .size(iconSize)
                                        .scale(iconScale)
                                )
                            } else {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = item.label,
                                    modifier = Modifier
                                        .size(iconSize)
                                        .scale(iconScale)
                                )
                            }
                        },
                        label = null,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.onPrimary,
                            unselectedIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
                            unselectedTextColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    }
}

private data class NavItem(
    val outlinedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val filledIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
    val index: Int,
    val onClick: () -> Unit
)
