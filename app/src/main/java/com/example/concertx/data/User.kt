package com.example.concertx.data

data class User(
    val userId: Int = 0,
    val email: String,
    val username: String,
    val phoneNumber: String,
    val password: String
)