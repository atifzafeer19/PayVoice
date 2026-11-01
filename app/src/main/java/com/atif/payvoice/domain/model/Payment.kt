package com.atif.payvoice.domain.model

data class Payment(
    val id: String,
    val amount: Double,
    val currency: String,
    val senderName: String?,
    val sourceApp: String,
    val transactionReference: String?,
    val receivedAt: Long
) {
    companion object
}
