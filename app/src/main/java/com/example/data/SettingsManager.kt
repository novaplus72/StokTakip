package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("stok_takip_settings", Context.MODE_PRIVATE)

    private val _expirationThreshold = MutableStateFlow(getExpirationThreshold())
    val expirationThreshold: StateFlow<Int> = _expirationThreshold.asStateFlow()

    private val _lowStockThreshold = MutableStateFlow(getLowStockThreshold())
    val lowStockThreshold: StateFlow<Int> = _lowStockThreshold.asStateFlow()

    private val _isNotificationsEnabled = MutableStateFlow(isNotificationsEnabled())
    val isNotificationsEnabled: StateFlow<Boolean> = _isNotificationsEnabled.asStateFlow()

    private val _preferredTheme = MutableStateFlow(getPreferredTheme())
    val preferredTheme: StateFlow<String> = _preferredTheme.asStateFlow()

    private val _categories = MutableStateFlow(getCategories())
    val categories: StateFlow<List<String>> = _categories.asStateFlow()

    private val _isFirebaseEnabled = MutableStateFlow(isFirebaseEnabled())
    val isFirebaseEnabled: StateFlow<Boolean> = _isFirebaseEnabled.asStateFlow()

    private val _firebaseApiKey = MutableStateFlow(getFirebaseApiKey())
    val firebaseApiKey: StateFlow<String> = _firebaseApiKey.asStateFlow()

    private val _firebaseProjectId = MutableStateFlow(getFirebaseProjectId())
    val firebaseProjectId: StateFlow<String> = _firebaseProjectId.asStateFlow()

    private val _firebaseAppId = MutableStateFlow(getFirebaseAppId())
    val firebaseAppId: StateFlow<String> = _firebaseAppId.asStateFlow()

    private val _firebaseCollectionName = MutableStateFlow(getFirebaseCollectionName())
    val firebaseCollectionName: StateFlow<String> = _firebaseCollectionName.asStateFlow()

    fun getExpirationThreshold(): Int = prefs.getInt("expiration_threshold_days", 30)
    fun setExpirationThreshold(days: Int) {
        prefs.edit().putInt("expiration_threshold_days", days).apply()
        _expirationThreshold.value = days
    }

    fun getLowStockThreshold(): Int = prefs.getInt("low_stock_threshold", 5)
    fun setLowStockThreshold(count: Int) {
        prefs.edit().putInt("low_stock_threshold", count).apply()
        _lowStockThreshold.value = count
    }

    fun isNotificationsEnabled(): Boolean = prefs.getBoolean("notifications_enabled", false)
    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
        _isNotificationsEnabled.value = enabled
    }

    fun getPreferredTheme(): String = prefs.getString("preferred_theme", "system") ?: "system"
    fun setPreferredTheme(theme: String) {
        prefs.edit().putString("preferred_theme", theme).apply()
        _preferredTheme.value = theme
    }

    fun getCategories(): List<String> {
        val serialized = prefs.getString("product_categories", "Gıda,İçecek,Temizlik,Süt Ürünleri,Kişisel Bakım,Diğer") ?: "Gıda,İçecek,Temizlik,Süt Ürünleri,Kişisel Bakım,Diğer"
        return serialized.split(",").filter { it.isNotEmpty() }
    }

    fun setCategories(list: List<String>) {
        val serialized = list.joinToString(",")
        prefs.edit().putString("product_categories", serialized).apply()
        _categories.value = list
    }

    fun isFirebaseEnabled(): Boolean = prefs.getBoolean("firebase_sync_enabled", false)
    fun setFirebaseEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("firebase_sync_enabled", enabled).apply()
        _isFirebaseEnabled.value = enabled
    }

    fun getFirebaseApiKey(): String = prefs.getString("firebase_api_key", "") ?: ""
    fun setFirebaseApiKey(apiKey: String) {
        prefs.edit().putString("firebase_api_key", apiKey).apply()
        _firebaseApiKey.value = apiKey
    }

    fun getFirebaseProjectId(): String = prefs.getString("firebase_project_id", "") ?: ""
    fun setFirebaseProjectId(projectId: String) {
        prefs.edit().putString("firebase_project_id", projectId).apply()
        _firebaseProjectId.value = projectId
    }

    fun getFirebaseAppId(): String = prefs.getString("firebase_app_id", "") ?: ""
    fun setFirebaseAppId(appId: String) {
        prefs.edit().putString("firebase_app_id", appId).apply()
        _firebaseAppId.value = appId
    }

    fun getFirebaseCollectionName(): String = prefs.getString("firebase_collection_name", "oguz_market_products") ?: "oguz_market_products"
    fun setFirebaseCollectionName(name: String) {
        val collectionName = if (name.trim().isEmpty()) "oguz_market_products" else name.trim()
        prefs.edit().putString("firebase_collection_name", collectionName).apply()
        _firebaseCollectionName.value = collectionName
    }
}
