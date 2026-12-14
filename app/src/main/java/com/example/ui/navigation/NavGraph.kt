package com.example.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FinanceRepository
import com.example.model.Envelope
import com.example.model.TransactionItem
import com.example.model.UserAccount
import com.example.ui.ai.AiAdvisorScreen
import com.example.ui.ai.AiAdvisorViewModel
import com.example.ui.card.CardScreen
import com.example.ui.envelopes.EnvelopesScreen
import com.example.ui.github.GitHubScreen
import com.example.ui.privatbank.PrivatBankScreen
import com.example.ui.transactions.TransactionsScreen
import com.example.ui.transfer.TransferScreen
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Card : Screen("card", "Карта", Icons.Default.CreditCard)
    data object PrivatBank : Screen("privatbank", "ПриватБанк", Icons.Default.AccountBalance)
    data object Envelopes : Screen("envelopes", "Конверти", Icons.Default.Savings)
    data object Transactions : Screen("transactions", "Витрати", Icons.Default.ReceiptLong)
    data object Transfer : Screen("transfer", "Переказ", Icons.Default.Send)
    data object GitHub : Screen("github", "GitHub", Icons.Default.Code)
    data object AiAdvisor : Screen("ai_advisor", "ШІ Радник", Icons.Default.AutoAwesome)
}

@Composable
fun MainAppScaffold(
    repository: FinanceRepository,
    initialUser: UserAccount?
) {
    val coroutineScope = rememberCoroutineScope()
    var currentRoute by remember { mutableStateOf<Screen>(Screen.Card) }

    var userAccount by remember { mutableStateOf(initialUser) }
    var envelopes by remember { mutableStateOf<List<Envelope>>(emptyList()) }
    var transactions by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            repository.observeUserProfile().collect {
                if (it != null) userAccount = it
            }
        }
        coroutineScope.launch {
            repository.observeEnvelopes().collect {
                envelopes = it
            }
        }
        coroutineScope.launch {
            repository.observeTransactions().collect {
                transactions = it
            }
        }
    }

    val items = listOf(Screen.Card, Screen.PrivatBank, Screen.Envelopes, Screen.Transactions, Screen.Transfer, Screen.GitHub, Screen.AiAdvisor)

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(imageVector = screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen,
                        onClick = { currentRoute = screen }
                    )
                }
            }
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        val balance = userAccount?.balance ?: 15000.0

        when (currentRoute) {
            is Screen.Card -> CardScreen(
                userAccount = userAccount,
                transactions = transactions,
                onTopUpClick = {
                    coroutineScope.launch {
                        repository.updateBalance(balance + 1000.0)
                        repository.addTransaction("Поповнення картки", 1000.0, "Поповнення", "income", "Швидке поповнення", balance)
                    }
                },
                onTransferClick = { currentRoute = Screen.Transfer },
                onChangeTheme = { theme ->
                    coroutineScope.launch {
                        repository.updateCardTheme(theme)
                    }
                }
            )
            is Screen.PrivatBank -> PrivatBankScreen(
                currentBalance = balance,
                onSyncPrivatBank = {
                    coroutineScope.launch {
                        repository.syncPrivatBank(balance)
                    }
                }
            )
            is Screen.Envelopes -> EnvelopesScreen(
                envelopes = envelopes,
                mainBalance = balance,
                onCreateEnvelope = { name, target ->
                    coroutineScope.launch {
                        repository.createEnvelope(name, target, "savings", "#10B981")
                    }
                },
                onDeposit = { envId, amt, currEnvAmt ->
                    coroutineScope.launch {
                        repository.depositToEnvelope(envId, amt, balance, currEnvAmt)
                    }
                },
                onWithdraw = { envId, amt, currEnvAmt ->
                    coroutineScope.launch {
                        repository.withdrawFromEnvelope(envId, amt, balance, currEnvAmt)
                    }
                }
            )
            is Screen.Transactions -> TransactionsScreen(
                transactions = transactions,
                onAddTransaction = { title, amt, cat, type, note ->
                    coroutineScope.launch {
                        repository.addTransaction(title, amt, cat, type, note, balance)
                    }
                }
            )
            is Screen.Transfer -> TransferScreen(
                currentBalance = balance,
                onSendTransfer = { recipient, amt, note ->
                    coroutineScope.launch {
                        repository.sendP2PTransfer(userAccount?.name ?: "Користувач", recipient, amt, note, balance)
                    }
                }
            )
            is Screen.GitHub -> GitHubScreen()
            is Screen.AiAdvisor -> {
                val spendingSummary = transactions.joinToString("; ") { "${it.title}: ${it.amount}₴ (${it.type})" }
                AiAdvisorScreen(
                    currentBalance = balance,
                    spendingSummary = spendingSummary.ifBlank { "Ще немає транзакцій" },
                    viewModel = viewModel()
                )
            }
        }
    }
}
