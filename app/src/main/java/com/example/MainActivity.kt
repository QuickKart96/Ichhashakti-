package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutAdmin
import com.example.data.firebase.NgoCoreRepository
import com.example.data.firebase.NgoMemberFinanceRepository
import com.example.data.local.LocalSubmissionStore
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.t
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BloodBankScreen
import com.example.ui.screens.CardReceiptLookupScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DonationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemberScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.admin.AdminPanelScreen
import com.example.ui.theme.IchchashaktiTheme
import com.example.ui.viewmodel.NgoViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IchchashaktiAppRoot()
        }
    }
}

private enum class MainTab(
    val bn: String,
    val en: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("হোম", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    MEMBER("সদস্য", "Member", Icons.Filled.Badge, Icons.Outlined.Badge, "nav_member"),
    DONATE("অনুদান", "Donate", Icons.Filled.VolunteerActivism, Icons.Outlined.VolunteerActivism, "nav_donate"),
    BLOOD("রক্ত", "Blood", Icons.Filled.Bloodtype, Icons.Outlined.Bloodtype, "nav_blood"),
    COMMUNITY("সেবা", "Services", Icons.Filled.Diversity3, Icons.Outlined.Diversity3, "nav_community")
}

private enum class OverlayScreen {
    NONE, NOTIFICATIONS, SETTINGS, ADMIN_LOGIN, ADMIN_PANEL, CARD_RECEIPT_LOOKUP
}

@Composable
fun IchchashaktiAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languageStore = remember(context) { com.example.i18n.LanguagePreferenceStore(context.applicationContext) }
    val language by languageStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.BENGALI)

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val toggleLanguage: () -> Unit = {
        scope.launch {
            val next = if (language == AppLanguage.BENGALI) AppLanguage.ENGLISH else AppLanguage.BENGALI
            languageStore.setLanguage(next)
        }
    }
    val selectLanguage: (AppLanguage) -> Unit = { chosen ->
        scope.launch { languageStore.setLanguage(chosen) }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var communityInitialTab by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf(OverlayScreen.NONE) }

    IchchashaktiTheme {
        CompositionLocalProvider(LocalAppLanguage provides language) {
            val sessionKey = currentUser?.uid ?: "public_visitor"
            key(sessionKey) {
                NgoMainShell(
                    user = currentUser,
                    language = language,
                    currentTab = currentTab,
                    onCurrentTabChange = { currentTab = it },
                    communityInitialTab = communityInitialTab,
                    onCommunityInitialTabChange = { communityInitialTab = it },
                    overlay = overlay,
                    onOverlayChange = { overlay = it },
                    onToggleLanguage = toggleLanguage,
                    onSelectLanguage = selectLanguage
                )
            }
        }
    }
}

@Composable
private fun NgoMainShell(
    user: FirebaseUser?,
    language: AppLanguage,
    currentTab: MainTab,
    onCurrentTabChange: (MainTab) -> Unit,
    communityInitialTab: Int,
    onCommunityInitialTabChange: (Int) -> Unit,
    overlay: OverlayScreen,
    onOverlayChange: (OverlayScreen) -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val viewModel: NgoViewModel = viewModel(
        key = user?.uid ?: "public_visitor",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val submissionStore = LocalSubmissionStore(app.applicationContext)
                val coreRepo = NgoCoreRepository(db, submissionStore)
                val memberFinanceRepo = NgoMemberFinanceRepository(db, coreRepo)
                NgoViewModel(
                    coreRepo = coreRepo,
                    memberFinanceRepo = memberFinanceRepo,
                    currentUserId = user?.uid,
                    currentUserPhone = user?.phoneNumber.orEmpty()
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    // Automatically open Admin Panel once Admin Google Sign-In succeeds
    LaunchedEffect(overlay, user?.uid, isAdmin) {
        if (overlay == OverlayScreen.ADMIN_LOGIN && isAdmin) {
            onOverlayChange(OverlayScreen.ADMIN_PANEL)
        } else if (overlay == OverlayScreen.ADMIN_PANEL && user == null) {
            onOverlayChange(OverlayScreen.NONE)
        }
    }

    if (overlay != OverlayScreen.NONE) {
        BackHandler { onOverlayChange(OverlayScreen.NONE) }
    } else if (currentTab != MainTab.HOME) {
        BackHandler { onCurrentTabChange(MainTab.HOME) }
    }

    when (overlay) {
        OverlayScreen.NOTIFICATIONS -> {
            NotificationsScreen(
                viewModel = viewModel,
                onBack = { onOverlayChange(OverlayScreen.NONE) }
            )
            return
        }
        OverlayScreen.ADMIN_LOGIN -> {
            AuthScreen(
                language = language,
                onToggleLanguage = onToggleLanguage,
                onAuthSuccess = {
                    if (isAdmin) onOverlayChange(OverlayScreen.ADMIN_PANEL)
                },
                onBack = { onOverlayChange(OverlayScreen.NONE) },
                isSignedInNonAdmin = user != null && !isAdmin,
                signedInPhone = user?.phoneNumber.orEmpty(),
                onSignOutNonAdmin = { signOutAdmin() }
            )
            return
        }
        OverlayScreen.ADMIN_PANEL -> {
            AdminPanelScreen(
                viewModel = viewModel,
                onBack = { onOverlayChange(OverlayScreen.NONE) }
            )
            return
        }
        OverlayScreen.SETTINGS -> {
            SettingsScreen(
                viewModel = viewModel,
                language = language,
                onSelectLanguage = onSelectLanguage,
                onOpenAdminPanel = { onOverlayChange(OverlayScreen.ADMIN_PANEL) },
                onOpenAdminLogin = { onOverlayChange(OverlayScreen.ADMIN_LOGIN) },
                onSignOut = {
                    signOutAdmin()
                    onOverlayChange(OverlayScreen.NONE)
                },
                onBack = { onOverlayChange(OverlayScreen.NONE) }
            )
            return
        }
        OverlayScreen.CARD_RECEIPT_LOOKUP -> {
            CardReceiptLookupScreen(
                viewModel = viewModel,
                onBack = { onOverlayChange(OverlayScreen.NONE) }
            )
            return
        }
        OverlayScreen.NONE -> Unit
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onCurrentTabChange(tab) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = t(tab.bn, tab.en)
                            )
                        },
                        label = { Text(t(tab.bn, tab.en), maxLines = 1) },
                        modifier = Modifier.testTag(tab.tag)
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
            when (currentTab) {
                MainTab.HOME -> HomeScreen(
                    viewModel = viewModel,
                    language = language,
                    onToggleLanguage = onToggleLanguage,
                    onNavigateMember = { onCurrentTabChange(MainTab.MEMBER) },
                    onNavigateDonate = { onCurrentTabChange(MainTab.DONATE) },
                    onNavigateBlood = { onCurrentTabChange(MainTab.BLOOD) },
                    onNavigateCommunity = { subTab ->
                        onCommunityInitialTabChange(subTab)
                        onCurrentTabChange(MainTab.COMMUNITY)
                    },
                    onNavigateNotifications = { onOverlayChange(OverlayScreen.NOTIFICATIONS) },
                    onNavigateAdmin = { onOverlayChange(OverlayScreen.ADMIN_PANEL) },
                    onNavigateSettings = { onOverlayChange(OverlayScreen.SETTINGS) },
                    onNavigateLookup = { onOverlayChange(OverlayScreen.CARD_RECEIPT_LOOKUP) }
                )
                MainTab.MEMBER -> MemberScreen(viewModel = viewModel)
                MainTab.DONATE -> DonationScreen(viewModel = viewModel)
                MainTab.BLOOD -> BloodBankScreen(viewModel = viewModel)
                MainTab.COMMUNITY -> CommunityScreen(
                    viewModel = viewModel,
                    initialTab = communityInitialTab
                )
            }
        }
    }
}
