package com.example.ahorradinv1.dashboard

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ahorradinv1.ApiService
import com.example.ahorradinv1.models.Meta
import com.example.ahorradinv1.models.Movement

// Paleta de colores financiera moderna
val EmeraldGreen = Color(0xFF2E7D32)
val CreamWhite = Color(0xFFFDFCFB)
val DarkBrown = Color(0xFF5D4037)
val SoftGray = Color(0xFF757575)
val ExpenseRed = Color(0xFFD32F2F)

@Composable
fun DashboardScreen(onLogout: () -> Unit) {
    val apiService = remember { ApiService() }
    
    // Estados locales para simulación reactiva
    var saldo by remember { mutableStateOf(3250.0) }
    var ingresosTotales by remember { mutableStateOf(5000.0) }
    var gastosTotales by remember { mutableStateOf(1750.0) }
    val metas = remember { mutableStateListOf<Meta>() }
    val movimientos = remember { mutableStateListOf(
        Movement(1, "Depósito nómina", 3300.0, true, "15 May"),
        Movement(2, "Cafetería Starbucks", 45.0, false, "16 May")
    ) }

    // Diálogos de acción
    var showDialog by remember { mutableStateOf<TransactionType?>(null) }
    var showAddGoalDialog by remember { mutableStateOf(false) }

    // Carga inicial de metas desde el servicio existente
    LaunchedEffect(Unit) {
        val remoteMetas = apiService.obtenerMetas()
        if (remoteMetas.isNotEmpty()) {
            metas.clear()
            metas.addAll(remoteMetas)
        }
    }

    Scaffold(
        containerColor = CreamWhite,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("¡Hola,", color = SoftGray, fontSize = 14.sp)
                    Text("Mauricio Ramos Castro!", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.Black)
                }
                IconButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .border(1.dp, Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = "Cerrar Sesión", tint = DarkBrown)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Tarjeta de Saldo Principal
            BalanceCard(saldo, ingresosTotales, gastosTotales)

            Spacer(modifier = Modifier.height(24.dp))

            // Botones de Acción Rápida
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionButton("Ingreso", Icons.Default.Add, EmeraldGreen, Modifier.weight(1f)) { showDialog = TransactionType.INCOME }
                ActionButton("Gasto", Icons.Default.Remove, ExpenseRed, Modifier.weight(1f)) { showDialog = TransactionType.EXPENSE }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Sección Mis Metas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("Mis Metas")
                TextButton(onClick = { showAddGoalDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Añadir Meta", fontWeight = FontWeight.Bold, color = EmeraldGreen)
                }
            }

            if (metas.isEmpty()) {
                Text("No hay metas activas", color = SoftGray, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
            } else {
                metas.forEach { meta ->
                    GoalItem(meta)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Sección Movimientos Recientes
            SectionHeader("Movimientos Recientes")
            movimientos.asReversed().forEach { move ->
                MovementItem(move)
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Recomendación Inteligente
            SmartRecommendationCard()

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // Lógica de Diálogos para capturar datos
    if (showDialog != null) {
        AddTransactionDialog(
            type = showDialog!!,
            onDismiss = { showDialog = null },
            onConfirm = { desc, amount ->
                val isInc = showDialog == TransactionType.INCOME
                val newMove = Movement(movimientos.size + 1, desc, amount, isInc, "Hoy")
                movimientos.add(newMove)
                if (isInc) {
                    saldo += amount
                    ingresosTotales += amount
                } else {
                    saldo -= amount
                    gastosTotales += amount
                }
                showDialog = null
            }
        )
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { nombre, objetivo, ahorrado ->
                val newId = (metas.maxOfOrNull { it.id } ?: 0) + 1
                metas.add(Meta(newId, nombre, objetivo, ahorrado))
                showAddGoalDialog = false
            }
        )
    }
}

@Composable
fun AddGoalDialog(onDismiss: () -> Unit, onConfirm: (String, Double, Double) -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var objetivo by remember { mutableStateOf("") }
    var ahorrado by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Meta de Ahorro", color = DarkBrown) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("¿Qué quieres lograr?") },
                    placeholder = { Text("Ej: Laptop, Viaje...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = objetivo,
                    onValueChange = { objetivo = it },
                    label = { Text("Monto Objetivo ($)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = ahorrado,
                    onValueChange = { ahorrado = it },
                    label = { Text("Monto Ahorrado Inicial ($)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { 
                    onConfirm(
                        nombre, 
                        objetivo.toDoubleOrNull() ?: 0.0, 
                        ahorrado.toDoubleOrNull() ?: 0.0
                    ) 
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
            ) { Text("Guardar Meta") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun BalanceCard(saldo: Double, ingresos: Double, gastos: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldGreen),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Saldo Actual", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            Text("$${saldo}", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryItem("Ingresos", "+$${ingresos}", Modifier.weight(1f))
                Box(modifier = Modifier.width(1.dp).height(40.dp).background(Color.White.copy(alpha = 0.2f)))
                SummaryItem("Gastos", "-$${gastos}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun SummaryItem(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier.padding(horizontal = 16.dp)) {
        Text(label, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GoalItem(meta: Meta) {
    val progress = (meta.ahorrado / meta.objetivo).toFloat().coerceIn(0f, 1f)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(meta.nombre, fontWeight = FontWeight.Bold, color = DarkBrown)
                Text("${(progress * 100).toInt()}%", color = EmeraldGreen, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = EmeraldGreen,
                trackColor = Color.LightGray.copy(alpha = 0.3f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("$${meta.ahorrado} de $${meta.objetivo}", fontSize = 12.sp, color = SoftGray)
        }
    }
}

@Composable
fun MovementItem(move: Movement) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(if (move.isIncome) EmeraldGreen.copy(alpha = 0.1f) else ExpenseRed.copy(alpha = 0.1f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (move.isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = null,
                tint = if (move.isIncome) EmeraldGreen else ExpenseRed,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(move.description, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(move.date, fontSize = 12.sp, color = SoftGray)
        }
        Text(
            "${if (move.isIncome) "+" else "-"}$${move.amount}",
            fontWeight = FontWeight.Bold,
            color = if (move.isIncome) EmeraldGreen else Color.Black
        )
    }
}

@Composable
fun SmartRecommendationCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkBrown)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Recomendación Inteligente", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Reduce gastos hormiga esta semana y acelera tu ahorro para la Laptop.", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun ActionButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.buttonElevation(4.dp)
    ) {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold,
        color = DarkBrown,
        modifier = Modifier.padding(vertical = 12.dp)
    )
}

@Composable
fun AddTransactionDialog(type: TransactionType, onDismiss: () -> Unit, onConfirm: (String, Double) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (type == TransactionType.INCOME) "Añadir Ingreso" else "Añadir Gasto", color = DarkBrown) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Cantidad ($)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Descripción") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(desc, amount.toDoubleOrNull() ?: 0.0) },
                colors = ButtonDefaults.buttonColors(containerColor = if (type == TransactionType.INCOME) EmeraldGreen else ExpenseRed)
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

enum class TransactionType { INCOME, EXPENSE }
