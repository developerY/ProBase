package com.zoewave.probase.features.ai.configuration.ui

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.zoewave.probase.core.data.repository.AiConfigurationSettings
import com.zoewave.probase.features.ai.capture.data.SmartCaptureOrchestrator
import com.zoewave.probase.features.ai.local.data.LocalAiEngine
import com.zoewave.probase.features.ai.local.data.LocalLiteRtLmEngineManager
import com.zoewave.probase.features.ai.local.data.NanoState
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiConfigurationViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var settings: AiConfigurationSettings
    private lateinit var orchestrator: SmartCaptureOrchestrator
    private lateinit var localAiEngine: LocalAiEngine
    private lateinit var engineManager: LocalLiteRtLmEngineManager
    private lateinit var context: com.zoewave.probase.features.ai.local.data.LocalModelAssetManager

    private lateinit var workManager: WorkManager
    private lateinit var workInfoLiveData: MutableLiveData<List<WorkInfo>>

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        settings = mockk(relaxed = true) {
            every { isAiEnabledFlow } returns MutableStateFlow(true)
            every { aiModelFlow } returns MutableStateFlow("gemini-1.5-flash")
            every { isGeminiApiKeySetFlow } returns MutableStateFlow(false)
            every { useByokKey } returns MutableStateFlow(false)
            every { useLocalAi } returns MutableStateFlow(false)
            every { useFirebaseVertexAi } returns MutableStateFlow(false)
            every { useDownloadAi } returns MutableStateFlow(true)
        }

        orchestrator = mockk(relaxed = true)

        localAiEngine = mockk(relaxed = true) {
            coEvery { checkCapability() } returns NanoState.Unsupported
        }

        engineManager = mockk(relaxed = true)

        context = mockk<com.zoewave.probase.features.ai.local.data.LocalModelAssetManager>(relaxed = true)
        val androidContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(androidContext)
        val testWorkManager = WorkManager.getInstance(androidContext)
        workManager = io.mockk.spyk(testWorkManager)

        workInfoLiveData = MutableLiveData()

        io.mockk.mockkObject(WorkManager.Companion)
        every { WorkManager.getInstance(any()) } returns workManager
        every { workManager.getWorkInfosForUniqueWorkLiveData("ai_model_download") } returns workInfoLiveData
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
        val fakeFilesDir = File(System.getProperty("java.io.tmpdir")!!, "probase_test_files")
        fakeFilesDir.deleteRecursively()
    }

    @org.junit.Test
    fun `dummy test`() = kotlinx.coroutines.test.runTest {
        com.google.common.truth.Truth.assertThat(true).isTrue()
    }
}
