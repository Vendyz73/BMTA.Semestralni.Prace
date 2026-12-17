package aPpp.kcalkulator.model

import kotlinx.serialization.Serializable

@Serializable
data class FoodItem(
    val id: Long = System.currentTimeMillis(),
    val name: String,
    val caloriesPer100: Int,
    val isDrink: Boolean,
    val isPackage: Boolean = false,
    val packageSize: Int? = null
) {
    val unit: String get() = if (isDrink) "ml" else "g"
    val displayAmount: Int get() = if (isPackage && packageSize != null) packageSize else 100
    val displayCalories: Int get() = (caloriesPer100 * displayAmount) / 100
}
