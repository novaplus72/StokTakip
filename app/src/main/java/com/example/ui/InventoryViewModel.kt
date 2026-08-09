package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Product
import com.example.data.ProductRepository
import com.example.data.SettingsManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InventoryViewModel(
    private val repository: ProductRepository,
    private val settingsManager: SettingsManager
) : ViewModel() {

    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val expirationThreshold: StateFlow<Int> = settingsManager.expirationThreshold
    val lowStockThreshold: StateFlow<Int> = settingsManager.lowStockThreshold
    val isNotificationsEnabled: StateFlow<Boolean> = settingsManager.isNotificationsEnabled
    val preferredTheme: StateFlow<String> = settingsManager.preferredTheme
    val categories: StateFlow<List<String>> = settingsManager.categories

    val isFirebaseEnabled: StateFlow<Boolean> = settingsManager.isFirebaseEnabled
    val firebaseApiKey: StateFlow<String> = settingsManager.firebaseApiKey
    val firebaseProjectId: StateFlow<String> = settingsManager.firebaseProjectId
    val firebaseAppId: StateFlow<String> = settingsManager.firebaseAppId
    val firebaseCollectionName: StateFlow<String> = settingsManager.firebaseCollectionName

    @OptIn(ExperimentalCoroutinesApi::class)
    val expiringProducts: StateFlow<List<Product>> = settingsManager.expirationThreshold
        .flatMapLatest { threshold ->
            repository.getExpiringProducts(threshold)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    suspend fun getProductById(id: Long): Product? {
        return repository.getProductById(id)
    }

    fun saveProduct(
        id: Long = 0,
        barcode: String,
        name: String,
        expirationDate: Long,
        quantity: Int,
        imageUri: String?,
        category: String = "Diğer"
    ) {
        viewModelScope.launch {
            val product = Product(
                id = id,
                barcode = barcode,
                name = name,
                expirationDate = expirationDate,
                quantity = quantity,
                imageUri = imageUri,
                category = category
            )
            val finalId = if (id == 0L) {
                repository.insertProduct(product)
            } else {
                repository.updateProduct(product)
                id
            }
            if (settingsManager.isFirebaseEnabled()) {
                com.example.util.FirebaseSyncHelper.uploadProduct(
                    com.example.StokTakipApplication.instance,
                    settingsManager,
                    product.copy(id = finalId)
                )
            }
        }
    }

    fun importProducts(products: List<Product>) {
        viewModelScope.launch {
            products.forEach { product ->
                // Check if a product with the same barcode exists to merge/update, or insert as new
                val finalId = if (product.barcode.isNotEmpty()) {
                    val existing = repository.getProductByBarcode(product.barcode)
                    if (existing != null) {
                        val updated = product.copy(
                            id = existing.id,
                            quantity = existing.quantity + product.quantity
                        )
                        repository.updateProduct(updated)
                        existing.id
                    } else {
                        repository.insertProduct(product.copy(id = 0)) // Ensure autoGenerate id
                    }
                } else {
                    repository.insertProduct(product.copy(id = 0)) // Ensure autoGenerate id
                }
                if (settingsManager.isFirebaseEnabled()) {
                    com.example.util.FirebaseSyncHelper.uploadProduct(
                        com.example.StokTakipApplication.instance,
                        settingsManager,
                        product.copy(id = finalId)
                    )
                }
            }
        }
    }

    fun updateProductQuantity(product: Product, change: Int) {
        val newQuantity = (product.quantity + change).coerceAtLeast(0)
        if (newQuantity == product.quantity) return
        saveProduct(
            id = product.id,
            barcode = product.barcode,
            name = product.name,
            expirationDate = product.expirationDate,
            quantity = newQuantity,
            imageUri = product.imageUri,
            category = product.category
        )
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            if (settingsManager.isFirebaseEnabled()) {
                com.example.util.FirebaseSyncHelper.deleteProduct(
                    com.example.StokTakipApplication.instance,
                    settingsManager,
                    product.id
                )
            }
        }
    }

    fun setFirebaseEnabled(enabled: Boolean) {
        settingsManager.setFirebaseEnabled(enabled)
    }

    fun setFirebaseApiKey(apiKey: String) {
        settingsManager.setFirebaseApiKey(apiKey)
    }

    fun setFirebaseProjectId(projectId: String) {
        settingsManager.setFirebaseProjectId(projectId)
    }

    fun setFirebaseAppId(appId: String) {
        settingsManager.setFirebaseAppId(appId)
    }

    fun setFirebaseCollectionName(name: String) {
        settingsManager.setFirebaseCollectionName(name)
    }

    fun backupToFirebase(
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val products = allProducts.value
                val success = com.example.util.FirebaseSyncHelper.backupAll(
                    com.example.StokTakipApplication.instance,
                    settingsManager,
                    products
                )
                if (success) {
                    onSuccess()
                } else {
                    onFailure(Exception("Yedekleme başarısız oldu. Lütfen Firebase yapılandırmanızı kontrol edin."))
                }
            } catch (e: Exception) {
                onFailure(e)
            }
        }
    }

    fun restoreFromFirebase(
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val products = com.example.util.FirebaseSyncHelper.fetchAll(
                    com.example.StokTakipApplication.instance,
                    settingsManager
                )
                if (products != null) {
                    // Overwrite local or merge? Let's merge them!
                    products.forEach { product ->
                        val existing = repository.getProductById(product.id)
                        if (existing != null) {
                            repository.updateProduct(product)
                        } else {
                            repository.insertProduct(product)
                        }
                    }
                    onSuccess()
                } else {
                    onFailure(Exception("Buluttan veriler çekilemedi. Yapılandırmanızı kontrol edin."))
                }
            } catch (e: Exception) {
                onFailure(e)
            }
        }
    }

    fun setExpirationThreshold(days: Int) {
        settingsManager.setExpirationThreshold(days)
    }

    fun setLowStockThreshold(count: Int) {
        settingsManager.setLowStockThreshold(count)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        settingsManager.setNotificationsEnabled(enabled)
    }

    fun setPreferredTheme(theme: String) {
        settingsManager.setPreferredTheme(theme)
    }

    fun addCategory(categoryName: String) {
        val current = categories.value.toMutableList()
        val trimmed = categoryName.trim()
        if (trimmed.isNotEmpty() && !current.contains(trimmed)) {
            current.add(trimmed)
            settingsManager.setCategories(current)
        }
    }

    fun editCategory(oldName: String, newName: String) {
        val current = categories.value.toMutableList()
        val trimmedOld = oldName.trim()
        val trimmedNew = newName.trim()
        if (trimmedNew.isNotEmpty() && current.contains(trimmedOld)) {
            val index = current.indexOf(trimmedOld)
            if (index != -1) {
                current[index] = trimmedNew
                settingsManager.setCategories(current)
                viewModelScope.launch {
                    repository.updateProductCategory(trimmedOld, trimmedNew)
                }
            }
        }
    }

    fun deleteCategory(categoryName: String) {
        val current = categories.value.toMutableList()
        val trimmed = categoryName.trim()
        if (current.contains(trimmed)) {
            current.remove(trimmed)
            if (current.isEmpty()) {
                current.add("Diğer")
            }
            settingsManager.setCategories(current)
            val fallbackCategory = if (current.contains("Diğer")) "Diğer" else current.first()
            viewModelScope.launch {
                repository.updateProductCategory(trimmed, fallbackCategory)
            }
        }
    }

    fun clearAllProducts() {
        viewModelScope.launch {
            allProducts.value.forEach {
                repository.deleteProduct(it)
            }
        }
    }
}
