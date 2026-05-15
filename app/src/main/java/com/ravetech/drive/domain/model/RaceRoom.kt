package com.ravetech.drive.domain.model

data class RaceRoom(
    val code: String,
    val hostId: String,
    val guestId: String?,
    val status: String,  // "waiting" | "racing" | "finished"
    val createdAt: Long
)
