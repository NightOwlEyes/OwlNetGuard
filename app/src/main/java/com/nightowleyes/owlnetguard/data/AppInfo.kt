package com.nightowleyes.owlnetguard.data

data class AppInfo(
    val name: String,
    val packageName: String,
    val uid: Int,
    val isBlocked: Boolean = false,
    val isInBubble: Boolean = false,
    val isSystemApp: Boolean = false
)
