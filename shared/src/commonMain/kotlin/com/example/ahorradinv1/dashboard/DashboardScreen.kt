package com.example.ahorradinv1.dashboard

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.ahorradinv1.ApiService
import com.example.ahorradinv1.models.Meta
import com.example.ahorradinv1.models.Movement
import kotlinx.coroutines.launch

// Paleta de colores financiera moderna
val EmeraldGreen = Color(0xFF2E7D32)
val CreamWhite = Color(0xFFFDFCFB)
val DarkBrown = Color(0xFF5D4037)
val SoftGray = Color(0xFF757575)
val ExpenseRed = Color(0xFFD32F2F)

enum class DashboardTab {
    RESUMEN, MOVIMIENTOS, METAS
}

@Composable
fun DashboardScreen(
    onLogout: () -> Unit,
    isBiometricAvailable: Boolean = false,
    onRequestBiometric: ((onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit)? = null
) {
    val apiService = remember { ApiService() }
    val scope = rememberCoroutineScope()
    
    // Estados principales desde Backend
    var selectedTab by remember { mutableStateOf(DashboardTab.RESUMEN) }
    val metas = remember { mutableStateListOf<Meta>() }
    val movimientos = remember { mutableStateListOf<Movement>() }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    // Cálculos dinámicos basados en movimientos reales
    val ingresosTotales = movimientos.filter { it.isIncome }.sumOf { it.amount }
    val gastosTotales = movimientos.filter { !it.isIncome }.sumOf { it.amount }
    val saldo = ingresosTotales - gastosTotales

    // Carga inicial sincronizada con Railway
    LaunchedEffect(Unit) {
        try {
            isLoading = true
            errorMessage = ""
            val remoteMetas = apiService.obtenerMetas()
            val remoteMovimientos = apiService.obtenerMovimientos()
            
            metas.clear()
            metas.addAll(remoteMetas)
            
            movimientos.clear()
            movimientos.addAll(remoteMovimientos)
            
            isLoading = false
        } catch (exception: Exception) {
            errorMessage = "Error: ${exception.message ?: "Conexión Railway fallida"}"
            isLoading = false
        }
    }

    // Diálogos de acción
    var showDialog by remember { mutableStateOf<TransactionType?>(null) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<Meta?>(null) }

    Scaffold(
        containerColor = CreamWhite,
        topBar = {
            Column(modifier = Modifier.background(CreamWhite)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("¡Hola,", color = SoftGray, fontSize = 14.sp)
                        Text("admin!", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.Black)
                    }
                }
                
                TabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    containerColor = CreamWhite,
                    contentColor = EmeraldGreen,
                    indicator = { tabPositions ->
                        TabRowDefaults.Indicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                            color = EmeraldGreen
                        )
                    }
                ) {
                    DashboardTab.values().forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = { 
                                Text(
                                    tab.name.lowercase().replaceFirstChar { it.uppercase() },
                                    fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal
                                ) 
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = EmeraldGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp)
            ) {
                if (errorMessage.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = ExpenseRed.copy(alpha = 0.1f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Error, contentDescription = null, tint = ExpenseRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(errorMessage, color = ExpenseRed, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                when (selectedTab) {
                    DashboardTab.RESUMEN -> {
                        item { BalanceCard(saldo, ingresosTotales, gastosTotales) }
                        
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ActionButton("Ingreso", Icons.Default.Add, EmeraldGreen, Modifier.weight(1f)) { 
                                    showDialog = TransactionType.INCOME 
                                }
                                ActionButton("Gasto", Icons.Default.Remove, ExpenseRed, Modifier.weight(1f)) { 
                                    if (isBiometricAvailable && onRequestBiometric != null) {
                                        onRequestBiometric(
                                            { showDialog = TransactionType.EXPENSE },
                                            { msg -> errorMessage = "No se autorizó el registro del gasto: $msg" }
                                        )
                                    } else {
                                        // Fallback si no hay biometría o callback
                                        showDialog = TransactionType.EXPENSE 
                                    }
                                }
                            }
                        }

                        item { SmartRecommendationCard() }

                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionHeader("Mis Metas")
                                TextButton(onClick = { selectedTab = DashboardTab.METAS }) {
                                    Text("Ver todas", color = EmeraldGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (metas.isEmpty()) {
                            item { Text("Sin metas en Railway", color = SoftGray, fontSize = 14.sp) }
                        } else {
                            items(metas.take(3)) { meta ->
                                GoalItem(meta, onEdit = { editingGoal = meta })
                            }
                        }

                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionHeader("Movimientos Recientes")
                                TextButton(onClick = { selectedTab = DashboardTab.MOVIMIENTOS }) {
                                    Text("Ver todos", color = EmeraldGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (movimientos.isEmpty()) {
                            item { Text("Sin movimientos en Railway", color = SoftGray, fontSize = 14.sp) }
                        } else {
                            items(movimientos.asReversed().take(4)) { move ->
                                MovementItem(move)
                            }
                        }
                    }

                    DashboardTab.MOVIMIENTOS -> {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ActionButton("Añadir Ingreso", Icons.Default.Add, EmeraldGreen, Modifier.weight(1f)) { 
                                    showDialog = TransactionType.INCOME 
                                }
                                ActionButton("Añadir Gasto", Icons.Default.Remove, ExpenseRed, Modifier.weight(1f)) { 
                                    if (isBiometricAvailable && onRequestBiometric != null) {
                                        onRequestBiometric(
                                            { showDialog = TransactionType.EXPENSE },
                                            { msg -> errorMessage = "No se autorizó el registro del gasto: $msg" }
                                        )
                                    } else {
                                        showDialog = TransactionType.EXPENSE 
                                    }
                                }
                            }
                        }
                        item { SectionHeader("Mis Movimientos") }
                        if (movimientos.isEmpty()) {
                            item { Text("No hay movimientos registrados", color = SoftGray) }
                        } else {
                            items(movimientos.asReversed()) { move ->
                                MovementItem(move)
                            }
                        }
                    }

                    DashboardTab.METAS -> {
                        item {
                            Button(
                                onClick = { showAddGoalDialog = true },
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Añadir Nueva Meta", fontWeight = FontWeight.Bold)
                            }
                        }
                        item { SectionHeader("Mis Metas") }
                        if (metas.isEmpty()) {
                            item { Text("No hay metas registradas", color = SoftGray) }
                        } else {
                            items(metas) { meta ->
                                GoalItem(meta, onEdit = { editingGoal = meta })
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(32.dp))
                    Button(
                        onClick = onLogout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown),
                        shape = RoundedCornerShape(16.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Cerrar sesión", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    // Diálogos de acción con integración POST Railway
    if (showDialog != null) {
        AddTransactionDialog(
            type = showDialog!!,
            onDismiss = { showDialog = null },
            onConfirm = { desc, amount ->
                scope.launch {
                    val isInc = showDialog == TransactionType.INCOME
                    val result = apiService.crearMovimiento(desc, amount, isInc)
                    if (result != null) {
                        movimientos.add(result)
                    } else {
                        errorMessage = "No se pudo guardar en Railway"
                    }
                    showDialog = null
                }
            }
        )
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { nombre, objetivo, ahorrado ->
                scope.launch {
                    val result = apiService.crearMeta(nombre, objetivo, ahorrado)
                    if (result != null) {
                        metas.add(result)
                    } else {
                        errorMessage = "No se pudo guardar en Railway"
                    }
                    showAddGoalDialog = false
                }
            }
        )
    }

    if (editingGoal != null) {
        EditGoalDialog(
            meta = editingGoal!!,
            onDismiss = { editingGoal = null },
            onConfirm = { updatedMeta ->
                scope.launch {
                    val result = apiService.actualizarMeta(
                        updatedMeta.id,
                        updatedMeta.nombre,
                        updatedMeta.objetivo,
                        updatedMeta.ahorrado
                    )
                    if (result != null) {
                        val index = metas.indexOfFirst { it.id == result.id }
                        if (index != -1) {
                            metas[index] = result
                        }
                    } else {
                        errorMessage = "No se pudo actualizar en Railway"
                    }
                    editingGoal = null
                }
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
                    onConfirm(nombre, objetivo.toDoubleOrNull() ?: 0.0, ahorrado.toDoubleOrNull() ?: 0.0) 
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
            ) { Text("Guardar Meta") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun EditGoalDialog(meta: Meta, onDismiss: () -> Unit, onConfirm: (Meta) -> Unit) {
    var nombre by remember { mutableStateOf(meta.nombre) }
    var objetivo by remember { mutableStateOf(meta.objetivo.toString()) }
    var ahorrado by remember { mutableStateOf(meta.ahorrado.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar Meta", color = DarkBrown) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = objetivo, onValueChange = { objetivo = it }, label = { Text("Objetivo ($)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = ahorrado, onValueChange = { ahorrado = it }, label = { Text("Ahorrado ($)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
        },
        confirmButton = {
            Button(onClick = { 
                onConfirm(meta.copy(nombre = nombre, objetivo = objetivo.toDoubleOrNull() ?: meta.objetivo, ahorrado = ahorrado.toDoubleOrNull() ?: meta.ahorrado))
            }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)) { Text("Actualizar") }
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
fun GoalItem(meta: Meta, onEdit: () -> Unit) {
    val progress = (meta.ahorrado / meta.objetivo).toFloat().coerceIn(0f, 1f)
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(meta.nombre, fontWeight = FontWeight.Bold, color = DarkBrown, modifier = Modifier.weight(1f))
                TextButton(onClick = onEdit, contentPadding = PaddingValues(0.dp)) { Text("Editar", color = EmeraldGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Spacer(modifier = Modifier.width(8.dp))
                Text("${(progress * 100).toInt()}%", color = EmeraldGreen, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = EmeraldGreen, trackColor = Color.LightGray.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(8.dp))
            Text("$${meta.ahorrado} de $${meta.objetivo}", fontSize = 12.sp, color = SoftGray)
        }
    }
}

@Composable
fun MovementItem(move: Movement) {
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(40.dp).background(if (move.isIncome) EmeraldGreen.copy(alpha = 0.1f) else ExpenseRed.copy(alpha = 0.1f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(if (move.isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward, contentDescription = null, tint = if (move.isIncome) EmeraldGreen else ExpenseRed, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(move.description, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(move.date, fontSize = 12.sp, color = SoftGray)
        }
        Text("${if (move.isIncome) "+" else "-"}$${move.amount}", fontWeight = FontWeight.Bold, color = if (move.isIncome) EmeraldGreen else Color.Black)
    }
}

@Composable
fun SmartRecommendationCard() {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = DarkBrown)) {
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
    Button(onClick = onClick, modifier = modifier.height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = color), shape = RoundedCornerShape(16.dp), elevation = ButtonDefaults.buttonElevation(4.dp)) {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = DarkBrown, modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
fun AddTransactionDialog(type: TransactionType, onDismiss: () -> Unit, onConfirm: (String, Double) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (type == TransactionType.INCOME) "Añadir Ingreso" else "Añadir Gasto", color = DarkBrown) }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Cantidad ($)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)); OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) } }, confirmButton = { Button(onClick = { onConfirm(desc, amount.toDoubleOrNull() ?: 0.0) }, colors = ButtonDefaults.buttonColors(containerColor = if (type == TransactionType.INCOME) EmeraldGreen else ExpenseRed)) { Text("Guardar") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

enum class TransactionType { INCOME, EXPENSE }
