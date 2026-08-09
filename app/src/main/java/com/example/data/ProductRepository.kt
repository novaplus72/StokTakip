package com.example.data

import kotlinx.coroutines.flow.Flow

class ProductRepository(private val productDao: ProductDao) {
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()

    fun getExpiringProducts(daysThreshold: Int): Flow<List<Product>> {
        val targetDate = System.currentTimeMillis() + (daysThreshold * 24L * 60L * 60L * 1000L)
        return productDao.getExpiringProducts(targetDate)
    }

    suspend fun getProductByBarcode(barcode: String): Product? {
        return productDao.getProductByBarcode(barcode)
    }
    
    suspend fun getProductById(id: Long): Product? {
        return productDao.getProductById(id)
    }

    suspend fun insertProduct(product: Product): Long {
        return productDao.insertProduct(product)
    }

    suspend fun updateProduct(product: Product) {
        productDao.updateProduct(product)
    }

    suspend fun updateProductCategory(oldCategory: String, newCategory: String) {
        productDao.updateProductCategory(oldCategory, newCategory)
    }

    suspend fun deleteProduct(product: Product) {
        productDao.deleteProduct(product)
    }
}
