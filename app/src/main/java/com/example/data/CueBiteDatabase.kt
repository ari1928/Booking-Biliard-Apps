package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ==========================================
// ROOM ENTITIES
// ==========================================

@Entity(tableName = "billiard_tables")
data class BilliardTable(
    @PrimaryKey val id: Int,
    val name: String,
    val status: String, // "Available", "Occupied", "Reserved"
    val hourlyRate: Double,
    val imageUrlName: String, // e.g., "table_green", "table_blue"
    val description: String
)

@Entity(tableName = "bookings")
data class Booking(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userEmail: String,
    val userName: String,
    val tableId: Int,
    val tableName: String,
    val startTimeText: String, // e.g., "14:00"
    val durationHours: Int,
    val totalPrice: Double,
    val paymentMethod: String, // "GoPay", "OVO", "DANA", "ShopeePay", "CueBite Points"
    val paymentStatus: String, // "Success", "Pending"
    val pointsEarned: Int,
    val timestamp: Long,
    val dateText: String // e.g., "21 Jun 2026"
)

@Entity(tableName = "food_items")
data class FoodItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // "Food", "Snack", "Drink"
    val price: Double,
    val isAvailable: Boolean,
    val iconName: String // "burger", "pizza", "coffee", "ice_tea", "french_fries", "siomay"
)

@Entity(tableName = "food_orders")
data class FoodOrder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userEmail: String,
    val tableName: String,
    val foodName: String,
    val quantity: Int,
    val totalPrice: Double,
    val status: String, // "Ordered", "Cooking", "Served"
    val timestamp: Long,
    val dateText: String
)

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val email: String,
    val displayName: String,
    val points: Int,
    val rank: String, // "Bronze", "Silver", "Gold", "Platinum"
    val totalSpent: Double,
    val memberSince: String
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "User", "AI Assistant"
    val message: String,
    val timestamp: Long
)

// ==========================================
// DATA ACCESS OBJECTS (DAOs)
// ==========================================

@Dao
interface CueBiteDao {
    // Tables
    @Query("SELECT * FROM billiard_tables ORDER BY id ASC")
    fun getAllTablesFlow(): Flow<List<BilliardTable>>

    @Query("SELECT * FROM billiard_tables")
    suspend fun getAllTables(): List<BilliardTable>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTable(table: BilliardTable)

    @Update
    suspend fun updateTable(table: BilliardTable)

    // Bookings
    @Query("SELECT * FROM bookings ORDER BY timestamp DESC")
    fun getAllBookingsFlow(): Flow<List<Booking>>

    @Query("SELECT * FROM bookings WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getBookingsByEmailFlow(email: String): Flow<List<Booking>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: Booking)

    // Food Items
    @Query("SELECT * FROM food_items ORDER BY category ASC")
    fun getAllFoodItemsFlow(): Flow<List<FoodItem>>

    @Query("SELECT * FROM food_items")
    suspend fun getAllFoodItems(): List<FoodItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodItem(item: FoodItem)

    @Delete
    suspend fun deleteFoodItem(item: FoodItem)

    // Food Orders
    @Query("SELECT * FROM food_orders ORDER BY timestamp DESC")
    fun getAllFoodOrdersFlow(): Flow<List<FoodOrder>>

    @Query("SELECT * FROM food_orders WHERE userEmail = :email ORDER BY timestamp DESC")
    fun getFoodOrdersByEmailFlow(email: String): Flow<List<FoodOrder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodOrder(order: FoodOrder)

    // User Profile
    @Query("SELECT * FROM user_profiles WHERE email = :email")
    fun getUserProfileFlow(email: String): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE email = :email")
    suspend fun getUserProfile(email: String): UserProfile?

    @Query("SELECT * FROM user_profiles ORDER BY points DESC")
    fun getAllLeaderboardFlow(): Flow<List<UserProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfile)

    // Chat Support
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getChatMessagesFlow(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(msg: ChatMessage)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChat()
}

// ==========================================
// DATABASE HOLDER
// ==========================================

@Database(
    entities = [
        BilliardTable::class,
        Booking::class,
        FoodItem::class,
        FoodOrder::class,
        UserProfile::class,
        ChatMessage::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CueBiteDatabase : RoomDatabase() {
    abstract fun dao(): CueBiteDao
}
