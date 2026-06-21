package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.AppScreen
import com.example.ui.CueBiteViewModel
import com.example.ui.NotificationMessage
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var isDarkMode by rememberSaveable { mutableStateOf(true) }

            // Billiard Emerald Green Theme Colors
            val cueBiteColorScheme = if (isDarkMode) {
                darkColorScheme(
                    primary = Color(0xFF00E676), // Neon Mint Green laken
                    onPrimary = Color(0xFF001b07),
                    secondary = Color(0xFFFFD600), // Ball Yellow
                    onSecondary = Color(0xFF261c00),
                    tertiary = Color(0xFF00B0FF), // Cue Blue
                    background = Color(0xFF0B140E), // Luxurious Dark Forest
                    surface = Color(0xFF142419), // Ash Forest felt card
                    onBackground = Color(0xFFE3F2FD),
                    onSurface = Color(0xFFE8F5E9)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF00C853), // Deep Lush Emerald Felt
                    onPrimary = Color.White,
                    secondary = Color(0xFFFFC400), // Solid Amber Ball
                    onSecondary = Color(0xFF3E2723),
                    tertiary = Color(0xFF0288D1),
                    background = Color(0xFFF1F8E9), // Cream felt background
                    surface = Color.White,
                    onBackground = Color(0xFF1B5E20),
                    onSurface = Color(0xFF2E7D32)
                )
            }

            MaterialTheme(
                colorScheme = cueBiteColorScheme
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: CueBiteViewModel = viewModel()
                    CueBiteAppContent(
                        viewModel = viewModel,
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = { isDarkMode = !isDarkMode }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun CueBiteAppContent(
    viewModel: CueBiteViewModel,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val userEmail by viewModel.userEmail.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val hasNewNotificationBadge by viewModel.newNotificationBadge.collectAsState()

    var showAccountChooser by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }

    // Floating Push Notification overlay animation
    var latestToast by remember { mutableStateOf<NotificationMessage?>(null) }
    LaunchedEffect(notifications) {
        if (notifications.isNotEmpty()) {
            latestToast = notifications.first()
            delay(5000)
            latestToast = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (currentScreen) {
            is AppScreen.Welcome -> {
                WelcomeScreen(
                    onSignInClick = { showAccountChooser = true },
                    isDarkMode = isDarkMode
                )
            }
            else -> {
                Scaffold(
                    topBar = {
                        CueBiteTopBar(
                            title = when (currentScreen) {
                                AppScreen.Home -> "CueBite Arena"
                                AppScreen.BookTable -> "Booking Meja Biliar"
                                AppScreen.FoodMenu -> "Menu Kuliner Arena"
                                AppScreen.History -> "Riwayat Booking"
                                AppScreen.SupportChat -> "Dukungan AI 24/7"
                                AppScreen.AdminDashboard -> "Dashboard Admin"
                                AppScreen.Leaderboard -> "Peringkat Setia"
                                else -> "CueBite"
                            },
                            userProfile = userProfile,
                            hasNewNotification = hasNewNotificationBadge,
                            onNotificationClick = {
                                viewModel.clearNotificationBadge()
                                showNotificationDialog = true
                            },
                            onSignOutClick = { viewModel.signOut() },
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = onToggleDarkMode,
                            onNavigateToAdmin = { viewModel.navigateTo(AppScreen.AdminDashboard) }
                        )
                    },
                    bottomBar = {
                        CueBiteBottomBar(
                            currentScreen = currentScreen,
                            userEmail = userEmail,
                            onSelection = { nextScreen ->
                                viewModel.navigateTo(nextScreen)
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(220)) with fadeOut(animationSpec = tween(220))
                            }
                        ) { screen ->
                            when (screen) {
                                AppScreen.Home -> HomeScreen(viewModel)
                                AppScreen.BookTable -> BookTableScreen(viewModel)
                                AppScreen.FoodMenu -> FoodMenuScreen(viewModel)
                                AppScreen.SupportChat -> SupportChatScreen(viewModel)
                                AppScreen.Leaderboard -> LeaderboardScreen(viewModel)
                                AppScreen.History -> HistoryScreen(viewModel)
                                AppScreen.AdminDashboard -> AdminDashboardScreen(viewModel)
                                else -> Box(modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }

        // Active Notification Toast Alert overlay
        latestToast?.let { toast ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp, start = 16.dp, end = 16.dp)
                    .testTag("push_notification_toast")
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = when (toast.type) {
                            "promo" -> Color(0xFFFFD600) // Gold
                            "transaction" -> Color(0xFF00C853) // Emerald Green
                            else -> MaterialTheme.colorScheme.primary
                        },
                        contentColor = Color.Black
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (toast.type) {
                                "promo" -> Icons.Default.Star
                                "transaction" -> Icons.Default.Check
                                "system" -> Icons.Default.Info
                                else -> Icons.Default.Notifications
                            },
                            contentDescription = "Alert Icon",
                            modifier = Modifier.size(32.dp),
                            tint = Color.Black
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = toast.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.Black
                            )
                            Text(
                                text = toast.body,
                                fontSize = 13.sp,
                                color = Color.DarkGray
                            )
                        }
                        IconButton(onClick = { latestToast = null }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.Black
                            )
                        }
                    }
                }
            }
        }

        // Google Sign-In Mock Account Chooser Dialog
        if (showAccountChooser) {
            Dialog(onDismissRequest = { showAccountChooser = false }) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("google_auth_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Google G Icon visual
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                fontWeight = FontWeight.Black,
                                fontSize = 28.sp,
                                color = Color(0xFF4285F4)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Masuk via Google Firebase",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Gunakan Google Sign-In simulasi Firebase Auth agar terhubung dengan aman.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                        )

                        // Option 1: User metadata
                        AccountChooserItem(
                            email = "ariagussupriyadi1928@gmail.com",
                            name = "Ari Agus Supriyadi",
                            pillText = "Gold Member",
                            onClick = {
                                viewModel.signInUser("ariagussupriyadi1928@gmail.com", "Ari Agus Supriyadi")
                                showAccountChooser = false
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Option 2: Simulated Guest
                        AccountChooserItem(
                            email = "guest.player@gmail.com",
                            name = "Ronaldo Biliar",
                            pillText = "Bronze Member",
                            onClick = {
                                viewModel.signInUser("guest.player@gmail.com", "Ronaldo Biliar")
                                showAccountChooser = false
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Option 3: Admin Account
                        AccountChooserItem(
                            email = "admin@cuebite.com",
                            name = "Owner CueBite",
                            pillText = "ADMIN DASHBOARD",
                            onClick = {
                                viewModel.signInUser("admin@cuebite.com", "Owner CueBite")
                                showAccountChooser = false
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        TextButton(onClick = { showAccountChooser = false }) {
                            Text("Batal")
                        }
                    }
                }
            }
        }

        // Notification List History Drawer/Dialog
        if (showNotificationDialog) {
            Dialog(onDismissRequest = { showNotificationDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(480.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pemberitahuan & Promo 🔔",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            IconButton(onClick = { showNotificationDialog = false }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 8.dp))

                        if (notifications.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "Empty",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Belum ada notifikasi baru", color = Color.Gray, fontSize = 14.sp)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(notifications) { item ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = when (item.type) {
                                                "promo" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                "transaction" -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when (item.type) {
                                                                "promo" -> Color(0xFFFFD600)
                                                                "transaction" -> Color(0xFF00C853)
                                                                else -> Color.Gray
                                                            }
                                                        )
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = item.title,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(text = item.body, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.clearNotifications() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Bersihkan Semua")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountChooserItem(
    email: String,
    name: String,
    pillText: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("account_item_$email"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(text = email, fontSize = 12.sp, color = Color.Gray)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(text = pillText, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// ==========================================
// CUSTOM VISUAL COMPONENTS
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CueBiteTopBar(
    title: String,
    userProfile: UserProfile?,
    hasNewNotification: Boolean,
    onNotificationClick: () -> Unit,
    onSignOutClick: () -> Unit,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onNavigateToAdmin: () -> Unit
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                userProfile?.let {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = "Halo, ${it.displayName} ",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when (it.rank) {
                                        "Platinum" -> Color(0xFFE5E4E2)
                                        "Gold" -> Color(0xFFFFD600)
                                        "Silver" -> Color(0xFFC0C0C0)
                                        else -> Color(0xFFCD7F32) // Bronze
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = it.rank,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (it.rank == "Gold" || it.rank == "Bronze") Color.Black else Color.DarkGray
                            )
                        }
                    }
                }
            }
        },
        actions = {
            IconButton(onClick = onToggleDarkMode) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Default.Refresh else Icons.Default.Lock,
                    contentDescription = "Theme Switcher",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Box {
                IconButton(onClick = onNotificationClick) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications"
                    )
                }
                if (hasNewNotification) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.Red)
                            .align(Alignment.TopEnd)
                            .offset(x = (-4).dp, y = 4.dp)
                    )
                }
            }

            IconButton(onClick = onSignOutClick) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Sign Out",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Composable
fun CueBiteBottomBar(
    currentScreen: AppScreen,
    userEmail: String?,
    onSelection: (AppScreen) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        val isAdmin = userEmail == "admin@cuebite.com"

        if (isAdmin) {
            NavigationBarItem(
                selected = currentScreen is AppScreen.AdminDashboard,
                onClick = { onSelection(AppScreen.AdminDashboard) },
                icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Traffic") },
                label = { Text("Dashboard", fontSize = 11.sp) }
            )
            NavigationBarItem(
                selected = currentScreen is AppScreen.Leaderboard,
                onClick = { onSelection(AppScreen.Leaderboard) },
                icon = { Icon(imageVector = Icons.Default.Star, contentDescription = "Leaderboard") },
                label = { Text("Peringkat", fontSize = 11.sp) }
            )
        } else {
            NavigationBarItem(
                selected = currentScreen is AppScreen.Home,
                onClick = { onSelection(AppScreen.Home) },
                icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Home") },
                label = { Text("Beranda", fontSize = 11.sp) }
            )
            NavigationBarItem(
                selected = currentScreen is AppScreen.BookTable,
                onClick = { onSelection(AppScreen.BookTable) },
                icon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Billiard") },
                label = { Text("Reservasi", fontSize = 11.sp) }
            )
            NavigationBarItem(
                selected = currentScreen is AppScreen.FoodMenu,
                onClick = { onSelection(AppScreen.FoodMenu) },
                icon = { Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = "Food") },
                label = { Text("Kuliner", fontSize = 11.sp) }
            )
            NavigationBarItem(
                selected = currentScreen is AppScreen.SupportChat,
                onClick = { onSelection(AppScreen.SupportChat) },
                icon = { Icon(imageVector = Icons.Default.Edit, contentDescription = "Chat Support") },
                label = { Text("Chat AI", fontSize = 11.sp) }
            )
            NavigationBarItem(
                selected = currentScreen is AppScreen.History,
                onClick = { onSelection(AppScreen.History) },
                icon = { Icon(imageVector = Icons.Default.List, contentDescription = "History") },
                label = { Text("Riwayat", fontSize = 11.sp) }
            )
        }
    }
}

// ==========================================
// SCREEN: WELCOME (Google OAuth integration)
// ==========================================

@Composable
fun WelcomeScreen(
    onSignInClick: () -> Unit,
    isDarkMode: Boolean
) {
    val gradientBrush = Brush.verticalGradient(
        colors = if (isDarkMode) {
            listOf(Color(0xFF031E0C), Color(0xFF0B140E))
        } else {
            listOf(Color(0xFFA5D6A7), Color(0xFFF1F8E9))
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBrush)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Aesthetic Billiard Vector Draw
        Spacer(modifier = Modifier.height(30.dp))
        BilliardLogoCanvas()
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "CUEBITE",
            fontSize = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isDarkMode) Color(0xFF00E676) else Color(0xFF1B5E20),
            letterSpacing = 4.sp
        )

        Text(
            text = "E-Booking & Restaurant Lounge",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Layanan Booking Biliar Tersertifikasi",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Pesan meja premium impian Anda secara real-time, order kudapan, kumpulkan poin loyalitas, dan hubungi bot bantuan 24 jam gratis.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onSignInClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkMode) Color(0xFF00E676) else Color(0xFF1B5E20),
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "G",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color.Black,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Text(
                            text = "Masuk Dengan Google",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BilliardLogoCanvas() {
    Canvas(modifier = Modifier.size(160.dp)) {
        // Draw wood outer cue rack
        drawCircle(
            color = Color(0xFF3E2723),
            radius = size.minDimension / 2.1f
        )
        // Draw green carpet pool cloth
        drawCircle(
            color = Color(0xFF2E7D32),
            radius = size.minDimension / 2.3f
        )
        // Draw billiard cue stick crossed lines
        val strokeWidth = 10f
        drawLine(
            color = Color(0xFFD7CCC8),
            start = androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.85f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.15f),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = Color(0xFFD7CCC8),
            start = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.85f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.15f),
            strokeWidth = strokeWidth
        )

        // Draw 8 Ball in the center
        drawCircle(
            color = Color.Black,
            radius = size.minDimension * 0.18f,
            center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
        )
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.09f,
            center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
        )
    }
}

// ==========================================
// SCREEN: CLIENT HOME (Dashboard)
// ==========================================

@Composable
fun HomeScreen(viewModel: CueBiteViewModel) {
    val billboardState = viewModel.billiardTables.collectAsState()
    val bookings = viewModel.myBookings.collectAsState()
    val profile = viewModel.userProfile.collectAsState()

    val totalOccupied = billboardState.value.count { it.status == "Occupied" || it.status == "Reserved" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome card with membership promotion points
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Poin Setia Anda",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "${profile.value?.points ?: 0} PTS 💎",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = profile.value?.rank?.uppercase() ?: "BRONZE",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Mainkan biliar dan order makanan untuk klaim lebih banyak poin! Dapatkan keuntungan diskon hingga 15% untuk keanggotaan Gold & Platinum.",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Action Quick Links
        item {
            Text(text = "Rekomendasi Hiburan", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.navigateTo(AppScreen.BookTable) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Sewa Meja", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${billboardState.value.size - totalOccupied} Tersedia", fontSize = 11.sp, color = Color.Gray)
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.navigateTo(AppScreen.FoodMenu) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "Food",
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Kuliner Cafe", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Pesan Cepat", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        }

        // Active notification promotion banner slides
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E281F))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Voucher",
                        modifier = Modifier.size(40.dp),
                        tint = Color(0xFFFFD600)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Promo Spesial Minggu Ini 🎉",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Paket Weekend Hemat: Main biliar 3 jam + Platter Fries + Iced Lemon Tea diskon 15%! Kode: WEEKENDJOY",
                            fontSize = 11.sp,
                            color = Color.LightGray,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // Recent Bookings Overview summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Jadwal Reservasi Terdekat", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                TextButton(onClick = { viewModel.navigateTo(AppScreen.History) }) {
                    Text("Semua")
                }
            }
        }

        if (bookings.value.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Empty",
                                tint = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Anda belum memiliki jadwal reservasi", fontSize = 13.sp, color = Color.Gray)
                        }
                    }
                }
            }
        } else {
            items(bookings.value.take(2)) { booking ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = booking.tableName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Jam: ${booking.startTimeText} (${booking.durationHours} Jam)", fontSize = 12.sp, color = Color.Gray)
                            Text(text = "Tanggal: ${booking.dateText}", fontSize = 11.sp, color = Color.Gray)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Rp ${String.format("%,.0f", booking.totalPrice)}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFE8F5E9))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(text = "Scheduled", color = Color(0xFF2E7D32), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN: BILLIARD TABLE RESERVATIONS
// ==========================================

@Composable
fun BookTableScreen(viewModel: CueBiteViewModel) {
    val tables by viewModel.billiardTables.collectAsState()
    val isLoading by viewModel.bookingLoading.collectAsState()
    val bookingSuccess by viewModel.bookingSuccess.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()

    var selectedTableForBooking by remember { mutableStateOf<BilliardTable?>(null) }

    // Table Selection Parameters State variables
    var bookingStartTime by remember { mutableStateOf("14:00") }
    var bookingDurationHours by remember { mutableStateOf(2) }
    var selectedWalletPayment by remember { mutableStateOf("GoPay") }
    var safetyCodeInput by remember { mutableStateOf("") }
    var invalidCodeError by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(modifier = Modifier.padding(12.dp)) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = "Tip", tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tips Anggota: Tingkat keanggotaan Anda saat ini mendapat diskon biliar ${
                            when (userProfile?.rank) {
                                "Silver" -> "5%"
                                "Gold" -> "10%"
                                "Platinum" -> "15%"
                                else -> "0%"
                            }
                        } tambahan & multiplier points!",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        items(tables) { table ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("table_card_${table.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = table.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(text = "${table.description}", fontSize = 12.sp, color = Color.Gray)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when (table.status) {
                                        "Available" -> Color(0xFFE8F5E9)
                                        "Occupied" -> Color(0xFFFFEBEE)
                                        else -> Color(0xFFFFF3E0)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = when (table.status) {
                                    "Available" -> "TERSEDIA"
                                    "Occupied" -> "SEDANG MAIN"
                                    else -> "RESERVED"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = when (table.status) {
                                        "Available" -> Color(0xFF2E7D32)
                                        "Occupied" -> Color(0xFFC62828)
                                        else -> Color(0xFFEF6C00)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Sewa Per Jam", fontSize = 12.sp, color = Color.Gray)
                            Text(
                                text = "Rp ${String.format("%,.0f", table.hourlyRate)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Button(
                            onClick = { selectedTableForBooking = table },
                            shape = RoundedCornerShape(8.dp),
                            enabled = table.status == "Available",
                            modifier = Modifier.testTag("book_button_${table.id}")
                        ) {
                            Text("Sewa Meja")
                        }
                    }
                }
            }
        }
    }

    // Interactive Booking and Simulated E-wallet Handshake Dialog
    selectedTableForBooking?.let { table ->
        Dialog(onDismissRequest = { selectedTableForBooking = null }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .verticalScroll(rememberScrollState()),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Reservasi Meja",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = table.name,
                        fontSize = 14.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))

                    // Input 1: Start Time Text Box Selection
                    Text(text = "Pilih Jam Mulai", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("10:00", "14:00", "18:00", "20:00").forEach { time ->
                            FilterChip(
                                selected = bookingStartTime == time,
                                onClick = { bookingStartTime = time },
                                label = { Text(time) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Input 2: Duration hours selector
                    Text(text = "Pilih Durasi Main", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 2, 3, 4).forEach { hr ->
                            FilterChip(
                                selected = bookingDurationHours == hr,
                                onClick = { bookingDurationHours = hr },
                                label = { Text("$hr Jam") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Input 3: Indonesia popular e-wallets
                    Text(text = "Pilih Gerbang E-Wallet", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("GoPay", "OVO", "DANA", "ShopeePay").forEach { eWallet ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selectedWalletPayment == eWallet) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                    )
                                    .clickable { selectedWalletPayment = eWallet }
                                    .padding(12.dp, 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedWalletPayment == eWallet,
                                    onClick = { selectedWalletPayment = eWallet }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = eWallet,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    // Calculations
                    val rawCost = table.hourlyRate * bookingDurationHours
                    val discMultiplier = when (userProfile?.rank) {
                        "Silver" -> 0.05
                        "Gold" -> 0.10
                        "Platinum" -> 0.15
                        else -> 0.00
                    }
                    val discount = rawCost * discMultiplier
                    val totalPayable = rawCost - discount

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Biaya Meja ($bookingDurationHours Jam):", fontSize = 13.sp, color = Color.Gray)
                        Text(text = "Rp ${String.format("%,.0f", rawCost)}", fontSize = 13.sp)
                    }
                    if (discount > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Loyal Diskon (${userProfile?.rank}):", fontSize = 13.sp, color = Color(0xFFC62828))
                            Text(text = "- Rp ${String.format("%,.0f", discount)}", fontSize = 13.sp, color = Color(0xFFC62828))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Poin Didapat:", fontSize = 13.sp, color = Color.Gray)
                        Text(text = "+${(totalPayable / 1000).toInt()} Poin 💎", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Total Bayar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = "Rp ${String.format("%,.0f", totalPayable)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // End-to-end security wallet pin input simulation
                    Text(
                        text = "Enkripsi Keamanan End-to-End virtual:",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    OutlinedTextField(
                        value = safetyCodeInput,
                        onValueChange = {
                            safetyCodeInput = it
                            invalidCodeError = false
                        },
                        placeholder = { Text("Masukkan PIN E-Wallet Anda (6 Digit)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_input_field"),
                        isError = invalidCodeError,
                        shape = RoundedCornerShape(8.dp),
                        colors = TextFieldDefaults.colors(focusedIndicatorColor = MaterialTheme.colorScheme.primary)
                    )
                    if (invalidCodeError) {
                        Text(text = "PIN harus terisi 6-digit angka biner keamanan!", fontSize = 11.sp, color = Color.Red)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isLoading) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { selectedTableForBooking = null },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Batal")
                            }
                            Button(
                                onClick = {
                                    if (safetyCodeInput.length < 6) {
                                        invalidCodeError = true
                                    } else {
                                        viewModel.bookTable(
                                            tableId = table.id,
                                            startTime = bookingStartTime,
                                            duration = bookingDurationHours,
                                            paymentMethod = selectedWalletPayment
                                        )
                                        selectedTableForBooking = null
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("confirm_booking_button")
                            ) {
                                Text("Pesan")
                            }
                        }
                    }
                }
            }
        }
    }

    // Simple Alert dialog prompt upon booking confirmation success
    bookingSuccess?.let { booking ->
        Dialog(onDismissRequest = { viewModel.dismissBookingSuccess() }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Success",
                        tint = Color(0xFF00C853),
                        modifier = Modifier.size(56.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Booking Tersimpan! 🎱",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Meja ${booking.tableName} berhasil terbooking untuk jam ${booking.startTimeText} Wib.",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Jadwal permainan juga berhasil disinkronkan ke sistem notifikasi real-time Anda.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { viewModel.dismissBookingSuccess() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dismiss_success_button")
                    ) {
                        Text("Sip, Terima Kasih!")
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN: FOOD MENU (Kuliner Cafe Lounge)
// ==========================================

@Composable
fun FoodMenuScreen(viewModel: CueBiteViewModel) {
    val foods by viewModel.foodItems.collectAsState()
    val tables by viewModel.billiardTables.collectAsState()

    var activeCategoryFilter by remember { mutableStateOf("All") }
    var selectedFoodForOrder by remember { mutableStateOf<FoodItem?>(null) }

    // Order state variables
    var selectedOrderTable by remember { mutableStateOf("Meja 1") }
    var quantityOrder by remember { mutableStateOf(1) }

    val filteredFoods = if (activeCategoryFilter == "All") {
        foods
    } else {
        foods.filter { it.category == activeCategoryFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Selection Filter Chips Category
        ScrollableTabRow(
            selectedTabIndex = when (activeCategoryFilter) {
                "All" -> 0
                "Food" -> 1
                "Snack" -> 2
                "Drink" -> 3
                else -> 0
            },
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            listOf("All", "Food", "Snack", "Drink").forEach { category ->
                Tab(
                    selected = activeCategoryFilter == category,
                    onClick = { activeCategoryFilter = category },
                    text = { Text(category, fontWeight = FontWeight.Bold) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filteredFoods) { food ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Visual Icon drawing
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when (food.category) {
                                        "Food" -> Color(0xFFFFEBEE)
                                        "Snack" -> Color(0xFFFFF3E0)
                                        else -> Color(0xFFE3F2FD)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (food.category) {
                                    "Food" -> "🍔"
                                    "Snack" -> "🍟"
                                    else -> "🍹"
                                },
                                fontSize = 28.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = food.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = "Rp ${String.format("%,.0f", food.price)}",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                selectedFoodForOrder = food
                                quantityOrder = 1
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Pesan")
                        }
                    }
                }
            }
        }
    }

    // Food Order Handshake Input Dialog
    selectedFoodForOrder?.let { food ->
        Dialog(onDismissRequest = { selectedFoodForOrder = null }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(text = "Pesan Kuliner Cafe", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(text = food.name, fontSize = 14.sp, color = Color.Gray)

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))

                    // Selector: Table assignment
                    Text(text = "Kirim Ke Meja Mana?", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Meja 1", "Meja 2", "Meja 3", "Meja 4", "Meja 5", "Meja 6").forEach { tblName ->
                            FilterChip(
                                selected = selectedOrderTable == tblName,
                                onClick = { selectedOrderTable = tblName },
                                label = { Text(tblName) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Quantity Step inputs
                    Text(text = "Jumlah Pesanan", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        IconButton(onClick = { if (quantityOrder > 1) quantityOrder-- }) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = "Minus", tint = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            text = "$quantityOrder",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        IconButton(onClick = { quantityOrder++ }) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(8.dp))

                    val subtotal = food.price * quantityOrder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Total Bayar E-Wallet:", fontSize = 13.sp, color = Color.Gray)
                        Text(
                            text = "Rp ${String.format("%,.0f", subtotal)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectedFoodForOrder = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Batal")
                        }
                        Button(
                            onClick = {
                                viewModel.orderFood(
                                    tableName = selectedOrderTable,
                                    foodItem = food,
                                    quantity = quantityOrder
                                )
                                selectedFoodForOrder = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Bayar & Kirim")
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN: 24/7 LIVE SUPPORT AI CHAT (Gemini)
// ==========================================

@Composable
fun SupportChatScreen(viewModel: CueBiteViewModel) {
    val chatHistory by viewModel.chatMessages.collectAsState()
    val isChatLoading by viewModel.chatLoading.collectAsState()

    var textInputState by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🤖", fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = "CueBite AI Support Desk (24/7) 🟢", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(text = "Model Gemini 3.5-Flash terenkripsi langsung.", fontSize = 11.sp, color = Color.Gray)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Preset Shortcut Quick Help buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "Bagaimana sistem poin?",
                "Caranya booking biliar?",
                "Ada promo e-wallet?",
                "Menu makan terbaik?"
            ).forEach { query ->
                Card(
                    modifier = Modifier.clickable {
                        viewModel.sendUserMessage(query)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = query,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chat Conversation Timeline list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (chatHistory.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "🎱", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Halo! Tanyakan apa saja seputar pesanan meja biliar, poin member, promo, menu resto lounge, atau sinkronisasi data.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
            } else {
                items(chatHistory) { msg ->
                    val isUser = msg.sender == "User"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Card(
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isUser) 16.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 16.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.sender,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (isUser) Color.Black else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = msg.message,
                                    fontSize = 13.sp,
                                    color = if (isUser) Color.Black else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (isChatLoading) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        Card(shape = RoundedCornerShape(12.dp)) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "CueBite AI sedang berpikir...", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chat Input Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textInputState,
                onValueChange = { textInputState = it },
                placeholder = { Text("Tanyakan sesuatu ke AI Desk...", fontSize = 13.sp) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent)
            )

            Button(
                onClick = {
                    if (textInputState.isNotBlank()) {
                        viewModel.sendUserMessage(textInputState)
                        textInputState = ""
                    }
                },
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Kirim", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// SCREEN: HISTORY LOGS (Riwayat Pemesanan)
// ==========================================

@Composable
fun HistoryScreen(viewModel: CueBiteViewModel) {
    val bookings by viewModel.myBookings.collectAsState()
    val orders by viewModel.myFoodOrders.collectAsState()

    var activeTabHistory by remember { mutableStateOf("Biliar") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = if (activeTabHistory == "Biliar") 0 else 1,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = activeTabHistory == "Biliar",
                onClick = { activeTabHistory = "Biliar" },
                text = { Text("Booking Meja") }
            )
            Tab(
                selected = activeTabHistory == "Kuliner",
                onClick = { activeTabHistory = "Kuliner" },
                text = { Text("Kuliner Anda") }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (activeTabHistory == "Biliar") {
            if (bookings.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📅", fontSize = 40.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Belum ada riwayat sewa meja.", color = Color.Gray, fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(bookings) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = item.tableName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        text = "Rp ${String.format("%,.0f", item.totalPrice)}",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 14.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Mulai: ${item.startTimeText} (${item.durationHours} Jam)", fontSize = 12.sp, color = Color.Gray)
                                    Text(text = "Via: ${item.paymentMethod}", fontSize = 12.sp, color = Color.Gray)
                                }
                                Text(text = "Tanggal: ${item.dateText}", fontSize = 11.sp, color = Color.Gray)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFFE8F5E9))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = "Lunas", color = Color(0xFF2E7D32), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(text = "+${item.pointsEarned} Poin", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (orders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🍔", fontSize = 40.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Belum ada pesanan makanan.", color = Color.Gray, fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(orders) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = item.foodName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        text = "Rp ${String.format("%,.0f", item.totalPrice)}",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(text = "Antar ke: ${item.tableName} • Qty: x${item.quantity}", fontSize = 12.sp, color = Color.Gray)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when (item.status) {
                                                    "Served" -> Color(0xFFE8F5E9)
                                                    "Cooking" -> Color(0xFFFFF3E0)
                                                    else -> Color(0xFFECEFF1)
                                                }
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = when (item.status) {
                                                "Served" -> "Disajikan"
                                                "Cooking" -> "Dimasak"
                                                else -> "Dipesan"
                                            },
                                            color = when (item.status) {
                                                "Served" -> Color(0xFF2E7D32)
                                                "Cooking" -> Color(0xFFE65100)
                                                else -> Color.DarkGray
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(text = item.dateText, fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN: MEMBER LEADERBOARD & PERINGKAT SETIA
// ==========================================

@Composable
fun LeaderboardScreen(viewModel: CueBiteViewModel) {
    val leaderboard by viewModel.rankings.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Loyalty Tier breakdown metrics
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sistem Peringkat Anggota Setia 👑",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tingkatkan peringkat Anda dengan menumpuk poin sewa lapangan!",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LeaderboardRowItem("Bronze", "0 - 499 PTS", "Keuntungan Dasar, Poin Biasa")
                    LeaderboardRowItem("Silver", "500 - 1499 PTS", "Diskon 5% Semua Pembayaran Kuliner")
                    LeaderboardRowItem("Gold", "1500 - 3999 PTS", "Diskon 10% Biliar & Kuliner + 20% Bonus Poin")
                    LeaderboardRowItem("Platinum", "4000+ PTS", "Diskon 15% Biliar & Kuliner + Jalur Antrian Utama VIP")
                }
            }
        }

        item {
            Text(text = "Papan Peringkat Member Teratas 🏆", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        if (leaderboard.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(leaderboard) { ranker ->
                val isMe = ranker.email == userProfile?.email
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = if (isMe) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (ranker.rank) {
                                        "Platinum" -> "💎"
                                        "Gold" -> "🥇"
                                        "Silver" -> "🥈"
                                        else -> "🥉"
                                    },
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(text = ranker.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(text = ranker.email, fontSize = 11.sp, color = Color.Gray)
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = "${ranker.points} PTS", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when (ranker.rank) {
                                            "Platinum" -> Color(0xFFE5E4E2)
                                            "Gold" -> Color(0xFFFFD600)
                                            "Silver" -> Color(0xFFC0C0C0)
                                            else -> Color(0xFFCD7F32)
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(text = ranker.rank, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardRowItem(tierName: String, pointsText: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when (tierName) {
                                "Platinum" -> Color(0xFFE5E4E2)
                                "Gold" -> Color(0xFFFFD600)
                                "Silver" -> Color(0xFFC0C0C0)
                                else -> Color(0xFFCD7F32)
                            }
                        )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = tierName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Text(text = subtitle, fontSize = 11.sp, color = Color.Gray)
        }
        Text(text = pointsText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
    }
}

// ==========================================
// SCREEN: ADMIN CONTROLS & TRAFFIC METRICS
// ==========================================

@Composable
fun AdminDashboardScreen(viewModel: CueBiteViewModel) {
    val tables by viewModel.billiardTables.collectAsState()
    val bookings by viewModel.allBookings.collectAsState()
    val foodOrders by viewModel.allFoodOrders.collectAsState()
    val foods by viewModel.foodItems.collectAsState()

    val isSyncing by viewModel.apiSyncing.collectAsState()
    val exportingFormat by viewModel.exportingReport.collectAsState()

    var activeAdminTab by remember { mutableStateOf("Live Monitor") }

    // Form states
    var showEditForm by remember { mutableStateOf(false) }
    var formEditingItem by remember { mutableStateOf<FoodItem?>(null) }
    var formName by remember { mutableStateOf("") }
    var formCategory by remember { mutableStateOf("Food") }
    var formPrice by remember { mutableStateOf("") }
    var formAvailable by remember { mutableStateOf(true) }
    var formIconName by remember { mutableStateOf("burger") }

    val totalRevenue = bookings.sumOf { it.totalPrice } + foodOrders.sumOf { it.totalPrice }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        TabRow(
            selectedTabIndex = if (activeAdminTab == "Live Monitor") 0 else 1,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = activeAdminTab == "Live Monitor",
                onClick = { activeAdminTab = "Live Monitor" },
                text = { Text("📊 Live Monitor", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            Tab(
                selected = activeAdminTab == "Web CMS",
                onClick = { activeAdminTab = "Web CMS" },
                text = { Text("🌐 CMS Web Portal", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
        }

        if (activeAdminTab == "Live Monitor") {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Business Metrics card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Pendapatan Bulan Ini (Simulasi Live) 📈",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "Rp ${String.format("%,.0f", totalRevenue)}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Reservasi Meja: ${bookings.size}", fontSize = 12.sp)
                                Text(text = "Pesanan Kuliner: ${foodOrders.size}", fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Action controls: monthly reports PDF exporter, api synchronization
                item {
                    Text(text = "Utilitas & Integrasi Cloud", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.triggerExportReport("PDF") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    enabled = exportingFormat == null
                                ) {
                                    Text("Unduh PDF 📊", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = { viewModel.triggerExportReport("Excel") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    enabled = exportingFormat == null
                                ) {
                                    Text("Unduh Excel 🗄️", fontSize = 11.sp)
                                }
                            }

                            if (exportingFormat != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Menghitung Laporan Keuangan Akhir Bulan $exportingFormat...", fontSize = 11.sp, color = Color.Gray)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedButton(
                                onClick = { viewModel.triggerApiSync() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                enabled = !isSyncing
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sinkronisasi IoT Pihak Ketiga...")
                                } else {
                                    Text("Sinkronisasi Kasir via API 🔄")
                                }
                            }
                        }
                    }
                }

                // Tables list with active toggle switches
                item {
                    Text(text = "Kontrol Kamar & Lalu Lintas Meja", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                items(tables) { table ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = table.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when (table.status) {
                                                "Available" -> Color(0xFFE8F5E9)
                                                "Occupied" -> Color(0xFFFFEBEE)
                                                else -> Color(0xFFFFF3E0)
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = table.status,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (table.status) {
                                            "Available" -> Color(0xFF2E7D32)
                                            "Occupied" -> Color(0xFFC62828)
                                            else -> Color(0xFFEF6C00)
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Ganti status meja secara manual:", fontSize = 11.sp, color = Color.Gray)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Available", "Occupied", "Reserved").forEach { status ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (table.status == status) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .clickable { viewModel.updateTableStatus(table.id, status) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = status,
                                            fontSize = 11.sp,
                                            color = if (table.status == status) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active food orders manager
                item {
                    Text(text = "Pesanan Kuliner Masuk 🍔", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                val activeFoodOrders = foodOrders.filter { it.status != "Served" }

                if (activeFoodOrders.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                                Text(text = "Semua pesanan makanan sudah selesai disajikan!", color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                    }
                } else {
                    items(activeFoodOrders) { order ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(text = "${order.foodName} x${order.quantity}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(text = "Kirim ke: ${order.tableName}", fontSize = 12.sp, color = Color.Gray)
                                    }
                                    Text(
                                        text = "Rp ${String.format("%,.0f", order.totalPrice)}",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 14.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.handleAdminUpdateFoodStatus(order.id, "Cooking") },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD600), contentColor = Color.Black),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("Masak", fontSize = 11.sp)
                                    }
                                    Button(
                                        onClick = { viewModel.handleAdminUpdateFoodStatus(order.id, "Served") },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853), contentColor = Color.Black),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("Sajikan", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // WEBSITE DASHBOARD WRAPPER
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Browser Mock Shell
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column {
                        // 1. Browser Window Chrome Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Three OS Dots
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF5F56)))
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFBD2E)))
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF27C93F)))
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            // Browser Address bar
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "SSL Secure connection",
                                    modifier = Modifier.size(11.dp),
                                    tint = Color(0xFF27C93F)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "https://admin.cuebite.co.id/portal/food-menu",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                    maxLines = 1
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Page",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        // 2. Dual-Pane Website Workspace Panel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 600.dp)
                        ) {
                            // Website Left Sidebar Navigation Panel
                            Column(
                                modifier = Modifier
                                    .width(76.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                // Mini Portal Logo Branding
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("CUB", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                                }

                                Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), thickness = 1.dp)

                                // Nav links
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = "Web Portal Home",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                    Text("Portal", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                        .padding(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingCart,
                                        contentDescription = "CMS Menu Manager",
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text("CMS Foods", fontSize = 8.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.List,
                                        contentDescription = "Database Logs",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                    Text("DB Sync", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                }
                            }

                            // Website Right Content Area Workspace
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(12.dp)
                            ) {
                                // Web Header Title Card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "CueBite CMS Web Portal 🌍", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(text = "Cloud Content Management System", fontSize = 10.sp, color = Color.Gray)
                                    }

                                    Button(
                                        onClick = {
                                            formEditingItem = null
                                            formName = ""
                                            formCategory = "Food"
                                            formPrice = ""
                                            formAvailable = true
                                            formIconName = "burger"
                                            showEditForm = true
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("+ Menu Baru", fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Quick Stat indicators inside web workspace
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "Makanan Utama 🍜" to foods.count { it.category == "Food" },
                                        "Camilan Lezat 🍟" to foods.count { it.category == "Snack" },
                                        "Minuman Dingin 🍹" to foods.count { it.category == "Drink" }
                                    ).forEach { (catLabel, catCount) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.background)
                                                .border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                                .padding(6.dp)
                                        ) {
                                            Column {
                                                Text(text = catLabel, fontSize = 8.sp, color = Color.Gray, maxLines = 1)
                                                Text(text = "$catCount Menu", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Edit or create menu interactive web form
                                if (showEditForm) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = if (formEditingItem == null) "⚙️ CMS: BUAT MENU KULINER BARU" else "⚙️ CMS: EDIT ITEM MENU #${formEditingItem?.id}",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.secondary
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))

                                            OutlinedTextField(
                                                value = formName,
                                                onValueChange = { formName = it },
                                                label = { Text("Nama Menu Makanan/Minuman", fontSize = 11.sp) },
                                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                                                modifier = Modifier.fillMaxWidth(),
                                                singleLine = true
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))

                                            OutlinedTextField(
                                                value = formPrice,
                                                onValueChange = { formPrice = it },
                                                label = { Text("Harga Jual (Rupiah)", fontSize = 11.sp) },
                                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                                                modifier = Modifier.fillMaxWidth(),
                                                singleLine = true
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))

                                            Text("Pilih Kategori Menu:", fontSize = 10.sp, color = Color.Gray)
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                listOf("Food", "Snack", "Drink").forEach { category ->
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(
                                                                if (formCategory == category) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                                            )
                                                            .clickable { formCategory = category }
                                                            .padding(vertical = 6.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = when (category) {
                                                                "Food" -> "Makanan"
                                                                "Snack" -> "Camilan"
                                                                else -> "Minuman"
                                                            },
                                                            fontSize = 10.sp,
                                                            color = if (formCategory == category) Color.Black else MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            Text("Pilih Ikon Visual Presentasi:", fontSize = 10.sp, color = Color.Gray)
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                listOf("burger" to "🍔", "pizza" to "🍕", "french_fries" to "🍟", "coffee" to "☕", "siomay" to "🥟").forEach { (name, icon) ->
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(
                                                                if (formIconName == name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                                            )
                                                            .clickable { formIconName = name }
                                                            .padding(vertical = 6.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(text = icon, fontSize = 15.sp)
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Ketersediaan Stok di Cafe:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                Switch(
                                                    checked = formAvailable,
                                                    onCheckedChange = { formAvailable = it }
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(14.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { showEditForm = false },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text("Batal", fontSize = 11.sp)
                                                }

                                                if (formEditingItem != null) {
                                                    Button(
                                                        onClick = {
                                                            formEditingItem?.let {
                                                                viewModel.deleteFoodItem(it)
                                                            }
                                                            showEditForm = false
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text("Hapus", fontSize = 11.sp, color = Color.White)
                                                    }
                                                }

                                                Button(
                                                    onClick = {
                                                        if (formName.isNotBlank() && formPrice.toDoubleOrNull() != null) {
                                                            val savedPrice = formPrice.toDoubleOrNull() ?: 0.0
                                                            val item = FoodItem(
                                                                id = formEditingItem?.id ?: 0,
                                                                name = formName,
                                                                category = formCategory,
                                                                price = savedPrice,
                                                                isAvailable = formAvailable,
                                                                iconName = formIconName
                                                            )
                                                            viewModel.saveFoodItem(item)
                                                            showEditForm = false
                                                        }
                                                    },
                                                    enabled = formName.isNotBlank() && formPrice.isNotBlank(),
                                                    modifier = Modifier.weight(1.5f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text("Simpan & Sinkron", fontSize = 11.sp, color = Color.Black)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }

                                // Interactive web list container
                                Text(
                                    text = "Daftar Menu Cloud (Live Sync Google Database)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                ) {
                                    Column {
                                        // Web Grid Headers
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.surface)
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("MENU & TYPE", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
                                            Text("HARGA", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                                            Text("STATUS", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Text("AKSI", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                        }

                                        Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                        if (foods.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(20.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("Belum ada menu kuliner yang terdaftar di database.", fontSize = 11.sp, color = Color.Gray)
                                            }
                                        } else {
                                            foods.forEach { item ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .drawBehind {
                                                            drawLine(
                                                                color = Color.White.copy(alpha = 0.05f),
                                                                start = androidx.compose.ui.geometry.Offset(0f, size.height),
                                                                end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                                                                strokeWidth = 1f
                                                            )
                                                        }
                                                        .clickable {
                                                            formEditingItem = item
                                                            formName = item.name
                                                            formCategory = item.category
                                                            formPrice = item.price.toInt().toString()
                                                            formAvailable = item.isAvailable
                                                            formIconName = item.iconName
                                                            showEditForm = true
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(2f),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = when (item.iconName) {
                                                                "burger" -> "🍔"
                                                                "pizza" -> "🍕"
                                                                "french_fries" -> "🍟"
                                                                "coffee" -> "☕"
                                                                "siomay" -> "🥟"
                                                                else -> "🍽️"
                                                            },
                                                            fontSize = 15.sp
                                                        )
                                                        Column {
                                                            Text(text = item.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                            Text(text = item.category.uppercase(), fontSize = 8.sp, color = Color.Gray)
                                                        }
                                                    }

                                                    Text(
                                                        text = "Rp ${String.format("%,.0f", item.price)}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.weight(1.2f)
                                                    )

                                                    Box(modifier = Modifier.weight(1f)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(
                                                                    if (item.isAvailable) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                                                                )
                                                                .clickable {
                                                                    val updated = item.copy(isAvailable = !item.isAvailable)
                                                                    viewModel.saveFoodItem(updated)
                                                                }
                                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = if (item.isAvailable) "READY" else "KOSONG",
                                                                fontSize = 8.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (item.isAvailable) Color(0xFF2E7D32) else Color(0xFFC62828)
                                                            )
                                                        }
                                                    }

                                                    Row(
                                                        modifier = Modifier.weight(0.8f),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Edit,
                                                            contentDescription = "Edit Menu",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Delete Menu",
                                                            tint = Color(0xFFC62828),
                                                            modifier = Modifier
                                                                .size(15.dp)
                                                                .clickable {
                                                                    viewModel.deleteFoodItem(item)
                                                                }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
