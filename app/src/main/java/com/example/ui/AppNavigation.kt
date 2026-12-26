package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.signOut
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.ChatListScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.DriverProfileSheet
import com.example.ui.screens.ExploreRidesScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublishRideScreen
import com.example.ui.screens.RideDetailScreen
import com.example.viewmodel.FiTriqViewModel
import com.example.viewmodel.UiState
import com.google.firebase.auth.FirebaseUser

object Routes {
    const val EXPLORE = "explore"
    const val PUBLISH = "publish"
    const val BOOKINGS = "bookings"
    const val CHAT = "chat"
    const val PROFILE = "profile"
    const val RIDE_DETAIL = "ride_detail/{rideId}"
    const val CHAT_ROOM = "chat_room/{conversationId}"

    fun rideDetail(rideId: String) = "ride_detail/$rideId"
    fun chatRoom(conversationId: String) = "chat_room/$conversationId"
}

private data class NavTab(
    val route: String,
    val labelFr: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTab(Routes.EXPLORE, "Trajets", "الرحلات", Icons.Rounded.DirectionsCar, Icons.Outlined.DirectionsCar, "nav_explore"),
    NavTab(Routes.PUBLISH, "Publier", "نشر", Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_publish"),
    NavTab(Routes.BOOKINGS, "Réserv.", "الحجوزات", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_bookings"),
    NavTab(Routes.CHAT, "Chat", "الرسائل", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    NavTab(Routes.PROFILE, "Profil", "حسابي", Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
)

@Composable
fun FiTriqAppScaffold(
    firebaseUser: FirebaseUser,
    viewModel: FiTriqViewModel,
    isArabic: Boolean,
    onToggleLanguage: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val publicProfileState by viewModel.publicProfileState.collectAsStateWithLifecycle()
    val privateProfileState by viewModel.privateProfileState.collectAsStateWithLifecycle()
    val actionLoading by viewModel.actionLoading.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val handleSignOut: () -> Unit = {
        signOut(credentialManager, scope, onSignedOut)
    }

    // Wait for profile check: if missing, enforce onboarding completion before entering app
    when (val state = publicProfileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(state.message, color = MaterialTheme.colorScheme.error)
            }
            return
        }
        is UiState.Success -> {
            if (state.data == null) {
                OnboardingProfileScreen(
                    firebaseUser = firebaseUser,
                    isArabic = isArabic,
                    isLoading = actionLoading,
                    onSave = { name, email, phone, role, govId, photo, brand, model, color, year, plate, ac ->
                        viewModel.saveInitialProfile(
                            name, email, phone, role, govId, photo, brand, model, color, year, plate, ac
                        )
                    },
                    onSignOut = handleSignOut
                )
                return
            }
        }
    }

    val publicProfile = (publicProfileState as UiState.Success).data
    val privateProfile = (privateProfileState as? UiState.Success)?.data

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomChrome = mainTabs.any { it.route == currentRoute }

    val ridesState by viewModel.filteredRidesState.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val myDriverRidesState by viewModel.myDriverRidesState.collectAsStateWithLifecycle()
    val passengerBookingsState by viewModel.passengerBookingsState.collectAsStateWithLifecycle()
    val driverBookingsState by viewModel.driverBookingsState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val totalUnread by viewModel.totalUnreadMessages.collectAsStateWithLifecycle()
    val myRatingsState by viewModel.myRatingsState.collectAsStateWithLifecycle()
    val selectedDriverId by viewModel.selectedDriverForSheet.collectAsStateWithLifecycle()
    val driverProfileCache by viewModel.driverProfileCache.collectAsStateWithLifecycle()
    val selectedDriverRatings by viewModel.selectedDriverRatings.collectAsStateWithLifecycle()

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showBottomChrome && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        unreadCount = if (tab.route == Routes.CHAT) totalUnread else 0
                                    )
                                },
                                label = { Text(if (isArabic) tab.labelAr else tab.labelFr, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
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
            ) {
                if (showBottomChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        unreadCount = if (tab.route == Routes.CHAT) totalUnread else 0
                                    )
                                },
                                label = { Text(if (isArabic) tab.labelAr else tab.labelFr, maxLines = 1) },
                                modifier = Modifier.testTag("${tab.testTag}_rail")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.EXPLORE,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.EXPLORE) {
                        ExploreRidesScreen(
                            ridesState = ridesState,
                            filters = filters,
                            isArabic = isArabic,
                            onSelectGovernorate = viewModel::selectGovernorateZone,
                            onUpdateFilters = viewModel::updateFilters,
                            onClearFilters = viewModel::clearFilters,
                            onRideClick = { ride -> navController.navigate(Routes.rideDetail(ride.id)) },
                            onDriverClick = viewModel::openDriverProfile,
                            onPublishClick = { navigateToTab(Routes.PUBLISH) }
                        )
                    }

                    composable(Routes.PUBLISH) {
                        PublishRideScreen(
                            userProfile = publicProfile,
                            isArabic = isArabic,
                            isLoading = actionLoading,
                            onPublish = { from, to, meeting, date, time, seats, price, vehicle, ac, smoke, luggage, notes ->
                                viewModel.publishRide(
                                    from, to, meeting, date, time, seats, price, vehicle, ac, smoke, luggage, notes
                                ) {
                                    navigateToTab(Routes.EXPLORE)
                                }
                            }
                        )
                    }

                    composable(Routes.BOOKINGS) {
                        BookingsScreen(
                            passengerBookingsState = passengerBookingsState,
                            driverBookingsState = driverBookingsState,
                            myDriverRidesState = myDriverRidesState,
                            isArabic = isArabic,
                            isLoading = actionLoading,
                            onAcceptBooking = { viewModel.respondToBooking(it, com.example.data.BookingStatus.ACCEPTED) },
                            onRejectBooking = { viewModel.respondToBooking(it, com.example.data.BookingStatus.REJECTED) },
                            onCompleteBooking = { viewModel.respondToBooking(it, com.example.data.BookingStatus.COMPLETED) },
                            onCancelBooking = viewModel::cancelBooking,
                            onOpenChatForBooking = { booking ->
                                viewModel.startOrOpenChat(
                                    rideId = booking.rideId,
                                    fromGovernorateId = booking.fromGovernorateId,
                                    toGovernorateId = booking.toGovernorateId,
                                    departureDate = booking.departureDate,
                                    driverId = booking.driverId,
                                    driverName = booking.driverName,
                                    passengerId = booking.passengerId,
                                    passengerName = booking.passengerName
                                ) { convId ->
                                    navController.navigate(Routes.chatRoom(convId))
                                }
                            },
                            onSubmitRating = { booking, p, s, c, com, comment, onDone ->
                                viewModel.submitRating(booking, p, s, c, com, comment, onDone)
                            },
                            onCompleteRide = viewModel::completeRide,
                            onCancelRide = viewModel::cancelRide
                        )
                    }

                    composable(Routes.CHAT) {
                        ChatListScreen(
                            conversationsState = conversationsState,
                            currentUserId = viewModel.currentUserId,
                            isArabic = isArabic,
                            onConversationClick = { conv ->
                                navController.navigate(Routes.chatRoom(conv.id))
                            }
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            publicProfile = publicProfile,
                            privateProfile = privateProfile,
                            myRatingsState = myRatingsState,
                            isArabic = isArabic,
                            onToggleLanguage = onToggleLanguage,
                            onUpdateProfile = viewModel::updateProfile,
                            onSignOut = handleSignOut
                        )
                    }

                    composable(
                        route = Routes.RIDE_DETAIL,
                        arguments = listOf(navArgument("rideId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val rideId = backStackEntry.arguments?.getString("rideId")
                        val allOpen = (ridesState as? UiState.Success)?.data.orEmpty()
                        val myRides = (myDriverRidesState as? UiState.Success)?.data.orEmpty()
                        val ride = remember(rideId, allOpen, myRides) {
                            allOpen.firstOrNull { it.id == rideId } ?: myRides.firstOrNull { it.id == rideId }
                        }
                        if (ride != null) {
                            RideDetailScreen(
                                ride = ride,
                                currentUserId = viewModel.currentUserId,
                                isArabic = isArabic,
                                isLoading = actionLoading,
                                onBack = { navController.popBackStack() },
                                onOpenDriverProfile = viewModel::openDriverProfile,
                                onBookRide = { seats, note ->
                                    viewModel.requestBooking(ride, seats, note) {
                                        navController.popBackStack()
                                        navigateToTab(Routes.BOOKINGS)
                                    }
                                },
                                onStartChat = {
                                    val me = publicProfile ?: return@RideDetailScreen
                                    viewModel.startOrOpenChat(
                                        rideId = ride.id,
                                        fromGovernorateId = ride.fromGovernorateId,
                                        toGovernorateId = ride.toGovernorateId,
                                        departureDate = ride.departureDate,
                                        driverId = ride.driverId,
                                        driverName = ride.driverName,
                                        passengerId = me.userId,
                                        passengerName = me.fullName
                                    ) { convId ->
                                        navController.navigate(Routes.chatRoom(convId))
                                    }
                                },
                                onCompleteRide = {
                                    viewModel.completeRide(ride.id)
                                    navController.popBackStack()
                                },
                                onCancelRide = {
                                    viewModel.cancelRide(ride.id)
                                    navController.popBackStack()
                                }
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    composable(
                        route = Routes.CHAT_ROOM,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val convId = backStackEntry.arguments?.getString("conversationId").orEmpty()
                        val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
                        val conversation = remember(convId, conversations) {
                            conversations.firstOrNull { it.id == convId }
                        }
                        if (conversation != null) {
                            val messagesFlow = remember(convId) { viewModel.observeMessages(convId) }
                            val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
                            ChatRoomScreen(
                                conversation = conversation,
                                messagesState = messagesState,
                                currentUserId = viewModel.currentUserId,
                                isArabic = isArabic,
                                onBack = { navController.popBackStack() },
                                onSendMessage = { text -> viewModel.sendMessage(conversation, text) },
                                onMarkRead = { viewModel.markConversationRead(conversation) }
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedDriverId != null) {
        DriverProfileSheet(
            driverProfile = driverProfileCache,
            ratingsState = selectedDriverRatings,
            isArabic = isArabic,
            onDismiss = viewModel::closeDriverProfile
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: NavTab,
    selected: Boolean,
    unreadCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (unreadCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(unreadCount.coerceAtMost(99).toString()) }
            }
        ) {
            Icon(icon, contentDescription = tab.labelFr)
        }
    } else {
        Icon(icon, contentDescription = tab.labelFr)
    }
}
