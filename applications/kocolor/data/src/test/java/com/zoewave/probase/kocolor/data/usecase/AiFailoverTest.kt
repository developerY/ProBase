package com.zoewave.probase.kocolor.data.usecase

import android.util.Log
import com.google.common.truth.Truth.assertThat
import com.zoewave.probase.features.ai.core.AiExecutionResult
import com.zoewave.probase.features.ai.core.AiInput
import com.zoewave.probase.features.ai.core.AiProvider
import com.zoewave.probase.features.ai.core.AiProviderCapability
import com.zoewave.probase.features.ai.core.TokenUsage
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class AiFailoverTest {

    private class FakeProvider(id: String, private val result: Result<String>) : AiProvider {
        var calls = 0
        override val capability = AiProviderCapability(
            id = id, displayName = id, maxInputTokens = 100, maxOutputTokens = 100, timeoutMillis = 1000, isLocal = false
        )
        override suspend fun isAvailable() = true
        override suspend fun countTokens(input: AiInput) = 1
        override suspend fun execute(input: AiInput): Result<AiExecutionResult> {
            calls++
            return result.map { AiExecutionResult(text = it, usage = TokenUsage(1, 1, 2)) }
        }
    }

    private fun router(vararg providers: AiProvider) = object : CapabilityRouter {
        override suspend fun getRankedAvailableProviders() = providers.toList()
        override suspend fun getActiveProviderName() = "test"
    }

    private suspend fun CapabilityRouter.run() = executeWithFailover(
        buildInput = { AiInput.TextOnly("prompt") },
        parse = { json -> json.also { require("ok" in it) { "bad schema" } } }
    )

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.w(any<String>(), any<String>(), any()) } returns 0
    }

    @After
    fun tearDown() = unmockkStatic(Log::class)

    @Test
    fun usesFirstProviderWhenItSucceeds() = runTest {
        val second = FakeProvider("b", Result.success("""{"ok":2}"""))
        assertThat(router(FakeProvider("a", Result.success("""{"ok":1}""")), second).run()).isEqualTo("""{"ok":1}""")
        assertThat(second.calls).isEqualTo(0)
    }

    @Test
    fun failsOverOnErrorAndOnMalformedResponse() = runTest {
        val result = router(
            FakeProvider("error", Result.failure(IllegalStateException("403"))),
            FakeProvider("malformed", Result.success("""{"nope":1}""")),
            FakeProvider("good", Result.success("""{"ok":3}"""))
        ).run()
        assertThat(result).isEqualTo("""{"ok":3}""")
    }

    @Test
    fun reportsLastErrorWhenAllFail() = runTest {
        try {
            router(FakeProvider("a", Result.failure(IllegalStateException("403")))).run()
            fail("Expected failure")
        } catch (e: IllegalStateException) {
            assertThat(e.message).contains("403")
        }
    }
}
