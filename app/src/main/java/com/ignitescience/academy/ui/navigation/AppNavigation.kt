package com.ignitescience.academy.ui.navigation

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ignitescience.academy.R
import com.ignitescience.academy.ui.screens.AttendanceScreen
import com.ignitescience.academy.ui.screens.ClassSubjectsScreen
import com.ignitescience.academy.ui.screens.DashboardScreen
import com.ignitescience.academy.ui.screens.ExamsResultsScreen
import com.ignitescience.academy.ui.screens.FeesScreen
import com.ignitescience.academy.ui.screens.FirstRunSetupScreen
import com.ignitescience.academy.ui.screens.LockScreen
import com.ignitescience.academy.ui.screens.NoticesScreen
import com.ignitescience.academy.ui.screens.ReportsScreen
import com.ignitescience.academy.ui.screens.SettingsScreen
import com.ignitescience.academy.ui.screens.SplashScreen
import com.ignitescience.academy.ui.screens.StudentProfileScreen
import com.ignitescience.academy.ui.screens.StudentsScreen
import com.ignitescience.academy.ui.screens.StudyPlannerScreen
import com.ignitescience.academy.ui.screens.TimetableScreen
import com.ignitescience.academy.ui.theme.LocalStrings
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel
import com.ignitescience.academy.viewmodel.AuthStage
import kotlinx.coroutines.launch
import java.io.File

enum class AcademyRoute(val route: String, val icon: ImageVector) {
    Dashboard("dashboard", Icons.Rounded.Dashboard),
    Students("students", Icons.Rounded.Group),
    Attendance("attendance", Icons.Rounded.CheckCircle),
    Fees("fees", Icons.Rounded.Payments),
    Results("results", Icons.Rounded.Assessment),
    StudyPlanner("study_planner", Icons.Rounded.EventNote),
    ClassSubjects("class_subjects", Icons.Rounded.AutoStories),
    Timetable("timetable", Icons.Rounded.CalendarMonth),
    Notices("notices", Icons.Rounded.Campaign),
    Reports("reports", Icons.Rounded.PictureAsPdf),
    Settings("settings", Icons.Rounded.Settings)
}

@Composable
fun AcademyLogoAvatar(logoPath: String?, contentDescription: String, sizeDp: Int) {
    val customBitmap = remember(logoPath) {
        if (!logoPath.isNullOrBlank() && File(logoPath).exists()) {
            runCatching { BitmapFactory.decodeFile(logoPath) }.getOrNull()
        } else null
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
        )
    } else {
        Image(
            painter = painterResource(R.drawable.academy_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IgniteAcademyRoot(
    viewModel: AcademyViewModel,
    state: AcademyUiState
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    AnimatedContent(targetState = state.authStage, label = "auth_stage") { stage ->
        when (stage) {
            AuthStage.SPLASH -> SplashScreen(
                academyName = state.activeAcademy.name,
                logoPath = state.activeAcademy.logoPath
            )
            AuthStage.FIRST_RUN_SETUP -> FirstRunSetupScreen(
                snackbarHostState = snackbarHostState,
                onCreatePin = { pin, confirm -> viewModel.setupAdminPin(pin, confirm) }
            )
            AuthStage.LOCKED -> LockScreen(
                academyName = state.activeAcademy.name,
                logoPath = state.activeAcademy.logoPath,
                snackbarHostState = snackbarHostState,
                onLogin = { pin -> viewModel.login(pin) }
            )
            AuthStage.UNLOCKED -> MainAcademyShell(
                viewModel = viewModel,
                state = state,
                snackbarHostState = snackbarHostState
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAcademyShell(
    viewModel: AcademyViewModel,
    state: AcademyUiState,
    snackbarHostState: SnackbarHostState
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AcademyRoute.Dashboard.route

    fun labelFor(route: AcademyRoute): String = when (route) {
        AcademyRoute.Dashboard -> strings.dashboard
        AcademyRoute.Students -> strings.students
        AcademyRoute.Attendance -> strings.attendance
        AcademyRoute.Fees -> strings.fees
        AcademyRoute.Results -> strings.results
        AcademyRoute.StudyPlanner -> strings.studyPlanner
        AcademyRoute.ClassSubjects -> strings.curriculumSubjects
        AcademyRoute.Timetable -> strings.timetable
        AcademyRoute.Notices -> strings.notices
        AcademyRoute.Reports -> strings.reports
        AcademyRoute.Settings -> strings.settings
    }

    val bottomTabs = listOf(
        AcademyRoute.Dashboard,
        AcademyRoute.Students,
        AcademyRoute.StudyPlanner,
        AcademyRoute.Fees,
        AcademyRoute.Results
    )

    fun navigateTo(route: String) {
        viewModel.touchActivity()
        navController.navigate(route) {
            popUpTo(AcademyRoute.Dashboard.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .width(288.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AcademyLogoAvatar(
                        logoPath = state.activeAcademy.logoPath,
                        contentDescription = state.activeAcademy.name,
                        sizeDp = 48
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            state.activeAcademy.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Version 3.0 • ${state.activeAcademy.currency}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider()
                Spacer(Modifier.size(8.dp))
                AcademyRoute.entries.forEach { dest ->
                    NavigationDrawerItem(
                        icon = { Icon(dest.icon, contentDescription = null) },
                        label = { Text(labelFor(dest)) },
                        selected = currentRoute.startsWith(dest.route),
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateTo(dest.route)
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                NavigationDrawerItem(
                    icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    label = { Text(strings.logout) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.logout()
                    },
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Menu")
                        }
                    },
                    title = {
                        val activeTitle = AcademyRoute.entries
                            .firstOrNull { currentRoute.startsWith(it.route) }
                            ?.let(::labelFor) ?: state.activeAcademy.name
                        Text(
                            text = activeTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    actions = {
                        IconButton(onClick = { viewModel.toggleLanguage() }) {
                            Icon(Icons.Rounded.Translate, contentDescription = "Language")
                        }
                        IconButton(onClick = { viewModel.toggleDarkMode() }) {
                            Icon(
                                if (state.settings.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Theme"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTo(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = labelFor(tab)) },
                            label = {
                                Text(
                                    labelFor(tab),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = AcademyRoute.Dashboard.route
                ) {
                    composable(AcademyRoute.Dashboard.route) {
                        DashboardScreen(
                            state = state,
                            onNavigate = ::navigateTo,
                            onOpenStudent = { id -> navigateTo("student_profile/$id") }
                        )
                    }
                    composable(AcademyRoute.Students.route) {
                        StudentsScreen(
                            state = state,
                            viewModel = viewModel,
                            onOpenProfile = { id -> navigateTo("student_profile/$id") }
                        )
                    }
                    composable(
                        route = "student_profile/{studentId}",
                        arguments = listOf(navArgument("studentId") { type = NavType.LongType })
                    ) { backStack ->
                        val studentId = backStack.arguments?.getLong("studentId") ?: 0L
                        StudentProfileScreen(
                            studentId = studentId,
                            state = state,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(AcademyRoute.Attendance.route) {
                        AttendanceScreen(state = state, viewModel = viewModel)
                    }
                    composable(AcademyRoute.Fees.route) {
                        FeesScreen(state = state, viewModel = viewModel)
                    }
                    composable(AcademyRoute.Results.route) {
                        ExamsResultsScreen(state = state, viewModel = viewModel)
                    }
                    composable(AcademyRoute.StudyPlanner.route) {
                        StudyPlannerScreen(state = state, viewModel = viewModel)
                    }
                    composable(AcademyRoute.ClassSubjects.route) {
                        ClassSubjectsScreen(state = state, viewModel = viewModel)
                    }
                    composable(AcademyRoute.Timetable.route) {
                        TimetableScreen(state = state, viewModel = viewModel)
                    }
                    composable(AcademyRoute.Notices.route) {
                        NoticesScreen(state = state, viewModel = viewModel)
                    }
                    composable(AcademyRoute.Reports.route) {
                        ReportsScreen(state = state, viewModel = viewModel)
                    }
                    composable(AcademyRoute.Settings.route) {
                        SettingsScreen(state = state, viewModel = viewModel)
                    }
                }
            }
        }
    }
}
