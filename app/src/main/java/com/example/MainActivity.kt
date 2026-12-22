package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLang
import com.example.core.attemptAutoSignIn
import com.example.core.signOut
import com.example.data.AdminSubscriptionRepository
import com.example.data.MakaziRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LandlordDashboardScreen
import com.example.ui.screens.RoleOnboardingScreen
import com.example.ui.screens.TenantDashboardScreen
import com.example.ui.theme.MakaziKiganjaniTheme
import com.example.viewmodel.MakaziViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MakaziKiganjaniTheme {
                MakaziAppRoot()
            }
        }
    }
}

@Composable
private fun MakaziAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var authChecked by remember { mutableStateOf(currentUser != null) }
    var unauthLang by remember { mutableStateOf(AppLang.SW) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    authChecked = true
                },
                onUnauthenticated = {
                    authChecked = true
                }
            )
        }
    }

    val user = currentUser
    if (!authChecked) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
    } else if (user == null) {
        AuthScreen(
            lang = unauthLang,
            onToggleLang = {
                unauthLang = if (unauthLang == AppLang.SW) AppLang.EN else AppLang.SW
            },
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedMakaziApp(
                user = user,
                onSignOut = {
                    signOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedMakaziApp(
    user: FirebaseUser,
    onSignOut: () -> Unit
) {
    val uid = user.uid
    val vm: MakaziViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MakaziViewModel(
                    repo = MakaziRepository(db),
                    adminRepo = AdminSubscriptionRepository(db),
                    currentUserId = uid,
                    userEmail = user.email.orEmpty(),
                    userDisplayName = user.displayName.orEmpty(),
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val lang by vm.lang.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val settings by vm.platformSettings.collectAsStateWithLifecycle()
    val activeRoleView by vm.activeRoleView.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        val msg = toast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    LaunchedEffect(profileState) {
        val profile = (profileState as? UiState.Success)?.data
        if (profile != null) {
            vm.syncLanguageFromProfile(profile.language)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        when (val state = profileState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onSignOut) {
                        Text(if (lang == AppLang.SW) "Toka" else "Sign out")
                    }
                }
            }
            is UiState.Success -> {
                val profile = state.data
                if (profile == null) {
                    RoleOnboardingScreen(
                        defaultName = user.displayName.orEmpty(),
                        isBootstrapAdmin = vm.isVerifiedBootstrapAdmin,
                        trialDays = settings?.trialDurationDays ?: 14L,
                        lang = lang,
                        busy = busy,
                        onToggleLang = { vm.toggleLanguage() },
                        onSignOut = onSignOut,
                        onComplete = { fullName, phone, role, region, district ->
                            vm.runAction(
                                if (lang == AppLang.SW) "Karibu Makazi Kiganjani!" else "Welcome to Makazi Kiganjani!"
                            ) {
                                vm.repo.createProfile(
                                    fullName = fullName,
                                    phone = phone,
                                    role = role,
                                    region = region,
                                    district = district,
                                    language = lang.code,
                                    trialDays = settings?.trialDurationDays ?: 14L
                                )
                            }
                        }
                    )
                } else {
                    val effectiveRole = if (vm.isVerifiedBootstrapAdmin) {
                        activeRoleView ?: "admin"
                    } else {
                        profile.role
                    }
                    when (effectiveRole) {
                        "admin" -> AdminDashboardScreen(vm = vm, profile = profile, lang = lang, onSignOut = onSignOut)
                        "landlord" -> LandlordDashboardScreen(vm = vm, profile = profile, lang = lang, onSignOut = onSignOut)
                        else -> TenantDashboardScreen(vm = vm, profile = profile, lang = lang, onSignOut = onSignOut)
                    }
                }
            }
        }
    }
}
