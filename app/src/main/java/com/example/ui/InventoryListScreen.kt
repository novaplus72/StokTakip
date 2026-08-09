package com.example.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.data.Product
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryListScreen(
    viewModel: InventoryViewModel,
    showBackArrow: Boolean = true,
    onBack: () -> Unit,
    onProductClick: (Long) -> Unit
) {
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()
    val expirationThreshold by viewModel.expirationThreshold.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Hepsi") }
    var sortOrder by remember { mutableStateOf("Tarih (Eski)") }

    val filteredProducts = allProducts.filter { product ->
        val matchesSearch = product.name.contains(searchQuery, ignoreCase = true) || 
                            product.barcode.contains(searchQuery)
        
        val matchesCategory = if (selectedCategory == "Hepsi") {
            true
        } else if (selectedCategory == "Kritik Stok") {
            product.quantity <= lowStockThreshold
        } else if (selectedCategory == "Yaklaşan SKT") {
            val hasExp = product.expirationDate > 0
            val isExpired = hasExp && product.expirationDate < System.currentTimeMillis()
            val isExpiringSoon = hasExp && !isExpired && product.expirationDate < (System.currentTimeMillis() + expirationThreshold * 24L * 60L * 60L * 1000L)
            isExpired || isExpiringSoon
        } else {
            product.category == selectedCategory
        }

        matchesSearch && matchesCategory
    }.sortedWith(Comparator { p1, p2 ->
        when (sortOrder) {
            "İsim (A-Z)" -> p1.name.compareTo(p2.name, ignoreCase = true)
            "İsim (Z-A)" -> p2.name.compareTo(p1.name, ignoreCase = true)
            "Adet (Artan)" -> p1.quantity.compareTo(p2.quantity)
            "Adet (Azalan)" -> p2.quantity.compareTo(p1.quantity)
            "SKT (Yakın)" -> p1.expirationDate.compareTo(p2.expirationDate)
            "SKT (Uzak)" -> p2.expirationDate.compareTo(p1.expirationDate)
            "Tarih (Eski)" -> p1.addedDate.compareTo(p2.addedDate)
            "Tarih (Yeni)" -> p2.addedDate.compareTo(p1.addedDate)
            else -> p1.addedDate.compareTo(p2.addedDate)
        }
    })

    var showSortMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tüm Envanter (${filteredProducts.size})") },
                navigationIcon = {
                    if (showBackArrow) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(androidx.compose.material.icons.Icons.Default.List, contentDescription = "Sırala")
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            listOf(
                                "Tarih (Yeni)", "Tarih (Eski)", 
                                "İsim (A-Z)", "İsim (Z-A)", 
                                "Adet (Artan)", "Adet (Azalan)", 
                                "SKT (Yakın)", "SKT (Uzak)"
                            ).forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = { 
                                        sortOrder = option
                                        showSortMenu = false
                                    },
                                    trailingIcon = if (sortOrder == option) {
                                        { Icon(androidx.compose.material.icons.Icons.Default.Check, contentDescription = "Seçili", modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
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
        ) {
            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Ürün adı veya barkod ara...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Ara") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true
            )

            // Category & Status Chips Scrollable Row
            val chips = remember(categories) {
                listOf("Hepsi", "Kritik Stok", "Yaklaşan SKT") + categories
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chips.forEach { chipName ->
                    FilterChip(
                        selected = selectedCategory == chipName,
                        onClick = { selectedCategory = chipName },
                        label = { Text(chipName) }
                    )
                }
            }

            // Products list
            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text(
                        text = "Aranan kriterlere uygun ürün bulunamadı.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp, top = 8.dp)
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        ProductItem(
                            product = product,
                            lowStockThreshold = lowStockThreshold,
                            onClick = { onProductClick(product.id) },
                            onIncrease = { viewModel.updateProductQuantity(product, 1) },
                            onDecrease = { viewModel.updateProductQuantity(product, -1) },
                            onDelete = { viewModel.deleteProduct(product) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductItem(
    product: Product, 
    lowStockThreshold: Int = 5, 
    onClick: () -> Unit,
    onIncrease: () -> Unit = {},
    onDecrease: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val hasExpiration = product.expirationDate > 0
    val dateString = if (hasExpiration) dateFormat.format(Date(product.expirationDate)) else "SKT Yok"
    
    val currentTime = System.currentTimeMillis()
    val isExpired = hasExpiration && product.expirationDate < currentTime
    val isExpiringSoon = hasExpiration && !isExpired && product.expirationDate < (currentTime + (7L * 24 * 60 * 60 * 1000))
    val isLowStock = product.quantity <= lowStockThreshold

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpired) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                             else if (isExpiringSoon) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                             else if (isLowStock) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                             else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    if (!product.imageUri.isNullOrEmpty()) {
                        Image(
                            painter = rememberAsyncImagePainter(model = Uri.parse(product.imageUri)),
                            contentDescription = "Ürün Fotoğrafı",
                            modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Ürün",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "Barkod: ${product.barcode.ifEmpty { "Barkodsuz" }}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = product.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (isLowStock) {
                            Surface(
                                color = MaterialTheme.colorScheme.error,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = "Kritik Stok!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
                    if (isExpired || isExpiringSoon || isLowStock) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = "Uyarı",
                            tint = if (isExpired) MaterialTheme.colorScheme.error 
                                   else if (isExpiringSoon) MaterialTheme.colorScheme.tertiary
                                   else MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Clear, 
                        contentDescription = "Sil", 
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDecrease) {
                        Text("-", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${product.quantity} Adet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = onIncrease) {
                        Icon(
                            imageVector = Icons.Default.Add, 
                            contentDescription = "Artır"
                        )
                    }
                }
            }
        }
    }
}
