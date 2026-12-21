package com.nexi.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Every call the app makes to Firebase lives here.
 *
 * Authentication  -> Firebase Authentication (email + password)
 * Data            -> Cloud Firestore
 *
 * Firestore layout:
 *   users/{uid}                     name, email, createdAt
 *   tasks/{autoId}                  userId, title, description, dueDate, priority, isDone, createdAt
 *   notes/{autoId}                  userId, title, content, createdAt, updatedAt
 *   focus_sessions/{autoId}         userId, durationMinutes, startTime, endTime, completed
 *
 * Every document except the user profile carries a userId, and every read filters
 * on it, so one account can never see another account's records. The security
 * rules in firestore.rules enforce the same thing on the server.
 *
 * Passwords are handled entirely by Firebase Authentication. The app never sees,
 * sends or stores a password itself.
 */
object FirebaseRepo {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    private const val USERS = "users"
    private const val TASKS = "tasks"
    private const val NOTES = "notes"
    private const val SESSIONS = "focus_sessions"

    // ----------------------------------------------------------------
    // Authentication
    // ----------------------------------------------------------------

    fun isSignedIn(): Boolean = auth.currentUser != null

    fun currentUserId(): String? = auth.currentUser?.uid

    fun signOut() = auth.signOut()

    /** Use Case 1 — create an account, then save the profile document. */
    fun register(
        name: String,
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onError("Could not create the account")
                    return@addOnSuccessListener
                }
                val profile = hashMapOf(
                    "name" to name,
                    "email" to email,
                    "createdAt" to System.currentTimeMillis()
                )
                db.collection(USERS).document(uid).set(profile)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onError(friendly(it)) }
            }
            .addOnFailureListener { onError(friendly(it)) }
    }

    /** Use Case 1 — log in to an existing account. */
    fun login(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(friendly(it)) }
    }

    fun loadProfile(onResult: (User?) -> Unit) {
        val uid = currentUserId() ?: return onResult(null)
        db.collection(USERS).document(uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) return@addOnSuccessListener onResult(null)
                onResult(
                    User(
                        id = uid,
                        name = doc.getString("name") ?: "",
                        email = doc.getString("email") ?: auth.currentUser?.email.orEmpty(),
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                )
            }
            .addOnFailureListener { onResult(null) }
    }

    // ----------------------------------------------------------------
    // Tasks — Use Case 2
    // ----------------------------------------------------------------

    fun addTask(
        title: String,
        description: String,
        dueDate: String,
        priority: String,
        onDone: (String?) -> Unit
    ) {
        val uid = currentUserId() ?: return onDone("You are not signed in")
        val task = hashMapOf(
            "userId" to uid,
            "title" to title,
            "description" to description,
            "dueDate" to dueDate,
            "priority" to priority,
            "isDone" to false,
            "createdAt" to System.currentTimeMillis()
        )
        db.collection(TASKS).add(task)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun updateTask(task: Task, onDone: (String?) -> Unit) {
        val uid = currentUserId() ?: return onDone("You are not signed in")
        if (task.userId != uid) return onDone("That task is not yours")
        db.collection(TASKS).document(task.id).update(
            mapOf(
                "title" to task.title,
                "description" to task.description,
                "dueDate" to task.dueDate,
                "priority" to task.priority,
                "isDone" to task.isDone
            )
        )
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun setTaskDone(taskId: String, done: Boolean, onDone: (String?) -> Unit) {
        db.collection(TASKS).document(taskId).update("isDone", done)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun deleteTask(taskId: String, onDone: (String?) -> Unit) {
        db.collection(TASKS).document(taskId).delete()
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    /**
     * Sorting happens on the device, not in the query. A Firestore query that
     * filters and orders at the same time needs a composite index, and keeping
     * the sort here means the app works the moment Firestore is switched on.
     */
    fun loadTasks(onResult: (List<Task>, String?) -> Unit) {
        val uid = currentUserId() ?: return onResult(emptyList(), "You are not signed in")
        db.collection(TASKS).whereEqualTo("userId", uid).get()
            .addOnSuccessListener { snapshot ->
                val tasks = snapshot.documents.map { doc ->
                    Task(
                        id = doc.id,
                        userId = doc.getString("userId") ?: uid,
                        title = doc.getString("title") ?: "",
                        description = doc.getString("description") ?: "",
                        dueDate = doc.getString("dueDate") ?: "",
                        priority = doc.getString("priority") ?: "Medium",
                        isDone = doc.getBoolean("isDone") ?: false,
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                }.sortedWith(
                    compareBy<Task> { it.isDone }
                        .thenBy {
                            when (it.priority) {
                                "High" -> 0
                                "Medium" -> 1
                                else -> 2
                            }
                        }
                        .thenByDescending { it.createdAt }
                )
                onResult(tasks, null)
            }
            .addOnFailureListener { onResult(emptyList(), friendly(it)) }
    }

    // ----------------------------------------------------------------
    // Notes — Use Case 3
    // ----------------------------------------------------------------

    fun addNote(title: String, content: String, onDone: (String?) -> Unit) {
        val uid = currentUserId() ?: return onDone("You are not signed in")
        val now = System.currentTimeMillis()
        val note = hashMapOf(
            "userId" to uid,
            "title" to title,
            "content" to content,
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection(NOTES).add(note)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun updateNote(noteId: String, title: String, content: String, onDone: (String?) -> Unit) {
        db.collection(NOTES).document(noteId).update(
            mapOf(
                "title" to title,
                "content" to content,
                "updatedAt" to System.currentTimeMillis()
            )
        )
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun deleteNote(noteId: String, onDone: (String?) -> Unit) {
        db.collection(NOTES).document(noteId).delete()
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun loadNotes(onResult: (List<Note>, String?) -> Unit) {
        val uid = currentUserId() ?: return onResult(emptyList(), "You are not signed in")
        db.collection(NOTES).whereEqualTo("userId", uid).get()
            .addOnSuccessListener { snapshot ->
                val notes = snapshot.documents.map { doc ->
                    Note(
                        id = doc.id,
                        userId = doc.getString("userId") ?: uid,
                        title = doc.getString("title") ?: "",
                        content = doc.getString("content") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L,
                        updatedAt = doc.getLong("updatedAt") ?: 0L
                    )
                }.sortedByDescending { it.updatedAt }
                onResult(notes, null)
            }
            .addOnFailureListener { onResult(emptyList(), friendly(it)) }
    }

    // ----------------------------------------------------------------
    // Focus sessions — Use Case 4
    // ----------------------------------------------------------------

    fun addFocusSession(
        minutes: Int,
        start: Long,
        end: Long,
        completed: Boolean,
        onDone: (String?) -> Unit
    ) {
        val uid = currentUserId() ?: return onDone("You are not signed in")
        val session = hashMapOf(
            "userId" to uid,
            "durationMinutes" to minutes,
            "startTime" to start,
            "endTime" to end,
            "completed" to completed
        )
        db.collection(SESSIONS).add(session)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(friendly(it)) }
    }

    fun loadSessions(onResult: (List<FocusSession>, String?) -> Unit) {
        val uid = currentUserId() ?: return onResult(emptyList(), "You are not signed in")
        db.collection(SESSIONS).whereEqualTo("userId", uid).get()
            .addOnSuccessListener { snapshot ->
                val sessions = snapshot.documents.map { doc ->
                    FocusSession(
                        id = doc.id,
                        userId = doc.getString("userId") ?: uid,
                        durationMinutes = (doc.getLong("durationMinutes") ?: 0L).toInt(),
                        startTime = doc.getLong("startTime") ?: 0L,
                        endTime = doc.getLong("endTime") ?: 0L,
                        completed = doc.getBoolean("completed") ?: false
                    )
                }.sortedByDescending { it.endTime }
                onResult(sessions, null)
            }
            .addOnFailureListener { onResult(emptyList(), friendly(it)) }
    }

    // ----------------------------------------------------------------
    // Dashboard / profile totals — Use Case 5
    // ----------------------------------------------------------------

    /** Reads all three collections, then reports the totals once they are all in. */
    fun loadStats(onResult: (ActivityStats) -> Unit) {
        var tasksPending = 0
        var tasksDone = 0
        var noteCount = 0
        var sessionsDone = 0
        var minutes = 0
        var finished = 0

        fun step() {
            finished++
            if (finished == 3) {
                onResult(
                    ActivityStats(tasksPending, tasksDone, noteCount, sessionsDone, minutes)
                )
            }
        }

        loadTasks { tasks, _ ->
            tasksDone = tasks.count { it.isDone }
            tasksPending = tasks.size - tasksDone
            step()
        }
        loadNotes { notes, _ ->
            noteCount = notes.size
            step()
        }
        loadSessions { sessions, _ ->
            val completed = sessions.filter { it.completed }
            sessionsDone = completed.size
            minutes = completed.sumOf { it.durationMinutes }
            step()
        }
    }

    // ----------------------------------------------------------------

    /** Turns a Firebase exception into something readable on screen. */
    private fun friendly(e: Exception): String {
        val message = e.localizedMessage ?: "Something went wrong"
        return when {
            message.contains("password is invalid", true) ||
                message.contains("no user record", true) ||
                message.contains("credential is incorrect", true) ->
                "Email or password is incorrect"
            message.contains("email address is already in use", true) ->
                "That email is already registered"
            message.contains("badly formatted", true) ->
                "Please enter a valid email address"
            message.contains("network", true) ->
                "No internet connection"
            message.contains("PERMISSION_DENIED", true) ->
                "Firestore rules blocked this. Check firestore.rules."
            else -> message
        }
    }
}
