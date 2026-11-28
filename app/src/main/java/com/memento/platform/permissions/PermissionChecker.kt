package com.memento.platform.permissions

data class PermissionStatus(
    val canDrawOverlays: Boolean,
    val hasAllFilesAccess: Boolean,
    val hasMediaImagesAccess: Boolean,
    val hasPartialMediaOnly: Boolean,
    val hasPostNotifications: Boolean,
    val canScheduleExactAlarms: Boolean,
)

interface PermissionChecker {
    fun getStatus(): PermissionStatus
    fun canDrawOverlays(): Boolean
    fun hasAllFilesAccess(): Boolean
    fun hasMediaImagesAccess(): Boolean
    fun hasPostNotifications(): Boolean
    fun canScheduleExactAlarms(): Boolean
}
