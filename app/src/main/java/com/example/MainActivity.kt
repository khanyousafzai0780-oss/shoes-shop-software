package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.Property
import com.example.data.model.StaffRole
import com.example.data.repository.MehmaanRepository
import com.example.data.repository.VoiceAiRepository
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OperationsAndReportsScreen
import com.example.ui.screens.PrintPreviewDialog
import com.example.ui.screens.RestaurantPosAndKitchenScreen
import com.example.ui.screens.RoomsAndBookingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffRoleSwitcherDialog
import com.example.ui.screens.VoiceAssistantSheet
import com.example.ui.screens.MehmaanTopBar
import com.example.ui.theme.MehmaanTheme
import com.example.ui.viewmodel.MehmaanViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.PrintDocumentType
import com.example.util.attemptAutoSignIn
import com.example.util.authStateFlow
import com.example.util.configureAppCheck
import com.example.util.signOut
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check before any Firebase service calls or setContent
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            MehmaanAppRoot()
        }
    }
}

private data class NavDest(
    val route: String,
    val labelKey: String,
    val icon: ImageVector
)

private val allDestinations = listOf(
    NavDest("dashboard", "nav_dashboard", Icons.Default.Home),
    NavDest("rooms", "nav_rooms", Icons.Default.Bed),
    NavDest("pos", "nav_pos", Icons.Default.Restaurant),
    NavDest("ops", "nav_ops", Icons.Default.Analytics),
    NavDest("settings", "nav_settings", Icons.Default.Settings)
)

@Composable
private fun MehmaanAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var preAuthLanguage by rememberSaveable { mutableStateOf(AppLanguage.ENGLISH) }
    val preAuthStrings = remember(preAuthLanguage) { AppStrings.load(context, preAuthLanguage) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        MehmaanTheme(
            language = preAuthLanguage,
            strings = preAuthStrings,
            useUrduDigits = false
        ) {
            AuthScreen(
                language = preAuthLanguage,
                onToggleLanguage = {
                    preAuthLanguage = if (preAuthLanguage == AppLanguage.ENGLISH) {
                        AppLanguage.URDU
                    } else {
                        AppLanguage.ENGLISH
                    }
                },
                onAuthSuccess = {}
            )
        }
    } else {
        key(user.uid) {
            MainWorkspace(
                currentUserId = user.uid,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun MainWorkspace(
    currentUserId: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val vm: MehmaanViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MehmaanViewModel(MehmaanRepository(db), VoiceAiRepository(), currentUserId)
            }
        }
    )

    val language by vm.language.collectAsStateWithLifecycle()
    val useUrduDigits by vm.useUrduDigits.collectAsStateWithLifecycle()
    val strings = remember(language) { AppStrings.load(context, language) }

    val propertiesState by vm.propertiesState.collectAsStateWithLifecycle()
    val roomsState by vm.roomsState.collectAsStateWithLifecycle()
    val guestsState by vm.guestsState.collectAsStateWithLifecycle()
    val bookingsState by vm.bookingsState.collectAsStateWithLifecycle()
    val menuState by vm.menuState.collectAsStateWithLifecycle()
    val ordersState by vm.ordersState.collectAsStateWithLifecycle()
    val inventoryState by vm.inventoryState.collectAsStateWithLifecycle()
    val expensesState by vm.expensesState.collectAsStateWithLifecycle()
    val staffState by vm.staffState.collectAsStateWithLifecycle()
    val logsState by vm.activityLogsState.collectAsStateWithLifecycle()

    val selectedPropertyId by vm.selectedPropertyId.collectAsStateWithLifecycle()
    val activeStaff by vm.activeStaff.collectAsStateWithLifecycle()
    val cartItems by vm.cartItems.collectAsStateWithLifecycle()
    val printPreviewDoc by vm.printPreviewDoc.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
    val voiceState by vm.voiceState.collectAsStateWithLifecycle()
    val showVoiceSheet by vm.showVoiceSheet.collectAsStateWithLifecycle()
    val openNewBookingDialog by vm.openNewBookingDialog.collectAsStateWithLifecycle()

    MehmaanTheme(
        language = language,
        strings = strings,
        useUrduDigits = useUrduDigits
    ) {
        val currentStrings = LocalAppStrings.current
        when (val propState = propertiesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(propState.message, style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = onSignOut) {
                            Text(currentStrings["sign_out"])
                        }
                    }
                }
            }

            is UiState.Success -> {
                val properties = propState.data
                LaunchedEffect(properties) {
                    properties.firstOrNull()?.let { vm.syncPrefsFromProperty(it) }
                }

                val activeProp = remember(properties, selectedPropertyId) {
                    properties.firstOrNull { it.id == selectedPropertyId }
                        ?: properties.firstOrNull()
                        ?: Property(userId = currentUserId)
                }

                if (properties.isEmpty() || !activeProp.onboardingCompleted) {
                    OnboardingScreen(
                        currentUserId = currentUserId,
                        language = language,
                        onToggleLanguage = { vm.toggleLanguage() },
                        onFinishSetup = { prop -> vm.completeOnboardingWithDemo(prop) }
                    )
                } else {
                    val propId = activeProp.id
                    val rooms = remember(roomsState, propId) {
                        (roomsState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }
                    val guests = remember(guestsState, propId) {
                        (guestsState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }
                    val bookings = remember(bookingsState, propId) {
                        (bookingsState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }
                    val menuItems = remember(menuState, propId) {
                        (menuState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }
                    val orders = remember(ordersState, propId) {
                        (ordersState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }
                    val inventory = remember(inventoryState, propId) {
                        (inventoryState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }
                    val expenses = remember(expensesState, propId) {
                        (expensesState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }
                    val staffList = remember(staffState, propId) {
                        (staffState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }
                    val logs = remember(logsState, propId) {
                        (logsState as? UiState.Success)?.data.orEmpty().filter { it.propertyId == propId }
                    }

                    val activeRole = StaffRole.safeValueOf(activeStaff.role)
                    val allowedDestinations = remember(activeRole) {
                        allDestinations.filter { dest ->
                            when (dest.route) {
                                "dashboard" -> activeRole.canAccessDashboard()
                                "rooms" -> activeRole.canManageRooms() || activeRole.canManageBookings()
                                "pos" -> activeRole.canTakeOrders() || activeRole.canViewKitchen() || activeRole.canManageMenu()
                                "ops" -> activeRole.canManageOperations() || activeRole.canManageStaff()
                                "settings" -> activeRole.canEditSettings()
                                else -> true
                            }
                        }.ifEmpty { listOf(allDestinations.first()) }
                    }

                    var currentRoute by rememberSaveable { mutableStateOf(allowedDestinations.first().route) }
                    LaunchedEffect(allowedDestinations) {
                        if (allowedDestinations.none { it.route == currentRoute }) {
                            currentRoute = allowedDestinations.first().route
                        }
                    }

                    val startRoute = allowedDestinations.first().route
                    BackHandler(enabled = currentRoute != startRoute) {
                        currentRoute = startRoute
                    }

                    var showRoleSwitcher by remember { mutableStateOf(false) }
                    val snackbarHostState = remember { SnackbarHostState() }
                    LaunchedEffect(snackbarMessage) {
                        val msg = snackbarMessage
                        if (!msg.isNullOrBlank()) {
                            snackbarHostState.showSnackbar(msg)
                            vm.clearSnackbar()
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 640.dp

                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            topBar = {
                                MehmaanTopBar(
                                    property = activeProp,
                                    activeStaff = activeStaff,
                                    language = language,
                                    onToggleLanguage = { vm.toggleLanguage() },
                                    onOpenRoleSwitcher = { showRoleSwitcher = true },
                                    onOpenVoice = { vm.setShowVoiceSheet(true) }
                                )
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        modifier = Modifier.navigationBarsPadding()
                                    ) {
                                        allowedDestinations.forEach { dest ->
                                            NavigationBarItem(
                                                selected = currentRoute == dest.route,
                                                onClick = { currentRoute = dest.route },
                                                icon = {
                                                    Icon(
                                                        imageVector = dest.icon,
                                                        contentDescription = currentStrings[dest.labelKey]
                                                    )
                                                },
                                                label = { Text(currentStrings[dest.labelKey], maxLines = 1) },
                                                modifier = Modifier.testTag("nav_${dest.route}")
                                            )
                                        }
                                    }
                                }
                            },
                            floatingActionButton = {
                                FloatingActionButton(
                                    onClick = { vm.setShowVoiceSheet(true) },
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.testTag("voice_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = currentStrings["voice_assistant_title"]
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Spacer(Modifier.height(8.dp))
                                        allowedDestinations.forEach { dest ->
                                            NavigationRailItem(
                                                selected = currentRoute == dest.route,
                                                onClick = { currentRoute = dest.route },
                                                icon = {
                                                    Icon(
                                                        imageVector = dest.icon,
                                                        contentDescription = currentStrings[dest.labelKey]
                                                    )
                                                },
                                                label = { Text(currentStrings[dest.labelKey], maxLines = 1) },
                                                modifier = Modifier.testTag("rail_${dest.route}")
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    when (currentRoute) {
                                        "dashboard" -> DashboardScreen(
                                            property = activeProp,
                                            rooms = rooms,
                                            bookings = bookings,
                                            orders = orders,
                                            expenses = expenses,
                                            inventory = inventory,
                                            menuItems = menuItems,
                                            logs = logs,
                                            language = language,
                                            onQuickNewBooking = {
                                                vm.setOpenNewBookingDialog(true)
                                                currentRoute = "rooms"
                                            },
                                            onQuickTakeOrder = { currentRoute = "pos" },
                                            onQuickAddExpense = { currentRoute = "ops" },
                                            onPrintMenu = {
                                                vm.openPrintPreview(
                                                    PrintDocumentType.MenuPriceList(menuItems, activeProp.invoiceLangMode)
                                                )
                                            }
                                        )

                                        "rooms" -> RoomsAndBookingsScreen(
                                            property = activeProp,
                                            rooms = rooms,
                                            bookings = bookings,
                                            guests = guests,
                                            language = language,
                                            externalOpenNewBooking = openNewBookingDialog,
                                            onClearExternalNewBooking = { vm.setOpenNewBookingDialog(false) },
                                            onSaveRoom = { vm.saveRoom(it) },
                                            onUpdateRoomStatus = { id, num, st -> vm.updateRoomStatus(id, num, st) },
                                            onCreateBooking = { bk, err, ok -> vm.createBookingChecked(bk, err, ok) },
                                            onCheckIn = { vm.checkInBooking(it) },
                                            onCheckOut = { vm.checkOutBooking(it) },
                                            onExtendStay = { vm.extendBookingOneNight(it) },
                                            onChangeRoom = { bk, rm, err -> vm.changeBookingRoom(bk, rm, err) },
                                            onCancelBooking = { vm.cancelBooking(it) },
                                            onRecordBookingBilling = { bk, extra, disc, paid, method, ref ->
                                                vm.updateBookingBilling(bk, extra, disc, paid, method, ref)
                                            },
                                            onAttachGuestPhoto = { g, uri -> vm.attachGuestIdPhoto(g, uri) },
                                            onOpenPrintPreview = { vm.openPrintPreview(it) }
                                        )

                                        "pos" -> RestaurantPosAndKitchenScreen(
                                            property = activeProp,
                                            menuItems = menuItems,
                                            orders = orders,
                                            bookings = bookings,
                                            cartItems = cartItems,
                                            activeRole = activeRole,
                                            language = language,
                                            onAddToCart = { item, isHalf -> vm.addToCart(item, isHalf) },
                                            onDecrementCart = { vm.decrementCartItem(it) },
                                            onClearCart = { vm.clearCart() },
                                            onSubmitOrder = { ot, tbl, bk, disc, notes, onCreated ->
                                                vm.submitPosOrder(ot, tbl, bk, disc, notes, onCreated)
                                            },
                                            onUpdateOrderStatus = { ord, st -> vm.updateOrderStatus(ord, st) },
                                            onSettleOrder = { ord, method, ref -> vm.settleOrder(ord, method, ref) },
                                            onSaveMenuItem = { vm.saveMenuItem(it) },
                                            onToggleMenuAvailability = { vm.toggleMenuAvailability(it) },
                                            onOpenPrintPreview = { vm.openPrintPreview(it) }
                                        )

                                        "ops" -> OperationsAndReportsScreen(
                                            property = activeProp,
                                            rooms = rooms,
                                            bookings = bookings,
                                            orders = orders,
                                            inventory = inventory,
                                            expenses = expenses,
                                            staff = staffList,
                                            language = language,
                                            onSaveInventory = { vm.saveInventoryItem(it) },
                                            onSaveExpense = { vm.saveExpense(it) },
                                            onSaveStaff = { vm.saveStaffMember(it) },
                                            onToggleAttendance = { vm.toggleAttendance(it) },
                                            onOpenPrintPreview = { vm.openPrintPreview(it) }
                                        )

                                        "settings" -> SettingsScreen(
                                            property = activeProp,
                                            allProperties = properties,
                                            rooms = rooms,
                                            bookings = bookings,
                                            orders = orders,
                                            expenses = expenses,
                                            inventory = inventory,
                                            onSelectProperty = { vm.selectProperty(it) },
                                            onSaveProperty = { vm.savePropertySettings(it) },
                                            onCreateBranch = { vm.savePropertySettings(it) },
                                            onToggleUrduDigits = { vm.setUrduDigits(it) },
                                            onSignOut = onSignOut
                                        )
                                    }
                                }
                            }
                        }

                        if (showRoleSwitcher) {
                            StaffRoleSwitcherDialog(
                                staffList = staffList,
                                activeStaff = activeStaff,
                                onDismiss = { showRoleSwitcher = false },
                                onSelectStaff = { vm.switchStaffProfile(it) }
                            )
                        }

                        printPreviewDoc?.let { doc ->
                            PrintPreviewDialog(
                                docType = doc,
                                property = activeProp,
                                onDismiss = { vm.closePrintPreview() }
                            )
                        }

                        if (showVoiceSheet) {
                            VoiceAssistantSheet(
                                voiceState = voiceState,
                                appLanguage = language,
                                onDismiss = { vm.setShowVoiceSheet(false) },
                                onSetListening = { vm.setVoiceListening(it) },
                                onSetError = { vm.setVoiceError(it) },
                                onToggleTts = { vm.toggleTts() },
                                onSubmitUtterance = { text, speak -> vm.submitVoiceUtterance(text, speak) },
                                onConfirmAction = { decision ->
                                    vm.executeConfirmedVoiceAction(decision) { route ->
                                        if (allowedDestinations.any { it.route == route }) {
                                            currentRoute = route
                                        }
                                    }
                                },
                                onCancelAction = { vm.dismissPendingVoiceAction() }
                            )
                        }
                    }
                }
            }
        }
    }
}
