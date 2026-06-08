package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.*
import com.example.data.model.*

@Database(
    entities = [
        User::class,
        Product::class,
        Order::class,
        OrderItem::class,
        PaymentProof::class,
        Commission::class,
        Wallet::class,
        Withdrawal::class,
        Review::class,
        EmailNotification::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun orderDao(): OrderDao
    abstract fun paymentProofDao(): PaymentProofDao
    abstract fun commissionDao(): CommissionDao
    abstract fun walletDao(): WalletDao
    abstract fun withdrawalDao(): WithdrawalDao
    abstract fun reviewDao(): ReviewDao
    abstract fun emailNotificationDao(): EmailNotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "referral_shop_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
