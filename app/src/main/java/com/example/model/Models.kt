package com.example.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import androidx.annotation.Keep

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val email: String = "",
    val name: String = "",
    val phoneNumber: String = "",
    val pinCode: String = "",
    val balance: Double = 15000.0,
    val cardNumber: String = "4149 7820 9312 4481",
    val cardExpiry: String = "12/28",
    val cardCvv: String = "482",
    val cardColorTheme: String = "emerald", // emerald, indigo, sunset, obsidian, privatbank
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Envelope(
    @DocumentId val id: String = "",
    val name: String = "",
    val targetAmount: Double = 1000.0,
    val currentAmount: Double = 0.0,
    val iconName: String = "savings",
    val colorHex: String = "#10B981",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val category: String = "Інше",
    val type: String = "expense", // expense or income
    val envelopeId: String? = null,
    val note: String = "",
    val timestamp: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransferItem(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientEmailOrPhone: String = "",
    val amount: Double = 0.0,
    val note: String = "",
    val status: String = "completed",
    val timestamp: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SessionLog(
    @DocumentId val id: String = "",
    val action: String = "", // LOGIN, LOGOUT, APP_OPEN
    val timestamp: Timestamp? = null,
    val details: String = ""
)
