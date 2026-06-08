package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.ShopViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppUi(viewModel: ShopViewModel) {
    val context = LocalContext.current

    // UI State Observability
    val isAdmin by viewModel.isAdminMode.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val activeReferrerCookie by viewModel.activeCookieReferrer.collectAsStateWithLifecycle()
    val notification by viewModel.notificationMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val myOrders by viewModel.myOrders.collectAsStateWithLifecycle()
    val myCommissions by viewModel.myCommissions.collectAsStateWithLifecycle()
    val myWithdrawals by viewModel.myWithdrawals.collectAsStateWithLifecycle()
    val wallet by viewModel.currentWallet.collectAsStateWithLifecycle()

    val proofs by viewModel.allPaymentProofs.collectAsStateWithLifecycle()
    val withdrawals by viewModel.allWithdrawals.collectAsStateWithLifecycle()
    val commissions by viewModel.allCommissions.collectAsStateWithLifecycle()
    val users by viewModel.allUsers.collectAsStateWithLifecycle()

    // Screen navigation tracking inside client mode
    var clientTab by remember { mutableStateOf("SHOP") } // "SHOP", "CART", "PARTNER", "MY_ORDERS"

    // Deep link sandbox simulator state
    var simulatorOpen by remember { mutableStateOf(false) }
    val simulatedUrlInput by viewModel.referralLinkInput.collectAsStateWithLifecycle()

    // Handle incoming banners / Toasts
    LaunchedEffect(notification) {
        notification?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearNotification()
        }
    }

    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            Toast.makeText(context, "⚠️ $it", Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    // Active screen modal / details states
    var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }
    var activeCheckoutOrder by remember { mutableStateOf<Order?>(null) }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(Color.White)
                    .drawBehind {
                        drawLine(
                            color = Slate200,
                            start = androidx.compose.ui.geometry.Offset(0f, size.height),
                            end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
            ) {
                // Role Switching Hub & App Header
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Affiliate Shop",
                                fontWeight = FontWeight.Bold,
                                color = Slate900,
                                fontSize = 18.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                            Text(
                                text = "Manual UPI Verification • 60% Commission",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate500
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                        titleContentColor = Slate900
                    ),
                    actions = {
                        // Global Quick Sandbox Role Mode toggler
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isAdmin) Indigo600 else CoolBg)
                                .clickable { viewModel.setRoleMode(!isAdmin) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.ShoppingBag,
                                contentDescription = "Toggle Role Mode",
                                tint = if (isAdmin) Color.White else Slate700,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isAdmin) "Merchant Admin" else "Customer Shop",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isAdmin) Color.White else Slate700
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Sandbox Simulator Icon
                        IconButton(onClick = { simulatorOpen = !simulatorOpen }) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = "Simulate Link Cookie click",
                                tint = if (activeReferrerCookie != null) Emerald600 else Slate600
                            )
                        }
                    }
                )

                // Simulated Landing Browser Link Banner Tracker
                AnimatedVisibility(visible = simulatorOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Slate900)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "🔗 Sandbox Affiliate Link Cookie Simulator",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Simulate entering the app by clicking an affiliate URL to test the local cookies track rule.",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = simulatedUrlInput,
                                onValueChange = { viewModel.referralLinkInput.value = it },
                                placeholder = { Text("https://referralshop.com/?ref=CODE", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("simulator_url_input"),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Indigo600,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = Slate800,
                                    unfocusedContainerColor = Slate800
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { viewModel.simulateReferralLaunch(simulatedUrlInput) },
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("simulate_click_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Click Link", fontSize = 11.sp, color = Color.White)
                            }
                        }

                        if (activeReferrerCookie != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Emerald600.copy(alpha = 0.2f))
                                    .border(1.dp, Emerald600, RoundedCornerShape(6.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Cookie, contentDescription = "Cookie Status", tint = Emerald600, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Active cookie: referred_by = '$activeReferrerCookie' (30 days)",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = "CLR",
                                    fontWeight = FontWeight.Bold,
                                    color = Rose600,
                                    modifier = Modifier
                                        .clickable { viewModel.clearAffiliateCookie() }
                                        .padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!isAdmin) {
                // Client Mode Bottom Navigation Tabs
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .drawBehind {
                            drawLine(
                                color = Slate200,
                                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                ) {
                    val badgeCount = viewModel.cartItems.sumOf { it.second }
                    val itemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Indigo600,
                        selectedTextColor = Indigo600,
                        indicatorColor = Indigo100,
                        unselectedIconColor = Slate500,
                        unselectedTextColor = Slate500
                    )

                    NavigationBarItem(
                        selected = clientTab == "SHOP",
                        onClick = { clientTab = "SHOP" },
                        icon = { Icon(Icons.Default.Storefront, contentDescription = "Shop Page") },
                        label = { Text("Shop") },
                        colors = itemColors,
                        modifier = Modifier.testTag("nav_shop")
                    )
                    NavigationBarItem(
                        selected = clientTab == "CART",
                        onClick = { clientTab = "CART" },
                        icon = {
                            BadgedBox(badge = {
                                if (badgeCount > 0) {
                                    Badge(containerColor = Indigo600) {
                                        Text(badgeCount.toString(), color = Color.White)
                                    }
                                }
                            }) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Cart Page")
                            }
                        },
                        label = { Text("Cart") },
                        colors = itemColors,
                        modifier = Modifier.testTag("nav_cart")
                    )
                    NavigationBarItem(
                        selected = clientTab == "PARTNER",
                        onClick = { clientTab = "PARTNER" },
                        icon = { Icon(Icons.Default.Share, contentDescription = "Referral Portal") },
                        label = { Text("Partner") },
                        colors = itemColors,
                        modifier = Modifier.testTag("nav_partner")
                    )
                    NavigationBarItem(
                        selected = clientTab == "MY_ORDERS",
                        onClick = { clientTab = "MY_ORDERS" },
                        icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Order Tracking") },
                        label = { Text("Orders") },
                        colors = itemColors,
                        modifier = Modifier.testTag("nav_orders")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Slate50)
        ) {
            // Dynamic switching between Customer Portal and Admin Console
            if (isAdmin) {
                AdminConsoleView(
                    viewModel = viewModel,
                    products = products,
                    orders = orders,
                    proofs = proofs,
                    withdrawals = withdrawals,
                    commissions = commissions,
                    users = users
                )
            } else {
                when (clientTab) {
                    "SHOP" -> CustomerCatalogView(
                        products = products,
                        onProductSelect = { selectedProductForDetail = it },
                        onAddToCart = { viewModel.addToCart(it) }
                    )
                    "CART" -> CustomerCartCheckoutView(
                        viewModel = viewModel,
                        activeCookieReferrer = activeReferrerCookie,
                        onCheckoutComplete = { activeCheckoutOrder = it }
                    )
                    "PARTNER" -> PartnerAffiliateView(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        wallet = wallet,
                        commissions = myCommissions,
                        withdrawals = myWithdrawals
                    )
                    "MY_ORDERS" -> CustomerOrderTrackingView(
                        myOrders = myOrders,
                        viewModel = viewModel
                    )
                }
            }

            // MODAL DIALOGS
            // 1. Product Detail Modal Dialog
            selectedProductForDetail?.let { product ->
                ProductDetailDialog(
                    product = product,
                    viewModel = viewModel,
                    onDismiss = { selectedProductForDetail = null },
                    onAddToCart = {
                        viewModel.addToCart(it)
                        selectedProductForDetail = null
                    }
                )
            }

            // 2. UPI Proof Submission Modal Dialog (Triggered after checkout completes)
            activeCheckoutOrder?.let { order ->
                UPIProofUploadDialog(
                    order = order,
                    onDismiss = { activeCheckoutOrder = null },
                    onSubmitProof = { utr, mockScreenshot ->
                        viewModel.submitUPIPaymentProof(order.id, utr, mockScreenshot, order.totalAmount)
                        activeCheckoutOrder = null
                        clientTab = "MY_ORDERS" // Redirect to order section
                    }
                )
            }
        }
    }
}

// Custom bug-free category chips to avoid experimental material3 conflicts
@Composable
fun CustomCategoryChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) Indigo600 else Color.White)
            .border(1.dp, if (selected) Indigo600 else Slate200, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else Slate900
        )
    }
}

// ==========================================
// CLIENT COMPOSABLES
// ==========================================

@Composable
fun CustomerCatalogView(
    products: List<Product>,
    onProductSelect: (Product) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Digital Assets", "E-Books", "Accessories", "Workspace")

    Column(modifier = Modifier.fillMaxSize()) {
        // Banner Promo Image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(110.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Slate900, Slate800)
                    )
                )
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Text(
                    text = "Exclusive Launch Special",
                    color = Orange600,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Refer Friends & Make 60% Cash Back",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Single-level instant wallet withdrawals. Non-custodial UPI tracker.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }
        }

        // Category Filter Panel
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        CustomCategoryChip(
                            selected = selectedCategory == cat,
                            label = cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Products Grid in matching Column
            val filteredProducts = if (selectedCategory == "All") products else products.filter { it.category == selectedCategory }

            if (filteredProducts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No products found in this category.", color = Slate600)
                    }
                }
            } else {
                item {
                    Column {
                        filteredProducts.chunked(2).forEach { rowProducts ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowProducts.forEach { prod ->
                                    ProductCard(
                                        product = prod,
                                        onSelect = { onProductSelect(prod) },
                                        onAddToCart = { onAddToCart(prod) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowProducts.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    onSelect: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .testTag("product_card_${product.id}")
            .clickable { onSelect() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate200),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Type Badge (Digital/Physical)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (product.productType == "DIGITAL") Emerald600 else Indigo600)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = product.productType,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = product.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = Indigo600,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = product.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    color = Slate900,
                    fontSize = 14.sp
                )
                Text(
                    text = product.description,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                    modifier = Modifier.padding(vertical = 4.dp),
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "₹${product.price}",
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900,
                        fontSize = 16.sp
                    )

                    IconButton(
                        onClick = onAddToCart,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Indigo600)
                            .testTag("add_to_cart_${product.id}"),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Item to Cart",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductDetailDialog(
    product: Product,
    viewModel: ShopViewModel,
    onDismiss: () -> Unit,
    onAddToCart: (Product) -> Unit
) {
    val reviews by viewModel.getApprovedReviewsForProduct(product.id).collectAsStateWithLifecycle(emptyList())
    val avgRating = if (reviews.isEmpty()) 0.0 else reviews.map { r -> r.rating }.average()

    var userRatingInput by remember { mutableStateOf(5) }
    var userCommentInput by remember { mutableStateOf("") }
    val currentUserState by viewModel.currentUser.collectAsStateWithLifecycle()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 24.dp)
                .fillMaxHeight(0.9f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close detailed view",
                            tint = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Text(
                        text = product.category.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Indigo600,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = product.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Slate100)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(product.productType, fontSize = 11.sp, color = Slate900, fontWeight = FontWeight.Bold)
                        }
                        
                        Text(
                            text = "Stock: ${product.stock}",
                            fontSize = 11.sp,
                            color = if (product.stock < 10) Rose600 else Slate600,
                            fontWeight = FontWeight.Bold
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Reviews rating",
                                tint = if (avgRating > 0.0) GoldAccent else Slate400,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = if (avgRating > 0.0) "%.1f (%d)".format(avgRating, reviews.size) else "No reviews",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate700
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Description",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = product.description,
                        fontSize = 13.sp,
                        color = Slate700,
                        lineHeight = 18.sp
                    )

                    if (product.productType == "DIGITAL") {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Emerald100)
                                .padding(12.dp)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = "Digital Deliver", tint = Emerald600)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Instant Digital Delivery", fontWeight = FontWeight.Bold, color = Emerald600, fontSize = 12.sp)
                                Text("Download link auto-activates immediately following Merchant UPI approval.", color = Slate700, fontSize = 11.sp)
                            }
                        }
                    }

                    Divider(color = Slate100, modifier = Modifier.padding(vertical = 16.dp))

                    Text(
                        text = "Verified Customer Reviews (${reviews.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (reviews.isEmpty()) {
                        Text(
                            text = "No reviews yet. Be the first to purchase and review this product!",
                            fontSize = 12.sp,
                            color = Slate500,
                            fontStyle = FontStyle.Italic,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            reviews.forEach { r ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Slate50),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Slate100)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(r.userName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Slate800)
                                            Row {
                                                (1..5).forEach { star ->
                                                    Icon(
                                                        imageVector = Icons.Filled.Star,
                                                        contentDescription = null,
                                                        tint = if (star <= r.rating) GoldAccent else Slate200,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(r.comment, fontSize = 12.sp, color = Slate700)
                                    }
                                }
                            }
                        }
                    }

                    Divider(color = Slate100, modifier = Modifier.padding(vertical = 16.dp))

                    if (currentUserState != null) {
                        Text(
                            text = "Share Your Experience",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Text("Your Rating: ", fontSize = 12.sp, color = Slate700, fontWeight = FontWeight.Bold)
                            (1..5).forEach { star ->
                                IconButton(
                                    onClick = { userRatingInput = star },
                                    modifier = Modifier.size(24.dp).testTag("select_star_$star")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Rate $star stars",
                                        tint = if (star <= userRatingInput) GoldAccent else Slate400,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = userCommentInput,
                            onValueChange = { userCommentInput = it },
                            placeholder = { Text("What did you think of this product?", fontSize = 12.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("review_message_input"),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = false,
                            maxLines = 3,
                            textStyle = TextStyle(fontSize = 13.sp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                if (userCommentInput.trim().isNotBlank()) {
                                    viewModel.submitProductReview(product.id, userRatingInput, userCommentInput.trim())
                                    userCommentInput = ""
                                    userRatingInput = 5
                                } else {
                                    viewModel.showException("Please type a written comment before submitting your rating.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.End).testTag("submit_review_button")
                        ) {
                            Text("Submit Review", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Slate50)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Please log in under the Profile tab to review this product.",
                                color = Slate600,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(0.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate50),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Outlay", color = Slate600, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("₹${product.price}", fontWeight = FontWeight.Black, fontSize = 20.sp, color = Slate900)
                        }

                        Button(
                            onClick = { onAddToCart(product) },
                            colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(44.dp).testTag("add_to_cart_dialog_btn")
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "Add Cart Icon", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add to Cart", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerCartCheckoutView(
    viewModel: ShopViewModel,
    activeCookieReferrer: String?,
    onCheckoutComplete: (Order) -> Unit
) {
    val items = viewModel.cartItems

    var custName by remember { mutableStateOf("") }
    var custMobile by remember { mutableStateOf("") }
    var custAddress by remember { mutableStateOf("") }

    if (items.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ProductionQuantityLimits,
                    contentDescription = "Empty cart",
                    tint = Slate600.copy(alpha = 0.5f),
                    modifier = Modifier.size(80.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Your Cart is Empty",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Slate900
                )
                Text(
                    text = "Navigate to the Shop catalog, select items to add under your basket, and trigger payments.",
                    textAlign = TextAlign.Center,
                    color = Slate600,
                    modifier = Modifier.padding(top = 8.dp),
                    fontSize = 13.sp
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cart List
            item {
                Text(
                    text = "Items in Shopping Cart",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Slate900
                )
            }

            items(items) { (product, qty) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = product.imageUrl,
                            contentDescription = "Item Picture",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Slate900, maxLines = 1)
                            Text("₹${product.price} each", fontSize = 12.sp, color = Slate600)
                        }

                        // Adjusters
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .border(1.dp, Slate100, RoundedCornerShape(20.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(onClick = { viewModel.decreaseQuantity(product) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Remove, contentDescription = "Minus", modifier = Modifier.size(14.dp))
                            }
                            Text(qty.toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Slate900)
                            IconButton(onClick = { viewModel.increaseQuantity(product) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Add, contentDescription = "Plus", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            // Affiliate Tracking Highlight Box
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (activeCookieReferrer != null) Emerald100 else Slate100)
                        .border(BorderStroke(1.dp, if (activeCookieReferrer != null) Emerald600 else Slate600.copy(alpha = 0.3f)), RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = "Affiliate Indicator",
                            tint = if (activeCookieReferrer != null) Emerald600 else Slate600
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (activeCookieReferrer != null) "Affiliate Referral Active" else "No Referrer Applied",
                            fontWeight = FontWeight.Bold,
                            color = if (activeCookieReferrer != null) Emerald600 else Slate600,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (activeCookieReferrer != null) {
                            "Customer referred by partner: '$activeCookieReferrer'. An incredible 60% of this subtotal (₹${(items.sumOf { it.first.price * it.second } * 0.60)}) will be credited to balance upon UPI validation approval!"
                        } else {
                            "Currently checking out as natural organic customer. If you were referred, tap the 'Link' icon on the top right, paste an affiliate invite link to cookie track, then checkout."
                        },
                        fontSize = 12.sp,
                        color = Slate700,
                        lineHeight = 16.sp
                    )
                }
            }

            // Billing breakdown
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Slate900),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val sub = items.sumOf { it.first.price * it.second }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal", color = Color.White.copy(alpha = 0.7f))
                            Text("₹$sub", color = Color.White)
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Shipping Charge", color = Color.White.copy(alpha = 0.7f))
                            Text("FREE", color = Emerald600, fontWeight = FontWeight.Bold)
                        }
                        Divider(color = Color.White.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Total Payable", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("₹$sub", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                        }
                    }
                }
            }

            // Payout checkout Delivery details
            item {
                Text(
                    text = "Delivery & Billing Details",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Slate900
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = custName,
                            onValueChange = { custName = it },
                            label = { Text("Customer Full Name") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = "User icon") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input"),
                            shape = RoundedCornerShape(8.dp)
                        )

                        OutlinedTextField(
                            value = custMobile,
                            onValueChange = { custMobile = it },
                            label = { Text("Contact Mobile Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = "Phone icon") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_mobile_input"),
                            shape = RoundedCornerShape(8.dp)
                        )

                        OutlinedTextField(
                            value = custAddress,
                            onValueChange = { custAddress = it },
                            label = { Text("Full Home / Email Shipping address") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = "Address icon") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_address_input"),
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val totalPayable = items.sumOf { it.first.price * it.second }
                        Button(
                            onClick = {
                                if (custName.isBlank() || custMobile.isBlank() || custAddress.isBlank()) {
                                    viewModel.showException("All delivery details must be completed.")
                                } else {
                                    viewModel.executeCheckout(custName, custMobile, custAddress) { order ->
                                        onCheckoutComplete(order)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("submit_checkout_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Review Payout & Complete Order (₹$totalPayable)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UPIProofUploadDialog(
    order: Order,
    onDismiss: () -> Unit,
    onSubmitProof: (utr: String, mockScreenshot: String) -> Unit
) {
    var utrNo by remember { mutableStateOf("") }
    var hasMockProofAttached by remember { mutableStateOf(false) }
    val clip = LocalClipboardManager.current
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "💸 Manual UPI Payment",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = "Transfer the exact amount to standard company UPI ID to complete validation checks.",
                    color = Slate700,
                    fontSize = 13.sp
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = GoldLight),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Company UPI Identifier:", fontSize = 11.sp, color = Slate700)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "itsarpita@fam",
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                fontSize = 18.sp,
                                modifier = Modifier.testTag("upi_id_text")
                            )

                            Button(
                                onClick = {
                                    clip.setText(AnnotatedString("itsarpita@fam"))
                                    Toast.makeText(context, "UPI ID Copied!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("COPY", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Amount to Pay:", fontSize = 11.sp, color = Slate700)
                            Text("₹${order.totalAmount}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Slate900)
                        }
                    }
                }

                OutlinedTextField(
                    value = utrNo,
                    onValueChange = { utrNo = it },
                    label = { Text("12-Digit Transaction UTR / Ref Number") },
                    placeholder = { Text("e.g. 608102391234") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("utr_input_field"),
                    shape = RoundedCornerShape(8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { hasMockProofAttached = true }
                        .border(
                            BorderStroke(1.dp, if (hasMockProofAttached) Emerald600 else Slate600.copy(alpha = 0.4f)),
                            RoundedCornerShape(8.dp)
                        )
                        .background(if (hasMockProofAttached) Emerald100 else Slate100)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (hasMockProofAttached) Icons.Default.CheckCircle else Icons.Default.CloudUpload,
                        contentDescription = "Upload indicator logo",
                        tint = if (hasMockProofAttached) Emerald600 else Slate900,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (hasMockProofAttached) "Mock Image Saved (Success!)" else "Simulate Attachment (Browse Screen)",
                        fontWeight = FontWeight.Bold,
                        color = if (hasMockProofAttached) Emerald600 else Slate900,
                        fontSize = 13.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Later", color = Slate900)
                    }

                    Button(
                        onClick = {
                            if (utrNo.trim().length != 12) {
                                Toast.makeText(context, "UTR must be exactly 12-Digits standard.", Toast.LENGTH_SHORT).show()
                            } else if (!hasMockProofAttached) {
                                Toast.makeText(context, "Please click to attach mock screenshot proof.", Toast.LENGTH_SHORT).show()
                            } else {
                                onSubmitProof(utrNo.trim(), "mock_receipt_${utrNo}_proof.png")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("submit_proof_btn"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Confirm Paid", color = Color.White)
                    }
                }
            }
        }
    }
}

// Sub-composable to isolate Composable scope calling from non-composable items blocks
@Composable
fun CustomerOrderRow(
    order: Order,
    viewModel: ShopViewModel
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }
    val itemsState by viewModel.getOrderItemsFlow(order.id).collectAsStateWithLifecycle(emptyList())

    val proofs by viewModel.allPaymentProofs.collectAsStateWithLifecycle()
    val proof = remember(proofs, order.id) {
        proofs.find { it.orderId == order.id }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Order #${order.id}", fontWeight = FontWeight.ExtraBold, color = Slate900, fontSize = 16.sp)
                    Text(
                        text = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(order.createdAt)),
                        color = Slate600,
                        fontSize = 11.sp
                    )
                }

                val containerCol = when (order.status) {
                    "PENDING_VERIFICATION" -> Orange50
                    "SHIPPED", "DELIVERED" -> Emerald100
                    "REJECTED" -> Rose100
                    else -> Slate100
                }
                val textCol = when (order.status) {
                    "PENDING_VERIFICATION" -> Orange600
                    "SHIPPED", "DELIVERED" -> Emerald600
                    "REJECTED" -> Rose600
                    else -> Slate900
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(containerCol)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        order.status,
                        fontSize = 10.sp,
                        color = textCol,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp), color = Slate50)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total Outlay", fontSize = 12.sp, color = Slate600)
                Text("₹${order.totalAmount}", fontWeight = FontWeight.Bold, color = Slate900)
            }

            IconButton(
                onClick = { isExpanded = !isExpanded },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(30.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Expand item",
                    tint = Slate900
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Products Bought:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Slate900)
                itemsState.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• ${item.productName} (x${item.qty})", fontSize = 12.sp, color = Slate700)
                        Text("₹${item.price * item.qty}", fontSize = 12.sp, color = Slate900)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Delivery Address / Account:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Slate900)
                Text(order.customerAddress, fontSize = 12.sp, color = Slate700)

                proof?.let { p ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Slate100)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Submitted UTR", fontSize = 10.sp, color = Slate600)
                            Text(p.utr, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate900)
                        }
                        if (p.adminReason != null && order.status == "REJECTED") {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Reason Rejected", fontSize = 10.sp, color = Rose600, fontWeight = FontWeight.Bold)
                                Text(p.adminReason, fontSize = 11.sp, color = Rose600)
                            }
                        }
                    }
                }

                // IF APPROVED DIGITAL: DISPLAY SENSITIVE DOWNLOAD BUTTON ACCESS DIRECTLY
                if (order.status == "SHIPPED" || order.status == "DELIVERED") {
                    var hasDigitalProduct = false
                    itemsState.forEach { item ->
                        val prod = viewModel.allProducts.value.firstOrNull { it.id == item.productId }
                        if (prod?.productType == "DIGITAL") {
                            hasDigitalProduct = true
                        }
                    }

                    if (hasDigitalProduct) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Emerald100),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = "Digital Deliver Check mark", tint = Emerald600)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Digital Access Activated!", fontWeight = FontWeight.Bold, color = Emerald600, fontSize = 13.sp)
                                }
                                Text("Payment confirmed. Click below to safely download your package files.", fontSize = 11.sp, color = Slate700)
                                Button(
                                    onClick = {
                                        Toast.makeText(context, "Initiating Secure Download...", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.padding(top = 4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("Download Resource files", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerOrderTrackingView(
    myOrders: List<Order>,
    viewModel: ShopViewModel
) {
    if (myOrders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Icon(Icons.Default.AssignmentLate, contentDescription = "Orders Blank", tint = Slate600.copy(alpha = 0.3f), modifier = Modifier.size(70.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("No placed orders tracked on this account.", color = Slate600)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("My Tracked Orders", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Slate900)
            }

            items(myOrders) { order ->
                CustomerOrderRow(order = order, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun PartnerAffiliateView(
    viewModel: ShopViewModel,
    currentUser: User?,
    wallet: Wallet?,
    commissions: List<Commission>,
    withdrawals: List<Withdrawal>
) {
    if (currentUser == null) {
        AuthView(viewModel)
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card 1: Beautiful Profile Header mimicking the Tailwind top NAV bar look
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Indigo600),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUser.name.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Partner Dashboard",
                                        color = Slate500,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = currentUser.name,
                                        color = Slate900,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.logOutUser() },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CoolBg)
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = "Sign out", tint = Slate700)
                            }
                        }
                    }
                }
            }

            // Card 2: Interactive Wallet Card with inline Withdrawal options
            item {
                wallet?.let { w ->
                    WithdrawalRequestComponent(viewModel = viewModel, wallet = w)
                }
            }

            // Card 3: Metrics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Metric Card 1
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Total Earned", fontSize = 11.sp, color = Slate500, fontWeight = FontWeight.Medium)
                            Text("₹${wallet?.totalEarned ?: 0.0}", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Slate900)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TrendingUp, contentDescription = "Up", tint = Emerald600, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("+12.5%", color = Emerald600, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Metric Card 2
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Commission", fontSize = 11.sp, color = Slate500, fontWeight = FontWeight.Medium)
                            Text("60.0%", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Slate900)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Standard Tier", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Card 4: Affiliate Sharing Link Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Your Affiliate Link", fontWeight = FontWeight.Bold, color = Slate900, fontSize = 14.sp)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Slate100)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "REF: ${currentUser.referralCode}",
                                    fontSize = 10.sp,
                                    color = Slate700,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        val refUrl = "https://referralshop.com/?ref=${currentUser.referralCode}"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(CoolBg)
                                .border(BorderStroke(1.dp, Slate200), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = refUrl,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = Slate600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            val clip = LocalClipboardManager.current
                            val context = LocalContext.current

                            IconButton(
                                onClick = {
                                    clip.setText(AnnotatedString(refUrl))
                                    Toast.makeText(context, "Affiliate URL copied!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Indigo50)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Link",
                                    tint = Indigo600,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = "Share this URL. If customers buy any items, you instantly receive 60% standard share back directly into your withdrawable balance!",
                            color = Slate500,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // Section 5: Recent Commissions
            item {
                Text("Commission Earned Log", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Slate900)
            }

            if (commissions.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text("No affiliate sales tracked yet.", color = Slate600)
                    }
                }
            } else {
                items(commissions) { comm ->
                    val bgCol = when (comm.status) {
                        "PENDING" -> Orange50
                        "AVAILABLE" -> Emerald100
                        else -> Rose100
                    }
                    val iconCol = when (comm.status) {
                        "PENDING" -> Orange600
                        "AVAILABLE" -> Emerald600
                        else -> Rose600
                    }
                    val icon = when (comm.status) {
                        "PENDING" -> Icons.Default.PendingActions
                        "AVAILABLE" -> Icons.Default.Verified
                        else -> Icons.Default.Cancel
                    }
                    val label = when (comm.status) {
                        "PENDING" -> "Pending"
                        "AVAILABLE" -> "Approved"
                        else -> "Reversed"
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Slate100)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bgCol),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = iconCol,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text("ORD-${comm.orderId}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Slate900)
                                    Text(
                                        text = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(comm.createdAt)),
                                        fontSize = 11.sp,
                                        color = Slate500
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+₹${comm.commissionAmount}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = iconCol,
                                    fontSize = 14.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgCol)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        color = iconCol,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 6: Recent Withdrawals
            item {
                Text("My Withdrawal Claims", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Slate900)
            }

            if (withdrawals.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text("No payout history is loaded.", color = Slate600)
                    }
                }
            } else {
                items(withdrawals) { withdrawal ->
                    val bgCol = when (withdrawal.status) {
                        "PENDING" -> Orange50
                        "PAID", "APPROVED" -> Emerald100
                        else -> Rose100
                    }
                    val iconCol = when (withdrawal.status) {
                        "PENDING" -> Orange600
                        "PAID", "APPROVED" -> Emerald600
                        else -> Rose600
                    }
                    val icon = when (withdrawal.status) {
                        "PENDING" -> Icons.Default.PendingActions
                        "PAID", "APPROVED" -> Icons.Default.CheckCircle
                        else -> Icons.Default.Cancel
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Slate100)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bgCol),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = withdrawal.status,
                                            tint = iconCol,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text("Claim #${withdrawal.id}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Slate900)
                                        Text(
                                            text = "${withdrawal.method} • ${withdrawal.payoutDetails}",
                                            fontSize = 11.sp,
                                            color = Slate500,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text("₹${withdrawal.amount}", fontWeight = FontWeight.ExtraBold, color = Slate900, fontSize = 15.sp)
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bgCol)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = withdrawal.status,
                                            fontSize = 10.sp,
                                            color = iconCol,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (withdrawal.status == "PAID" && withdrawal.payoutUtr != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Emerald100.copy(alpha = 0.5f))
                                        .border(1.dp, Emerald600.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "Payout UTR: ${withdrawal.payoutUtr}",
                                        fontSize = 11.sp,
                                        color = Emerald600,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else if (withdrawal.status == "REJECTED" && withdrawal.adminReason != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Rose100.copy(alpha = 0.5f))
                                        .border(1.dp, Rose600.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "Reason: ${withdrawal.adminReason}",
                                        fontSize = 11.sp,
                                        color = Rose600,
                                        fontWeight = FontWeight.Medium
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

@Composable
fun WithdrawalRequestComponent(
    viewModel: ShopViewModel,
    wallet: Wallet
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Indigo700),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "WITHDRAWABLE BALANCE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "₹${wallet.withdrawableBalance}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.Close else Icons.Default.History,
                        contentDescription = "Toggle inline payout options",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!expanded) {
                Button(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text("Withdraw Now", color = Indigo700, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            } else {
                // Expanding the custom withdrawal fields right inside the card with white container for high contrast read
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Request Instant Payout",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Slate900
                        )
                        var withAmt by remember { mutableStateOf("") }
                        var payoutDest by remember { mutableStateOf("") }
                        var payMethod by remember { mutableStateOf("UPI") }

                        val minLimit = viewModel.getMinWithdrawalLimit()

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { payMethod = "UPI" }
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (payMethod == "UPI") Indigo600 else Slate100)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("UPI Payout", fontSize = 11.sp, color = if (payMethod == "UPI") Color.White else Slate900, fontWeight = FontWeight.Bold)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { payMethod = "BANK" }
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (payMethod == "BANK") Indigo600 else Slate100)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Bank Account", fontSize = 11.sp, color = if (payMethod == "BANK") Color.White else Slate900, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedTextField(
                            value = withAmt,
                            onValueChange = { withAmt = it },
                            label = { Text("Amount (Min ₹$minLimit)", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("withdraw_amount_input"),
                            shape = RoundedCornerShape(8.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )

                        OutlinedTextField(
                            value = payoutDest,
                            onValueChange = { payoutDest = it },
                            label = { Text(if (payMethod == "UPI") "UPI Address" else "Bank Details", fontSize = 11.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("withdraw_address_input"),
                            shape = RoundedCornerShape(8.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                        )

                        Button(
                            onClick = {
                                val doubleAmt = withAmt.toDoubleOrNull()
                                if (doubleAmt == null || doubleAmt <= 0) {
                                    viewModel.showException("Please trigger a valid positive payout amount.")
                                } else if (payoutDest.isBlank()) {
                                    viewModel.showException("Receiver address payout coordinates are mandatory.")
                                } else if (doubleAmt > wallet.withdrawableBalance) {
                                    viewModel.showException("Insufficient withdrawable balance in active wallet.")
                                } else if (doubleAmt < minLimit) {
                                    viewModel.showException("Withdrawals below Minimum of ₹$minLimit is constrained.")
                                } else {
                                    viewModel.requestAffiliateWithdrawal(doubleAmt, payMethod, payoutDest)
                                    withAmt = ""
                                    payoutDest = ""
                                    expanded = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_withdraw_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Request Disbursal", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuthView(viewModel: ShopViewModel) {
    var isRegisteredChoice by remember { mutableStateOf(false) }

    var uName by remember { mutableStateOf("") }
    var uEmail by remember { mutableStateOf("") }
    var uMobile by remember { mutableStateOf("") }
    var uPass by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = if (isRegisteredChoice) "Become an Affiliate Partner" else "Log In to Partner Dashboard",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = Slate900
                )

                if (isRegisteredChoice) {
                    OutlinedTextField(
                        value = uName,
                        onValueChange = { uName = it },
                        label = { Text("Display Partner Name") },
                        modifier = Modifier.fillMaxWidth().testTag("reg_name_input"),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                OutlinedTextField(
                    value = uEmail,
                    onValueChange = { uEmail = it },
                    label = { Text("Affiliate Profile Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("reg_email_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                if (isRegisteredChoice) {
                    OutlinedTextField(
                        value = uMobile,
                        onValueChange = { uMobile = it },
                        label = { Text("WhatsApp Contact mobile number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("reg_mobile_input"),
                        shape = RoundedCornerShape(8.dp)
                    )
                }

                OutlinedTextField(
                    value = uPass,
                    onValueChange = { uPass = it },
                    label = { Text("Lock PIN / Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth().testTag("reg_password_input"),
                    shape = RoundedCornerShape(8.dp)
                )

                Button(
                    onClick = {
                        if (uEmail.isBlank() || uPass.isBlank()) {
                            viewModel.showException("Coordinates cannot be blank.")
                            return@Button
                        }
                        if (isRegisteredChoice) {
                            if (uName.isBlank() || uMobile.isBlank()) {
                                viewModel.showException("Name and Mobile details are mandatory to claim registrations.")
                            } else {
                                viewModel.signUpUser(uName, uEmail, uMobile, uPass)
                            }
                        } else {
                            viewModel.logInUser(uEmail, uPass)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_submit_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = Slate900)
                ) {
                    Text(if (isRegisteredChoice) "Register Account" else "Authenticate Profile", fontWeight = FontWeight.Bold, color = Color.White)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isRegisteredChoice) "Existing Affiliate?" else "New Partner?")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRegisteredChoice) "Log In" else "Sign Up",
                        fontWeight = FontWeight.Bold,
                        color = Indigo600,
                        modifier = Modifier.clickable { isRegisteredChoice = !isRegisteredChoice }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Slate100),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("⚡ High-Speed Sandbox Demo Credentials", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Slate900)
                Text("Quickly swap roles to test referral earnings & payout logs in real-time.", fontSize = 11.sp, color = Slate700)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.quickUserSwap("john@ref.com", "user123") },
                        modifier = Modifier.weight(1f).testTag("demo_john_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = Slate900)
                    ) {
                        Text("Affiliate: John", fontSize = 10.sp)
                    }

                    Button(
                        onClick = { viewModel.quickUserSwap("arpit@admin.com", "admin123") },
                        modifier = Modifier.weight(1f).testTag("demo_arpit_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = Slate900)
                    ) {
                        Text("Partner: Owner", fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

// ==========================================
// ADMIN COMPOSABLES
// ==========================================

@Composable
fun AdminConsoleView(
    viewModel: ShopViewModel,
    products: List<Product>,
    orders: List<Order>,
    proofs: List<PaymentProof>,
    withdrawals: List<Withdrawal>,
    commissions: List<Commission>,
    users: List<User>
) {
    var adminTab by remember { mutableStateOf("ANALYTICS") } // "ANALYTICS", "VERIFY_PAYMENTS", "WITHDRAWALS", "PRODUCTS_CRUD", "REVIEWS", "USER_FRAUD"
    val allReviewsState by viewModel.allReviews.collectAsStateWithLifecycle(emptyList())

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .drawBehind {
                    drawLine(
                        color = Slate200,
                        start = androidx.compose.ui.geometry.Offset(0f, size.height),
                        end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val pendingPaymentsCount = orders.count { it.status == "PENDING_VERIFICATION" }
            val pendingWithdrawalsCount = withdrawals.count { it.status == "PENDING" }
            val pendingReviewsCount = allReviewsState.count { it.status == "PENDING" }

            listOf(
                "ANALYTICS" to "📊 Analytics",
                "VERIFY_PAYMENTS" to "💸 Verify UPI",
                "WITHDRAWALS" to "🏦 Payouts",
                "PRODUCTS_CRUD" to "🛍️ Inventory",
                "REVIEWS" to "📝 Reviews",
                "USER_FRAUD" to "🛡️ Anti-Fraud"
            ).forEach { (id, label) ->
                val badge = when (id) {
                    "VERIFY_PAYMENTS" -> pendingPaymentsCount
                    "WITHDRAWALS" -> pendingWithdrawalsCount
                    "REVIEWS" -> pendingReviewsCount
                    else -> 0
                }
                val active = adminTab == id
                Box(
                    modifier = Modifier
                        .clickable { adminTab = id }
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (active) Indigo600 else CoolBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("admin_tab_$id"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = label, 
                            color = if (active) Color.White else Slate700, 
                            fontWeight = FontWeight.Bold, 
                            fontSize = 11.sp
                        )
                        if (badge > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Rose600)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(badge.toString(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            when (adminTab) {
                "ANALYTICS" -> AdminAnalyticsDashboardView(viewModel)
                "VERIFY_PAYMENTS" -> AdminVerifyOrderPayments(viewModel, orders, proofs)
                "WITHDRAWALS" -> AdminWithdrawalClaims(viewModel, withdrawals)
                "PRODUCTS_CRUD" -> AdminProductsCrudView(viewModel, products)
                "REVIEWS" -> AdminReviewsModerationView(viewModel, allReviewsState)
                "USER_FRAUD" -> AdminUserAntiFraudView(viewModel, users)
            }
        }
    }
}

// Sub-composable to isolate Composable scope calling from list items scope
@Composable
fun AdminVerifyOrderRow(
    order: Order,
    proof: PaymentProof?,
    viewModel: ShopViewModel
) {
    val itemsState by viewModel.getOrderItemsFlow(order.id).collectAsStateWithLifecycle(emptyList())

    var rejectReasonInput by remember { mutableStateOf("") }
    var showRejectSubform by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Verification Order #${order.id}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Slate900)
                    Text("Customer Name: ${order.customerName}", fontSize = 12.sp, color = Slate700)
                    Text("Contact: ${order.customerMobile}", fontSize = 12.sp, color = Slate700)
                }
                Text("Total Outlay: ₹${order.totalAmount}", fontWeight = FontWeight.ExtraBold, color = Indigo600, fontSize = 16.sp)
            }

            Divider(color = Slate50)

            Text("Items breakdown:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Slate900)
            itemsState.forEach { item ->
                Text("• ${item.productName} (x${item.qty}) - ₹${item.price} each", fontSize = 12.sp, color = Slate700)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (order.referrerUserId != null) Emerald100 else Slate100),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (order.referrerUserId != null) "🔗 Affiliate Connection Tracked" else "❌ Direct Sale (No Referrer Tracked)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (order.referrerUserId != null) Emerald600 else Slate700
                    )
                    if (order.referrerUserId != null) {
                        val comAmt = order.totalAmount * 0.60
                        Text(
                            text = "Referrer User ID: #${order.referrerUserId}. Approving this payment will instantly credit ₹$comAmt (60%) into their wallet balance.",
                            fontSize = 11.sp,
                            color = Slate700,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            proof?.let { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(GoldLight)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("UTR Number (Transaction ID):", fontSize = 11.sp, color = Slate700)
                        Text(p.utr, fontWeight = FontWeight.ExtraBold, color = Slate900, fontSize = 14.sp)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = "Proof icon", tint = Indigo600, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Receipt file linked", fontSize = 11.sp, color = Slate900, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!showRejectSubform) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showRejectSubform = true },
                        modifier = Modifier.weight(1f).testTag("reject_order_btn_${order.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = Rose600)
                    ) {
                        Text("Reject Payment")
                    }

                    Button(
                        onClick = { viewModel.verifyOrderPayment(order.id, approve = true) },
                        modifier = Modifier.weight(1.5f).testTag("approve_order_btn_${order.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                    ) {
                        Text("Approve & Pay-Out Affiliate", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rejectReasonInput,
                        onValueChange = { rejectReasonInput = it },
                        label = { Text("Specify Rejection Reason (e.g. Invalid UTR)") },
                        modifier = Modifier.fillMaxWidth().testTag("reject_reason_input_${order.id}"),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showRejectSubform = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                viewModel.verifyOrderPayment(order.id, approve = false, reason = rejectReasonInput)
                                showRejectSubform = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Rose600),
                            modifier = Modifier.weight(1f).testTag("submit_reject_btn_${order.id}")
                        ) {
                            Text("Confirm Reject")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminVerifyOrderPayments(
    viewModel: ShopViewModel,
    orders: List<Order>,
    proofs: List<PaymentProof>
) {
    val pendingVerificationOrders = orders.filter { it.status == "PENDING_VERIFICATION" }

    if (pendingVerificationOrders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.CreditScore, contentDescription = "Verification blank indicator", tint = Slate600.copy(alpha = 0.5f), modifier = Modifier.size(70.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("All shopping payments are completely verified!", color = Slate600, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
            items(pendingVerificationOrders) { order ->
                val proof = proofs.find { it.orderId == order.id }
                AdminVerifyOrderRow(order = order, proof = proof, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AdminWithdrawalClaims(
    viewModel: ShopViewModel,
    withdrawals: List<Withdrawal>
) {
    val pendingWithdrawals = withdrawals.filter { it.status == "PENDING" }

    if (pendingWithdrawals.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.VolunteerActivism, contentDescription = "blank widget", tint = Slate600.copy(alpha = 0.5f), modifier = Modifier.size(75.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("All affiliate withdrawals are fully disbursed!", color = Slate600, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
            items(pendingWithdrawals) { with ->
                var payoutUtrInput by remember { mutableStateOf("") }
                var showRejectPane by remember { mutableStateOf(false) }
                var rejectFeedbackMsg by remember { mutableStateOf("") }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Payout request ID #${with.id}", fontWeight = FontWeight.Bold, color = Slate900)
                                Text("User Account Reference: #${with.userId}", fontSize = 12.sp, color = Slate700)
                            }
                            Text("₹${with.amount}", fontWeight = FontWeight.ExtraBold, color = Emerald600, fontSize = 21.sp)
                        }

                        Divider(color = Slate50)

                        Column {
                            Text("Payout Coordinates Type: ${with.method}", fontSize = 12.sp, color = Slate700)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Slate100)
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.Payment, contentDescription = "Payout coords", tint = Slate900, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(with.payoutDetails, fontWeight = FontWeight.Bold, color = Slate900, fontSize = 12.sp)
                            }
                        }

                        if (!showRejectPane) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = payoutUtrInput,
                                    onValueChange = { payoutUtrInput = it },
                                    label = { Text("Enter manual Transfer Payout UTR TxnID") },
                                    placeholder = { Text("Mandatory to approve standard payout") },
                                    modifier = Modifier.fillMaxWidth().testTag("payout_utr_input_${with.id}"),
                                    shape = RoundedCornerShape(8.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { showRejectPane = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Rose600),
                                        modifier = Modifier.weight(1f).testTag("reject_withdraw_btn_${with.id}")
                                    ) {
                                        Text("Reject Claim")
                                    }

                                    Button(
                                        onClick = {
                                            if (payoutUtrInput.isBlank()) {
                                                viewModel.showException("A valid payment UTR reference is mandatory to mark payout as transfer completed.")
                                            } else {
                                                viewModel.payoutWithdrawal(with.id, approve = true, utr = payoutUtrInput)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                        modifier = Modifier.weight(1.5f).testTag("approve_withdraw_btn_${with.id}")
                                    ) {
                                        Text("Confirm Paid & Mark", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = rejectFeedbackMsg,
                                    onValueChange = { rejectFeedbackMsg = it },
                                    label = { Text("Specify Rejection Reason (Required)") },
                                    modifier = Modifier.fillMaxWidth().testTag("withdraw_reject_reason_${with.id}"),
                                    shape = RoundedCornerShape(8.dp)
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { showRejectPane = false }, modifier = Modifier.weight(1f)) {
                                        Text("Cancel")
                                    }

                                    Button(
                                        onClick = {
                                            if (rejectFeedbackMsg.isBlank()) {
                                                viewModel.showException("Specify withdrawal rejection feedback.")
                                            } else {
                                                viewModel.payoutWithdrawal(with.id, approve = false, reason = rejectFeedbackMsg)
                                                showRejectPane = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Rose600),
                                        modifier = Modifier.weight(1f).testTag("confirm_reject_withdraw_${with.id}")
                                    ) {
                                        Text("Reject Payout")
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

@Composable
fun AdminProductsCrudView(
    viewModel: ShopViewModel,
    products: List<Product>
) {
    var registerProductOpen by remember { mutableStateOf(false) }

    var prodName by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodStock by remember { mutableStateOf("") }
    var prodCat by remember { mutableStateOf("Digital Assets") }
    var prodDesc by remember { mutableStateOf("") }
    var prodType by remember { mutableStateOf("DIGITAL") }
    var prodDevLink by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Product Inventory List", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Slate900)
            Button(
                onClick = { registerProductOpen = true },
                colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                modifier = Modifier.testTag("open_add_product_dialog")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Product Icon")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Item", fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            items(products) { prod ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = prod.imageUrl,
                            contentDescription = "inventory product thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(45.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Slate900, maxLines = 1)
                            Text("Category: ${prod.category} • Price: ₹${prod.price}", fontSize = 11.sp, color = Slate600)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (prod.productType == "DIGITAL") Emerald100 else Slate100)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(prod.productType, fontSize = 9.sp, color = if (prod.productType == "DIGITAL") Emerald600 else Slate900, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("In Stock: ${prod.stock} Units", fontSize = 11.sp, color = Slate700)
                            }
                        }

                        IconButton(
                            onClick = { viewModel.adminDeleteProduct(prod) },
                            modifier = Modifier.testTag("delete_product_${prod.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove product", tint = Rose600)
                        }
                    }
                }
            }
        }
    }

    if (registerProductOpen) {
        Dialog(onDismissRequest = { registerProductOpen = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("🆕 Add Inventory Product", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Slate900)
                    }

                    item {
                        OutlinedTextField(
                            value = prodName,
                            onValueChange = { prodName = it },
                            label = { Text("Product Name") },
                            modifier = Modifier.fillMaxWidth().testTag("add_prod_name"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clickable { prodType = "DIGITAL"; prodCat = "Digital Assets" }
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (prodType == "DIGITAL") Slate900 else Slate100)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("DIGITAL", color = if (prodType == "DIGITAL") Color.White else Slate900, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }

                            Box(
                                modifier = Modifier
                                    .clickable { prodType = "PHYSICAL"; prodCat = "Accessories" }
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (prodType == "PHYSICAL") Slate900 else Slate100)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("PHYSICAL", color = if (prodType == "PHYSICAL") Color.White else Slate900, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = prodPrice,
                            onValueChange = { prodPrice = it },
                            label = { Text("Price (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("add_prod_price"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = prodStock,
                            onValueChange = { prodStock = it },
                            label = { Text("Initial Stock Limit Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("add_prod_stock"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = prodCat,
                            onValueChange = { prodCat = it },
                            label = { Text("Category Classification") },
                            modifier = Modifier.fillMaxWidth().testTag("add_prod_cat"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = prodDesc,
                            onValueChange = { prodDesc = it },
                            label = { Text("Product Description text") },
                            modifier = Modifier.fillMaxWidth().testTag("add_prod_desc"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }

                    if (prodType == "DIGITAL") {
                        item {
                            OutlinedTextField(
                                value = prodDevLink,
                                onValueChange = { prodDevLink = it },
                                label = { Text("Secure Delivery PDF/ZIP download URL") },
                                modifier = Modifier.fillMaxWidth().testTag("add_prod_link"),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { registerProductOpen = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Discard")
                            }

                            Button(
                                onClick = {
                                    val pr = prodPrice.toDoubleOrNull()
                                    val st = prodStock.toIntOrNull()
                                    if (prodName.isBlank() || pr == null || st == null) {
                                        viewModel.showException("Key product details are incomplete or invalid.")
                                    } else {
                                        viewModel.adminAddNewProduct(
                                            prodName,
                                            pr,
                                            st,
                                            prodCat,
                                            prodDesc,
                                            prodType,
                                            if (prodType == "DIGITAL") prodDevLink else null
                                        )
                                        registerProductOpen = false
                                        prodName = ""
                                        prodPrice = ""
                                        prodStock = ""
                                        prodDesc = ""
                                        prodDevLink = ""
                                    }
                                },
                                modifier = Modifier.weight(1.5f).testTag("save_product_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = Slate900)
                            ) {
                                Text("Register Product", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUserAntiFraudView(
    viewModel: ShopViewModel,
    users: List<User>
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text("Anti-Fraud Control & User Flags", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Slate900)
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            items(users) { usr ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = if (usr.isSuspended) BorderStroke(1.dp, Rose600) else null
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(usr.name, fontWeight = FontWeight.Bold, color = Slate900, fontSize = 14.sp)
                                    if (usr.isSuspended) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Rose100)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("SUSPENDED", color = Rose600, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text("Email: ${usr.email} • Mobile: ${usr.mobile}", fontSize = 11.sp, color = Slate600)
                                Text("Referral Invite Code: [ ${usr.referralCode} ]", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Indigo600)
                            }

                            Button(
                                onClick = { viewModel.toggleUserAuditFlag(usr.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (usr.isSuspended) Emerald600 else Rose600
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("toggle_suspension_${usr.id}")
                            ) {
                                Text(
                                    text = if (usr.isSuspended) "Restore" else "Suspend",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAnalyticsDashboardView(viewModel: ShopViewModel) {
    val analytics by viewModel.adminAnalytics.collectAsStateWithLifecycle()
    val filter by viewModel.analyticsFilter.collectAsStateWithLifecycle()
    val emailNotifications by viewModel.allNotifications.collectAsStateWithLifecycle(emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("analytics_dashboard_scroll"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Selector Chip Row
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CoolBg),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filter:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Slate700,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    listOf(
                        "ALL" to "🌐 All Time",
                        "7_DAYS" to "📅 7 Days",
                        "30_DAYS" to "📅 30 Days"
                    ).forEach { (id, label) ->
                        val active = filter == id
                        Box(
                            modifier = Modifier
                                .clickable { viewModel.analyticsFilter.value = id }
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) Indigo600 else Color.White)
                                .border(1.dp, if (active) Color.Transparent else Slate200, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("filter_$id")
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else Slate700,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 2. Primary KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Slate900),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TOTAL REVENUE REALIZED", color = Indigo100, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("₹${"%,.2f".format(analytics.totalSales)}", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                        
                        Divider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("DAILY AVG", color = Indigo100, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("₹${"%,.0f".format(analytics.salesDaily)}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("WEEKLY PROJ", color = Indigo100, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("₹${"%,.0f".format(analytics.salesWeekly)}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("MONTHLY PROJ", color = Indigo100, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("₹${"%,.0f".format(analytics.salesMonthly)}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("NEW CUSTOMERS", color = Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("${analytics.newCustomersCount}", color = Slate900, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("joined outlet", color = Slate400, fontSize = 9.sp)
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("COMMISSIONS PAID", color = Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("₹${"%,.0f".format(analytics.totalCommissionPaid)}", color = Emerald600, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Text("disbursed rewards", color = Slate400, fontSize = 9.sp)
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ACTIVE REFERRERS", color = Slate500, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("${analytics.activeReferrersCount} Affiliates", color = Slate900, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Tracker",
                            tint = Indigo600,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // 3. Top Selling Products
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Slate200)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "🔥 Top Selling Products",
                        fontWeight = FontWeight.Bold,
                        color = Slate900,
                        fontSize = 14.sp
                    )
                    
                    if (analytics.topSellingProducts.isEmpty()) {
                        Text("No items registered or sold inside range.", color = Slate500, fontSize = 12.sp)
                    } else {
                        analytics.topSellingProducts.forEachIndexed { idx, (name, qty) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = "${idx + 1}. $name",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = Slate800,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$qty units",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = Indigo600
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(Slate100)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(fraction = (qty.toFloat() / 20f).coerceIn(0f, 1f))
                                            .clip(CircleShape)
                                            .background(Indigo600)
                                    )
                                }
                            }
                            if (idx < analytics.topSellingProducts.size - 1) {
                                Divider(color = Slate50, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        // 4. Simulated Outbound System Emails Logs Component
        item {
            var showNotificationsLogs by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Slate50),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Slate200)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("📬 System Outbound Emails Log", fontWeight = FontWeight.Bold, color = Slate900, fontSize = 13.sp)
                            Text("Real-time simulation of system welcome & payment notifications", color = Slate500, fontSize = 10.sp)
                        }
                        Button(
                            onClick = { showNotificationsLogs = !showNotificationsLogs },
                            colors = ButtonDefaults.buttonColors(containerColor = Slate700),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp).testTag("toggle_email_logs")
                        ) {
                            Text(if (showNotificationsLogs) "Hide Logs" else "Show (${emailNotifications.size})", fontSize = 11.sp, color = Color.White)
                        }
                    }

                    if (showNotificationsLogs) {
                        Divider(color = Slate200, modifier = Modifier.padding(vertical = 4.dp))
                        if (emailNotifications.isEmpty()) {
                            Text("No outbound emails recorded in this session. Initiate registrations, purchases, claims, or audits to generate emails.", fontSize = 11.sp, color = Slate500)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                emailNotifications.take(15).forEach { emailItem ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, Slate200)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(text = "Sent To: ${emailItem.recipientEmail}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Slate800)
                                                Text(text = emailItem.eventType, color = Indigo600, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                            Text(text = "Subject: ${emailItem.subject}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Slate900)
                                            Text(text = emailItem.messageBody, fontSize = 10.sp, color = Slate600)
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

@Composable
fun AdminReviewsModerationView(viewModel: ShopViewModel, allReviews: List<Review>) {
    if (allReviews.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No product reviews submitted yet.", color = Slate500, fontSize = 14.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("reviews_moderation_scroll"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(allReviews) { review ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(review.userName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Slate900)
                                Text("User ID: #${review.userId}", fontSize = 10.sp, color = Slate600)
                            }
                            
                            val statusBg = when (review.status) {
                                "APPROVED" -> Emerald100
                                "REJECTED" -> Rose100
                                else -> Orange50
                            }
                            val statusColor = when (review.status) {
                                "APPROVED" -> Emerald600
                                "REJECTED" -> Rose600
                                else -> Orange600
                            }
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(statusBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(review.status, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            (1..5).forEach { star ->
                                val filled = star <= review.rating
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Star $star",
                                    tint = if (filled) GoldAccent else Slate200,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rating: ${review.rating}/5", color = Slate700, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Text(
                            text = review.comment,
                            fontSize = 13.sp,
                            color = Slate800,
                            fontStyle = FontStyle.Italic
                        )

                        Text(
                            text = "Product Reference ID: #${review.productId}",
                            fontSize = 10.sp,
                            color = Slate500,
                            fontWeight = FontWeight.Bold
                        )

                        Divider(color = Slate50)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (review.status == "PENDING") {
                                Button(
                                    onClick = { viewModel.approveOrRejectReview(review.id, false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Rose600),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp).testTag("reject_review_${review.id}")
                                ) {
                                    Text("Decline", fontSize = 11.sp, color = Color.White)
                                }
                                
                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = { viewModel.approveOrRejectReview(review.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp).testTag("approve_review_${review.id}")
                                ) {
                                    Text("Approve", fontSize = 11.sp, color = Color.White)
                                }
                                
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            
                            IconButton(
                                onClick = { viewModel.deleteProductReview(review.id) },
                                modifier = Modifier.size(32.dp).testTag("delete_review_${review.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Review",
                                    tint = Slate500,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
