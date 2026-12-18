// presentation/ui/navigation/Screen.kt

package com.ktun.ailabapp.presentation.ui.screens.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object AccountStatus : Screen("account_status/{reason}") {
        fun createRoute(reason: String) = "account_status/$reason"
    }
    object Home : Screen("home") {
        const val routeWithArgs = "home?taskId={taskId}"
        fun createRoute(taskId: String? = null): String {
            return if (taskId != null) "home?taskId=${Uri.encode(taskId)}" else "home"
        }
    }
    object Projects : Screen("projects")
    object ProjectDetail : Screen("project_detail/{projectId}") {
        fun createRoute(projectId: String) = "project_detail/$projectId"
    }

    object ManageRoles : Screen("manage_roles/{userId}") {
        fun createRoute(userId: String) = "manage_roles/$userId"
    }
    object Reports : Screen("reports")
    object Announcements : Screen("announcements") {
        const val routeWithArgs = "announcements?announcementId={announcementId}"
        fun createRoute(announcementId: String? = null): String =
            if (announcementId.isNullOrBlank()) "announcements"
            else "announcements?announcementId=${Uri.encode(announcementId)}"
    }
    object Profile : Screen("profile")
    object AdminPanel : Screen("admin_panel")
    object UsersList : Screen("users_list")

    object CreateProject : Screen("create_project")
    object AllProjects : Screen("all_projects")
    object ManageProject : Screen("manage_project/{projectId}") {
        fun createRoute(projectId: String) = "manage_project/$projectId"
    }

    object TaskHistory : Screen("task_history/{userId}/{userName}") {
        fun createRoute(userId: String, userName: String) = "task_history/$userId/${Uri.encode(userName)}"
    }

    // ✅ YENİ ROUTE
    object SendAnnouncement : Screen("send_announcement/{userId}/{userName}") {
        fun createRoute(userId: String, userName: String) = "send_announcement/$userId/${Uri.encode(userName)}"
    }

    object LabPeople : Screen("lab_people")
    object PendingTasks : Screen("pending_tasks")
    object SendGlobalAnnouncement : Screen("send_global_announcement")
    object PendingRegistrations : Screen("pending_registrations")
    object FirebaseAccounts : Screen("firebase_accounts")
    object RolesAdmin : Screen("roles_admin")
    object Applications : Screen("applications_admin")
}