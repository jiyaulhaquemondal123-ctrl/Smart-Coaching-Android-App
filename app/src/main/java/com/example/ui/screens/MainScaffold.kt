package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.LanguageSelectorMenu
import com.example.ui.theme.*
import com.example.ui.viewmodel.CoachingViewModel
import com.example.ui.viewmodel.SmartCoachingUiState

private data class NavTab(
    val route: AppModuleRoute,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    state: SmartCoachingUiState,
    viewModel: CoachingViewModel
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val role = state.activeRole

    val defaultRoute = remember(role) {
        if (role == UserRole.PARENT) AppModuleRoute.PARENT_PORTAL else AppModuleRoute.DASHBOARD
    }
    var currentRoute by remember(role) { mutableStateOf(defaultRoute) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showPortalMenu by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val navTabs = remember(role, strings) {
        when (role) {
            UserRole.ADMIN -> listOf(
                NavTab(AppModuleRoute.DASHBOARD, strings.dashboard, Icons.Default.Dashboard),
                NavTab(AppModuleRoute.STUDENTS, strings.students, Icons.Default.Groups),
                NavTab(AppModuleRoute.FEES, strings.fees, Icons.Default.CurrencyRupee),
                NavTab(AppModuleRoute.ATTENDANCE, strings.attendance, Icons.Default.FactCheck),
                NavTab(AppModuleRoute.EXAMS, strings.exams, Icons.Default.Assessment)
            )
            UserRole.TEACHER -> listOf(
                NavTab(AppModuleRoute.DASHBOARD, strings.dashboard, Icons.Default.Dashboard),
                NavTab(AppModuleRoute.BATCHES, strings.batches, Icons.Default.Class),
                NavTab(AppModuleRoute.ATTENDANCE, strings.attendance, Icons.Default.FactCheck),
                NavTab(AppModuleRoute.EXAMS, strings.exams, Icons.Default.Assessment),
                NavTab(AppModuleRoute.LIVE_CLASS, strings.liveClasses, Icons.Default.VideoCall)
            )
            UserRole.STUDENT -> listOf(
                NavTab(AppModuleRoute.DASHBOARD, strings.dashboard, Icons.Default.Dashboard),
                NavTab(AppModuleRoute.FEES, strings.fees, Icons.Default.CurrencyRupee),
                NavTab(AppModuleRoute.EXAMS, strings.exams, Icons.Default.Assessment),
                NavTab(AppModuleRoute.LIVE_CLASS, strings.liveClasses, Icons.Default.VideoCall),
                NavTab(AppModuleRoute.WEBSITE, strings.website, Icons.Default.Language)
            )
            UserRole.PARENT -> listOf(
                NavTab(AppModuleRoute.PARENT_PORTAL, strings.parentApp, Icons.Default.FamilyRestroom),
                NavTab(AppModuleRoute.FEES, strings.fees, Icons.Default.CurrencyRupee),
                NavTab(AppModuleRoute.EXAMS, strings.exams, Icons.Default.Assessment),
                NavTab(AppModuleRoute.LIVE_CLASS, strings.liveClasses, Icons.Default.VideoCall),
                NavTab(AppModuleRoute.WEBSITE, strings.website, Icons.Default.Language)
            )
        }
    }

    val isSecondaryScreen = currentRoute != defaultRoute
    BackHandler(enabled = isSecondaryScreen) {
        currentRoute = defaultRoute
    }

    val currentTitle = when (currentRoute) {
        AppModuleRoute.DASHBOARD -> strings.dashboard
        AppModuleRoute.STUDENTS -> strings.students
        AppModuleRoute.ADMISSION -> strings.admissions
        AppModuleRoute.BATCHES -> strings.batches
        AppModuleRoute.FEES -> strings.fees
        AppModuleRoute.ATTENDANCE -> strings.attendance
        AppModuleRoute.EXAMS -> strings.exams
        AppModuleRoute.PARENT_PORTAL -> strings.parentApp
        AppModuleRoute.WEBSITE -> strings.website
        AppModuleRoute.LIVE_CLASS -> strings.liveClasses
        AppModuleRoute.AUTOMATION -> strings.automation
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = currentTitle,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        if (isSecondaryScreen) {
                            IconButton(
                                onClick = { currentRoute = defaultRoute },
                                modifier = Modifier.testTag("top_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        }
                    },
                    actions = {
                        // Portal Switcher (Admin / Teacher / Student / Parent)
                        Box {
                            TextButton(
                                onClick = { showPortalMenu = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("portal_switcher_button")
                            ) {
                                Text(role.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Switch Portal")
                            }
                            DropdownMenu(expanded = showPortalMenu, onDismissRequest = { showPortalMenu = false }) {
                                UserRole.entries.forEach { portalRole ->
                                    val label = when (portalRole) {
                                        UserRole.ADMIN -> strings.roleAdmin
                                        UserRole.TEACHER -> strings.roleTeacher
                                        UserRole.STUDENT -> strings.roleStudent
                                        UserRole.PARENT -> strings.roleParent
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "$label Portal",
                                                fontWeight = if (portalRole == role) FontWeight.Bold else FontWeight.Normal,
                                                color = if (portalRole == role) PrimaryBlue else DeepNavy
                                            )
                                        },
                                        onClick = {
                                            showPortalMenu = false
                                            viewModel.switchPortal(portalRole)
                                        }
                                    )
                                }
                            }
                        }

                        LanguageSelectorMenu(
                            currentLanguage = state.language,
                            onLanguageSelected = { viewModel.setLanguage(it) }
                        )
                        IconButton(
                            onClick = {
                                viewModel.markAllNotificationsRead()
                                showNotificationsDialog = true
                            },
                            modifier = Modifier.testTag("notifications_bell_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (state.metrics.unreadNotifications > 0) {
                                        Badge { Text("${state.metrics.unreadNotifications}") }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = strings.notifications, tint = Color.White)
                            }
                        }
                        IconButton(
                            onClick = {
                                GoogleAuthHelper.signOut(credentialManager, scope)
                            },
                            modifier = Modifier.testTag("logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logout, tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = RoyalBlue,
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = SurfaceWhite,
                        tonalElevation = 6.dp
                    ) {
                        navTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { currentRoute = tab.route },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_tab_${tab.route.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(IceBackground)
            ) {
                if (useNavigationRail) {
                    NavigationRail(containerColor = SurfaceWhite) {
                        navTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { currentRoute = tab.route },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AnimatedContent(
                        targetState = currentRoute,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                        label = "module_transition"
                    ) { route ->
                        when (route) {
                            AppModuleRoute.DASHBOARD -> DashboardScreen(
                                state = state,
                                onNavigate = { currentRoute = it }
                            )
                            AppModuleRoute.STUDENTS -> StudentsScreen(
                                state = state,
                                onSaveStudent = viewModel::registerOrUpdateStudent,
                                onDeleteStudent = viewModel::deleteStudent,
                                onAddTeacher = viewModel::addWebsiteTeacher,
                                onDeleteTeacher = viewModel::deleteWebsiteTeacher
                            )
                            AppModuleRoute.ADMISSION -> AdmissionScreen(
                                state = state,
                                onSubmitAdmission = viewModel::submitAdmission
                            )
                            AppModuleRoute.BATCHES -> BatchesScreen(
                                state = state,
                                onCreateBatch = viewModel::createBatch,
                                onSendBatchNotice = viewModel::sendBatchNotification
                            )
                            AppModuleRoute.FEES -> FeesScreen(
                                state = state,
                                onCreateInvoice = viewModel::createFeeInvoice,
                                onCompletePayment = viewModel::completeFeePayment
                            )
                            AppModuleRoute.ATTENDANCE -> AttendanceScreen(
                                state = state,
                                onSaveAttendance = viewModel::saveDailyAttendance
                            )
                            AppModuleRoute.EXAMS -> ExamsScreen(
                                state = state,
                                rankResolver = viewModel::rankForResult,
                                onCreateExam = viewModel::createExam,
                                onSaveMarks = viewModel::saveExamResult
                            )
                            AppModuleRoute.PARENT_PORTAL -> ParentPortalScreen(
                                state = state,
                                rankResolver = viewModel::rankForResult,
                                onCompletePayment = viewModel::completeFeePayment,
                                onSendTeacherMessage = viewModel::sendParentOrTeacherMessage
                            )
                            AppModuleRoute.WEBSITE -> WebsiteScreen(
                                state = state,
                                onUpdateProfile = viewModel::updateInstituteProfile,
                                onAddCourse = viewModel::addWebsiteCourse,
                                onDeleteCourse = viewModel::deleteWebsiteCourse,
                                onAddTeacher = viewModel::addWebsiteTeacher,
                                onDeleteTeacher = viewModel::deleteWebsiteTeacher,
                                onApplyOnline = { currentRoute = AppModuleRoute.ADMISSION }
                            )
                            AppModuleRoute.LIVE_CLASS -> LiveClassScreen(
                                state = state,
                                onAddLiveClass = viewModel::addLiveClass,
                                onNotifyClass = viewModel::notifyClassReminder
                            )
                            AppModuleRoute.AUTOMATION -> AutomationScreen(
                                state = state,
                                onUpdateSettings = viewModel::updateAutomationSettings,
                                onSendBulkFeeReminders = viewModel::sendBulkFeeReminders,
                                onSendParentMessage = viewModel::sendParentOrTeacherMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text(strings.notifications, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.notifications, key = { it.id }) { n ->
                        Surface(shape = RoundedCornerShape(12.dp), color = SoftIceBlue) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(n.title, fontWeight = FontWeight.Bold, color = DeepNavy, style = MaterialTheme.typography.titleSmall)
                                Text(n.message, style = MaterialTheme.typography.bodySmall, color = SlateText)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) { Text(strings.close) }
            }
        )
    }
}
