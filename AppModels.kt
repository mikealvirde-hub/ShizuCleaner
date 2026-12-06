package com.shizucleaner.app.model

import android.graphics.drawable.Drawable

data class AppItem(
    val name: String,
    val packageName: String,
    val icon: Drawable?,
    val isSystem: Boolean,
    val isFrozen: Boolean,
    val isProtected: Boolean
)

data class CleanCategoryItem(
    val id: String,
    val title: String,
    val description: String,
    val sizeBytes: Long,
    val defaultChecked: Boolean,
    val isDanger: Boolean = false
)

data class FileGroupInfo(
    val type: String,
    val extensions: List<String>,
    var count: Int = 0,
    var totalSize: Long = 0L,
    val files: MutableList<FileEntry> = mutableListOf()
)

data class FileEntry(
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long
)

data class ActionHistoryLog(
    val timestamp: String,
    val action: String,
    val detail: String,
    val canRestorePackage: String? = null
)
