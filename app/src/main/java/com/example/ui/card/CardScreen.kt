package com.example.ui.card

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TransactionItem
import com.example.model.UserAccount
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardScreen(
    userAccount: UserAccount?,
    transactions: List<TransactionItem>,
    onTopUpClick: () -> Unit,
    onTransferClick: () -> Unit,
    onChangeTheme: (String) -> Unit
) {
    val context = LocalContext.current
    var showCvv by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("uk", "UA"))

    val cardBrush = when (userAccount?.cardColorTheme) {
        "indigo" -> Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED)))
        "sunset" -> Brush.linearGradient(listOf(Color(0xFFEA580C), Color(0xFFDB2777)))
        "obsidian" -> Brush.linearGradient(listOf(Color(0xFF18181B), Color(0xFF3F3F46)))
        "privatbank" -> Brush.linearGradient(listOf(Color(0xFF16A34A), Color(0xFF15803D)))
        else -> Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF0D9488)))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Omastro Card", fontWeight = FontWeight.Bold) },
                actions = {
                    // Top Download / GitHub action button as requested by user
                    IconButton(onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/denispekar12-glitch/Omastro-money-"))
                        context.startActivity(intent)
                    }) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = "Download APK / GitHub", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showThemeDialog = true }) {
                        Icon(imageVector = Icons.Default.Palette, contentDescription = "Design")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                // Top Banner for quick APK download / GitHub access
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Завантажити APK", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(text = "Отримайте актуальну версію для телефону", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        }
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://ais-pre-36afaqaezu76l3jmcsxkmz-127378422364.europe-west1.run.app"))
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Скачати")
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Загальний баланс", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = currencyFormat.format(userAccount?.balance ?: 15000.0),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBrush)
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OMASTRO BLACK",
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                fontSize = 14.sp
                            )
                            Icon(
                                imageVector = Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Text(
                            text = userAccount?.cardNumber ?: "4149 7820 9312 4481",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(text = "ВЛАСНИК", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                                Text(text = userAccount?.name ?: "VLASNYK KLIYENT", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Column {
                                Text(text = "ДІЙСНА ДО", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                                Text(text = userAccount?.cardExpiry ?: "12/28", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "CVV", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                                Text(
                                    text = if (showCvv) (userAccount?.cardCvv ?: "482") else "***",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.clickable { showCvv = !showCvv }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onTopUpClick,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Поповнити", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onTransferClick,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Переказати", fontWeight = FontWeight.Bold)
                    }

                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Card Number", userAccount?.cardNumber ?: "")
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Номер карти скопійовано!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Останні транзакції", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            items(transactions.take(5)) { tx ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (tx.type == "income") Color(0xFF10B981).copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tx.type == "income") Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (tx.type == "income") Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(text = tx.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                Text(text = tx.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Text(
                            text = (if (tx.type == "income") "+" else "-") + currencyFormat.format(tx.amount),
                            fontWeight = FontWeight.Bold,
                            color = if (tx.type == "income") Color(0xFF10B981) else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Виберіть стиль карти") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onChangeTheme("emerald"); showThemeDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("Смарагдовий (Emerald)") }
                    Button(onClick = { onChangeTheme("indigo"); showThemeDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("Індиго (Indigo)") }
                    Button(onClick = { onChangeTheme("sunset"); showThemeDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("Захід сонця (Sunset)") }
                    Button(onClick = { onChangeTheme("obsidian"); showThemeDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("Обсидіан (Obsidian)") }
                    Button(onClick = { onChangeTheme("privatbank"); showThemeDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("ПриватБанк (Privat24)") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Закрити") }
            }
        )
    }
}
