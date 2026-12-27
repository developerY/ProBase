package com.zoewave.probase.features.ai.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAiAuthManager internal constructor(
    private val authProvider: () -> FirebaseAuth
) {
    @Inject constructor() : this({ Firebase.auth })

    private val signInLock = Mutex()
    private val _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    /** Makes sure there is a usable user, replacing an anonymous one that the server no longer knows. */
    suspend fun signInAnonymously() = signInLock.withLock {
        if (_isAuthenticated.value) return@withLock

        try {
            val auth = authProvider()
            val user = auth.currentUser
            if (user != null) {
                if (!isGoneFromServer(user)) {
                    _isAuthenticated.value = true
                    return@withLock
                }
                Log.w("FirebaseAiAuth", "Anonymous user no longer exists on the server; creating a new one")
                // Without this, signInAnonymously() returns the same dead user.
                auth.signOut()
            }

            auth.signInAnonymously().await()
            _isAuthenticated.value = true
            Log.d("FirebaseAiAuth", "Anonymous sign-in success")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("FirebaseAiAuth", "Anonymous sign-in failed", e)
        }
    }

    /** False for real accounts, disabled users, and any other failure, such as being offline. */
    private suspend fun isGoneFromServer(user: FirebaseUser): Boolean {
        if (!user.isAnonymous) return false
        return try {
            user.getIdToken(false).await()
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            e.errorCode == "ERROR_USER_NOT_FOUND" || e.errorCode == "ERROR_USER_TOKEN_EXPIRED"
        } catch (e: Exception) {
            Log.w("FirebaseAiAuth", "Could not check the anonymous user; keeping it", e)
            false
        }
    }
}
