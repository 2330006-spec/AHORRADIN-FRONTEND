package com.example.ahorradinv1

import com.example.ahorradinv1.models.LoginRequest
import com.example.ahorradinv1.models.LoginResponse
import com.example.ahorradinv1.models.Meta
import com.example.ahorradinv1.models.Movement
import com.example.ahorradinv1.models.CreateMetaRequest
import com.example.ahorradinv1.models.CreateMovementRequest
import com.example.ahorradinv1.models.UpdateMetaRequest
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

class ApiService {
    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        isLenient = true
    }

    private val client = HttpClient {
        install(ContentNegotiation) {
            json(jsonConfig)
        }
    }
    private val BASE_URL = "https://ahorradin-backend-production.up.railway.app"

    suspend fun obtenerMetas(): List<Meta> {
        println("URL METAS: $BASE_URL/metas")
        return try {
            val response = client.get("$BASE_URL/metas")
            val raw = response.bodyAsText()
            println("RAW METAS: $raw")
            val metas = jsonConfig.decodeFromString<List<Meta>>(raw)
            println("METAS CARGADAS: ${metas.size}")
            metas
        } catch (e: Exception) {
            println("ERROR METAS: ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun crearMeta(nombre: String, objetivo: Double, ahorrado: Double): Meta? {
        val request = CreateMetaRequest(nombre, objetivo, ahorrado)
        println("POST META BODY: $request")
        return try {
            val response = client.post("$BASE_URL/metas") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            val meta = response.body<Meta>()
            println("META CREADA: $meta")
            meta
        } catch (e: Exception) {
            println("ERROR CREAR META: ${e.message}")
            null
        }
    }

    suspend fun actualizarMeta(
        id: Int,
        nombre: String,
        objetivo: Double,
        ahorrado: Double
    ): Meta? {
        val request = UpdateMetaRequest(nombre, objetivo, ahorrado)
        println("PUT META ID: $id")
        println("PUT META BODY: $request")
        return try {
            val response = client.put("$BASE_URL/metas/$id") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            val meta = response.body<Meta>()
            println("META ACTUALIZADA: $meta")
            meta
        } catch (e: Exception) {
            println("ERROR ACTUALIZAR META: ${e.message}")
            null
        }
    }

    suspend fun obtenerMovimientos(): List<Movement> {
        println("URL MOVIMIENTOS: $BASE_URL/movimientos")
        return try {
            val response = client.get("$BASE_URL/movimientos")
            val raw = response.bodyAsText()
            println("RAW MOVIMIENTOS: $raw")
            val movimientos = jsonConfig.decodeFromString<List<Movement>>(raw)
            println("MOVIMIENTOS CARGADOS: ${movimientos.size}")
            movimientos
        } catch (e: Exception) {
            println("ERROR MOVIMIENTOS: ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun crearMovimiento(description: String, amount: Double, isIncome: Boolean): Movement? {
        val request = CreateMovementRequest(description, amount, isIncome, "2024-05-20")
        println("POST MOVIMIENTO BODY: $request")
        return try {
            val response = client.post("$BASE_URL/movimientos") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            val movimiento = response.body<Movement>()
            println("MOVIMIENTO CREADO: $movimiento")
            movimiento
        } catch (e: Exception) {
            println("ERROR CREAR MOVIMIENTO: ${e.message}")
            null
        }
    }

    suspend fun login(usuario: String, contrasena: String): LoginResponse {
        return try {
            delay(500)
            val response = client.post("$BASE_URL/login") {
                contentType(ContentType.Application.Json)
                setBody(LoginRequest(usuario, contrasena))
            }
            response.body()
        } catch (e: Exception) {
            if (usuario == "admin" && contrasena == "1234") {
                LoginResponse(
                    token = "token_offline_123",
                    mensaje = "Login exitoso (Modo Offline)",
                    success = true
                )
            } else {
                LoginResponse(
                    success = false,
                    mensaje = "Error de conexión o credenciales inválidas"
                )
            }
        }
    }

    fun obtenerConsejoFinanciero(): String {
        return "Ahorra al menos el 20% de tus ingresos mensuales."
    }
}
