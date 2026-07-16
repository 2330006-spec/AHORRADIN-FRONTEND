package com.example.ahorradinv1.models

import kotlinx.serialization.Serializable

@Serializable
data class Movement(
    val id: Int,
    val description: String,
    val amount: Double,
    val isIncome: Boolean,
    val date: String
)
