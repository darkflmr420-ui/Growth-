package com.example.data.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.ProfileEntity
import com.example.domain.CompletionStats
import com.example.ui.state.ProfileSummary
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProgressCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "",
    val profileName: String = "",
    val tagline: String? = null,
    val accentColorKey: String = "sage",
    val visibility: String = "community",
    val year: Long = 2027L,
    val dailyCompleted: Long = 0L,
    val dailyEligible: Long = 0L,
    val yearlyCompleted: Long = 0L,
    val yearlyEligible: Long = 0L,
    val bestStreak: Long = 0L,
    val topCurrentStreak: Long = 0L,
    val studyMinutes: Long = 0L,
    val walkingKm: Double = 0.0,
    val workoutMinutes: Long = 0L,
    val englishMinutes: Long = 0L,
    val milestonesCompleted: Long = 0L,
    val skillsCount: Long = 0L,
    val achievementsUnlocked: Long = 0L,
    val achievementsTotal: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toProfileSummary(): ProfileSummary = ProfileSummary(
        profile = ProfileEntity(
            id = "cloud_$id",
            name = profileName.ifBlank { "MEMBER" },
            tagline = tagline?.ifBlank { "Shared via Google Sync" } ?: "Shared via Google Sync",
            accentColorKey = accentColorKey.ifBlank { "sage" },
            avatarKey = "mono:${profileName.ifBlank { "M" }}"
        ),
        dailyStats = CompletionStats(
            completed = dailyCompleted.toInt(),
            eligible = dailyEligible.toInt()
        ),
        yearlyStats = CompletionStats(
            completed = yearlyCompleted.toInt(),
            eligible = yearlyEligible.toInt()
        ),
        bestStreak = bestStreak.toInt(),
        topCurrentStreak = topCurrentStreak.toInt(),
        studyMinutes = studyMinutes.toInt(),
        walkingKm = walkingKm,
        workoutMinutes = workoutMinutes.toInt(),
        englishMinutes = englishMinutes.toInt(),
        milestonesCompleted = milestonesCompleted.toInt(),
        skillsCount = skillsCount.toInt(),
        journalCount = 0, // Private journals are never synced to shared progress cards
        achievementsUnlocked = achievementsUnlocked.toInt(),
        achievementsTotal = achievementsTotal.toInt(),
        isImportedSnapshot = true
    )
}

class CloudProgressRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to access cloud sync.")
        }
        return uid
    }

    private fun sanitizeIdSegment(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60).ifBlank { "profile" }

    /** Creates or updates the signed-in user's private PII account document. */
    suspend fun ensureUserAccount(
        displayName: String,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        val cleanName = displayName.trim().ifBlank { "ELEVATE Member" }.take(80)
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!email.isNullOrBlank()) updateMap["email"] = email.trim().take(120)
                if (!photoUrl.isNullOrBlank()) updateMap["photoUrl"] = photoUrl.trim().take(500)
                docRef.update(updateMap.filterValues { it != null }).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!email.isNullOrBlank()) createMap["email"] = email.trim().take(120)
                if (!photoUrl.isNullOrBlank()) createMap["photoUrl"] = photoUrl.trim().take(500)
                docRef.set(createMap.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /** Real-time stream of shared community progress cards across signed-in Google users. */
    fun observeCommunityProgressCards(): Flow<List<ProgressCard>> = flow {
        val uid = requireUserId()
        val path = "progress_cards"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "community")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProgressCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /** Publishes or updates one local profile's non-private summary card to Cloud Firestore. */
    suspend fun publishProgressCard(
        summary: ProfileSummary,
        year: Int,
        visibility: String = "community"
    ): Result<Unit> {
        var docPath = "progress_cards/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeProfileId = sanitizeIdSegment(summary.profile.id)
            val cardId = "${sanitizeIdSegment(uid)}_$safeProfileId".take(128)
            val docRef = db.collection("progress_cards").document(cardId)
            docPath = docRef.path

            val safeVisibility = if (visibility == "private") "private" else "community"
            val cleanName = summary.profile.name.trim().ifBlank { "MEMBER" }.take(60)
            val cleanTagline = summary.profile.tagline.trim().take(120)
            val cleanAccent = summary.profile.accentColorKey.trim().ifBlank { "sage" }.take(30)
            val clampedYear = year.coerceIn(2024, 2100)

            val commonFields = mutableMapOf<String, Any?>(
                "profileName" to cleanName,
                "accentColorKey" to cleanAccent,
                "visibility" to safeVisibility,
                "year" to clampedYear,
                "dailyCompleted" to summary.dailyStats.completed.coerceIn(0, 200),
                "dailyEligible" to summary.dailyStats.eligible.coerceIn(0, 200),
                "yearlyCompleted" to summary.yearlyStats.completed.coerceIn(0, 50000),
                "yearlyEligible" to summary.yearlyStats.eligible.coerceIn(0, 50000),
                "bestStreak" to summary.bestStreak.coerceIn(0, 10000),
                "topCurrentStreak" to summary.topCurrentStreak.coerceIn(0, 10000),
                "studyMinutes" to summary.studyMinutes.coerceIn(0, 1000000),
                "walkingKm" to summary.walkingKm.coerceIn(0.0, 100000.0),
                "workoutMinutes" to summary.workoutMinutes.coerceIn(0, 1000000),
                "englishMinutes" to summary.englishMinutes.coerceIn(0, 1000000),
                "milestonesCompleted" to summary.milestonesCompleted.coerceIn(0, 10000),
                "skillsCount" to summary.skillsCount.coerceIn(0, 500),
                "achievementsUnlocked" to summary.achievementsUnlocked.coerceIn(0, 500),
                "achievementsTotal" to summary.achievementsTotal.coerceIn(0, 500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanTagline.isNotBlank()) commonFields["tagline"] = cleanTagline

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(commonFields.filterValues { it != null }).await()
            } else {
                val createFields = commonFields.toMutableMap().apply {
                    put("userId", uid)
                    put("profileId", safeProfileId)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createFields.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
