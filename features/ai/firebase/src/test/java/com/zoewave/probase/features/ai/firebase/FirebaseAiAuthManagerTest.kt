package com.zoewave.probase.features.ai.firebase

import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.IOException

class FirebaseAiAuthManagerTest {

    private val user: FirebaseUser = mockk()
    private val auth: FirebaseAuth = mockk(relaxed = true) {
        every { currentUser } returns user
        every { signInAnonymously() } returns Tasks.forResult(mockk(relaxed = true))
    }
    private val manager = FirebaseAiAuthManager { auth }

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.w(any(), any<String>(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
    }

    @After
    fun tearDown() = unmockkStatic(Log::class)

    private fun tokenFails(error: Exception, anonymous: Boolean = true) {
        every { user.isAnonymous } returns anonymous
        every { user.getIdToken(false) } returns Tasks.forException(error)
    }

    private fun invalidUser(code: String): FirebaseAuthInvalidUserException =
        mockk(relaxed = true) { every { errorCode } returns code }

    private fun verifyUserKept() {
        verify(exactly = 0) { auth.signOut() }
        verify(exactly = 0) { auth.signInAnonymously() }
    }

    @Test
    fun deletedAnonymousUserIsReplaced() = runTest {
        tokenFails(invalidUser("ERROR_USER_NOT_FOUND"))
        manager.signInAnonymously()
        verifyOrder {
            auth.signOut()
            auth.signInAnonymously()
        }
        assertThat(manager.isAuthenticated.value).isTrue()
    }

    @Test
    fun workingUserIsKept() = runTest {
        every { user.isAnonymous } returns true
        every { user.getIdToken(false) } returns Tasks.forResult(mockk())
        manager.signInAnonymously()
        verifyUserKept()
    }

    @Test
    fun disabledUserIsKept() = runTest {
        tokenFails(invalidUser("ERROR_USER_DISABLED"))
        manager.signInAnonymously()
        verifyUserKept()
    }

    @Test
    fun offlineUserIsKept() = runTest {
        tokenFails(IOException("offline"))
        manager.signInAnonymously()
        verifyUserKept()
    }

    @Test
    fun realAccountIsNeverSignedOut() = runTest {
        tokenFails(invalidUser("ERROR_USER_NOT_FOUND"), anonymous = false)
        manager.signInAnonymously()
        verifyUserKept()
    }

    @Test
    fun missingUserSignsIn() = runTest {
        every { auth.currentUser } returns null
        manager.signInAnonymously()
        verify(exactly = 1) { auth.signInAnonymously() }
    }
}
