package com.nexi.app.data

/**
 * Plain data classes. Each one mirrors one Firestore collection.
 * `id` is the Firestore document id.
 */

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val createdAt: Long = 0L
)

data class Task(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    val priority: String = "Medium",
    val isDone: Boolean = false,
    val createdAt: Long = 0L
)

data class Note(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class FocusSession(
    val id: String = "",
    val userId: String = "",
    val durationMinutes: Int = 0,
    val startTime: Long = 0L,
    val endTime: Long = 0L,
    val completed: Boolean = false
)

/** Totals shown on the dashboard and the profile screen. */
data class ActivityStats(
    val tasksPending: Int = 0,
    val tasksDone: Int = 0,
    val notes: Int = 0,
    val sessionsCompleted: Int = 0,
    val focusMinutes: Int = 0
)
