package aPpp.kcalkulator.viewmodel

import aPpp.kcalkulator.model.ConsumedEntry
import aPpp.kcalkulator.model.FoodCatalogRepository
import aPpp.kcalkulator.model.FoodItem
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class Screen { HOME, FOODS, DRINKS, ADD_FOOD, ADD_DRINK }

class CalorieViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FoodCatalogRepository(application)

    private val _catalog = MutableStateFlow<List<FoodItem>>(emptyList())
    val foodsList: StateFlow<List<FoodItem>> = _catalog.map { it.filter { item -> !item.isDrink } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val drinksList: StateFlow<List<FoodItem>> = _catalog.map { it.filter { item -> item.isDrink } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allCatalog: StateFlow<List<FoodItem>> = _catalog.asStateFlow()

    private val _todayEntries = MutableStateFlow<List<ConsumedEntry>>(emptyList())
    val todayEntries: StateFlow<List<ConsumedEntry>> = _todayEntries.asStateFlow()

    val totalCalories: StateFlow<Int> = _todayEntries.map { it.sumOf { e -> e.calories } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalWaterMl: StateFlow<Int> = _todayEntries.map { it.sumOf { e -> e.waterMl } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            _catalog.value = repository.loadCatalog()
        }
    }

    // Přidání konzumace do dnešní tabulky (výběr ze seznamu + zadání g/ml)
    fun logConsumption(food: FoodItem, amount: Int) {
        val kcal = (food.caloriesPer100 * amount) / 100
        val time = SimpleDateFormat("H:mm", Locale.getDefault()).format(Date())
        val title = if (food.isPackage && amount == food.packageSize) {
            food.name
        } else {
            "${food.name} - $amount${food.unit}"
        }

        val entry = ConsumedEntry(
            time = time,
            title = title,
            calories = kcal,
            waterMl = if (food.isDrink) amount else 0
        )
        _todayEntries.value = _todayEntries.value + entry
    }

    // Uložení nové potraviny/nápoje do JSON souboru
    fun addItemToCatalog(name: String, kcalPer100: Int, isDrink: Boolean, isPackage: Boolean, packageSize: Int?) {
        viewModelScope.launch {
            val newItem = FoodItem(
                name = name,
                caloriesPer100 = kcalPer100,
                isDrink = isDrink,
                isPackage = isPackage,
                packageSize = if (isPackage) packageSize else null
            )
            val updated = _catalog.value + newItem
            _catalog.value = updated
            repository.saveCatalog(updated)
        }
    }

    // Úprava existující položky (podle jejího ID)
    fun updateItemInCatalog(
        id: Long,
        name: String,
        kcalPer100: Int,
        isPackage: Boolean,
        packageSize: Int?
    ) {
        viewModelScope.launch {
            val updated = _catalog.value.map { item ->
                if (item.id == id) {
                    item.copy(
                        name = name,
                        caloriesPer100 = kcalPer100,
                        isPackage = isPackage,
                        packageSize = if (isPackage) packageSize else null
                    )
                } else {
                    item
                }
            }
            _catalog.value = updated
            repository.saveCatalog(updated)
        }
    }

    // Odstranění položky ze seznamu (podle jejího ID)
    fun deleteItemFromCatalog(item: FoodItem) {
        viewModelScope.launch {
            val updated = _catalog.value.filter { it.id != item.id }
            _catalog.value = updated
            repository.saveCatalog(updated)
        }
    }

    // Odstranění konkrétního záznamu z dnešní tabulky
    fun deleteConsumedEntry(entry: ConsumedEntry) {
        _todayEntries.value = _todayEntries.value.filter { it.id != entry.id }
    }
}