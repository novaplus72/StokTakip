package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Product

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: InventoryViewModel,
    showBackArrow: Boolean = true,
    onBack: () -> Unit,
    onProductClick: (Long) -> Unit
) {
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()
    val expirationThreshold by viewModel.expirationThreshold.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    // Calculations
    val totalUniqueProducts = allProducts.size
    val totalQuantity = allProducts.sumOf { it.quantity }
    
    val lowStockProducts = allProducts.filter { it.quantity <= lowStockThreshold }
    
    val currentTime = System.currentTimeMillis()
    val warningTime = currentTime + (expirationThreshold * 24L * 60L * 60L * 1000L)
    
    val expiredProducts = allProducts.filter { it.expirationDate < currentTime }
    val soonExpiringProducts = allProducts.filter { 
        it.expirationDate in currentTime..warningTime 
    }

    // Category based distribution
    val categoryStats = remember(allProducts, categories) {
        val stats = mutableMapOf<String, Int>()
        // Initialize all categories with 0
        categories.forEach { stats[it] = 0 }
        stats["Diğer"] = 0
        
        allProducts.forEach { p ->
            val cat = p.category
            stats[cat] = (stats[cat] ?: 0) + p.quantity
        }
        stats.toList().sortedByDescending { it.second }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analiz ve Raporlar", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (showBackArrow) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Hero Dashboard Header Card with modern gradient background
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                )
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Text(
                            text = "Genel Envanter Değeri",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$totalQuantity Adet Ürün",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatMiniItem(
                                icon = Icons.Default.Inventory,
                                label = "Ürün Çeşidi",
                                value = "$totalUniqueProducts",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            StatMiniItem(
                                icon = Icons.Default.Warning,
                                label = "Düşük Stok",
                                value = "${lowStockProducts.size}",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            StatMiniItem(
                                icon = Icons.Default.HourglassEmpty,
                                label = "SKT Geçen",
                                value = "${expiredProducts.size}",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // Section: Stock Health
            Text(
                text = "Stok Sağlığı Durumu",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StockHealthCard(
                    title = "Kritik Stoklar",
                    count = lowStockProducts.size,
                    description = "Acil tedarik gerekebilir",
                    color = MaterialTheme.colorScheme.error,
                    icon = Icons.Default.TrendingDown,
                    modifier = Modifier.weight(1f)
                )
                StockHealthCard(
                    title = "SKT Uyarıları",
                    count = expiredProducts.size + soonExpiringProducts.size,
                    description = "${expiredProducts.size} tüketilmiş, ${soonExpiringProducts.size} yaklaşıyor",
                    color = MaterialTheme.colorScheme.tertiary,
                    icon = Icons.Default.CalendarToday,
                    modifier = Modifier.weight(1f)
                )
            }

            // Section: Category Breakdown
            Text(
                text = "Kategori Bazlı Dağılım",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    categoryStats.forEach { (categoryName, quantity) ->
                        val percentage = if (totalQuantity > 0) quantity.toFloat() / totalQuantity else 0f
                        CategoryProgressItem(
                            categoryName = categoryName,
                            quantity = quantity,
                            percentage = percentage
                        )
                    }
                }
            }

            // Section: Critical Alerts & Recommendation
            if (lowStockProducts.isNotEmpty() || expiredProducts.isNotEmpty() || soonExpiringProducts.isNotEmpty()) {
                Text(
                    text = "Önemli Sistem Önerileri",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (expiredProducts.isNotEmpty()) {
                            RecommendationRow(
                                icon = Icons.Default.Cancel,
                                title = "SKT Tarihi Geçmiş Ürünler Mevcut",
                                description = "${expiredProducts.size} adet son kullanma tarihi geçmiş ürünün raflardan kaldırılması gerekiyor.",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        if (lowStockProducts.isNotEmpty()) {
                            if (expiredProducts.isNotEmpty()) Spacer(modifier = Modifier.height(12.dp))
                            RecommendationRow(
                                icon = Icons.Default.ShoppingCart,
                                title = "Düşük Stok Seviyesi",
                                description = "${lowStockProducts.size} farklı ürün kritik seviyenin altında. Sipariş oluşturulması önerilir.",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (soonExpiringProducts.isNotEmpty()) {
                            if (expiredProducts.isNotEmpty() || lowStockProducts.isNotEmpty()) Spacer(modifier = Modifier.height(12.dp))
                            RecommendationRow(
                                icon = Icons.Default.Schedule,
                                title = "Yaklaşan Son Kullanma Tarihleri",
                                description = "${soonExpiringProducts.size} ürünün SKT'sine az zaman kaldı. Kampanyalı satış veya öncelikli kullanım önerilir.",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatMiniItem(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(MaterialTheme.shapes.small)
                .background(tint.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = tint)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = tint.copy(alpha = 0.8f))
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tint)
        }
    }
}

@Composable
fun StockHealthCard(
    title: String,
    count: Int,
    description: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = color.copy(alpha = 0.12f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    }
                }
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CategoryProgressItem(
    categoryName: String,
    quantity: Int,
    percentage: Float
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier.size(8.dp)
                ) {}
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "$quantity Adet (%${(percentage * 100).toInt()})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { percentage },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(MaterialTheme.shapes.extraSmall),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
        )
    }
}

@Composable
fun RecommendationRow(
    icon: ImageVector,
    title: String,
    description: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
