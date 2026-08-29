package dev.quickqr.anupam.core.model

data class Folder(
    val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)
