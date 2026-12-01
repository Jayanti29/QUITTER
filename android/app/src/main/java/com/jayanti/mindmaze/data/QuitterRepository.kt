package com.jayanti.mindmaze.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Firebase Auth + Cloud Firestore repository for the Quitter Android client.
 */
class QuitterRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    fun currentUid(): String? = auth.currentUser?.uid

    suspend fun signIn(email: String, password: String): UserProfile {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val uid = result.user?.uid ?: error("Authentication failed.")
        return fetchProfile(uid)
    }

    suspend fun registerAndSaveOnboarding(
        email: String,
        password: String,
        profile: UserProfile
    ): UserProfile {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val uid = result.user?.uid ?: error("Could not create account.")
        val saved = profile.copy(uid = uid, email = email.trim(), onboardingCompleted = true)
        db.collection("users").document(uid).set(saved).await()
        return saved
    }

    suspend fun fetchProfile(uid: String): UserProfile {
        val snap = db.collection("users").document(uid).get().await()
        return snap.toObject(UserProfile::class.java)?.copy(uid = uid)
            ?: UserProfile(uid = uid, name = auth.currentUser?.email ?: "Friend")
    }

    suspend fun fetchLogs(uid: String): List<SmokingLogItem> {
        val snap = db.collection("users")
            .document(uid)
            .collection("smoking_logs")
            .orderBy("logDate", Query.Direction.DESCENDING)
            .get()
            .await()
        return snap.documents.mapNotNull { it.toObject(SmokingLogItem::class.java)?.copy(id = it.id) }
    }

    suspend fun saveLog(uid: String, item: SmokingLogItem): SmokingLogItem {
        val id = item.id.ifBlank { UUID.randomUUID().toString() }
        val payload = item.copy(id = id)
        db.collection("users")
            .document(uid)
            .collection("smoking_logs")
            .document(id)
            .set(payload)
            .await()
        return payload
    }

    suspend fun deleteLog(uid: String, logId: String) {
        db.collection("users")
            .document(uid)
            .collection("smoking_logs")
            .document(logId)
            .delete()
            .await()
    }

    suspend fun fetchCravings(uid: String): List<CravingSessionItem> {
        val snap = db.collection("users")
            .document(uid)
            .collection("cravings")
            .orderBy("logDate", Query.Direction.DESCENDING)
            .get()
            .await()
        return snap.documents.mapNotNull { it.toObject(CravingSessionItem::class.java)?.copy(id = it.id) }
    }

    suspend fun saveCraving(uid: String, item: CravingSessionItem): CravingSessionItem {
        val id = item.id.ifBlank { UUID.randomUUID().toString() }
        val payload = item.copy(id = id)
        db.collection("users").document(uid).collection("cravings").document(id).set(payload).await()
        return payload
    }

    suspend fun saveJournal(uid: String, item: JournalNoteItem): JournalNoteItem {
        val id = item.id.ifBlank { UUID.randomUUID().toString() }
        val payload = item.copy(id = id)
        db.collection("users").document(uid).collection("journal_entries").document(id).set(payload).await()
        return payload
    }

    fun signOut() {
        auth.signOut()
    }
}
