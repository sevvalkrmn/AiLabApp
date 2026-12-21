package com.ktun.ailabapp.presentation.ui.screens.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.ktun.ailabapp.BuildConfig
import com.ktun.ailabapp.presentation.ui.screens.admin.AdminPanelScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.accounts.FirebaseAccountsScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.applications.ApplicationsScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.registrations.PendingRegistrationsScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.roles.RolesAdminScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.createproject.AllProjectsScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.manageproject.ManageProjectScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.createproject.CreateProjectScreen
import com.ktun.ailabapp.presentation.ui.screens.login.AccountStatusScreen
import com.ktun.ailabapp.presentation.ui.screens.login.LoginScreen
import com.ktun.ailabapp.presentation.ui.screens.reports.ReportsScreen
import com.ktun.ailabapp.util.BlockedReason
import com.ktun.ailabapp.presentation.ui.screens.announcement.AnnouncementScreen
import com.ktun.ailabapp.presentation.ui.screens.announcement.AnnouncementViewModel
import com.ktun.ailabapp.presentation.ui.screens.home.HomeScreen
import com.ktun.ailabapp.presentation.ui.screens.home.HomeViewModel
import com.ktun.ailabapp.presentation.ui.screens.profile.ProfileScreen
import com.ktun.ailabapp.presentation.ui.screens.profile.ProfileViewModel
import com.ktun.ailabapp.presentation.ui.screens.projects.ProjectDetailScreen
import com.ktun.ailabapp.presentation.ui.screens.projects.ProjectDetailViewModel
import com.ktun.ailabapp.presentation.ui.screens.projects.ProjectsScreen
import com.ktun.ailabapp.presentation.ui.screens.projects.ProjectsViewModel
import com.ktun.ailabapp.presentation.ui.screens.register.RegisterScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.users.UsersListScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.users.personalAnnouncement.SendAnnouncementScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.users.roles.ManageRolesScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.users.tasks.TaskHistoryScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.lab.LabPeopleScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.pendingtasks.PendingTasksScreen
import com.ktun.ailabapp.presentation.ui.screens.admin.announcement.SendGlobalAnnouncementScreen

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Login.route
) {
    val sharedAnnouncementViewModel: AnnouncementViewModel = hiltViewModel()
    val sharedHomeViewModel: HomeViewModel = hiltViewModel()
    val sharedProjectsViewModel: ProjectsViewModel = hiltViewModel()
    val sharedProfileViewModel: ProfileViewModel = hiltViewModel()
    val sharedProjectDetailViewModel: ProjectDetailViewModel = hiltViewModel()

    // Slide + fade animasyonları (ileri navigasyon)
    val slideEnter = { slideInHorizontally(tween(300)) { it } + fadeIn(tween(300)) }
    val slideExit = { slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(150)) }
    // Slide + fade animasyonları (geri navigasyon)
    val slidePopEnter = { slideInHorizontally(tween(300)) { -it / 3 } + fadeIn(tween(300)) }
    val slidePopExit = { slideOutHorizontally(tween(300)) { it } + fadeOut(tween(300)) }
    // Fade animasyonları (sadece auth ekranları için)
    val fadeEnter = { fadeIn(tween(200)) }
    val fadeExit = { fadeOut(tween(200)) }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { slideEnter() },
        exitTransition = { slideExit() },
        popEnterTransition = { slidePopEnter() },
        popExitTransition = { slidePopExit() }
    ) {
        // --- Auth Ekranları (fade) ---
        composable(
            route = Screen.Login.route,
            enterTransition = { fadeEnter() },
            exitTransition = { fadeExit() },
            popEnterTransition = { fadeEnter() },
            popExitTransition = { fadeExit() }
        ) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                    sharedHomeViewModel.refreshUserData()
                    sharedProjectsViewModel.refreshProjects()
                    sharedProfileViewModel.refreshProfile()
                    sharedAnnouncementViewModel.loadAnnouncements()
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onAccountBlocked = { reason ->
                    navController.navigate(Screen.AccountStatus.createRoute(reason.name))
                }
            )
        }

        composable(
            route = Screen.AccountStatus.route,
            arguments = listOf(navArgument("reason") { type = NavType.StringType }),
            enterTransition = { fadeEnter() },
            exitTransition = { fadeExit() },
            popEnterTransition = { fadeEnter() },
            popExitTransition = { fadeExit() }
        ) { backStackEntry ->
            val reason = runCatching {
                BlockedReason.valueOf(backStackEntry.arguments?.getString("reason").orEmpty())
            }.getOrDefault(BlockedReason.FORBIDDEN)
            AccountStatusScreen(
                reason = reason,
                onBackToLogin = { navController.popBackStack() }
            )
        }

        // Kayıt ekranı BuildConfig.REGISTRATION_ENABLED (app/build.gradle.kts) ile kapatılabilir.
        if (BuildConfig.REGISTRATION_ENABLED) {
            composable(
                route = Screen.Register.route,
                enterTransition = { fadeEnter() },
                exitTransition = { fadeExit() },
                popEnterTransition = { fadeEnter() },
                popExitTransition = { fadeExit() }
            ) {
                RegisterScreen(
                    navController = navController,
                    onRegisterSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Register.route) { inclusive = true }
                        }
                        sharedHomeViewModel.refreshUserData()
                        sharedProjectsViewModel.refreshProjects()
                        sharedProfileViewModel.refreshProfile()
                        sharedAnnouncementViewModel.loadAnnouncements()
                    }
                )
            }
        }

        // --- Tab Ekranları (anında geçiş — header stabil kalır, içerik StaggeredAnimatedItem ile gelir) ---
        composable(
            route = Screen.Home.routeWithArgs,
            arguments = listOf(
                navArgument("taskId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getString("taskId")
            HomeScreen(
                onNavigateToProjects = { navController.navigate(Screen.Projects.route) },
                onNavigateToChat = { navController.navigate(Screen.Announcements.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                viewModel = sharedHomeViewModel,
                announcementViewModel = sharedAnnouncementViewModel,
                notificationTaskId = taskId
            )
        }

        composable(
            route = Screen.Projects.route,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            ProjectsScreen(
                onNavigateToHome = { navController.navigate(Screen.Home.route) { popUpTo(Screen.Home.route) { inclusive = true } } },
                onNavigateToChat = { navController.navigate(Screen.Announcements.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToProjectDetail = { projectId -> navController.navigate(Screen.ProjectDetail.createRoute(projectId)) },
                viewModel = sharedProjectsViewModel,
                announcementViewModel = sharedAnnouncementViewModel
            )
        }

        composable(
            route = Screen.ProjectDetail.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
            ProjectDetailScreen(
                projectId = projectId,
                onNavigateBack = { navController.popBackStack() },
                viewModel = sharedProjectDetailViewModel
            )
        }

        composable(
            route = Screen.Announcements.routeWithArgs,
            arguments = listOf(
                navArgument("announcementId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) { backStackEntry ->
            AnnouncementScreen(
                initialAnnouncementId = backStackEntry.arguments?.getString("announcementId"),
                onNavigateToHome = { navController.navigate(Screen.Home.route) },
                onNavigateToProjects = { navController.navigate(Screen.Projects.route) },
                onNavigateToChat = { },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                announcementViewModel = sharedAnnouncementViewModel,
                viewModel = sharedAnnouncementViewModel
            )
        }

        composable(
            route = Screen.Profile.route,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            ProfileScreen(
                onNavigateToHome = { navController.navigate(Screen.Home.route) },
                onNavigateToProjects = { navController.navigate(Screen.Projects.route) },
                onNavigateToChat = { navController.navigate(Screen.Announcements.route) },
                onNavigateToProfile = { },
                onNavigateToAdminPanel = { navController.navigate(Screen.AdminPanel.route) },
                onNavigateToReports = { navController.navigate(Screen.Reports.route) },
                onLogout = { navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } } },
                viewModel = sharedProfileViewModel,
                announcementViewModel = sharedAnnouncementViewModel
            )
        }

        composable(route = Screen.Reports.route) {
            val profileState by sharedProfileViewModel.uiState.collectAsState()
            ReportsScreen(
                isAdmin = profileState.isAdmin,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.AdminPanel.route
        ) {
            AdminPanelScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToUsersList = { navController.navigate(Screen.UsersList.route) },
                onNavigateToCreateProject = { navController.navigate(Screen.CreateProject.route) },
                onNavigateToAllProjects = { navController.navigate(Screen.AllProjects.route) },
                onNavigateToLabPeople = { navController.navigate(Screen.LabPeople.route) },
                onNavigateToPendingTasks = { navController.navigate(Screen.PendingTasks.route) },
                onNavigateToSendAnnouncement = { navController.navigate(Screen.SendGlobalAnnouncement.route) },
                onNavigateToPendingRegistrations = { navController.navigate(Screen.PendingRegistrations.route) },
                onNavigateToApplications = { navController.navigate(Screen.Applications.route) },
                onNavigateToRolesAdmin = { navController.navigate(Screen.RolesAdmin.route) },
                onNavigateToFirebaseAccounts = { navController.navigate(Screen.FirebaseAccounts.route) }
            )
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.AllProjects.route
        ) {
            AllProjectsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToManageProject = { projectId -> navController.navigate(Screen.ManageProject.createRoute(projectId)) }
            )
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.ManageProject.route,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) {
            ManageProjectScreen(onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.UsersList.route
        ) {
            UsersListScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSendAnnouncement = { userId, userName -> navController.navigate(Screen.SendAnnouncement.createRoute(userId, userName)) },
                onNavigateToManageRoles = { userId -> navController.navigate(Screen.ManageRoles.createRoute(userId)) },
                onNavigateToTaskHistory = { userId, userName -> navController.navigate(Screen.TaskHistory.createRoute(userId, userName)) },
                onNavigateToProjectDetail = { projectId -> navController.navigate(Screen.ProjectDetail.createRoute(projectId)) }
            )
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.SendAnnouncement.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType }, navArgument("userName") { type = NavType.StringType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: ""
            val userName = backStackEntry.arguments?.getString("userName") ?: ""
            SendAnnouncementScreen(userId = userId, userName = userName, onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.ManageRoles.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: ""
            ManageRolesScreen(userId = userId, onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.TaskHistory.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType }, navArgument("userName") { type = NavType.StringType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: ""
            val userName = backStackEntry.arguments?.getString("userName") ?: ""
            TaskHistoryScreen(userId = userId, userName = userName, onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.CreateProject.route
        ) {
            CreateProjectScreen(onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.PendingRegistrations.route
        ) {
            PendingRegistrationsScreen(onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.FirebaseAccounts.route
        ) {
            FirebaseAccountsScreen(onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.RolesAdmin.route
        ) {
            RolesAdminScreen(onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.Applications.route
        ) {
            ApplicationsScreen(onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.LabPeople.route
        ) {
            LabPeopleScreen(onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.PendingTasks.route
        ) {
            PendingTasksScreen(onNavigateBack = { navController.popBackStack() })
        }

        adminComposable(
            navController = navController,
            profileViewModel = sharedProfileViewModel,
            route = Screen.SendGlobalAnnouncement.route
        ) {
            SendGlobalAnnouncementScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}

/**
 * Yalnızca "Admin" rolü olan kullanıcıların açabildiği rota. Rol bilgisi henüz
 * yüklenmediyse yükleme göstergesi çıkar; Admin değilse bir önceki ekrana (yoksa
 * ana sayfaya) dönülür. Sunucu zaten yetkiyi zorunlu kılar, bu istemci tarafı ek korumadır.
 */
private fun NavGraphBuilder.adminComposable(
    navController: NavHostController,
    profileViewModel: ProfileViewModel,
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        arguments = arguments,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) { backStackEntry ->
        AdminOnly(
            profileViewModel = profileViewModel,
            onDenied = {
                if (!navController.popBackStack()) {
                    navController.navigate(Screen.Home.route)
                }
            }
        ) {
            content(backStackEntry)
        }
    }
}

@Composable
private fun AdminOnly(
    profileViewModel: ProfileViewModel,
    onDenied: () -> Unit,
    content: @Composable () -> Unit
) {
    val uiState by profileViewModel.uiState.collectAsState()

    when {
        // Admin olduğu bir kez belirlendiyse, sonraki profil yenilemelerinde ekran sıfırlanmasın.
        uiState.isAdmin -> content()
        uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> LaunchedEffect(Unit) { onDenied() }
    }
}
