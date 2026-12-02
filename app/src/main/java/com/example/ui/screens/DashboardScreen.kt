package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import java.util.Locale

enum class AppModuleRoute {
    DASHBOARD,
    STUDENTS,
    ADMISSION,
    BATCHES,
    FEES,
    ATTENDANCE,
    EXAMS,
    PARENT_PORTAL,
    WEBSITE,
    LIVE_CLASS,
    AUTOMATION
}

@Composable
fun DashboardScreen(
    state: SmartCoachingUiState,
    onNavigate: (AppModuleRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val metrics = state.metrics
    val role = state.activeRole

    val modules = buildList {
        if (role == UserRole.ADMIN || role == UserRole.TEACHER) {
            add(ModuleAction(AppModuleRoute.STUDENTS, strings.students, Icons.Default.Groups, PrimaryBlue))
            add(ModuleAction(AppModuleRoute.BATCHES, strings.batches, Icons.Default.Class, IndigoAccent))
        }
        if (role == UserRole.ADMIN) {
            add(ModuleAction(AppModuleRoute.ADMISSION, strings.admissions, Icons.Default.HowToReg, SuccessTeal))
        }
        add(ModuleAction(AppModuleRoute.FEES, strings.fees, Icons.Default.CurrencyRupee, WarningAmber))
        add(ModuleAction(AppModuleRoute.ATTENDANCE, strings.attendance, Icons.Default.FactCheck, AzureBlue))
        add(ModuleAction(AppModuleRoute.EXAMS, strings.exams, Icons.Default.Assessment, RoyalBlue))
        add(ModuleAction(AppModuleRoute.LIVE_CLASS, strings.liveClasses, Icons.Default.VideoCall, ErrorCrimson))
        if (role == UserRole.ADMIN || role == UserRole.PARENT) {
            add(ModuleAction(AppModuleRoute.PARENT_PORTAL, strings.parentApp, Icons.Default.FamilyRestroom, SuccessTeal))
        }
        add(ModuleAction(AppModuleRoute.WEBSITE, strings.website, Icons.Default.Language, PrimaryBlue))
        if (role == UserRole.ADMIN || role == UserRole.TEACHER) {
            add(ModuleAction(AppModuleRoute.AUTOMATION, strings.automation, Icons.Default.AutoAwesome, IndigoAccent))
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(IceBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.syncError != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorSurface,
                    border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = state.syncError,
                        color = ErrorCrimson,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }

        // Welcome Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(HeroBlueGradient)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_coaching_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.18f,
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_institute_crest),
                        contentDescription = "Academy Logo",
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(
                            text = "${role.name} PORTAL",
                            containerColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.instituteProfile?.instituteName?.ifBlank { strings.appTitle } ?: strings.appTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Welcome, ${state.currentUserName.ifBlank { "Director" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFDBEAFE)
                        )
                    }
                }
            }
        }

        // 6 Core Dashboard KPI Cards (2-column grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        title = strings.totalStudents,
                        value = "${metrics.totalStudents}",
                        caption = "Active",
                        icon = Icons.Default.Groups,
                        accentColor = PrimaryBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_total_students"),
                        onClick = { onNavigate(AppModuleRoute.STUDENTS) }
                    )
                    KpiMetricCard(
                        title = strings.totalParents,
                        value = "${metrics.totalParents}",
                        caption = "Connected",
                        icon = Icons.Default.FamilyRestroom,
                        accentColor = IndigoAccent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_total_parents"),
                        onClick = { onNavigate(AppModuleRoute.PARENT_PORTAL) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        title = strings.totalBatches,
                        value = "${metrics.totalBatches}",
                        caption = "Running",
                        icon = Icons.Default.Class,
                        accentColor = AzureBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_total_batches"),
                        onClick = { onNavigate(AppModuleRoute.BATCHES) }
                    )
                    KpiMetricCard(
                        title = strings.totalFeesCollected,
                        value = "₹${metrics.totalFeesCollected}",
                        caption = "Due ₹${metrics.totalFeesPending}",
                        icon = Icons.Default.CurrencyRupee,
                        accentColor = SuccessTeal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_fees_collected"),
                        onClick = { onNavigate(AppModuleRoute.FEES) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        title = strings.attendanceOverview,
                        value = "${metrics.attendancePercent}%",
                        caption = "${metrics.presentTodayCount}P / ${metrics.absentTodayCount}A",
                        icon = Icons.Default.FactCheck,
                        accentColor = WarningAmber,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_attendance"),
                        onClick = { onNavigate(AppModuleRoute.ATTENDANCE) }
                    )
                    KpiMetricCard(
                        title = strings.examResults,
                        value = "${String.format(Locale.US, "%.1f", metrics.avgExamPercent)}%",
                        caption = "${state.examResults.size} Published",
                        icon = Icons.Default.Assessment,
                        accentColor = RoyalBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_exam_results"),
                        onClick = { onNavigate(AppModuleRoute.EXAMS) }
                    )
                }
            }
        }

        // Visual Overview Bars
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Academic & Revenue Health",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                    val totalBilled = (metrics.totalFeesCollected + metrics.totalFeesPending).coerceAtLeast(1L)
                    val feeRatio = (metrics.totalFeesCollected * 100f) / totalBilled.toFloat()
                    AnimatedProgressBarCard(
                        label = strings.totalFeesCollected,
                        percent = feeRatio,
                        valueText = "${feeRatio.toInt()}% Collected",
                        accentColor = SuccessTeal
                    )
                    AnimatedProgressBarCard(
                        label = strings.attendanceOverview,
                        percent = metrics.attendancePercent.toFloat(),
                        valueText = "${metrics.attendancePercent}%",
                        accentColor = PrimaryBlue
                    )
                    AnimatedProgressBarCard(
                        label = strings.examResults,
                        percent = metrics.avgExamPercent.toFloat(),
                        valueText = "${String.format(Locale.US, "%.1f", metrics.avgExamPercent)}%",
                        accentColor = IndigoAccent
                    )
                }
            }
        }

        // Quick Module Launchpad
        item {
            SectionHeader(title = strings.quickActions)
        }

        item {
            val rows = modules.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { mod ->
                            ModuleLaunchTile(
                                module = mod,
                                onClick = { onNavigate(mod.route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Recent Notifications
        item {
            SectionHeader(
                title = strings.recentAlerts,
                actionLabel = if (role == UserRole.ADMIN || role == UserRole.TEACHER) strings.automation else null,
                onActionClick = { onNavigate(AppModuleRoute.AUTOMATION) }
            )
        }

        if (state.notifications.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.NotificationsNone,
                    title = strings.noRecordsYet,
                    subtitle = "Alerts and automated notifications appear here."
                )
            }
        } else {
            items(state.notifications.take(4), key = { it.id }) { alert ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SoftIceBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    alert.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = alert.category,
                                    containerColor = SoftIceBlue,
                                    contentColor = PrimaryBlue
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                alert.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ModuleAction(
    val route: AppModuleRoute,
    val title: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
private fun ModuleLaunchTile(
    module: ModuleAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .defaultMinSize(minHeight = 76.dp)
            .clickable(onClick = onClick)
            .testTag("module_tile_${module.route.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderBlue)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(module.color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = module.icon,
                    contentDescription = module.title,
                    tint = module.color,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = module.title,
                style = MaterialTheme.typography.titleSmall,
                color = DeepNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
