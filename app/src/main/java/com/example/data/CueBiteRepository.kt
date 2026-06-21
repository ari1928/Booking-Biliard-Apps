package com.example.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CueBiteRepository(private val dao: CueBiteDao) {

    companion object {
        private const val TAG = "CueBiteRepository"
    }

    val allTables: Flow<List<BilliardTable>> = dao.getAllTablesFlow()
    val allBookings: Flow<List<Booking>> = dao.getAllBookingsFlow()
    val allFoodItems: Flow<List<FoodItem>> = dao.getAllFoodItemsFlow()
    val allFoodOrders: Flow<List<FoodOrder>> = dao.getAllFoodOrdersFlow()
    val chatMessages: Flow<List<ChatMessage>> = dao.getChatMessagesFlow()

    fun getBookingsByEmail(email: String): Flow<List<Booking>> = dao.getBookingsByEmailFlow(email)
    fun getFoodOrdersByEmail(email: String): Flow<List<FoodOrder>> = dao.getFoodOrdersByEmailFlow(email)
    fun getUserProfile(email: String): Flow<UserProfile?> = dao.getUserProfileFlow(email)
    fun getAllLeaderboard(): Flow<List<UserProfile>> = dao.getAllLeaderboardFlow()

    suspend fun getProfileDirectly(email: String): UserProfile? = dao.getUserProfile(email)

    suspend fun initializeDbIfEmpty() {
        // 1. Initialize Tables if Empty
        val currentTables = dao.getAllTables()
        if (currentTables.isEmpty()) {
            val tables = listOf(
                BilliardTable(1, "Meja 1 - Brunswick Gold Crown", "Available", 75000.0, "table_1", "Meja turnamen premium dengan laken kualitas tinggi."),
                BilliardTable(2, "Meja 2 - Rasson Ox Series", "Occupied", 80000.0, "table_2", "Meja standar kejuaraan dunia biliar."),
                BilliardTable(3, "Meja 3 - Diamond Pro Am", "Available", 70000.0, "table_3", "Meja berukuran 9-feet dengan pantulan ban karet akurat."),
                BilliardTable(4, "Meja 4 - Minotaur Challenger", "Reserved", 55000.0, "table_4", "Meja tangguh favorit pemain kasual & latihan."),
                BilliardTable(5, "Meja 5 - Wiraka Premium Pro", "Available", 60000.0, "table_5", "Kombinasi estetika klasik dengan laken wol cepat."),
                BilliardTable(6, "Meja 6 - Shender Pro Star", "Available", 65000.0, "table_6", "Saku meja (pocket) presisi untuk menguji taktik biliar.")
            )
            tables.forEach { dao.insertTable(it) }
            Log.d(TAG, "Initialized default billiard tables")
        }

        // 2. Initialize Food Items if Empty
        val currentFood = dao.getAllFoodItems()
        if (currentFood.isEmpty()) {
            val foodItems = listOf(
                FoodItem(1, "Nasi Goreng Spesial CueBite", "Food", 35000.0, true, "burger"),
                FoodItem(2, "Mie Goreng Rendang Premium", "Food", 32000.0, true, "burger"),
                FoodItem(3, "Sate Ayam Madura (10 Tusuk)", "Food", 38000.0, true, "burger"),
                FoodItem(4, "French Fries Crispy & Keju", "Snack", 22000.0, true, "french_fries"),
                FoodItem(5, "Siomay Ikan Bandung Asli", "Snack", 25000.0, true, "french_fries"),
                FoodItem(6, "Platter Mix Arena (Fries/Nugget)", "Snack", 45000.0, true, "french_fries"),
                FoodItem(7, "Signature Iced Lychee Tea", "Drink", 20000.0, true, "coffee"),
                FoodItem(8, "Kopi Susu Gula Aren CueBite", "Drink", 18000.0, true, "coffee"),
                FoodItem(9, "Fresh Avocado Juice Melimpah", "Drink", 24000.0, true, "coffee"),
                FoodItem(10, "Air Mineral Dingin", "Drink", 8000.0, true, "coffee")
            )
            foodItems.forEach { dao.insertFoodItem(it) }
            Log.d(TAG, "Initialized default food/drink menu items")
        }

        // Seed some admin, user profile, support, etc. if empty
        val defaultEmail = "ariagussupriyadi1928@gmail.com"
        val existingProfile = dao.getUserProfile(defaultEmail)
        if (existingProfile == null) {
            dao.insertUserProfile(
                UserProfile(
                    email = defaultEmail,
                    displayName = "Ari Agus Supriyadi",
                    points = 2400,
                    rank = "Gold",
                    totalSpent = 2400000.0,
                    memberSince = "2026-01-15"
                )
            )
        }
    }

    suspend fun createBooking(
        userEmail: String,
        userName: String,
        tableId: Int,
        startTimeText: String,
        durationHours: Int,
        paymentMethod: String
    ): Result<Booking> {
        return try {
            // Find the table
            val tables = dao.getAllTables()
            val table = tables.find { it.id == tableId } ?: throw Exception("Meja tidak ditemukan!")

            // Base price calculation
            var subtotal = table.hourlyRate * durationHours

            // Apply Member Loyalty Discounts
            val userProfile = dao.getUserProfile(userEmail) ?: UserProfile(userEmail, userName, 0, "Bronze", 0.0, getCurrentDateText())
            val discountRate = when (userProfile.rank) {
                "Silver" -> 0.05 // 5% discount
                "Gold" -> 0.10   // 10% discount
                "Platinum" -> 0.15 // 15% discount
                else -> 0.00
            }
            val discountAmount = subtotal * discountRate
            val totalPrice = subtotal - discountAmount

            // Points reward: 1 point per 1.000 IDR spent
            var pointsEarned = (totalPrice / 1000).toInt()
            // Add Loyalty Rank Point Bonus
            if (userProfile.rank == "Gold" || userProfile.rank == "Platinum") {
                pointsEarned = (pointsEarned * 1.2).toInt() // 20% points bonus for loyal members
            }

            // Create Booking Entity
            val currentDateText = getCurrentDateText()
            val booking = Booking(
                id = 0,
                userEmail = userEmail,
                userName = userName,
                tableId = tableId,
                tableName = table.name,
                startTimeText = startTimeText,
                durationHours = durationHours,
                totalPrice = totalPrice,
                paymentMethod = paymentMethod,
                paymentStatus = "Success", // Digital Payment Simulated success
                pointsEarned = pointsEarned,
                timestamp = System.currentTimeMillis(),
                dateText = currentDateText
            )

            // Persist Booking
            dao.insertBooking(booking)

            // Update Table occupancy status to Reserved
            val updatedTable = table.copy(status = "Reserved")
            dao.updateTable(updatedTable)

            // Update User Profile metrics & Loyalty Ranks
            val newPoints = userProfile.points + pointsEarned
            val newTotalSpent = userProfile.totalSpent + totalPrice
            val newRank = calculateNewRank(newPoints)
            val updatedProfile = userProfile.copy(
                points = newPoints,
                totalSpent = newTotalSpent,
                rank = newRank
            )
            dao.insertUserProfile(updatedProfile)

            Result.success(booking)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun placeFoodOrder(
        userEmail: String,
        userName: String,
        tableName: String,
        foodName: String,
        quantity: Int,
        pricePerUnit: Double
    ): Result<FoodOrder> {
        return try {
            val subtotal = pricePerUnit * quantity

            // Apply loyalty ranking discount on meals
            val userProfile = dao.getUserProfile(userEmail) ?: UserProfile(userEmail, userName, 0, "Bronze", 0.0, getCurrentDateText())
            val discountRate = when (userProfile.rank) {
                "Silver" -> 0.05
                "Gold" -> 0.10
                "Platinum" -> 0.15
                else -> 0.00
            }
            val finalPrice = subtotal - (subtotal * discountRate)
            val pointsEarned = (finalPrice / 1000).toInt()

            val order = FoodOrder(
                id = 0,
                userEmail = userEmail,
                tableName = tableName,
                foodName = foodName,
                quantity = quantity,
                totalPrice = finalPrice,
                status = "Ordered",
                timestamp = System.currentTimeMillis(),
                dateText = getCurrentDateText()
            )

            dao.insertFoodOrder(order)

            // Update user profile loyalty points
            val updatedProfile = userProfile.copy(
                points = userProfile.points + pointsEarned,
                totalSpent = userProfile.totalSpent + finalPrice,
                rank = calculateNewRank(userProfile.points + pointsEarned)
            )
            dao.insertUserProfile(updatedProfile)

            Result.success(order)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun handleAdminUpdateFoodOrderStatus(orderId: Int, newStatus: String) {
        val ordersFlow = dao.getAllFoodOrdersFlow().firstOrNull()
        val order = ordersFlow?.find { it.id == orderId }
        if (order != null) {
            val updatedOrder = order.copy(status = newStatus)
            dao.insertFoodOrder(updatedOrder)
        }
    }

    suspend fun sendChatMessage(userEmail: String, message: String): String {
        // 1. Save user message
        val userMsg = ChatMessage(sender = "User", message = message, timestamp = System.currentTimeMillis())
        dao.insertChatMessage(userMsg)

        // 2. Fetch recent chat history
        val historyFlow = dao.getChatMessagesFlow().firstOrNull() ?: emptyList()

        // 3. Ask Gemini Client
        val aiResponse = GeminiClient.askGemini(message, historyFlow)

        // 4. Save AI Response
        val aiMsg = ChatMessage(sender = "AI Assistant", message = aiResponse, timestamp = System.currentTimeMillis())
        dao.insertChatMessage(aiMsg)

        return aiResponse
    }

    suspend fun clearChat() {
        dao.clearChat()
    }

    suspend fun updateTableStatus(tableId: Int, newStatus: String) {
        val tables = dao.getAllTables()
        val table = tables.find { it.id == tableId }
        if (table != null) {
            dao.updateTable(table.copy(status = newStatus))
        }
    }

    suspend fun saveFoodItem(item: FoodItem) {
        dao.insertFoodItem(item)
    }

    suspend fun deleteFoodItem(item: FoodItem) {
        dao.deleteFoodItem(item)
    }

    suspend fun seedUserProfile(profile: UserProfile) {
        dao.insertUserProfile(profile)
    }

    private fun calculateNewRank(points: Int): String {
        return when {
            points >= 4000 -> "Platinum"
            points >= 1500 -> "Gold"
            points >= 500 -> "Silver"
            else -> "Bronze"
        }
    }

    private fun getCurrentDateText(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date())
    }
}
