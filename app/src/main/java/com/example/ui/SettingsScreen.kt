package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: InventoryViewModel,
    showBackArrow: Boolean = true,
    onBack: () -> Unit
) {
    val expirationThreshold by viewModel.expirationThreshold.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()
    val isNotificationsEnabled by viewModel.isNotificationsEnabled.collectAsStateWithLifecycle()
    val preferredTheme by viewModel.preferredTheme.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()

    val isFirebaseEnabled by viewModel.isFirebaseEnabled.collectAsStateWithLifecycle()
    val firebaseApiKey by viewModel.firebaseApiKey.collectAsStateWithLifecycle()
    val firebaseProjectId by viewModel.firebaseProjectId.collectAsStateWithLifecycle()
    val firebaseAppId by viewModel.firebaseAppId.collectAsStateWithLifecycle()
    val firebaseCollectionName by viewModel.firebaseCollectionName.collectAsStateWithLifecycle()

    var apiKeyInput by remember(firebaseApiKey) { mutableStateOf(firebaseApiKey) }
    var projectIdInput by remember(firebaseProjectId) { mutableStateOf(firebaseProjectId) }
    var appIdInput by remember(firebaseAppId) { mutableStateOf(firebaseAppId) }
    var collectionNameInput by remember(firebaseCollectionName) { mutableStateOf(firebaseCollectionName) }
    var isExpandedConfig by remember { mutableStateOf(false) }

    var isSyncing by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var exportType by remember { mutableStateOf("") } // "json" or "csv"

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    val data = if (exportType == "json") {
                        com.example.util.DataSerializer.exportToJson(allProducts)
                    } else {
                        com.example.util.DataSerializer.exportToCsv(allProducts)
                    }
                    outputStream.write(data.toByteArray())
                    outputStream.flush()
                }
                Toast.makeText(context, "Dışa aktarım başarılı!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Hata oluştu: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val content = inputStream.bufferedReader().use { it.readText() }
                    val products = if (uri.toString().endsWith(".json", true) || content.trim().startsWith("[")) {
                        com.example.util.DataSerializer.importFromJson(content)
                    } else {
                        com.example.util.DataSerializer.importFromCsv(content)
                    }
                    if (products.isNotEmpty()) {
                        viewModel.importProducts(products)
                        Toast.makeText(context, "${products.size} ürün başarıyla içe aktarıldı!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Geçersiz dosya içeriği veya boş liste.", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Hata oluştu: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setNotificationsEnabled(true)
            Toast.makeText(context, "Bildirim izni verildi!", Toast.LENGTH_SHORT).show()
        } else {
            viewModel.setNotificationsEnabled(false)
            Toast.makeText(context, "Bildirim izni reddedildi. Uyarılar gönderilemeyecektir.", Toast.LENGTH_LONG).show()
        }
    }

    val exportJson = {
        exportType = "json"
        createDocumentLauncher.launch("envanter_yedek.json")
    }

    val exportCsv = {
        exportType = "csv"
        createDocumentLauncher.launch("envanter_excel.csv")
    }

    var showResetDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var editingCategoryOldName by remember { mutableStateOf<String?>(null) }
    var editingCategoryNewName by remember { mutableStateOf("") }
    var categoryToDelete by remember { mutableStateOf<String?>(null) }

    var expandedSection by remember { mutableStateOf<String?>("theme") }


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ayarlar", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (showBackArrow) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ExpandableSectionCard(
                title = "Uygulama Teması",
                icon = Icons.Default.Brightness6,
                isExpanded = expandedSection == "theme",
                onExpandedChange = { expandedSection = if (it) "theme" else null }
            ) {
                SettingsRow(
                    icon = Icons.Default.Brightness6,
                    title = "Görünüm Modu",
                    subtitle = when (preferredTheme) {
                        "light" -> "Açık Tema"
                        "dark" -> "Koyu Tema"
                        else -> "Sistem Varsayılanı"
                    },
                    onClick = { showThemeDialog = true }
                )
            }

            ExpandableSectionCard(
                title = "Bildirimler & Uyarılar",
                icon = Icons.Default.NotificationsActive,
                isExpanded = expandedSection == "notifications",
                onExpandedChange = { expandedSection = if (it) "notifications" else null }
            ) {
                // Notification Switch
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("Otomatik Uyarı Bildirimleri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Son kullanma tarihi yaklaşan ürünler için uyarılar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = isNotificationsEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val hasPermission = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        
                                        if (hasPermission) {
                                            viewModel.setNotificationsEnabled(true)
                                        } else {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        viewModel.setNotificationsEnabled(true)
                                    }
                                } else {
                                    viewModel.setNotificationsEnabled(false)
                                }
                            }
                        )
                    }
                }

                AnimatedVisibility(visible = isNotificationsEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Expiration Alert days
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Column {
                                        Text("SKT Bildirim Eşiği", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Ürünlerin son kullanma tarihine kaç gün kala uyarılacağı", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("7 Gün", style = MaterialTheme.typography.bodySmall)
                                    Text("${expirationThreshold} Gün kala uyar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("90 Gün", style = MaterialTheme.typography.bodySmall)
                                }
                                Slider(
                                    value = expirationThreshold.toFloat(),
                                    onValueChange = { viewModel.setExpirationThreshold(it.toInt()) },
                                    valueRange = 7f..90f,
                                    steps = 83
                                )
                            }
                        }

                        // Low Stock Alert threshold
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Column {
                                        Text("Kritik Stok Eşiği", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Ürün miktarı bu seviyenin altına düştüğünde uyar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("1 Adet", style = MaterialTheme.typography.bodySmall)
                                    Text("${lowStockThreshold} Adet ve altı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                                    Text("50 Adet", style = MaterialTheme.typography.bodySmall)
                                }
                                Slider(
                                    value = lowStockThreshold.toFloat(),
                                    onValueChange = { viewModel.setLowStockThreshold(it.toInt()) },
                                    valueRange = 1f..50f,
                                    steps = 49
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ExpandableSectionCard(
                title = "İçe & Dışa Aktar",
                icon = Icons.Default.Sync,
                isExpanded = expandedSection == "import_export",
                onExpandedChange = { expandedSection = if (it) "import_export" else null }
            ) {
                Text(
                    text = "Verilerinizi yedeklemek veya başka cihazlara aktarmak için aşağıdaki seçenekleri kullanabilirsiniz. Çıkarılan CSV dosyaları Excel ile doğrudan açılabilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportJson() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("JSON Çıkar", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { exportCsv() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Excel/CSV Çıkar", maxLines = 1)
                    }
                }

                Button(
                    onClick = { openDocumentLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dosyadan İçe Aktar (JSON/CSV)")
                }
            }

            ExpandableSectionCard(
                title = "Kategori Yönetimi",
                icon = Icons.Default.Folder,
                isExpanded = expandedSection == "categories",
                onExpandedChange = { expandedSection = if (it) "categories" else null }
            ) {
                Text(
                    text = "Ürünleriniz için kullanılan kategorileri özelleştirin. Bir kategoriyi sildiğinizde, o kategoriye ait ürünler otomatik olarak 'Diğer' kategorisine taşınır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("Yeni Kategori Adı") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newCategoryName.trim().isNotEmpty()) {
                                viewModel.addCategory(newCategoryName)
                                newCategoryName = ""
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Ekle")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ekle")
                    }
                }

                val categories by viewModel.categories.collectAsStateWithLifecycle()

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { category ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            editingCategoryOldName = category
                                            editingCategoryNewName = category
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Düzenle",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            categoryToDelete = category
                                        },
                                        enabled = categories.size > 1,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Sil",
                                            tint = if (categories.size > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ExpandableSectionCard(
                title = "Veri Yönetimi",
                icon = Icons.Default.DeleteSweep,
                isExpanded = expandedSection == "data_management",
                onExpandedChange = { expandedSection = if (it) "data_management" else null }
            ) {
                Button(
                    onClick = { showResetDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bütün Envanteri Sıfırla")
                }
            }

            ExpandableSectionCard(
                title = "Firebase Bulut Entegrasyonu",
                icon = Icons.Default.Cloud,
                isExpanded = expandedSection == "firebase",
                onExpandedChange = { expandedSection = if (it) "firebase" else null }
            ) {
                // Sync Switch Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isFirebaseEnabled) 
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                        else 
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = if (isFirebaseEnabled) androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    ) else null,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cloud,
                                    contentDescription = null,
                                    tint = if (isFirebaseEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column {
                                    Text(
                                        text = "Bulut Senkronizasyonu",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Ürün ekleme/düzenleme ve silme işlemlerini otomatik buluta yedekler.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isFirebaseEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        // Make sure config exists, if not warn but allow enabling
                                        val isConfigured = firebaseApiKey.isNotEmpty() || firebaseProjectId.isNotEmpty()
                                        viewModel.setFirebaseEnabled(true)
                                        if (!isConfigured) {
                                            Toast.makeText(context, "Lütfen Firebase yapılandırma bilgilerinizi giriniz.", Toast.LENGTH_LONG).show()
                                            isExpandedConfig = true
                                        } else {
                                            Toast.makeText(context, "Bulut senkronizasyonu aktif edildi.", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        viewModel.setFirebaseEnabled(false)
                                        Toast.makeText(context, "Bulut senkronizasyonu kapatıldı.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }

                        // Backup / Restore actions if enabled
                        if (isFirebaseEnabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        isSyncing = true
                                        viewModel.backupToFirebase(
                                            onSuccess = {
                                                isSyncing = false
                                                Toast.makeText(context, "Bütün veriler Firebase'e başarıyla yedeklendi!", Toast.LENGTH_SHORT).show()
                                            },
                                            onFailure = { err ->
                                                isSyncing = false
                                                Toast.makeText(context, "Yedekleme hatası: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 10.dp)
                                ) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Buluta Yedekle", style = MaterialTheme.typography.labelLarge)
                                }

                                FilledTonalButton(
                                    onClick = {
                                        isSyncing = true
                                        viewModel.restoreFromFirebase(
                                            onSuccess = {
                                                isSyncing = false
                                                Toast.makeText(context, "Buluttaki veriler başarıyla geri yüklendi!", Toast.LENGTH_SHORT).show()
                                            },
                                            onFailure = { err ->
                                                isSyncing = false
                                                Toast.makeText(context, "Veri yükleme hatası: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 10.dp)
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Buluttan Çek", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // Firebase Config details Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isExpandedConfig = !isExpandedConfig }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(
                                        text = "Firebase Yapılandırması",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Manuel API, Proje ve Uygulama bilgileri",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (isExpandedConfig) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = isExpandedConfig) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .padding(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Projenizde google-services.json dosyası yüklü değilse, Firebase ile senkronizasyon yapabilmek için aşağıdaki alanları doldurmanız gerekmektedir. Bilgiler cihazınızda güvenli bir şekilde saklanır.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = projectIdInput,
                                    onValueChange = { projectIdInput = it },
                                    label = { Text("Proje ID (Project ID)") },
                                    placeholder = { Text("Örn: oguz-market-1234") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = apiKeyInput,
                                    onValueChange = { apiKeyInput = it },
                                    label = { Text("Web API Anahtarı (API Key)") },
                                    placeholder = { Text("Örn: AIzaSyD...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = appIdInput,
                                    onValueChange = { appIdInput = it },
                                    label = { Text("Uygulama ID (App ID)") },
                                    placeholder = { Text("Örn: 1:12345678:android:abcde12345") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = collectionNameInput,
                                    onValueChange = { collectionNameInput = it },
                                    label = { Text("Firestore Koleksiyon Adı") },
                                    placeholder = { Text("Örn: oguz_market_products") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = {
                                        viewModel.setFirebaseProjectId(projectIdInput.trim())
                                        viewModel.setFirebaseApiKey(apiKeyInput.trim())
                                        viewModel.setFirebaseAppId(appIdInput.trim())
                                        viewModel.setFirebaseCollectionName(collectionNameInput.trim())
                                        Toast.makeText(context, "Yapılandırma başarıyla kaydedildi!", Toast.LENGTH_SHORT).show()
                                        // Dismiss keyboard / collapse config if successfully filled
                                        if (projectIdInput.isNotEmpty() && apiKeyInput.isNotEmpty() && appIdInput.isNotEmpty()) {
                                            isExpandedConfig = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Yapılandırmayı Kaydet")
                                }
                            }
                        }
                    }
                }
            }

            // Sync loading indicator dialog
            if (isSyncing) {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("Bulut Eşitlemesi") },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text("Senkronize ediliyor, lütfen bekleyin...")
                        }
                    },
                    confirmButton = {}
                )
            }

            // Developer and App Info
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Uygulama Bilgisi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = "Bu uygulama Oğuz market için özel olarak geliştirilmiştir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Geliştirici:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "Adil Oğuz",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog for Theme selection
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Görünüm Teması") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val themes = listOf(
                        "system" to "Sistem Varsayılanı",
                        "light" to "Açık Tema",
                        "dark" to "Koyu Tema"
                    )
                    themes.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (preferredTheme == key),
                                    onClick = {
                                        viewModel.setPreferredTheme(key)
                                        showThemeDialog = false
                                    }
                                )
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (preferredTheme == key),
                                onClick = {
                                    viewModel.setPreferredTheme(key)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    // Reset Confirmation Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Emin misiniz?") },
            text = { Text("Bütün envanter verileri kalıcı olarak silinecektir. Bu işlem geri alınamaz.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllProducts()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Evet, Sıfırla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    // Dialog for Editing Category
    if (editingCategoryOldName != null) {
        AlertDialog(
            onDismissRequest = { editingCategoryOldName = null },
            title = { Text("Kategoriyi Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "'${editingCategoryOldName}' kategorisini yeniden adlandırıyorsunuz. Bu kategoriye ait tüm ürünlerin kategorisi yeni adıyla güncellenecektir.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = editingCategoryNewName,
                        onValueChange = { editingCategoryNewName = it },
                        label = { Text("Yeni Kategori Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val old = editingCategoryOldName
                        val new = editingCategoryNewName.trim()
                        if (old != null && new.isNotEmpty() && old != new) {
                            viewModel.editCategory(old, new)
                        }
                        editingCategoryOldName = null
                    }
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCategoryOldName = null }) {
                    Text("İptal")
                }
            }
        )
    }

    // Dialog for Deleting Category
    if (categoryToDelete != null) {
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Kategoriyi Sil") },
            text = {
                Text(
                    text = "'${categoryToDelete}' kategorisini silmek istediğinizden emin misiniz? Bu kategoriye ait tüm ürünler 'Diğer' (veya kalan ilk kategori) kategorisine taşınacaktır."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = categoryToDelete
                        if (target != null) {
                            viewModel.deleteCategory(target)
                        }
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
fun SettingsCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun ExpandableSectionCard(
    title: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandedChange(!isExpanded) }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    content()
                }
            }
        }
    }
}


@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(28.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
