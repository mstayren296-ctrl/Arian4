package com.example.ui.shop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CartEntry
import com.example.data.ProductItem
import com.example.data.UiState
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk
import com.example.ui.theme.RubyError

@Composable
fun ShopScreen(
    productsState: UiState<List<ProductItem>>,
    cartCount: Int,
    onAddToCart: (ProductItem) -> Unit,
    onOpenCartDrawer: () -> Unit,
    onOpenUploadProduct: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf("All") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VESPER ATELIER",
                    style = MaterialTheme.typography.headlineLarge,
                    color = IvoryText
                )
                Text(
                    text = "Curated Pieces & Collector Drops",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
            }
            IconButton(
                onClick = onOpenCartDrawer,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .border(1.dp, GlassBorder, CircleShape)
                    .testTag("shop_bag_button")
            ) {
                BadgedBox(
                    badge = {
                        if (cartCount > 0) {
                            Badge(containerColor = RoseSilk, contentColor = IvoryText) {
                                Text(cartCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingBag,
                        contentDescription = "Shopping bag",
                        tint = ChampagneGold
                    )
                }
            }
        }

        when (productsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ChampagneGold)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = productsState.message,
                        color = RubyError,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
            is UiState.Success -> {
                val allProducts = productsState.data
                if (allProducts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 84.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LuxuryEmptyStateCard(
                            title = stringResource(R.string.empty_shop_title),
                            subtitle = stringResource(R.string.empty_shop_subtitle),
                            icon = Icons.Outlined.Storefront,
                            ctaText = "List First Product",
                            onCtaClick = onOpenUploadProduct,
                            modifier = Modifier.widthIn(max = 520.dp),
                            testTag = "shop_empty_upload_cta"
                        )
                    }
                } else {
                    val categories = remember(allProducts) {
                        listOf("All") + allProducts.map { it.category.ifBlank { "Atelier" } }.distinct()
                    }
                    val filtered = remember(allProducts, selectedCategory) {
                        if (selectedCategory == "All") allProducts
                        else allProducts.filter { it.category.equals(selectedCategory, ignoreCase = true) }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories, key = { it }) { cat ->
                            val active = cat == selectedCategory
                            Surface(
                                color = if (active) ChampagneGold.copy(alpha = 0.2f) else ObsidianElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) ChampagneGold else GlassBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedCategory = cat }
                                    .testTag("shop_category_$cat")
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) ChampagneGold else MutedSilver,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 168.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = filtered,
                            key = { _, item -> item.id.ifBlank { item.title } }
                        ) { index, product ->
                            LuxuryProductCard(
                                product = product,
                                onAddToCart = { onAddToCart(product) },
                                modifier = Modifier.testTag("product_card_$index")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LuxuryProductCard(
    product: ProductItem,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isHovered by remember { mutableStateOf(false) }

    val imageZoom by animateFloatAsState(
        targetValue = if (isPressed || isHovered) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "product_zoom"
    )

    FrostedGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> isHovered = true
                            PointerEventType.Exit -> isHovered = false
                        }
                    }
                }
            }
            .clickable(interactionSource = interactionSource, indication = null) {
                onAddToCart()
            },
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.86f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(ObsidianElevated)
            ) {
                if (product.mediaType == "video") {
                    VesperVideoPlayer(
                        videoUrl = product.resolvedMediaRef,
                        isActive = false,
                        showControls = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(imageZoom)
                    )
                } else {
                    val productImageModel = rememberResolvedMediaModel(product.resolvedMediaRef, defaultExt = "jpg")
                    AsyncImage(
                        model = productImageModel,
                        contentDescription = product.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(imageZoom)
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.72f))
                            )
                        )
                )

                Surface(
                    color = ObsidianVoid.copy(alpha = 0.76f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = product.category.ifBlank { "Atelier" },
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (product.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$${"%.2f".format(product.price)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = ChampagneGold
                        )
                    )

                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(LuxuryGradientBrush)
                            .clickable(onClick = onAddToCart)
                            .testTag("add_to_bag_${product.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add to bag",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Bag",
                                style = MaterialTheme.typography.labelLarge,
                                color = ObsidianVoid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedBagDrawerOverlay(
    visible: Boolean,
    cartItems: List<CartEntry>,
    totalPrice: Double,
    onDismiss: () -> Unit,
    onUpdateQuantity: (productId: String, delta: Int) -> Unit,
    onPlaceOrder: (shippingAddress: String, onResult: (Result<String>) -> Unit) -> Unit
) {
    var shippingAddress by remember { mutableStateOf("") }
    var confirmedOrderId by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var checkoutError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.72f))
                    .clickable(onClick = onDismiss)
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.9f)
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .imePadding()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Atelier Bag",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IvoryText
                            )
                            Text(
                                text = "${cartItems.sumOf { it.quantity }} piece(s) selected",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ObsidianElevated)
                                .border(1.dp, GlassBorder, CircleShape)
                                .testTag("close_bag_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close bag",
                                tint = IvoryText
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = GlassBorder)

                    if (confirmedOrderId != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Order Placed",
                                style = MaterialTheme.typography.headlineLarge,
                                color = IvoryText
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Confirmation #${confirmedOrderId!!.take(8).uppercase()} saved to Firestore.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                            Spacer(Modifier.height(22.dp))
                            ShimmeringLuxuryButton(
                                text = "Continue Exploring",
                                onClick = {
                                    confirmedOrderId = null
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else if (cartItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBag,
                                contentDescription = null,
                                tint = ChampagneGold.copy(alpha = 0.65f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Your Atelier Bag is empty",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Select any piece from the Atelier storefront to add it here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(cartItems, key = { it.product.id }) { entry ->
                                FrostedGlassCard(
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val bagThumbModel = rememberResolvedMediaModel(
                                            entry.product.resolvedThumbRef.ifBlank { entry.product.resolvedMediaRef },
                                            defaultExt = "jpg"
                                        )
                                        AsyncImage(
                                            model = bagThumbModel,
                                            contentDescription = entry.product.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ObsidianElevated)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.product.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = IvoryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$${"%.2f".format(entry.product.price)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ChampagneGold
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onUpdateQuantity(entry.product.id, -1) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Remove,
                                                    contentDescription = "Decrease quantity",
                                                    tint = IvoryText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = entry.quantity.toString(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = IvoryText
                                            )
                                            IconButton(
                                                onClick = { onUpdateQuantity(entry.product.id, 1) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = "Increase quantity",
                                                    tint = ChampagneGold,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = GlassBorder)
                        Spacer(Modifier.height(12.dp))

                        VesperTextField(
                            value = shippingAddress,
                            onValueChange = { shippingAddress = it },
                            label = "Shipping Destination",
                            placeholder = "Suite 4B, 712 Fifth Ave, NY",
                            modifier = Modifier.testTag("checkout_address_input")
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.titleMedium,
                                color = MutedSilver
                            )
                            Text(
                                text = "$${"%.2f".format(totalPrice)}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = ChampagneGold
                                )
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        if (checkoutError != null) {
                            Text(
                                text = checkoutError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = RubyError
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        ShimmeringLuxuryButton(
                            text = "Complete Order",
                            enabled = shippingAddress.isNotBlank(),
                            isLoading = isSubmitting,
                            onClick = {
                                checkoutError = null
                                isSubmitting = true
                                onPlaceOrder(shippingAddress) { res ->
                                    isSubmitting = false
                                    res.onSuccess { orderId ->
                                        confirmedOrderId = orderId
                                    }.onFailure { err ->
                                        checkoutError = err.localizedMessage ?: "Checkout failed."
                                    }
                                }
                            },
                            testTag = "complete_checkout_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
