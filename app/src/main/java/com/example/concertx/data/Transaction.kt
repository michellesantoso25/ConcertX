package com.example.concertx.data

data class Transaction(
    val transactionId: Int = 0,
    val userId: Int,
    val concertId: Int,
    val quantity: Int
)