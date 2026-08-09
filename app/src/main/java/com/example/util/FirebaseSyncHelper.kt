package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.Product
import com.example.data.SettingsManager
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FirebaseSyncHelper {
    private const val TAG = "FirebaseSyncHelper"

    fun initialize(context: Context, settingsManager: SettingsManager): Boolean {
        return try {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                return true
            }

            val apiKey = settingsManager.getFirebaseApiKey().trim()
            val projectId = settingsManager.getFirebaseProjectId().trim()
            val appId = settingsManager.getFirebaseAppId().trim()

            if (apiKey.isNotEmpty() && projectId.isNotEmpty() && appId.isNotEmpty()) {
                Log.d(TAG, "Initializing Firebase manually with saved configuration...")
                val options = FirebaseOptions.Builder()
                    .setApiKey(apiKey)
                    .setProjectId(projectId)
                    .setApplicationId(appId)
                    .build()
                FirebaseApp.initializeApp(context, options)
                true
            } else {
                Log.d(TAG, "Attempting default Firebase initialization (requires google-services.json)...")
                try {
                    FirebaseApp.initializeApp(context)
                    true
                } catch (e: Exception) {
                    Log.e(TAG, "Default Firebase initialization failed: ${e.message}")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization failed: ${e.message}", e)
            false
        }
    }

    private fun getFirestoreInstance(context: Context, settingsManager: SettingsManager): FirebaseFirestore? {
        val initialized = initialize(context, settingsManager)
        return if (initialized) {
            try {
                FirebaseFirestore.getInstance()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get Firestore instance: ${e.message}")
                null
            }
        } else {
            null
        }
    }

    suspend fun uploadProduct(context: Context, settingsManager: SettingsManager, product: Product): Boolean = withContext(Dispatchers.IO) {
        if (!settingsManager.isFirebaseEnabled()) return@withContext false
        val db = getFirestoreInstance(context, settingsManager) ?: return@withContext false
        val collection = settingsManager.getFirebaseCollectionName()

        return@withContext try {
            val productMap = mapOf(
                "id" to product.id,
                "barcode" to product.barcode,
                "name" to product.name,
                "expirationDate" to product.expirationDate,
                "quantity" to product.quantity,
                "imageUri" to (product.imageUri ?: ""),
                "addedDate" to product.addedDate,
                "category" to product.category
            )
            Tasks.await(db.collection(collection).document(product.id.toString()).set(productMap, SetOptions.merge()))
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading product: ${e.message}", e)
            false
        }
    }

    suspend fun deleteProduct(context: Context, settingsManager: SettingsManager, productId: Long): Boolean = withContext(Dispatchers.IO) {
        if (!settingsManager.isFirebaseEnabled()) return@withContext false
        val db = getFirestoreInstance(context, settingsManager) ?: return@withContext false
        val collection = settingsManager.getFirebaseCollectionName()

        return@withContext try {
            Tasks.await(db.collection(collection).document(productId.toString()).delete())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting product: ${e.message}", e)
            false
        }
    }

    suspend fun backupAll(context: Context, settingsManager: SettingsManager, products: List<Product>): Boolean = withContext(Dispatchers.IO) {
        val db = getFirestoreInstance(context, settingsManager) ?: return@withContext false
        val collection = settingsManager.getFirebaseCollectionName()

        return@withContext try {
            if (products.isEmpty()) return@withContext true
            val batch = db.batch()
            products.forEach { product ->
                val docRef = db.collection(collection).document(product.id.toString())
                val productMap = mapOf(
                    "id" to product.id,
                    "barcode" to product.barcode,
                    "name" to product.name,
                    "expirationDate" to product.expirationDate,
                    "quantity" to product.quantity,
                    "imageUri" to (product.imageUri ?: ""),
                    "addedDate" to product.addedDate,
                    "category" to product.category
                )
                batch.set(docRef, productMap, SetOptions.merge())
            }
            Tasks.await(batch.commit())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error backing up products: ${e.message}", e)
            false
        }
    }

    suspend fun fetchAll(context: Context, settingsManager: SettingsManager): List<Product>? = withContext(Dispatchers.IO) {
        val db = getFirestoreInstance(context, settingsManager) ?: return@withContext null
        val collection = settingsManager.getFirebaseCollectionName()

        return@withContext try {
            val querySnapshot = Tasks.await(db.collection(collection).get())
            val products = mutableListOf<Product>()
            for (doc in querySnapshot.documents) {
                val id = doc.getLong("id") ?: continue
                val name = doc.getString("name") ?: continue
                val barcode = doc.getString("barcode") ?: ""
                val expirationDate = doc.getLong("expirationDate") ?: System.currentTimeMillis()
                val quantity = doc.getLong("quantity")?.toInt() ?: 1
                val imageUriStr = doc.getString("imageUri")
                val imageUri = if (imageUriStr.isNullOrEmpty()) null else imageUriStr
                val addedDate = doc.getLong("addedDate") ?: System.currentTimeMillis()
                val category = doc.getString("category") ?: "Diğer"

                products.add(
                    Product(
                        id = id,
                        barcode = barcode,
                        name = name,
                        expirationDate = expirationDate,
                        quantity = quantity,
                        imageUri = imageUri,
                        addedDate = addedDate,
                        category = category
                    )
                )
            }
            products
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching products: ${e.message}", e)
            null
        }
    }
}
