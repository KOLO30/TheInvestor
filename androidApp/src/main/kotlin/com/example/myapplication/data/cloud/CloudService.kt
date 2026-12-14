package com.example.myapplication.data.cloud

import android.content.Context
import com.example.myapplication.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

data class CloudUser(val uid: String, val email: String?, val isAnonymous: Boolean, val displayName: String?)

data class LeaderboardEntry(
    val uid: String,
    val nickname: String,
    val returnPct: Double,
    val level: Int,
    val xp: Int,
    val badges: Int,
    val currency: String,
)

interface CloudService {
    val available: Boolean
    val user: StateFlow<CloudUser?>
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun register(email: String, password: String, nickname: String): Result<Unit>
    suspend fun signInAnonymously(): Result<Unit>
    suspend fun resetPassword(email: String): Result<Unit>
    fun signOut()
    suspend fun download(uid: String): String?
    suspend fun upload(uid: String, stateJson: String, entry: LeaderboardEntry?)
    suspend fun leaderboard(limit: Long = 100): List<LeaderboardEntry>
    /** Deletes cloud save, leaderboard entry and the login itself. E-mail accounts must confirm with [password]. */
    suspend fun deleteAccount(password: String?): Result<Unit>

    companion object {
        fun create(context: Context): CloudService {
            if (!BuildConfig.HAS_FIREBASE) return NoCloudService
            val app = runCatching {
                FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context)
            }.getOrNull() ?: return NoCloudService
            return FirebaseCloudService(FirebaseAuth.getInstance(app), FirebaseFirestore.getInstance(app))
        }
    }
}

object NoCloudService : CloudService {
    private val noUser = MutableStateFlow<CloudUser?>(null)
    override val available = false
    override val user: StateFlow<CloudUser?> = noUser
    private fun unavailable() = Result.failure<Unit>(IllegalStateException("Logowanie w chmurze nie jest skonfigurowane."))
    override suspend fun signIn(email: String, password: String) = unavailable()
    override suspend fun register(email: String, password: String, nickname: String) = unavailable()
    override suspend fun signInAnonymously() = unavailable()
    override suspend fun resetPassword(email: String) = unavailable()
    override fun signOut() {}
    override suspend fun download(uid: String): String? = null
    override suspend fun upload(uid: String, stateJson: String, entry: LeaderboardEntry?) {}
    override suspend fun leaderboard(limit: Long): List<LeaderboardEntry> = emptyList()
    override suspend fun deleteAccount(password: String?) = Result.success(Unit)
}

private class FirebaseCloudService(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) : CloudService {

    override val available = true
    private val _user = MutableStateFlow(auth.currentUser?.toCloud())
    override val user: StateFlow<CloudUser?> = _user.asStateFlow()

    init {
        auth.addAuthStateListener { _user.value = it.currentUser?.toCloud() }
    }

    private fun com.google.firebase.auth.FirebaseUser.toCloud() = CloudUser(uid, email, isAnonymous, displayName)

    private fun <T> friendly(e: Throwable): Result<T> {
        val msg = when ((e as? FirebaseAuthException)?.errorCode) {
            "ERROR_INVALID_EMAIL" -> "Niepoprawny adres e-mail."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Błędny e-mail lub hasło."
            "ERROR_USER_NOT_FOUND" -> "Nie znaleziono konta o tym adresie."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Konto z tym adresem już istnieje — zaloguj się."
            "ERROR_WEAK_PASSWORD" -> "Hasło jest za słabe (min. 6 znaków)."
            "ERROR_TOO_MANY_REQUESTS" -> "Zbyt wiele prób. Spróbuj za chwilę."
            "ERROR_REQUIRES_RECENT_LOGIN" -> "Ze względów bezpieczeństwa wyloguj się, zaloguj ponownie i powtórz usuwanie."
            "ERROR_OPERATION_NOT_ALLOWED" -> "Ta metoda logowania nie jest włączona w konsoli Firebase."
            else -> e.localizedMessage ?: "Wystąpił błąd połączenia."
        }
        return Result.failure(IllegalStateException(msg))
    }

    override suspend fun signIn(email: String, password: String): Result<Unit> = try {
        auth.signInWithEmailAndPassword(email.trim(), password).await(); Result.success(Unit)
    } catch (e: Exception) {
        friendly(e)
    }

    override suspend fun register(email: String, password: String, nickname: String): Result<Unit> = try {
        val current = auth.currentUser
        val result = if (current != null && current.isAnonymous) {
            current.linkWithCredential(
                com.google.firebase.auth.EmailAuthProvider.getCredential(email.trim(), password)
            ).await()
        } else {
            auth.createUserWithEmailAndPassword(email.trim(), password).await()
        }
        result.user?.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(nickname).build())?.await()
        _user.value = auth.currentUser?.toCloud()
        Result.success(Unit)
    } catch (e: Exception) {
        friendly(e)
    }

    override suspend fun signInAnonymously(): Result<Unit> = try {
        auth.signInAnonymously().await(); Result.success(Unit)
    } catch (e: Exception) {
        friendly(e)
    }

    override suspend fun resetPassword(email: String): Result<Unit> = try {
        auth.sendPasswordResetEmail(email.trim()).await(); Result.success(Unit)
    } catch (e: Exception) {
        friendly(e)
    }

    override fun signOut() = auth.signOut()

    override suspend fun deleteAccount(password: String?): Result<Unit> = try {
        val u = auth.currentUser ?: return Result.success(Unit)
        if (!u.isAnonymous) {
            val email = u.email ?: return Result.failure(IllegalStateException("Brak adresu e-mail konta."))
            if (password.isNullOrBlank()) return Result.failure(IllegalStateException("Podaj hasło, aby potwierdzić."))
            u.reauthenticate(com.google.firebase.auth.EmailAuthProvider.getCredential(email, password)).await()
        }
        db.collection("leaderboard").document(u.uid).delete().await()
        db.collection("users").document(u.uid).delete().await()
        u.delete().await()
        _user.value = null
        Result.success(Unit)
    } catch (e: Exception) {
        friendly(e)
    }

    override suspend fun download(uid: String): String? = runCatching {
        db.collection("users").document(uid).get().await().getString("state")
    }.getOrNull()

    override suspend fun upload(uid: String, stateJson: String, entry: LeaderboardEntry?) {
        runCatching {
            db.collection("users").document(uid)
                .set(mapOf("state" to stateJson, "updatedAt" to System.currentTimeMillis()), SetOptions.merge())
                .await()
            if (entry != null) {
                db.collection("leaderboard").document(uid).set(
                    mapOf(
                        "nickname" to entry.nickname,
                        "returnPct" to entry.returnPct,
                        "level" to entry.level,
                        "xp" to entry.xp,
                        "badges" to entry.badges,
                        "currency" to entry.currency,
                        "updatedAt" to System.currentTimeMillis(),
                    )
                ).await()
            }
        }
    }

    override suspend fun leaderboard(limit: Long): List<LeaderboardEntry> = runCatching {
        db.collection("leaderboard")
            .orderBy("returnPct", Query.Direction.DESCENDING)
            .limit(limit)
            .get().await()
            .documents.map { d ->
                LeaderboardEntry(
                    uid = d.id,
                    nickname = d.getString("nickname") ?: "Gracz",
                    returnPct = d.getDouble("returnPct") ?: 0.0,
                    level = d.getLong("level")?.toInt() ?: 1,
                    xp = d.getLong("xp")?.toInt() ?: 0,
                    badges = d.getLong("badges")?.toInt() ?: 0,
                    currency = d.getString("currency") ?: "",
                )
            }
    }.getOrDefault(emptyList())
}
