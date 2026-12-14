package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.Envelope
import com.example.model.SessionLog
import com.example.model.TransactionItem
import com.example.model.TransferItem
import com.example.model.UserAccount
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FinanceRepository(context: Context, private val userId: String) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    private val userDoc = db.collection("users").document(userId)
    private val envelopesColl = userDoc.collection("envelopes")
    private val transactionsColl = userDoc.collection("transactions")
    private val transfersColl = db.collection("transfers")
    private val sessionsColl = userDoc.collection("sessions")

    suspend fun logSession(action: String, details: String = "") {
        try {
            val log = SessionLog(
                action = action,
                timestamp = Timestamp.now(),
                details = details
            )
            sessionsColl.add(log).await()
        } catch (e: Exception) {
            Log.e("FinanceRepo", "Failed to log session", e)
        }
    }

    suspend fun getOrCreateUserProfile(email: String, name: String, phone: String = ""): Result<UserAccount> {
        return try {
            val snapshot = userDoc.get().await()
            if (snapshot.exists()) {
                val account = snapshot.toObject(UserAccount::class.java) ?: UserAccount(id = userId, email = email, name = name)
                logSession("LOGIN", "User logged in: $email / $phone")
                Result.success(account)
            } else {
                val newAccount = UserAccount(
                    id = userId,
                    email = email,
                    name = if (name.isNotBlank()) name else "Omastro User",
                    phoneNumber = phone,
                    balance = 15000.0,
                    cardNumber = "4149 " + (1000..9999).random() + " " + (1000..9999).random() + " " + (1000..9999).random(),
                    cardExpiry = "12/29",
                    cardCvv = "%03d".format((1..999).random()),
                    createdAt = Timestamp.now()
                )
                userDoc.set(newAccount).await()
                // Create default initial envelopes
                envelopesColl.add(Envelope(name = "Продукти", targetAmount = 5000.0, currentAmount = 1200.0, iconName = "shopping_cart", colorHex = "#10B981", createdAt = Timestamp.now())).await()
                envelopesColl.add(Envelope(name = "Відпустка", targetAmount = 20000.0, currentAmount = 4500.0, iconName = "flight", colorHex = "#3B82F6", createdAt = Timestamp.now())).await()
                envelopesColl.add(Envelope(name = "Комуналка", targetAmount = 3000.0, currentAmount = 3000.0, iconName = "bolt", colorHex = "#F59E0B", createdAt = Timestamp.now())).await()

                logSession("REGISTER", "New user registered: $email / $phone")
                Result.success(newAccount)
            }
        } catch (e: Exception) {
            Log.e("FinanceRepo", "Failed to get/create user profile", e)
            Result.failure(e)
        }
    }

    fun observeUserProfile(): Flow<UserAccount?> = callbackFlow {
        val listener = userDoc.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                trySend(snapshot.toObject(UserAccount::class.java))
            } else {
                trySend(null)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun updatePinCode(pin: String): Result<Unit> {
        return try {
            userDoc.update("pinCode", pin).await()
            logSession("UPDATE_PIN", "PIN code updated")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBalance(newBalance: Double): Result<Unit> {
        return try {
            userDoc.update("balance", newBalance).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCardTheme(theme: String): Result<Unit> {
        return try {
            userDoc.update("cardColorTheme", theme).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeEnvelopes(): Flow<List<Envelope>> = callbackFlow {
        val listener = envelopesColl.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val list = snapshot?.documents?.mapNotNull { it.toObject(Envelope::class.java) } ?: emptyList()
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun createEnvelope(name: String, targetAmount: Double, iconName: String, colorHex: String): Result<Unit> {
        return try {
            val env = Envelope(
                name = name,
                targetAmount = targetAmount,
                currentAmount = 0.0,
                iconName = iconName,
                colorHex = colorHex,
                createdAt = Timestamp.now()
            )
            envelopesColl.add(env).await()
            logSession("CREATE_ENVELOPE", "Envelope created: $name")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun depositToEnvelope(envelopeId: String, amount: Double, currentBalance: Double, currentEnvAmount: Double): Result<Unit> {
        return try {
            if (currentBalance < amount) {
                return Result.failure(Exception("Недостатньо коштів на картці!"))
            }
            db.runBatch { batch ->
                batch.update(userDoc, "balance", currentBalance - amount)
                batch.update(envelopesColl.document(envelopeId), "currentAmount", currentEnvAmount + amount)
            }.await()
            logSession("ENVELOPE_DEPOSIT", "Deposited $amount to envelope")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun withdrawFromEnvelope(envelopeId: String, amount: Double, currentBalance: Double, currentEnvAmount: Double): Result<Unit> {
        return try {
            if (currentEnvAmount < amount) {
                return Result.failure(Exception("Недостатньо коштів у конверті!"))
            }
            db.runBatch { batch ->
                batch.update(userDoc, "balance", currentBalance + amount)
                batch.update(envelopesColl.document(envelopeId), "currentAmount", currentEnvAmount - amount)
            }.await()
            logSession("ENVELOPE_WITHDRAW", "Withdrew $amount from envelope")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeTransactions(): Flow<List<TransactionItem>> = callbackFlow {
        val listener = transactionsColl.orderBy("timestamp", Query.Direction.DESCENDING).limit(50).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val list = snapshot?.documents?.mapNotNull { it.toObject(TransactionItem::class.java) } ?: emptyList()
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun addTransaction(title: String, amount: Double, category: String, type: String, note: String = "", currentBalance: Double): Result<Unit> {
        return try {
            val newBalance = if (type == "income") currentBalance + amount else currentBalance - amount
            if (type == "expense" && newBalance < 0) {
                return Result.failure(Exception("Недостатньо коштів на картці!"))
            }
            val tx = TransactionItem(
                title = title,
                amount = amount,
                category = category,
                type = type,
                note = note,
                timestamp = Timestamp.now()
            )
            db.runBatch { batch ->
                batch.set(transactionsColl.document(), tx)
                batch.update(userDoc, "balance", newBalance)
            }.await()
            logSession("TRANSACTION", "$type: $title for $amount")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendP2PTransfer(senderName: String, recipientEmailOrPhone: String, amount: Double, note: String, currentBalance: Double): Result<Unit> {
        return try {
            if (currentBalance < amount) {
                return Result.failure(Exception("Недостатньо коштів для переказу!"))
            }
            val transfer = TransferItem(
                senderId = userId,
                senderName = senderName,
                recipientEmailOrPhone = recipientEmailOrPhone,
                amount = amount,
                note = note,
                status = "completed",
                timestamp = Timestamp.now()
            )
            db.runBatch { batch ->
                batch.update(userDoc, "balance", currentBalance - amount)
                batch.set(transfersColl.document(), transfer)
                val tx = TransactionItem(
                    title = "Переказ: $recipientEmailOrPhone",
                    amount = amount,
                    category = "Перекази",
                    type = "expense",
                    note = note,
                    timestamp = Timestamp.now()
                )
                batch.set(transactionsColl.document(), tx)
            }.await()
            logSession("P2P_TRANSFER", "Sent $amount to $recipientEmailOrPhone")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncPrivatBank(currentBalance: Double): Result<Unit> {
        return try {
            val syncAmount = 500.0
            val tx = TransactionItem(
                title = "ПриватБанк Кешбек / Синхронізація",
                amount = syncAmount,
                category = "ПриватБанк",
                type = "income",
                note = "Автосинхронізація з Приват24",
                timestamp = Timestamp.now()
            )
            db.runBatch { batch ->
                batch.set(transactionsColl.document(), tx)
                batch.update(userDoc, "balance", currentBalance + syncAmount)
            }.await()
            logSession("PRIVATBANK_SYNC", "Synced 500 UAH from PrivatBank")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
