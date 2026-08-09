package com.example.util

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.StokTakipApplication
import kotlinx.coroutines.flow.first

class StockCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = StokTakipApplication.instance
        val repository = app.repository
        val settingsManager = app.settingsManager

        // Check if notifications are enabled in settings
        if (!settingsManager.isNotificationsEnabled()) {
            return Result.success()
        }

        try {
            val products = repository.allProducts.first()
            val lowStockThreshold = settingsManager.lowStockThreshold.value
            val expirationThreshold = settingsManager.expirationThreshold.value

            val lowStockProducts = products.filter { it.quantity <= lowStockThreshold }
            
            val currentTime = System.currentTimeMillis()
            val warningTime = currentTime + (expirationThreshold * 24L * 60L * 60L * 1000L)
            
            val expiringProducts = products.filter { 
                it.expirationDate > 0 && it.expirationDate <= warningTime
            }

            if (lowStockProducts.isNotEmpty() || expiringProducts.isNotEmpty()) {
                val title = "Stok ve SKT Uyarı Raporu"
                val messageBuilder = StringBuilder()

                if (lowStockProducts.isNotEmpty()) {
                    messageBuilder.append("⚠️ ${lowStockProducts.size} ürün kritik stok seviyesinin altında!\n")
                }
                if (expiringProducts.isNotEmpty()) {
                    val expiredCount = expiringProducts.count { it.expirationDate < currentTime }
                    val soonExpiringCount = expiringProducts.size - expiredCount
                    
                    if (expiredCount > 0) {
                        messageBuilder.append("❌ $expiredCount ürünün son kullanma tarihi geçmiş durumda!\n")
                    }
                    if (soonExpiringCount > 0) {
                        messageBuilder.append("⏳ $soonExpiringCount ürünün son kullanma tarihi yaklaşıyor!\n")
                    }
                }

                NotificationHelper.showStockAlertNotification(
                    applicationContext,
                    title,
                    messageBuilder.toString().trim()
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }

        return Result.success()
    }
}
