package com.example.ahorradinv1.models

import kotlinx.serialization.Serializable

@Serializable
data class CreateMetaRequest(
    val nombre: String,
    val objetivo: Double,
    val ahorrado: Double
)

@Serializable
data class CreateMovementRequest(
    val description: String,
    val amount: Double,
    val isIncome: Boolean,
    val date: String
)

@Serializable
data class UpdateMetaRequest(
    val nombre: String,
    val objetivo: Double,
    val ahorrado: Double
)
