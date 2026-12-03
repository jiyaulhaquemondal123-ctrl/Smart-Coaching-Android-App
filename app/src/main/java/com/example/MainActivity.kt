package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.FirestoreRepository
import com.example.data.firebase.UserRole
import com.example.data.local.UserPreferencesRepository
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainScaffold
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SmartCoachingTheme
import com.example.ui.viewmodel.CoachingViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        addAuthStateListener(listener)
        awaitClose { removeAuthStateListener(listener) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefsRepository = UserPreferencesRepository(applicationContext)

        setContent {
            val scope = rememberCoroutineScope()
            val isFirebaseReady = remember {
                FirebaseApp.getApps(applicationContext).isNotEmpty() ||
                    runCatching { FirebaseApp.initializeApp(applicationContext) != null }.getOrDefault(false)
            }
            val authFlow = remember(isFirebaseReady) {
                if (isFirebaseReady) Firebase.auth.authStateFlow() else flowOf(null)
            }
            val initialUser = remember(isFirebaseReady) {
                if (isFirebaseReady) Firebase.auth.currentUser else null
            }
            val firebaseUser by authFlow.collectAsStateWithLifecycle(initialValue = initialUser)
            val language by prefsRepository.selectedLanguage
                .collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
            val preferredPortal by prefsRepository.preferredPortal
                .collectAsStateWithLifecycle(initialValue = UserRole.ADMIN)

            val localizedStrings = stringsFor(language)

            CompositionLocalProvider(LocalStrings provides localizedStrings) {
                SmartCoachingTheme {
                    val user = firebaseUser
                    if (user == null) {
                        AuthScreen(
                            currentLanguage = language,
                            preferredPortal = preferredPortal,
                            onLanguageChange = { lang ->
                                scope.launch { prefsRepository.setLanguage(lang) }
                            },
                            onPortalSelected = { role ->
                                scope.launch { prefsRepository.setPreferredPortal(role) }
                            }
                        )
                    } else {
                        key(user.uid) {
                            val db = remember(user.uid) {
                                FirebaseFirestore.getInstance(
                                    applicationContext.getString(R.string.firestore_database_id)
                                )
                            }
                            val repository = remember(db) { FirestoreRepository(db) }
                            val viewModel: CoachingViewModel = viewModel(
                                key = user.uid,
                                factory = viewModelFactory {
                                    initializer {
                                        CoachingViewModel(
                                            uid = user.uid,
                                            displayName = user.displayName ?: "Coaching Director",
                                            email = user.email ?: "",
                                            repository = repository,
                                            prefs = prefsRepository
                                        )
                                    }
                                }
                            )
                            val state by viewModel.uiState.collectAsStateWithLifecycle()

                            if (state.isLoadingWorkspace && state.students.isEmpty() && state.batches.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = PrimaryBlue)
                                }
                            } else {
                                MainScaffold(
                                    state = state,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
