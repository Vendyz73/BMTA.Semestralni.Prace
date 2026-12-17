package aPpp.kcalkulator.model

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class FoodCatalogRepository(private val context: Context) {
    private val fileName = "foods_catalog.json"
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val defaultCatalog = listOf(
        FoodItem(1, "Rohlík se šunkou", 250, isDrink = false, isPackage = true, packageSize = 100),
        FoodItem(2, "Ovesné vločky", 240, isDrink = false),
        FoodItem(3, "Margotka", 532, isDrink = false, isPackage = true, packageSize = 100),
        FoodItem(4, "Pizza s klobásou", 253, isDrink = false, isPackage = true, packageSize = 140),
        FoodItem(5, "Kofola", 32, isDrink = true),
        FoodItem(6, "Černý čaj", 20, isDrink = true, isPackage = true, packageSize = 250)
    )

    suspend fun loadCatalog(): List<FoodItem> = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, fileName)
        if (!file.exists()) {
            saveCatalog(defaultCatalog)
            return@withContext defaultCatalog
        }
        try {
            json.decodeFromString(file.readText())
        } catch (e: Exception) {
            defaultCatalog
        }
    }

    suspend fun saveCatalog(items: List<FoodItem>) = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, fileName)
        file.writeText(json.encodeToString(items))
    }
}