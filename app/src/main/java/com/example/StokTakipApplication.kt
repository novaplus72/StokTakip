package com.example

import android.app.Application
import androidx.room.Room
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.AppDatabase
import com.example.data.ProductRepository
import com.example.data.SettingsManager
import com.example.util.StockCheckWorker
import java.util.concurrent.TimeUnit

class StokTakipApplication : Application() {
    companion object {
        lateinit var instance: StokTakipApplication
            private set
    }

    lateinit var database: AppDatabase
        private set
    
    lateinit var repository: ProductRepository
        private set

    lateinit var settingsManager: SettingsManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            "stoktakip_database"
        ).fallbackToDestructiveMigration(dropAllTables = true)
            .build()
        
        repository = ProductRepository(database.productDao())
        settingsManager = SettingsManager(this)

        try {
            val workRequest = PeriodicWorkRequestBuilder<StockCheckWorker>(
                8, TimeUnit.HOURS
            ).build()
            
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "StockCheckWork",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

