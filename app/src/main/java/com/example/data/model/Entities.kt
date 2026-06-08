package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val mobile: String,
    val passwordHash: String,
    val referralCode: String,
    val isReferralEnrolled: Boolean = true,
    val isSuspended: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val price: Double,
    val stock: Int,
    val category: String,
    val description: String,
    val imageUrl: String,
    val productType: String, // "DIGITAL" or "PHYSICAL"
    val deliveryLink: String? = null // For digital products
)

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerUserId: Long?, // Nullable for guest checkout
    val customerName: String,
    val customerMobile: String,
    val customerAddress: String,
    val totalAmount: Double,
    val shippingFee: Double = 0.0,
    val status: String, // "CREATED", "PENDING_VERIFICATION", "APPROVED", "REJECTED", "SHIPPED", "DELIVERED"
    val referrerUserId: Long?, // Referrer user id if order holds affiliate track
    val createdAt: Long = System.currentTimeMillis(),
    val approvedAt: Long? = null
)

@Entity(tableName = "order_items")
data class OrderItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val productId: Long,
    val productName: String,
    val qty: Int,
    val price: Double
)

@Entity(tableName = "payment_proofs")
data class PaymentProof(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val utr: String, // Unique transaction reference (mandatory, unique)
    val screenshotPath: String, // Simulation of upload (path / raw URI representation)
    val paidAmount: Double,
    val paidAt: Long = System.currentTimeMillis(),
    val status: String = "PENDING", // "PENDING", "APPROVED", "REJECTED"
    val adminReason: String? = null,
    val verifiedAt: Long? = null
)

@Entity(tableName = "commissions")
data class Commission(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val referrerUserId: Long,
    val commissionPercent: Double = 60.0,
    val commissionAmount: Double,
    val status: String, // "PENDING", "AVAILABLE", "REVERSED"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallets")
data class Wallet(
    @PrimaryKey val userId: Long,
    val totalEarned: Double = 0.0,
    val withdrawableBalance: Double = 0.0,
    val totalWithdrawn: Double = 0.0
)

@Entity(tableName = "withdrawals")
data class Withdrawal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val amount: Double,
    val method: String, // "UPI" or "BANK"
    val payoutDetails: String, // UPI ID or Bank details
    val status: String, // "PENDING", "APPROVED", "REJECTED", "PAID"
    val payoutUtr: String? = null,
    val adminReason: String? = null,
    val processedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reviews")
data class Review(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val userId: Long,
    val userName: String,
    val rating: Int, // 1 to 5
    val comment: String,
    val status: String = "PENDING", // "PENDING", "APPROVED", "REJECTED"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "email_notifications")
data class EmailNotification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipientEmail: String,
    val eventType: String, // "USER_REGISTRATION", "ORDER_CONFIRMATION", "ORDER_STATUS_UPDATE", "COMMISSION_EARNED", "WITHDRAWAL_SUBMITTED", "WITHDRAWAL_PROCESSED"
    val subject: String,
    val messageBody: String,
    val sentAt: Long = System.currentTimeMillis()
)

