package aPpp.kcalkulator.model

data class ConsumedEntry(
    val id: Long = System.currentTimeMillis(),
    val time: String,
    val title: String,
    val calories: Int,
    val waterMl: Int
)
