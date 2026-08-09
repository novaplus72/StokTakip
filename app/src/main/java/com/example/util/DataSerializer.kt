package com.example.util

import com.example.data.Product
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object DataSerializer {
    private val json = Json { 
        ignoreUnknownKeys = true
        prettyPrint = true
        coerceInputValues = true
    }

    fun exportToJson(products: List<Product>): String {
        return json.encodeToString(products)
    }

    fun importFromJson(jsonString: String): List<Product> {
        return json.decodeFromString<List<Product>>(jsonString)
    }

    fun exportToCsv(products: List<Product>): String {
        val builder = StringBuilder()
        // Headers: Barkod, Ürün Adı, SKT (Milisaniye), Adet, Kategori, Resim URI
        builder.append("Barkod,Urun Adi,Son Kullanma Tarihi,Miktar,Kategori,Resim URI\n")
        products.forEach { p ->
            val escapedName = p.name.replace("\"", "\"\"")
            val nameField = if (escapedName.contains(",") || escapedName.contains("\n")) "\"$escapedName\"" else escapedName
            val escapedBarcode = p.barcode.replace("\"", "\"\"")
            val barcodeField = if (escapedBarcode.contains(",") || escapedBarcode.contains("\n")) "\"$escapedBarcode\"" else escapedBarcode
            val escapedCategory = p.category.replace("\"", "\"\"")
            val categoryField = if (escapedCategory.contains(",") || escapedCategory.contains("\n")) "\"$escapedCategory\"" else escapedCategory
            
            builder.append("$barcodeField,$nameField,${p.expirationDate},${p.quantity},$categoryField,${p.imageUri ?: ""}\n")
        }
        return builder.toString()
    }

    fun importFromCsv(csvString: String): List<Product> {
        val products = mutableListOf<Product>()
        val lines = csvString.split("\n")
        if (lines.size <= 1) return emptyList()

        for (i in 1 until lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty()) continue
            
            val cells = parseCsvLine(line)
            if (cells.size >= 5) {
                val barcode = cells[0]
                val name = cells[1]
                val expirationDate = cells[2].toLongOrNull() ?: System.currentTimeMillis()
                val quantity = cells[3].toIntOrNull() ?: 1
                val category = cells[4]
                val imageUri = if (cells.size > 5 && cells[5].isNotEmpty()) cells[5] else null
                
                products.add(
                    Product(
                        id = 0,
                        barcode = barcode,
                        name = name,
                        expirationDate = expirationDate,
                        quantity = quantity,
                        imageUri = imageUri,
                        category = category
                    )
                )
            }
        }
        return products
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var currentToken = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '\"') {
                inQuotes = !inQuotes
            } else if (c == ',' && !inQuotes) {
                result.add(currentToken.toString().replace("\"", "").trim())
                currentToken = StringBuilder()
            } else {
                currentToken.append(c)
            }
            i++
        }
        result.add(currentToken.toString().replace("\"", "").trim())
        return result
    }
}
