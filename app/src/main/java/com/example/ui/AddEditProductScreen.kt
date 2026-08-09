package com.example.ui

import android.app.DatePickerDialog
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    viewModel: InventoryViewModel,
    barcode: String?,
    productId: Long?,
    backStackEntry: androidx.navigation.NavBackStackEntry?,
    onBack: () -> Unit,
    onNavigateToCamera: () -> Unit,
    onNavigateToScanner: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var name by rememberSaveable { mutableStateOf("") }
    var barcodeField by rememberSaveable { mutableStateOf(barcode ?: "") }
    var quantity by rememberSaveable { mutableStateOf("1") }
    var expirationDate by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var imageUri by rememberSaveable { mutableStateOf<String?>(null) }
    var category by rememberSaveable { mutableStateOf("Diğer") }
    var isLoaded by rememberSaveable { mutableStateOf(false) }
    
    val savedStateHandle = backStackEntry?.savedStateHandle
    val capturedImage = savedStateHandle?.get<String>("captured_image_uri")
    val scannedBarcode = savedStateHandle?.get<String>("scanned_barcode")
    
    LaunchedEffect(capturedImage) {
        if (capturedImage != null) {
            imageUri = capturedImage
            savedStateHandle.remove<String>("captured_image_uri")
        }
    }

    LaunchedEffect(scannedBarcode) {
        if (scannedBarcode != null) {
            barcodeField = scannedBarcode
            savedStateHandle.remove<String>("scanned_barcode")
        }
    }
    
    LaunchedEffect(productId) {
        if (productId != null && !isLoaded) {
            val product = viewModel.getProductById(productId)
            if (product != null) {
                name = product.name
                barcodeField = product.barcode
                quantity = product.quantity.toString()
                expirationDate = product.expirationDate
                category = product.category
                imageUri = product.imageUri
                isLoaded = true
            }
        }
    }

    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            expirationDate = cal.timeInMillis
        },
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (productId != null) "Ürün Düzenle" else "Yeni Ürün Ekle") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (imageUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(model = Uri.parse(imageUri)),
                    contentDescription = "Ürün Fotoğrafı",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }

            Button(
                onClick = onNavigateToCamera,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ürün Fotoğrafı Çek")
            }

            OutlinedTextField(
                value = barcodeField,
                onValueChange = { barcodeField = it },
                label = { Text("Barkod") },
                trailingIcon = {
                    IconButton(onClick = onNavigateToScanner) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Barkod Tara",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Ürün Adı") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it },
                label = { Text("Adet") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            // Son Kullanma Tarihi (SKT) Akıllı Seçici Kartı
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Son Kullanma Tarihi (SKT)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        FilledTonalIconButton(
                            onClick = { datePickerDialog.show() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Takvim Aç",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    
                    // Gösterge Alanı (Büyük ve Net)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dateFormat.format(Date(expirationDate)),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    
                    // Manuel İnce Ayar (Gün, Ay, Yıl Artırma / Azaltma)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val cal = Calendar.getInstance()
                        cal.timeInMillis = expirationDate
                        
                        // Gün Değiştirici
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Gün", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val currentCal = Calendar.getInstance().apply { timeInMillis = expirationDate }
                                        currentCal.add(Calendar.DAY_OF_MONTH, -1)
                                        expirationDate = currentCal.timeInMillis
                                    },
                                    modifier = Modifier.size(28.dp),
                                    shape = androidx.compose.foundation.shape.CircleShape
                                ) {
                                    Text("-", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                                Text(
                                    text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                FilledTonalIconButton(
                                    onClick = {
                                        val currentCal = Calendar.getInstance().apply { timeInMillis = expirationDate }
                                        currentCal.add(Calendar.DAY_OF_MONTH, 1)
                                        expirationDate = currentCal.timeInMillis
                                    },
                                    modifier = Modifier.size(28.dp),
                                    shape = androidx.compose.foundation.shape.CircleShape
                                ) {
                                    Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                            }
                        }
                        
                        // Ay Değiştirici
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text("Ay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val currentCal = Calendar.getInstance().apply { timeInMillis = expirationDate }
                                        currentCal.add(Calendar.MONTH, -1)
                                        expirationDate = currentCal.timeInMillis
                                    },
                                    modifier = Modifier.size(28.dp),
                                    shape = androidx.compose.foundation.shape.CircleShape
                                ) {
                                    Text("-", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                                Text(
                                    text = SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                FilledTonalIconButton(
                                    onClick = {
                                        val currentCal = Calendar.getInstance().apply { timeInMillis = expirationDate }
                                        currentCal.add(Calendar.MONTH, 1)
                                        expirationDate = currentCal.timeInMillis
                                    },
                                    modifier = Modifier.size(28.dp),
                                    shape = androidx.compose.foundation.shape.CircleShape
                                ) {
                                    Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                            }
                        }
                        
                        // Yıl Değiştirici
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Yıl", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val currentCal = Calendar.getInstance().apply { timeInMillis = expirationDate }
                                        currentCal.add(Calendar.YEAR, -1)
                                        expirationDate = currentCal.timeInMillis
                                    },
                                    modifier = Modifier.size(28.dp),
                                    shape = androidx.compose.foundation.shape.CircleShape
                                ) {
                                    Text("-", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                                Text(
                                    text = cal.get(Calendar.YEAR).toString(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                FilledTonalIconButton(
                                    onClick = {
                                        val currentCal = Calendar.getInstance().apply { timeInMillis = expirationDate }
                                        currentCal.add(Calendar.YEAR, 1)
                                        expirationDate = currentCal.timeInMillis
                                    },
                                    modifier = Modifier.size(28.dp),
                                    shape = androidx.compose.foundation.shape.CircleShape
                                ) {
                                    Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                            }
                        }
                    }
                    
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    
                    // Pratik Hızlı Seçim Butonları
                    Text(
                        text = "Hızlı Tarih Presetleri:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            Triple("+3 Gün", Calendar.DAY_OF_YEAR, 3),
                            Triple("+1 Hafta", Calendar.DAY_OF_YEAR, 7),
                            Triple("+2 Hafta", Calendar.DAY_OF_YEAR, 14),
                            Triple("+1 Ay", Calendar.MONTH, 1),
                            Triple("+3 Ay", Calendar.MONTH, 3),
                            Triple("+6 Ay", Calendar.MONTH, 6),
                            Triple("+1 Yıl", Calendar.YEAR, 1)
                        )
                        
                        presets.forEach { preset ->
                            SuggestionChip(
                                onClick = {
                                    val currentCal = Calendar.getInstance()
                                    currentCal.add(preset.second, preset.third)
                                    expirationDate = currentCal.timeInMillis
                                },
                                label = { Text(preset.first) }
                            )
                        }
                    }
                }
            }

            Text("Kategori Seçin", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.saveProduct(
                        id = productId ?: 0L,
                        barcode = barcodeField,
                        name = name,
                        expirationDate = expirationDate,
                        quantity = quantity.toIntOrNull() ?: 0,
                        imageUri = imageUri,
                        category = category
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kaydet")
            }
        }
    }
}
