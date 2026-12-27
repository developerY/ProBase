package com.zoewave.probase.kocolor.db

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AiModelsTest {

    private fun from(vararg values: Pair<String, String>) = AiModels.from { mapOf(*values)[it] ?: "" }

    @Test
    fun unsetValuesKeepBuiltInDefaults() {
        assertThat(from()).isEqualTo(AiModels())
    }

    @Test
    fun remoteValuesAreUsed() {
        val models = from(
            AiModels.KEY_DEFAULT to " gemini-9-flash ",
            AiModels.KEY_FALLBACK to "gemini-9-pro",
            AiModels.KEY_GEMMA to "gemma-9-it",
            AiModels.KEY_RETIRED_PREFIXES to "gemini-1., gemini-3."
        )
        assertThat(models).isEqualTo(
            AiModels("gemini-9-flash", "gemini-9-pro", "gemma-9-it", listOf("gemini-1.", "gemini-3."))
        )
    }

    @Test
    fun malformedValuesAreIgnored() {
        val models = from(
            AiModels.KEY_DEFAULT to "Gemini 9 Flash",
            AiModels.KEY_GEMMA to "gemini-9-flash",
            AiModels.KEY_RETIRED_PREFIXES to " , "
        )
        assertThat(models).isEqualTo(AiModels())
    }

    @Test
    fun savedChoiceIsKeptUnlessRetired() {
        val models = AiModels(default = "gemini-new", retiredPrefixes = listOf("gemini-3."))
        assertThat(models.resolve("gemini-4-pro")).isEqualTo("gemini-4-pro")
        assertThat(models.resolve("gemini-3.8-flash")).isEqualTo("gemini-new")
        assertThat(models.resolve(null)).isEqualTo("gemini-new")
    }
}
