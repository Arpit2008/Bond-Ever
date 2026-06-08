package com.example.data.dao

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    fun getAllUsersFlow(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): User?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE referralCode = :code LIMIT 1")
    suspend fun getUserByReferralCode(code: String): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long

    @Update
    suspend fun updateUser(user: User)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products")
    fun getAllProductsFlow(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun getAllOrdersFlow(): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE customerUserId = :userId ORDER BY createdAt DESC")
    fun getOrdersByUserIdFlow(userId: Long): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: Long): Order?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: Order): Long

    @Update
    suspend fun updateOrder(order: Order)

    // Order items
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItem(item: OrderItem)

    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    fun getOrderItemsFlow(orderId: Long): Flow<List<OrderItem>>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    suspend fun getOrderItemsDirect(orderId: Long): List<OrderItem>
}

@Dao
interface PaymentProofDao {
    @Query("SELECT * FROM payment_proofs ORDER BY paidAt DESC")
    fun getAllPaymentProofsFlow(): Flow<List<PaymentProof>>

    @Query("SELECT * FROM payment_proofs WHERE orderId = :orderId LIMIT 1")
    suspend fun getProofByOrderId(orderId: Long): PaymentProof?

    @Query("SELECT * FROM payment_proofs WHERE utr = :utr LIMIT 1")
    suspend fun getProofByUtr(utr: String): PaymentProof?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProof(proof: PaymentProof): Long

    @Update
    suspend fun updateProof(proof: PaymentProof)
}

@Dao
interface CommissionDao {
    @Query("SELECT * FROM commissions ORDER BY createdAt DESC")
    fun getAllCommissionsFlow(): Flow<List<Commission>>

    @Query("SELECT * FROM commissions WHERE referrerUserId = :referrerId ORDER BY createdAt DESC")
    fun getCommissionsByReferrerFlow(referrerId: Long): Flow<List<Commission>>

    @Query("SELECT * FROM commissions WHERE orderId = :orderId LIMIT 1")
    suspend fun getCommissionByOrderId(orderId: Long): Commission?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommission(commission: Commission): Long

    @Update
    suspend fun updateCommission(commission: Commission)
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets WHERE userId = :userId LIMIT 1")
    suspend fun getWalletByUserId(userId: Long): Wallet?

    @Query("SELECT * FROM wallets WHERE userId = :userId LIMIT 1")
    fun getWalletByUserIdFlow(userId: Long): Flow<Wallet?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWallet(wallet: Wallet)
}

@Dao
interface WithdrawalDao {
    @Query("SELECT * FROM withdrawals ORDER BY createdAt DESC")
    fun getAllWithdrawalsFlow(): Flow<List<Withdrawal>>

    @Query("SELECT * FROM withdrawals WHERE userId = :userId ORDER BY createdAt DESC")
    fun getWithdrawalsByUserIdFlow(userId: Long): Flow<List<Withdrawal>>

    @Query("SELECT * FROM withdrawals WHERE id = :id LIMIT 1")
    suspend fun getWithdrawalById(id: Long): Withdrawal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWithdrawal(withdrawal: Withdrawal): Long

    @Update
    suspend fun updateWithdrawal(withdrawal: Withdrawal)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun getAllReviewsFlow(): Flow<List<Review>>

    @Query("SELECT * FROM reviews WHERE productId = :prodId ORDER BY createdAt DESC")
    fun getReviewsForProductFlow(prodId: Long): Flow<List<Review>>

    @Query("SELECT * FROM reviews WHERE productId = :prodId AND status = 'APPROVED' ORDER BY createdAt DESC")
    fun getApprovedReviewsForProductFlow(prodId: Long): Flow<List<Review>>

    @Query("SELECT * FROM reviews WHERE id = :id LIMIT 1")
    suspend fun getReviewById(id: Long): Review?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: Review): Long

    @Update
    suspend fun updateReview(review: Review)

    @Delete
    suspend fun deleteReview(review: Review)
}

@Dao
interface EmailNotificationDao {
    @Query("SELECT * FROM email_notifications ORDER BY sentAt DESC")
    fun getAllNotificationsFlow(): Flow<List<EmailNotification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: EmailNotification): Long
}

