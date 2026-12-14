package com.example.ui.envelopes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Envelope
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnvelopesScreen(
    envelopes: List<Envelope>,
    mainBalance: Double,
    onCreateEnvelope: (name: String, target: Double) -> Unit,
    onDeposit: (envelopeId: String, amount: Double, currentEnvAmount: Double) -> Unit,
    onWithdraw: (envelopeId: String, amount: Double, currentEnvAmount: Double) -> Unit
) {
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("uk", "UA"))

    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedEnvelopeForAction by remember { mutableStateOf<Envelope?>(null) }
    var actionType by remember { mutableStateOf("deposit") }
    var actionAmountInput by remember { mutableStateOf("") }

    var newEnvName by remember { mutableStateOf("") }
    var newEnvTarget by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Конверти", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "New Envelope")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(text = "Віртуальні конверти для цілей", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Розподіляйте кошти по конвертах, відкладайте на мрії та контролюйте бюджет щодня.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                }
            }

            items(envelopes) { env ->
                val progress = if (env.targetAmount > 0) (env.currentAmount / env.targetAmount).coerceIn(0.0, 1.0).toFloat() else 0f
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = Icons.Default.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Column {
                                    Text(text = env.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
                                    Text(text = "Ціль: ${currencyFormat.format(env.targetAmount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Text(
                                text = currencyFormat.format(env.currentAmount),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    selectedEnvelopeForAction = env
                                    actionType = "deposit"
                                    actionAmountInput = ""
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Додати")
                            }

                            OutlinedButton(
                                onClick = {
                                    selectedEnvelopeForAction = env
                                    actionType = "withdraw"
                                    actionAmountInput = ""
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Зняти")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Створити новий конверт") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newEnvName,
                        onValueChange = { newEnvName = it },
                        label = { Text("Назва конверта (напр. Відпустка)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newEnvTarget,
                        onValueChange = { newEnvTarget = it },
                        label = { Text("Цільова сума (₴)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = newEnvTarget.toDoubleOrNull() ?: 1000.0
                    if (newEnvName.isNotBlank()) {
                        onCreateEnvelope(newEnvName, target)
                        newEnvName = ""
                        newEnvTarget = ""
                        showCreateDialog = false
                    }
                }) {
                    Text("Створити")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Скасувати") }
            }
        )
    }

    selectedEnvelopeForAction?.let { env ->
        AlertDialog(
            onDismissRequest = { selectedEnvelopeForAction = null },
            title = { Text(if (actionType == "deposit") "Додати кошти в конверт" else "Зняти кошти з конверта") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "Конверт: ${env.name}")
                    OutlinedTextField(
                        value = actionAmountInput,
                        onValueChange = { actionAmountInput = it },
                        label = { Text("Сума (₴)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = actionAmountInput.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        if (actionType == "deposit") {
                            onDeposit(env.id, amt, env.currentAmount)
                        } else {
                            onWithdraw(env.id, amt, env.currentAmount)
                        }
                        selectedEnvelopeForAction = null
                    }
                }) {
                    Text("Підтвердити")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedEnvelopeForAction = null }) { Text("Скасувати") }
            }
        )
    }
}
