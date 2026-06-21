package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

sealed interface AppScreen {
    object Welcome : AppScreen
    object Home : AppScreen
    object BookTable : AppScreen
    object FoodMenu : AppScreen
    object History : AppScreen
    object SupportChat : AppScreen
    object AdminDashboard : AppScreen
    object Leaderboard : AppScreen
}

data class NotificationMessage(
    val id: String,
    val title: String,
    val body: String,
    val type: String, // "promo", "transaction", "system"
    val timestamp: Long = System.currentTimeMillis()
)

class CueBiteViewModel(application: Application) : AndroidViewModel(application) {

    // Database Setup
    private val database = Room.databaseBuilder(
        application.applicationContext,
        CueBiteDatabase::class.java,
        "cuebite_database_v2"
    ).fallbackToDestructiveMigration().build()

    val repository = CueBiteRepository(database.dao())

    // UI Navigation State
    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Welcome)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    // Active User State
    private val _userEmail = MutableStateFlow<String?>(null)
    val userEmail: StateFlow<String?> = _userEmail.asStateFlow()

    private val _userName = MutableStateFlow<String?>(null)
    val userName: StateFlow<String?> = _userName.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = _userEmail
        .flatMapLatest { email ->
            if (email != null) {
                repository.getUserProfile(email)
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Data Flows
    val billiardTables = repository.allTables.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allBookings = repository.allBookings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val foodItems = repository.allFoodItems.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allFoodOrders = repository.allFoodOrders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val chatMessages = repository.chatMessages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val rankings = repository.getAllLeaderboard().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered booking history for the current logged-in user
    val myBookings: StateFlow<List<Booking>> = _userEmail
        .flatMapLatest { email ->
            if (email != null) repository.getBookingsByEmail(email) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myFoodOrders: StateFlow<List<FoodOrder>> = _userEmail
        .flatMapLatest { email ->
            if (email != null) repository.getFoodOrdersByEmail(email) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Notifications State
    private val _notifications = MutableStateFlow<List<NotificationMessage>>(emptyList())
    val notifications: StateFlow<List<NotificationMessage>> = _notifications.asStateFlow()

    private val _newNotificationBadge = MutableStateFlow(false)
    val newNotificationBadge: StateFlow<Boolean> = _newNotificationBadge.asStateFlow()

    // Transaction/Booking status
    private val _bookingLoading = MutableStateFlow(false)
    val bookingLoading: StateFlow<Boolean> = _bookingLoading.asStateFlow()

    private val _bookingSuccess = MutableStateFlow<Booking?>(null)
    val bookingSuccess: StateFlow<Booking?> = _bookingSuccess.asStateFlow()

    // support chatbot state
    private val _chatLoading = MutableStateFlow(false)
    val chatLoading: StateFlow<Boolean> = _chatLoading.asStateFlow()

    // Admin Specific State
    private val _apiSyncing = MutableStateFlow(false)
    val apiSyncing: StateFlow<Boolean> = _apiSyncing.asStateFlow()

    private val _exportingReport = MutableStateFlow<String?>(null) // "PDF", "Excel" or null
    val exportingReport: StateFlow<String?> = _exportingReport.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDbIfEmpty()
            // Launch periodic background promo simulator
            startPromoNotificationSimulator()
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    // Google Sign-In & Firebase Auth simulated entrypoints
    fun signInUser(email: String, name: String) {
        viewModelScope.launch {
            _userEmail.value = email
            _userName.value = name

            // Confirm profile exists in Firestore, if not create basic
            val existing = repository.getProfileDirectly(email)
            if (existing == null) {
                // If it's the official metadata user, seed them with some handsome points!
                val initialPoints = if (email.contains("ariagus")) 2400 else 0
                val initialSpent = if (email.contains("ariagus")) 2400000.0 else 0.0
                repository.seedUserProfile(
                    UserProfile(
                        email = email,
                        displayName = name,
                        points = initialPoints,
                        rank = if (initialPoints > 1500) "Gold" else "Bronze",
                        totalSpent = initialSpent,
                        memberSince = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    )
                )
            }

            // Route to proper screen (Admins go to dashboard immediately, users go home)
            if (email == "admin@cuebite.com") {
                _currentScreen.value = AppScreen.AdminDashboard
            } else {
                _currentScreen.value = AppScreen.Home
            }

            // Post transaction notification
            postNotification(
                title = "Autentikasi Berhasil",
                body = "Halo $name!, Anda masuk via Google Firebase OAuth secara aman.",
                type = "system"
            )
        }
    }

    fun signOut() {
        _userEmail.value = null
        _userName.value = null
        _currentScreen.value = AppScreen.Welcome
    }

    // Book Table
    fun bookTable(
        tableId: Int,
        startTime: String,
        duration: Int,
        paymentMethod: String
    ) {
        viewModelScope.launch {
            val email = _userEmail.value ?: return@launch
            val name = _userName.value ?: "Guest Player"
            _bookingLoading.value = true
            _bookingSuccess.value = null

            // Simulate robust end-to-end e-wallet/payment gateway handshake with secure delay
            delay(1800)

            val result = repository.createBooking(
                userEmail = email,
                userName = name,
                tableId = tableId,
                startTimeText = startTime,
                durationHours = duration,
                paymentMethod = paymentMethod
            )

            _bookingLoading.value = false

            result.onSuccess { booking ->
                _bookingSuccess.value = booking
                // Launch transaction notification
                postNotification(
                    title = "Booking Meja Berhasil! 🟢",
                    body = "Meja ${booking.tableName} dipesan untuk jam ${booking.startTimeText} (${booking.durationHours} Jam). Biaya: Rp ${String.format("%,.0f", booking.totalPrice)}. Dapat +${booking.pointsEarned} Poin!",
                    type = "transaction"
                )
            }.onFailure {
                Log.e("CueBiteVM", "Booking failed", it)
            }
        }
    }

    fun dismissBookingSuccess() {
        _bookingSuccess.value = null
    }

    // Place Food Order
    fun orderFood(
        tableName: String,
        foodItem: FoodItem,
        quantity: Int
    ) {
        viewModelScope.launch {
            val email = _userEmail.value ?: "guest@gmail.com"
            val name = _userName.value ?: "Guest User"

            repository.placeFoodOrder(
                userEmail = email,
                userName = name,
                tableName = tableName,
                foodName = foodItem.name,
                quantity = quantity,
                pricePerUnit = foodItem.price
            )

            postNotification(
                title = "Pesanan Kuliner Diterima! 🍔",
                body = "Makanan ${foodItem.name} x$quantity siap diantarkan ke $tableName. Selamat menikmati!",
                type = "transaction"
            )
        }
    }

    // Customer support direct chat messages
    fun sendUserMessage(text: String) {
        if (text.isBlank()) return
        val email = _userEmail.value ?: "guest@gmail.com"
        viewModelScope.launch {
            _chatLoading.value = true
            repository.sendChatMessage(email, text)
            _chatLoading.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChat()
        }
    }

    // Administration Features
    fun updateTableStatus(tableId: Int, nextStatus: String) {
        viewModelScope.launch {
            repository.updateTableStatus(tableId, nextStatus)
        }
    }

    fun handleAdminUpdateFoodStatus(orderId: Int, nextStatus: String) {
        viewModelScope.launch {
            repository.handleAdminUpdateFoodOrderStatus(orderId, nextStatus)
        }
    }

    // Automatic push notification system for promos
    private fun startPromoNotificationSimulator() {
        viewModelScope.launch {
            val promos = listOf(
                Pair("PROMO LOYALITAS GOLD 👑", "Khusus anggota tingkat Gold ke atas! Nikmati potongan biaya meja biliar 10% otomatis setiap reservasi."),
                Pair("HAPPY HOUR SPECIAL BILIAR 🎱", "Main biliar hemat! Diskon meja 15% setiap hari Senin s.d Kamis jam 10.00 - 15.00 WIB. Pesan sekarang!"),
                Pair("DOUBLE POIN EXTRA 🌟", "Dapatkan double loyalitas poin untuk pemesanan makanan bernilai di atas Rp 50.000 malam ini!"),
                Pair("PROMO PLATINUM DOMINATOR 🚀", "Anggota Platinum berhak mendapatkan diskon 15% gratis, welcome drinks, dan jalur antrian VIP meja premium!")
            )

            // Emit a new notification after 15 seconds, and then periodically
            delay(12000)
            val randomPromo = promos.random()
            postNotification(randomPromo.first, randomPromo.second, "promo")

            while (true) {
                delay(60000) // Emit a simulated promo notification every 60 seconds
                val promo = promos.random()
                postNotification(promo.first, promo.second, "promo")
            }
        }
    }

    // Helper to construct in-app simulated notification list
    fun postNotification(title: String, body: String, type: String) {
        val newMsg = NotificationMessage(
            id = UUID.randomUUID().toString(),
            title = title,
            body = body,
            type = type
        )
        _notifications.value = listOf(newMsg) + _notifications.value
        _newNotificationBadge.value = true
    }

    fun clearNotificationBadge() {
        _newNotificationBadge.value = false
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
        _newNotificationBadge.value = false
    }

    // Export Reports PDF or Excel
    fun triggerExportReport(format: String) {
        viewModelScope.launch {
            _exportingReport.value = format
            delay(2000) // Simulate robust monthly calculation and parsing
            _exportingReport.value = null

            postNotification(
                title = "Laporan Akhir Bulan Siap! 📊",
                body = "Laporan Bulanan Keuangan CueBite ($format) berhasil diekspor ke folder /Downloads/CueBite_Reports.",
                type = "system"
            )
        }
    }

    // API Sync Tracker
    fun triggerApiSync() {
        viewModelScope.launch {
            _apiSyncing.value = true
            delay(2500) // Simulated end point handshake and JSON push
            _apiSyncing.value = false

            postNotification(
                title = "Sinkronisasi Data Sukses",
                body = "Data transaksi CueBite berhasil menyinkronkan 12 records dengan Cashier API pihak ketiga.",
                type = "system"
            )
        }
    }

    fun saveFoodItem(item: FoodItem) {
        viewModelScope.launch {
            repository.saveFoodItem(item)
            postNotification(
                title = "Menu Diperbarui 🍽️",
                body = "Menu '${item.name}' telah berhasil disimpan/diperbarui di sistem database cloud.",
                type = "system"
            )
        }
    }

    fun deleteFoodItem(item: FoodItem) {
        viewModelScope.launch {
            repository.deleteFoodItem(item)
            postNotification(
                title = "Menu Dihapus 🗑️",
                body = "Menu '${item.name}' telah dihapus permanen dari sistem.",
                type = "system"
            )
        }
    }
}
