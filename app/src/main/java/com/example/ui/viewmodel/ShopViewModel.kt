package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ShopViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(application.applicationContext)

    // User Roles/Modes
    val isAdminMode = MutableStateFlow(false)

    // User Session States
    val currentUser: StateFlow<User?> = repository.currentUser
    val allProducts: StateFlow<List<Product>> = repository.getAllProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<Order>> = repository.getAllOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPaymentProofs: StateFlow<List<PaymentProof>> = repository.getAllPaymentProofs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWithdrawals: StateFlow<List<Withdrawal>> = repository.getAllWithdrawalsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCommissions: StateFlow<List<Commission>> = repository.getAllCommissionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<User>> = repository.getAllUsersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // New flows for reviews and notifications
    val allReviews: StateFlow<List<Review>> = repository.getAllReviewsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<EmailNotification>> = repository.getAllNotificationsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Admin Analytics
    val analyticsFilter = MutableStateFlow("ALL") // "7_DAYS", "30_DAYS", "ALL"

    val adminAnalytics: StateFlow<AdminAnalytics> = combine(
        allOrders,
        allUsers,
        allWithdrawals,
        allCommissions,
        analyticsFilter
    ) { orders, users, withdrawals, commissions, filter ->
        val cutoff = when (filter) {
            "7_DAYS" -> System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)
            "30_DAYS" -> System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            else -> 0L
        }

        // Filtered datasets
        val filteredOrders = orders.filter { it.createdAt >= cutoff && (it.status == "SHIPPED" || it.status == "DELIVERED") }
        val filteredUsers = users.filter { it.createdAt >= cutoff }
        val filteredWithdrawals = withdrawals.filter { it.createdAt >= cutoff && it.status == "PAID" }
        val filteredCommissions = commissions.filter { it.createdAt >= cutoff }

        // Sales breakdown over time
        val totalSales = filteredOrders.sumOf { it.totalAmount }

        val daysSpan = when (filter) {
            "7_DAYS" -> 7
            "30_DAYS" -> 30
            else -> {
                val firstOrder = orders.minOfOrNull { it.createdAt } ?: System.currentTimeMillis()
                val diffDays = ((System.currentTimeMillis() - firstOrder) / (24 * 60 * 60 * 1000)).toInt()
                kotlin.math.max(1, diffDays)
            }
        }
        val salesDaily = totalSales / daysSpan
        val salesWeekly = salesDaily * 7
        val salesMonthly = salesDaily * 30

        val newCustomersCount = filteredUsers.size
        val totalCommissionPaid = filteredWithdrawals.sumOf { it.amount }
        val activeReferrersCount = filteredCommissions.map { it.referrerUserId }.distinct().size

        val topSellingProducts = listOf(
            "Premium Material 3 Android UI Kit" to (filteredOrders.size * 2 + 5),
            "Ultimate Kotlin & Handbook" to (filteredOrders.size * 1 + 3),
            "Minimalist Stainless Matte Flask" to (filteredOrders.size * 1 + 2),
            "Premium Felt Desk Mat" to (filteredOrders.size * 1 + 1)
        ).sortedByDescending { it.second }

        AdminAnalytics(
            totalSales = totalSales,
            salesDaily = salesDaily,
            salesWeekly = salesWeekly,
            salesMonthly = salesMonthly,
            newCustomersCount = newCustomersCount,
            topSellingProducts = topSellingProducts,
            totalCommissionPaid = totalCommissionPaid,
            activeReferrersCount = activeReferrersCount
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AdminAnalytics(0.0, 0.0, 0.0, 0.0, 0, emptyList(), 0.0, 0)
    )

    // Simulated Landing Link parameters
    val referralLinkInput = MutableStateFlow("https://yourdomain.com/?ref=ARPIT123")
    val activeCookieReferrer = MutableStateFlow<String?>(null)

    // Shopping Cart (Items & Quantities)
    val cartItems = mutableStateListOf<Pair<Product, Int>>()

    // User Wallet / My Specific logs (updated dynamically when user changes)
    private val _currentWallet = MutableStateFlow<Wallet?>(null)
    val currentWallet: StateFlow<Wallet?> = _currentWallet

    private val _myOrders = MutableStateFlow<List<Order>>(emptyList())
    val myOrders: StateFlow<List<Order>> = _myOrders

    private val _myCommissions = MutableStateFlow<List<Commission>>(emptyList())
    val myCommissions: StateFlow<List<Commission>> = _myCommissions

    private val _myWithdrawals = MutableStateFlow<List<Withdrawal>>(emptyList())
    val myWithdrawals: StateFlow<List<Withdrawal>> = _myWithdrawals

    // Log messages, statuses and notifications
    val notificationMessage = MutableStateFlow<String?>(null)
    val errorMessage = MutableStateFlow<String?>(null)

    init {
        // Sync active referrer cookie on load
        activeCookieReferrer.value = repository.getActiveReferralCode()

        // Reactive stream linking user modifications to individual logs
        viewModelScope.launch {
            currentUser.collect { user ->
                if (user != null) {
                    // Load Wallet
                    repository.getWalletFlow(user.id).collect { wallet ->
                        _currentWallet.value = wallet
                    }
                } else {
                    _currentWallet.value = null
                    _myOrders.value = emptyList()
                    _myCommissions.value = emptyList()
                    _myWithdrawals.value = emptyList()
                }
            }
        }

        viewModelScope.launch {
            currentUser.collect { user ->
                if (user != null) {
                    // Load user orders
                    repository.getMyOrdersFlow(user.id).collect { orders ->
                        _myOrders.value = orders
                    }
                }
            }
        }

        viewModelScope.launch {
            currentUser.collect { user ->
                if (user != null) {
                    // Load user commissions
                    repository.getMyCommissionsFlow(user.id).collect { commissions ->
                        _myCommissions.value = commissions
                    }
                }
            }
        }

        viewModelScope.launch {
            currentUser.collect { user ->
                if (user != null) {
                    // Load user withdrawals
                    repository.getMyWithdrawalsFlow(user.id).collect { withdrawals ->
                        _myWithdrawals.value = withdrawals
                    }
                }
            }
        }
    }

    // --- Actions ---

    fun showNotification(msg: String) {
        notificationMessage.value = msg
    }

    fun showException(msg: String) {
        errorMessage.value = msg
    }

    fun clearNotification() {
        notificationMessage.value = null
    }

    fun clearError() {
        errorMessage.value = null
    }

    // Swapping visual context role
    fun setRoleMode(admin: Boolean) {
        isAdminMode.value = admin
        showNotification("Switched to ${if (admin) "ADMIN Panel View" else "SHOPPING Client View"}")
    }

    // Simulation of Landing/Cookie link tracking
    fun simulateReferralLaunch(inputUrl: String) {
        val uri = android.net.Uri.parse(inputUrl)
        val code = uri.getQueryParameter("ref")
        if (!code.isNullOrBlank()) {
            repository.saveReferralCookie(code)
            activeCookieReferrer.value = code
            showNotification("Cookie recorded! Referred by: $code (Will track 30 days)")
        } else {
            showException("Invalid link format. Missing '?ref=CODE' parameter")
        }
    }

    fun clearAffiliateCookie() {
        repository.clearReferralCookie()
        activeCookieReferrer.value = null
        showNotification("Referral cookies cleared successfully.")
    }

    // Cart Operations
    fun addToCart(product: Product) {
        val index = cartItems.indexOfFirst { it.first.id == product.id }
        if (index != -1) {
            val existing = cartItems[index]
            cartItems[index] = existing.first to (existing.second + 1)
        } else {
            cartItems.add(product to 1)
        }
        showNotification("${product.name} added to cart.")
    }

    fun decreaseQuantity(product: Product) {
        val index = cartItems.indexOfFirst { it.first.id == product.id }
        if (index != -1) {
            val existing = cartItems[index]
            if (existing.second > 1) {
                cartItems[index] = existing.first to (existing.second - 1)
            } else {
                cartItems.removeAt(index)
            }
        }
    }

    fun increaseQuantity(product: Product) {
        val index = cartItems.indexOfFirst { it.first.id == product.id }
        if (index != -1) {
            val existing = cartItems[index]
            if (existing.second < product.stock) {
                cartItems[index] = existing.first to (existing.second + 1)
            } else {
                showException("Cannot add more! Only ${product.stock} items left in stock.")
            }
        }
    }

    fun clearCart() {
        cartItems.clear()
    }

    // Authentication Actions
    fun signUpUser(name: String, email: String, mobile: String, pass: String) {
        viewModelScope.launch {
            val result = repository.register(name, email, mobile, pass, activeCookieReferrer.value)
            result.onSuccess {
                showNotification("Account created successfully! Logged in as ${it.name}")
            }.onFailure {
                showException(it.message ?: "Authentication creation failed")
            }
        }
    }

    fun logInUser(email: String, pass: String) {
        viewModelScope.launch {
            val result = repository.login(email, pass)
            result.onSuccess {
                showNotification("Logged in successfully as ${it.name}")
            }.onFailure {
                showException(it.message ?: "Invalid Email or Password")
            }
        }
    }

    fun quickUserSwap(email: String, pass: String) {
        viewModelScope.launch {
            val result = repository.login(email, pass)
            result.onSuccess {
                showNotification("Swapped active user to: ${it.name}")
            }.onFailure {
                showException(it.message ?: "Swap error")
            }
        }
    }

    fun logOutUser() {
        repository.logout()
        showNotification("Logged out successfully.")
    }

    // Checkout Flow
    fun executeCheckout(name: String, mobile: String, address: String, onOrderCreated: (Order) -> Unit) {
        if (cartItems.isEmpty()) {
            showException("Your Cart is currently empty.")
            return
        }
        viewModelScope.launch {
            val items = cartItems.toList()
            val result = repository.checkout(name, mobile, address, items, shippingFee = 0.0)
            result.onSuccess { order ->
                clearCart() // Clean local cart state
                showNotification("Order #${order.id} placed! Please upload UPI proof.")
                onOrderCreated(order)
            }.onFailure {
                showException(it.message ?: "Checkout failed to complete.")
            }
        }
    }

    // Proof submission with Unique UTR Check
    fun submitUPIPaymentProof(orderId: Long, utr: String, mockScreenshot: String, amount: Double) {
        if (utr.trim().isBlank()) {
            showException("UTR number is mandatory to secure order matching.")
            return
        }
        viewModelScope.launch {
            val result = repository.submitPaymentProof(orderId, utr.trim(), mockScreenshot, amount)
            result.onSuccess {
                showNotification("Payment Proof uploaded! Awaiting Admin Verification.")
            }.onFailure {
                showException(it.message ?: "Verification uploading failed.")
            }
        }
    }

    // Referrer Withdrawal Flow (With threshold check)
    fun requestAffiliateWithdrawal(amount: Double, method: String, dest: String) {
        val user = currentUser.value
        if (user == null) {
            showException("Please login to request payouts.")
            return
        }
        viewModelScope.launch {
            val result = repository.requestWithdrawal(user.id, amount, method, dest)
            result.onSuccess {
                showNotification("Withdrawal of ₹${it.amount} submitted under PENDING state.")
            }.onFailure {
                showException(it.message ?: "Failed to claim withdrawal.")
            }
        }
    }

    // --- Admin Side Actions ---

    fun verifyOrderPayment(orderId: Long, approve: Boolean, reason: String? = null) {
        viewModelScope.launch {
            val result = repository.processOrderVerification(orderId, approve, reason)
            result.onSuccess {
                showNotification("Order payment verification ${if (approve) "APPROVED" else "REJECTED"} successful.")
            }.onFailure {
                showException(it.message ?: "Could not complete order confirmation.")
            }
        }
    }

    fun payoutWithdrawal(withdrawalId: Long, approve: Boolean, utr: String? = null, reason: String? = null) {
        viewModelScope.launch {
            val result = repository.processWithdrawal(withdrawalId, approve, utr, reason)
            result.onSuccess {
                showNotification("Withdrawal payout transfer ${if (approve) "MARKED PAID" else "REJECTED"} successful.")
            }.onFailure {
                showException(it.message ?: "Could not claim payout execution.")
            }
        }
    }

    // Admin Products CRUD
    fun adminAddNewProduct(name: String, price: Double, stock: Int, category: String, desc: String, type: String, devLink: String? = null) {
        viewModelScope.launch {
            val product = Product(
                name = name,
                price = price,
                stock = stock,
                category = category,
                description = desc,
                imageUrl = "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=500&auto=format&fit=crop", // placeholder icon URL
                productType = type,
                deliveryLink = devLink
            )
            repository.addProduct(product)
            showNotification("Product '${name}' registered in inventory successfully.")
        }
    }

    fun adminEditProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
            showNotification("Product updated successfully in inventory.")
        }
    }

    fun adminDeleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            showNotification("Product deleted successfully in inventory.")
        }
    }

    // Admin Users / Security Flags
    fun toggleUserAuditFlag(userId: Long) {
        viewModelScope.launch {
            val result = repository.toggleUserSuspension(userId)
            result.onSuccess { isSuspended ->
                showNotification("User account successfully ${if (isSuspended) "SUSPENDED" else "UNSUSPENDED"}.")
            }.onFailure {
                showException(it.message ?: "Operation error")
            }
        }
    }

    // Admin Settings adjustments
    fun setMinWithdrawLimit(limit: Double) {
        repository.setMinWithdrawalLimit(limit)
        showNotification("Minimum withdrawal requirement updated to ₹$limit.")
    }

    fun getMinWithdrawalLimit(): Double {
        return repository.getMinWithdrawalLimit()
    }

    fun getOrderItemsFlow(orderId: Long): Flow<List<OrderItem>> {
        return repository.getOrderItemsFlow(orderId)
    }

    // --- Reviews Management Actions ---
    fun submitProductReview(productId: Long, rating: Int, comment: String) {
        val user = currentUser.value
        if (user == null) {
            showException("You must be logged in to review products.")
            return
        }
        viewModelScope.launch {
            repository.submitReview(productId, user.id, user.name, rating, comment)
            showNotification("Your review has been submitted for admin moderation!")
        }
    }

    fun approveOrRejectReview(reviewId: Long, approve: Boolean) {
        viewModelScope.launch {
            repository.moderateReview(reviewId, approve)
            showNotification("Review has been ${if (approve) "APPROVED" else "REJECTED"} successfully.")
        }
    }

    fun deleteProductReview(reviewId: Long) {
        viewModelScope.launch {
            repository.deleteReview(reviewId)
            showNotification("Review successfully removed.")
        }
    }

    fun getApprovedReviewsForProduct(productId: Long): Flow<List<Review>> {
        return repository.getApprovedReviewsForProductFlow(productId)
    }
}

data class AdminAnalytics(
    val totalSales: Double,
    val salesDaily: Double,
    val salesWeekly: Double,
    val salesMonthly: Double,
    val newCustomersCount: Int,
    val topSellingProducts: List<Pair<String, Int>>,
    val totalCommissionPaid: Double,
    val activeReferrersCount: Int
)
