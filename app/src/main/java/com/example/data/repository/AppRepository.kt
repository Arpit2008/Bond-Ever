package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.db.AppDatabase
import com.example.data.dao.*
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppRepository(context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val userDao = db.userDao()
    private val productDao = db.productDao()
    private val orderDao = db.orderDao()
    private val paymentProofDao = db.paymentProofDao()
    private val commissionDao = db.commissionDao()
    private val walletDao = db.walletDao()
    private val withdrawalDao = db.withdrawalDao()
    private val reviewDao = db.reviewDao()
    private val emailNotificationDao = db.emailNotificationDao()

    private val sharedPrefs: SharedPreferences = context.getSharedPreferences("referral_shop_prefs", Context.MODE_PRIVATE)

    // Current Session State
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    init {
        // Restore session from cache on launch
        val cachedUserId = sharedPrefs.getLong("logged_in_user_id", -1L)
        if (cachedUserId != -1L) {
            CoroutineScope(Dispatchers.IO).launch {
                val user = userDao.getUserById(cachedUserId)
                _currentUser.value = user
            }
        }

        // Seed default products if database is empty
        CoroutineScope(Dispatchers.IO).launch {
            seedInitialProducts()
            seedDemoUsers()
        }
    }

    // --- Authentication ---
    suspend fun register(name: String, email: String, mobile: String, passwordRaw: String, customRefCode: String? = null): Result<User> = withContext(Dispatchers.IO) {
        if (userDao.getUserByEmail(email) != null) {
            return@withContext Result.failure(Exception("Email already registered"))
        }

        // Generate clean referral code (based on name uppercase + random letters)
        val cleanName = name.replace("\\s".toRegex(), "").take(5).uppercase()
        val randomNum = (100..999).random()
        val referralCode = "${cleanName}${randomNum}"

        val newUser = User(
            name = name,
            email = email,
            mobile = mobile,
            passwordHash = passwordRaw, // Simulated simple secure hash / raw check
            referralCode = referralCode
        )

        val id = userDao.insertUser(newUser)
        val createdUser = newUser.copy(id = id)

        // Initialize wallet
        walletDao.saveWallet(Wallet(userId = id))

        // Trigger Email Notification
        sendEmailNotification(
            recipientEmail = email,
            eventType = "USER_REGISTRATION",
            subject = "Welcome to Affiliate Shop family, $name!",
            messageBody = "Hi $name,\n\nCongratulations! Your account has been registered successfully. Your affiliate invite reference code is [ $referralCode ].\n\nStart sharing customized product URLs right from your Partner Hub and receive an instant 60% commission credit on every user purchase!\n\nBest Regards,\nAffiliate Shop Team"
        )

        // Auto login
        _currentUser.value = createdUser
        sharedPrefs.edit().putLong("logged_in_user_id", id).apply()

        // Handle referral link cookie/tracking connection
        customRefCode?.let { ref ->
            if (ref != referralCode) {
                // Store in user state / check
            }
        }

        Result.success(createdUser)
    }

    suspend fun login(email: String, passwordRaw: String): Result<User> = withContext(Dispatchers.IO) {
        val user = userDao.getUserByEmail(email)
        if (user == null || user.passwordHash != passwordRaw) {
            return@withContext Result.failure(Exception("Invalid email or password"))
        }
        if (user.isSuspended) {
            return@withContext Result.failure(Exception("This account is suspended for policy violations."))
        }

        _currentUser.value = user
        sharedPrefs.edit().putLong("logged_in_user_id", user.id).apply()
        Result.success(user)
    }

    fun logout() {
        _currentUser.value = null
        sharedPrefs.edit().remove("logged_in_user_id").apply()
    }

    // --- Active Referral Link / Cookie Tracking ---
    // Simulates cookie / localStorage 30-day tracking in Android SharedPreferences
    fun saveReferralCookie(code: String) {
        val expiryTime = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000) // 30 days
        sharedPrefs.edit().apply {
            putString("referred_by_code", code)
            putLong("referred_by_expiry", expiryTime)
            apply()
        }
    }

    fun getActiveReferralCode(): String? {
        val code = sharedPrefs.getString("referred_by_code", null)
        val expiry = sharedPrefs.getLong("referred_by_expiry", 0L)
        if (code != null && System.currentTimeMillis() < expiry) {
            return code
        }
        return null
    }

    fun clearReferralCookie() {
        sharedPrefs.edit().remove("referred_by_code").remove("referred_by_expiry").apply()
    }

    // Configurable tracking days
    fun getReferralTrackingDays(): Int {
        return sharedPrefs.getInt("referral_tracking_days", 30)
    }

    fun setReferralTrackingDays(days: Int) {
        sharedPrefs.edit().putInt("referral_tracking_days", days).apply()
    }

    // --- Products ---
    fun getAllProducts(): Flow<List<Product>> = productDao.getAllProductsFlow()

    suspend fun getProduct(id: Long): Product? = withContext(Dispatchers.IO) {
        productDao.getProductById(id)
    }

    suspend fun addProduct(product: Product) = withContext(Dispatchers.IO) {
        productDao.insertProduct(product)
    }

    suspend fun updateProduct(product: Product) = withContext(Dispatchers.IO) {
        productDao.updateProduct(product)
    }

    suspend fun deleteProduct(product: Product) = withContext(Dispatchers.IO) {
        productDao.deleteProduct(product)
    }

    // --- Orders & Checkout Flow ---
    suspend fun checkout(
        name: String,
        mobile: String,
        address: String,
        cartItems: List<Pair<Product, Int>>,
        shippingFee: Double = 0.0
    ): Result<Order> = withContext(Dispatchers.IO) {
        val subtotal = cartItems.sumOf { it.first.price * it.second }
        val total = subtotal + shippingFee

        // Locate referrer
        var referrerId: Long? = null
        val activeRefCode = getActiveReferralCode()
        if (activeRefCode != null) {
            val referrerUser = userDao.getUserByReferralCode(activeRefCode)
            if (referrerUser != null) {
                // Ensure customer isn't referring themselves
                val currentId = _currentUser.value?.id
                if (referrerUser.id != currentId) {
                    referrerId = referrerUser.id
                }
            }
        }

        val newOrder = Order(
            customerUserId = _currentUser.value?.id,
            customerName = name,
            customerMobile = mobile,
            customerAddress = address,
            totalAmount = total,
            shippingFee = shippingFee,
            status = "CREATED",
            referrerUserId = referrerId
        )

        val orderId = orderDao.insertOrder(newOrder)

        // Save order items
        for (item in cartItems) {
            orderDao.insertOrderItem(
                OrderItem(
                    orderId = orderId,
                    productId = item.first.id,
                    productName = item.first.name,
                    qty = item.second,
                    price = item.first.price
                )
            )
        }

        // Trigger Order Confirmation Email
        val userEmail = _currentUser.value?.email ?: "guest@example.com"
        val itemsListStr = cartItems.joinToString("\n") { " - ${it.first.name} (Qty: ${it.second}, Price: ₹${it.first.price})" }
        sendEmailNotification(
            recipientEmail = userEmail,
            eventType = "ORDER_CONFIRMATION",
            subject = "Order #$orderId Confirmed!",
            messageBody = "Hi $name,\n\nWe have received your order #$orderId.\n\nSummary of items purchased:\n$itemsListStr\n\nShipping Fee: ₹$shippingFee\nTotal Payable Outlay: ₹$total\n\nPlease submit your UPI/receipt transaction proof under your active orders dashboard so that our verification team can approve and hand over your items immediately!\n\nBest Regards,\nAffiliate Shop Team"
        )

        Result.success(newOrder.copy(id = orderId))
    }

    fun getAllOrders(): Flow<List<Order>> = orderDao.getAllOrdersFlow()

    fun getMyOrdersFlow(userId: Long): Flow<List<Order>> = orderDao.getOrdersByUserIdFlow(userId)

    suspend fun getOrderById(id: Long): Order? = withContext(Dispatchers.IO) {
        orderDao.getOrderById(id)
    }

    fun getOrderItemsFlow(orderId: Long): Flow<List<OrderItem>> = orderDao.getOrderItemsFlow(orderId)

    suspend fun getOrderItemsDirect(orderId: Long): List<OrderItem> = withContext(Dispatchers.IO) {
        orderDao.getOrderItemsDirect(orderId)
    }

    // --- Payment Verification ---
    suspend fun submitPaymentProof(
        orderId: Long,
        utr: String,
        screenshotUri: String,
        paidAmount: Double
    ): Result<PaymentProof> = withContext(Dispatchers.IO) {
        // UTR Uniqueness Check: Mandatory rule to prevent duplicate proofs
        val existingProof = paymentProofDao.getProofByUtr(utr)
        if (existingProof != null) {
            return@withContext Result.failure(Exception("This UTR has already been submitted for verification."))
        }

        val newProof = PaymentProof(
            orderId = orderId,
            utr = utr,
            screenshotPath = screenshotUri,
            paidAmount = paidAmount,
            status = "PENDING"
        )

        paymentProofDao.insertProof(newProof)

        // Update Order Status to PENDING_VERIFICATION
        val order = orderDao.getOrderById(orderId)
        if (order != null) {
            orderDao.updateOrder(order.copy(status = "PENDING_VERIFICATION"))
        }

        Result.success(newProof)
    }

    suspend fun getPaymentProofForOrder(orderId: Long): PaymentProof? = withContext(Dispatchers.IO) {
        paymentProofDao.getProofByOrderId(orderId)
    }

    fun getAllPaymentProofs(): Flow<List<PaymentProof>> = paymentProofDao.getAllPaymentProofsFlow()

    // --- MAIN ACTION: APPROVE / REJECT ORDER & COMMISSIONS ---
    suspend fun processOrderVerification(
        orderId: Long,
        approve: Boolean,
        reason: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val order = orderDao.getOrderById(orderId) ?: return@withContext Result.failure(Exception("Order not found"))
        val proof = paymentProofDao.getProofByOrderId(orderId)
        val customerUser = order.customerUserId?.let { userDao.getUserById(it) }
        val customerEmail = customerUser?.email ?: "customer@example.com"

        if (approve) {
            // Check if proof exists, update status
            proof?.let {
                paymentProofDao.updateProof(it.copy(status = "APPROVED", verifiedAt = System.currentTimeMillis()))
            }

            // Update order status: Either physical (moves to "SHIPPED") or digital (moves to "DELIVERED" automatically)
            // Determine based on item's type
            val items = orderDao.getOrderItemsDirect(orderId)
            var hasPhysical = false
            for (item in items) {
                val prod = productDao.getProductById(item.productId)
                if (prod != null && prod.productType == "PHYSICAL") {
                    hasPhysical = true
                }
            }
            val finalStatus = if (hasPhysical) "SHIPPED" else "DELIVERED"

            orderDao.updateOrder(order.copy(
                status = finalStatus,
                approvedAt = System.currentTimeMillis()
            ))

            // Trigger Customer Notification for Delivery
            sendEmailNotification(
                recipientEmail = customerEmail,
                eventType = "ORDER_STATUS_UPDATE",
                subject = "Order #$orderId Approved & Processing",
                messageBody = "Hi ${order.customerName},\n\nGreat news! Your payment verification for order #$orderId has been APPROVED by site administration.\n\nYour order is now marked as $finalStatus. Your delivery/shipping process has started!\n\nThank you for choosing us!\n\nBest Regards,\nAffiliate Shop Team"
            )

            // CRITICAL SYSTEM COMMISSION RULE: 60% Commision generated after order status APPROVED
            if (order.referrerUserId != null) {
                val referrerId = order.referrerUserId
                // Avoid double-generation
                val existingCommission = commissionDao.getCommissionByOrderId(orderId)
                if (existingCommission == null) {
                    val commissionAmount = order.totalAmount * 0.60
                    val commission = Commission(
                        orderId = orderId,
                        referrerUserId = referrerId,
                        commissionPercent = 60.0,
                        commissionAmount = commissionAmount,
                        status = "AVAILABLE"
                    )
                    commissionDao.insertCommission(commission)

                    // Credit Wallet Balances
                    val wallet = walletDao.getWalletByUserId(referrerId) ?: Wallet(userId = referrerId)
                    walletDao.saveWallet(wallet.copy(
                        totalEarned = wallet.totalEarned + commissionAmount,
                        withdrawableBalance = wallet.withdrawableBalance + commissionAmount
                    ))

                    // Trigger Commission Earned Email Notification
                    val referrerUser = userDao.getUserById(referrerId)
                    if (referrerUser != null) {
                        sendEmailNotification(
                            recipientEmail = referrerUser.email,
                            eventType = "COMMISSION_EARNED",
                            subject = "You Earned a Commission! ₹$commissionAmount",
                            messageBody = "Hi ${referrerUser.name},\n\nFantastic news! A customer completed their payment using your affiliate link, generating an order purchase total of ₹${order.totalAmount}!\n\nAs our registered affiliate partner, you are allocated a 60% share, amounting to ₹$commissionAmount credited instantly into your withdrawable wallet.\n\nLog in and visit your Partner dashboard to check your updated ledger and submit a payout disburse request!\n\nBest Regards,\nAffiliate Shop Team"
                        )
                    }
                }
            }
        } else {
            // Reject order
            proof?.let {
                paymentProofDao.updateProof(it.copy(
                    status = "REJECTED",
                    adminReason = reason,
                    verifiedAt = System.currentTimeMillis()
                ))
            }
            orderDao.updateOrder(order.copy(status = "REJECTED"))

            // Trigger Customer Notification for Rejection
            sendEmailNotification(
                recipientEmail = customerEmail,
                eventType = "ORDER_STATUS_UPDATE",
                subject = "Order #$orderId Payment Proof Declined",
                messageBody = "Hi ${order.customerName},\n\nWe regret to inform you that your payment verification proof for order #$orderId has been DECLINED by our audit team.\n\nReason for Rejection: ${reason ?: "Incomplete/Inaccurate proof of transfer"}\n\nPlease visit your Orders Tab inside Affiliate Shop to upload a valid transaction screenshot or corrected receipt reference.\n\nBest Regards,\nAffiliate Shop Team"
            )
        }

        Result.success(true)
    }

    suspend fun getWalletForUser(userId: Long): Wallet = withContext(Dispatchers.IO) {
        walletDao.getWalletByUserId(userId) ?: Wallet(userId = userId).also { walletDao.saveWallet(it) }
    }

    fun getWalletFlow(userId: Long): Flow<Wallet?> {
        return walletDao.getWalletByUserIdFlow(userId)
    }

    fun getMyCommissionsFlow(referrerId: Long): Flow<List<Commission>> = commissionDao.getCommissionsByReferrerFlow(referrerId)

    fun getAllCommissionsFlow(): Flow<List<Commission>> = commissionDao.getAllCommissionsFlow()

    // --- Withdrawals ---
    fun getMyWithdrawalsFlow(userId: Long): Flow<List<Withdrawal>> = withdrawalDao.getWithdrawalsByUserIdFlow(userId)

    fun getAllWithdrawalsFlow(): Flow<List<Withdrawal>> = withdrawalDao.getAllWithdrawalsFlow()

    suspend fun requestWithdrawal(
        userId: Long,
        amount: Double,
        method: String,
        details: String
    ): Result<Withdrawal> = withContext(Dispatchers.IO) {
        val wallet = walletDao.getWalletByUserId(userId) ?: return@withContext Result.failure(Exception("Wallet not found"))

        // Minimum Withdrawal restriction (Default ₹500 - configurable in SharedPreferences safely)
        val minLimit = sharedPrefs.getFloat("min_withdrawal_limit", 500f).toDouble()
        if (amount < minLimit) {
            return@withContext Result.failure(Exception("Minimum withdrawal request is ₹$minLimit"))
        }

        if (wallet.withdrawableBalance < amount) {
            return@withContext Result.failure(Exception("Insufficient withdrawable balance."))
        }

        // Deduct from withdrawable balance immediately. (Deduct to avoid double withdrawal / safe accounting)
        walletDao.saveWallet(wallet.copy(
            withdrawableBalance = wallet.withdrawableBalance - amount
        ))

        val withdrawal = Withdrawal(
            userId = userId,
            amount = amount,
            method = method,
            payoutDetails = details,
            status = "PENDING"
        )

        val id = withdrawalDao.insertWithdrawal(withdrawal)

        // Trigger Email Notification
        val user = userDao.getUserById(userId)
        if (user != null) {
            sendEmailNotification(
                recipientEmail = user.email,
                eventType = "WITHDRAWAL_SUBMITTED",
                subject = "Payout Claim Filed - ₹$amount",
                messageBody = "Hi ${user.name},\n\nWe have successfully received your payout request for ₹$amount.\n\nPayout Coordinates:\n - Method: $method\n - Details: $details\n\nYour request is currently sitting in PENDING verification. Our finance desk will audit your claims, verify coordinates, and process the instant direct credit.\n\nThank you for partnering with us!\n\nBest Regards,\nAffiliate Shop Team"
            )
        }

        Result.success(withdrawal.copy(id = id))
    }

    // Process payout (approve/reject/payout)
    suspend fun processWithdrawal(
        withdrawalId: Long,
        approve: Boolean,
        payoutUtr: String? = null,
        rejectReason: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val withdrawal = withdrawalDao.getRuleBasedWithdrawal(withdrawalId) ?: return@withContext Result.failure(Exception("Withdrawal not found"))
        if (withdrawal.status != "PENDING") {
            return@withContext Result.failure(Exception("Withdrawal has already been processed."))
        }

        val wallet = walletDao.getWalletByUserId(withdrawal.userId) ?: return@withContext Result.failure(Exception("Wallet not found"))
        val user = userDao.getUserById(withdrawal.userId)
        val userEmail = user?.email ?: "partner@example.com"
        val userName = user?.name ?: "Partner"

        if (approve) {
            if (payoutUtr.isNullOrBlank()) {
                return@withContext Result.failure(Exception("Payout Transaction UTR is mandatory to mark as PAID."))
            }
            // Approve. Status becomes PAID
            withdrawalDao.updateWithdrawal(withdrawal.copy(
                status = "PAID",
                payoutUtr = payoutUtr,
                processedAt = System.currentTimeMillis()
            ))

            // Add amount permanently to total withdrawn
            walletDao.saveWallet(wallet.copy(
                totalWithdrawn = wallet.totalWithdrawn + withdrawal.amount
            ))

            // Trigger Email Notification
            sendEmailNotification(
                recipientEmail = userEmail,
                eventType = "WITHDRAWAL_PROCESSED",
                subject = "Earnings Disbursed! ₹${withdrawal.amount}",
                messageBody = "Hi $userName,\n\nCongratulations! Your payout request for ₹${withdrawal.amount} has been APPROVED and successfully disbursed!\n\nTransaction Reference UTR Code:\n$payoutUtr\n\nPlease check your linked UPI ID or Bank Account balance coordinates.\n\nThank you for partnering with us!\n\nBest Regards,\nAffiliate Shop Team"
            )
        } else {
            // Reject. Return balance back to user's wallet
            withdrawalDao.updateWithdrawal(withdrawal.copy(
                status = "REJECTED",
                adminReason = rejectReason,
                processedAt = System.currentTimeMillis()
            ))

            walletDao.saveWallet(wallet.copy(
                withdrawableBalance = wallet.withdrawableBalance + withdrawal.amount
            ))

            // Trigger Email Notification
            sendEmailNotification(
                recipientEmail = userEmail,
                eventType = "WITHDRAWAL_PROCESSED",
                subject = "Payout Claim Rejection - ₹${withdrawal.amount}",
                messageBody = "Hi $userName,\n\nWe regret to advise that your payout claim for ₹${withdrawal.amount} was not approved for dispatch.\n\nReason for Rejection:\n${rejectReason ?: "Inaccurate payout coordinates/invalid UPI ID"}\n\nThe funds (₹${withdrawal.amount}) have been fully restored back into your withdrawable wallet. Please review and submit a fresh claim with corrected account details.\n\nBest Regards,\nAffiliate Shop Team"
            )
        }

        Result.success(true)
    }

    // --- Helper for DAO ---
    private suspend fun WithdrawalDao.getRuleBasedWithdrawal(id: Long): Withdrawal? {
        return getWithdrawalById(id)
    }

    // --- Admin Config Management ---
    fun getMinWithdrawalLimit(): Double {
        return sharedPrefs.getFloat("min_withdrawal_limit", 500f).toDouble()
    }

    fun setMinWithdrawalLimit(limit: Double) {
        sharedPrefs.edit().putFloat("min_withdrawal_limit", limit.toFloat()).apply()
    }

    // --- User Audit / Suspension (Fraud flags) ---
    fun getAllUsersFlow(): Flow<List<User>> = userDao.getAllUsersFlow()

    suspend fun toggleUserSuspension(userId: Long): Result<Boolean> = withContext(Dispatchers.IO) {
        val user = userDao.getUserById(userId) ?: return@withContext Result.failure(Exception("User not found"))
        val isSuspendedState = !user.isSuspended
        userDao.updateUser(user.copy(isSuspended = isSuspendedState))
        Result.success(isSuspendedState)
    }

    // --- Email Notifications ---
    suspend fun sendEmailNotification(recipientEmail: String, eventType: String, subject: String, messageBody: String) {
        val notification = EmailNotification(
            recipientEmail = recipientEmail,
            eventType = eventType,
            subject = subject,
            messageBody = messageBody
        )
        emailNotificationDao.insertNotification(notification)
        android.util.Log.d("EmailNotificationSystem", "[SENT EMAIL] To: $recipientEmail | Event: $eventType | Subject: $subject")
    }

    fun getAllNotificationsFlow(): Flow<List<EmailNotification>> = emailNotificationDao.getAllNotificationsFlow()

    // --- Reviews and Moderation ---
    fun getAllReviewsFlow(): Flow<List<Review>> = reviewDao.getAllReviewsFlow()
    fun getReviewsForProductFlow(prodId: Long): Flow<List<Review>> = reviewDao.getReviewsForProductFlow(prodId)
    fun getApprovedReviewsForProductFlow(prodId: Long): Flow<List<Review>> = reviewDao.getApprovedReviewsForProductFlow(prodId)

    suspend fun submitReview(productId: Long, userId: Long, userName: String, rating: Int, comment: String) = withContext(Dispatchers.IO) {
        val review = Review(
            productId = productId,
            userId = userId,
            userName = userName,
            rating = rating,
            comment = comment,
            status = "PENDING" // Starts as PENDING for admin moderation
        )
        reviewDao.insertReview(review)
    }

    suspend fun moderateReview(reviewId: Long, approve: Boolean) = withContext(Dispatchers.IO) {
        val review = reviewDao.getReviewById(reviewId)
        if (review != null) {
            val updatedStatus = if (approve) "APPROVED" else "REJECTED"
            reviewDao.updateReview(review.copy(status = updatedStatus))
        }
    }

    suspend fun deleteReview(reviewId: Long) = withContext(Dispatchers.IO) {
        val review = reviewDao.getReviewById(reviewId)
        if (review != null) {
            reviewDao.deleteReview(review)
        }
    }

    // --- Seeding Methods ---
    private suspend fun seedInitialProducts() {
        val currentList = productDao.getAllProductsFlow().firstOrNull() ?: emptyList()
        if (currentList.isEmpty()) {
            val initial = listOf(
                Product(
                    name = "Premium Material 3 Android UI Kit",
                    price = 1299.00,
                    stock = 99,
                    category = "Digital Assets",
                    description = "A pristine bundle of custom-styled components, standard responsive flows, and theme presets for high-performance Jetpack Compose applications.",
                    imageUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=500&auto=format&fit=crop",
                    productType = "DIGITAL",
                    deliveryLink = "https://example.com/downloads/premium-compose-ui-kit.zip"
                ),
                Product(
                    name = "Ultimate Kotlin & Compose Handbook",
                    price = 499.00,
                    stock = 500,
                    category = "E-Books",
                    description = "Master building beautiful production-ready responsive Android apps under edge-to-edge constraints. Contains detailed visual architecture explanations.",
                    imageUrl = "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=500&auto=format&fit=crop",
                    productType = "DIGITAL",
                    deliveryLink = "https://example.com/downloads/kotlin-compose-ebook.pdf"
                ),
                Product(
                    name = "Minimalist Stainless Matte Flask",
                    price = 899.00,
                    stock = 25,
                    category = "Accessories",
                    description = "Double-wall insulated 750ml flask with scratch-resistant matte coat. Perfect for workspace hydration and premium style pairing.",
                    imageUrl = "https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=500&auto=format&fit=crop",
                    productType = "PHYSICAL"
                ),
                Product(
                    name = "Premium Felt Ergonomic Desk Mat",
                    price = 1499.00,
                    stock = 15,
                    category = "Workspace",
                    description = "Eco-friendly natural wool felt surface in space-grey with non-slip cork backing. Adds dramatic tactile depth and visual negative space to your office.",
                    imageUrl = "https://images.unsplash.com/photo-1585776245991-cf89dd7fc73a?w=500&auto=format&fit=crop",
                    productType = "PHYSICAL"
                ),
                Product(
                    name = "Custom Dual-Tone PBT Mechanical Keycaps",
                    price = 2499.00,
                    stock = 8,
                    category = "Workspace",
                    description = "Premium dye-sublimated cherry profile custom caps in neutral slate and light cream accents. Exceptional durability and crisp font typography.",
                    imageUrl = "https://images.unsplash.com/photo-1618384887929-16ec33fab9ef?w=500&auto=format&fit=crop",
                    productType = "PHYSICAL"
                )
            )
            for (prod in initial) {
                productDao.insertProduct(prod)
            }
        }
    }

    private suspend fun seedDemoUsers() {
        val currentList = userDao.getAllUsersFlow().firstOrNull() ?: emptyList()
        if (currentList.none { it.email == "arpit@admin.com" }) {
            // Seed a master admin / user
            val adminUser = User(
                name = "Owner Arpita",
                email = "arpit@admin.com",
                mobile = "+919876543210",
                passwordHash = "admin123",
                referralCode = "ARPIT123"
            )
            val adminId = userDao.insertUser(adminUser)
            walletDao.saveWallet(Wallet(userId = adminId))

            // Seed an affiliate user
            val affiliateUser = User(
                name = "John Affiliate",
                email = "john@ref.com",
                mobile = "+919999888877",
                passwordHash = "user123",
                referralCode = "JOHN777"
            )
            val affId = userDao.insertUser(affiliateUser)
            walletDao.saveWallet(Wallet(userId = affId, totalEarned = 1500.0, withdrawableBalance = 1000.0, totalWithdrawn = 500.0))
        }
    }
}
