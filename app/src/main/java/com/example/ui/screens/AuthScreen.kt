package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.firebase.UserRole
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.components.LanguageSelectorMenu
import com.example.ui.theme.*

@Composable
fun AuthScreen(
    currentLanguage: AppLanguage,
    preferredPortal: UserRole,
    onLanguageChange: (AppLanguage) -> Unit,
    onPortalSelected: (UserRole) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isCheckingSession by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { isCheckingSession = false },
            onUnauthenticated = { isCheckingSession = false },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IceBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Banner Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(HeroBlueGradient)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_coaching_hero),
                    contentDescription = "Smart Coaching Academy Banner",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.22f
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_institute_crest),
                                contentDescription = "Institute Crest",
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    strings.appTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    strings.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFDBEAFE)
                                )
                            }
                        }
                        LanguageSelectorMenu(
                            currentLanguage = currentLanguage,
                            onLanguageSelected = onLanguageChange
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        "Real-time Firebase Cloud Sync • Students, Fees, UPI, Attendance, Exams, Live Classes & Parent Portal",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE0F2FE)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Portal Selection & Google Sign-In Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        strings.selectRole,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PortalOptionCard(
                            title = strings.roleAdmin,
                            subtitle = "Full Control",
                            icon = Icons.Default.AdminPanelSettings,
                            accent = PrimaryBlue,
                            selected = preferredPortal == UserRole.ADMIN,
                            onClick = { onPortalSelected(UserRole.ADMIN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("portal_card_admin")
                        )
                        PortalOptionCard(
                            title = strings.roleTeacher,
                            subtitle = "Classes & Marks",
                            icon = Icons.Default.School,
                            accent = IndigoAccent,
                            selected = preferredPortal == UserRole.TEACHER,
                            onClick = { onPortalSelected(UserRole.TEACHER) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("portal_card_teacher")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PortalOptionCard(
                            title = strings.roleStudent,
                            subtitle = "Fees & Results",
                            icon = Icons.Default.Badge,
                            accent = SuccessTeal,
                            selected = preferredPortal == UserRole.STUDENT,
                            onClick = { onPortalSelected(UserRole.STUDENT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("portal_card_student")
                        )
                        PortalOptionCard(
                            title = strings.roleParent,
                            subtitle = "Track Progress",
                            icon = Icons.Default.FamilyRestroom,
                            accent = WarningAmber,
                            selected = preferredPortal == UserRole.PARENT,
                            onClick = { onPortalSelected(UserRole.PARENT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("portal_card_parent")
                        )
                    }

                    if (authError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorSurface
                        ) {
                            Text(
                                text = authError!!,
                                color = ErrorCrimson,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            authError = null
                            isSigningIn = true
                            GoogleAuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = { isSigningIn = false },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    authError = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isSigningIn = false }
                            )
                        },
                        enabled = !isSigningIn && !isCheckingSession,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        if (isSigningIn || isCheckingSession) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(if (isCheckingSession) "Checking session..." else "Signing in...")
                        } else {
                            Icon(Icons.Default.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Sign in with Google (${preferredPortal.name})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = SuccessTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Secured by Firebase Auth & Firestore Cloud Sync",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .defaultMinSize(minHeight = 82.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent.copy(alpha = 0.12f) else SoftIceBlue.copy(alpha = 0.45f)
        ),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else BorderBlue)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = DeepNavy, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SlateText)
        }
    }
}
