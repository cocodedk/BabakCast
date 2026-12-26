package com.cocode.babakcast.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

/** The model a user saved replaces the provider's default; blank keeps it. */
class ProviderOverridesTest {
    private val openRouter = PredefinedProviders.ALL.first { it.id == "openrouter" }

    @Test
    fun withModel_appliesTheTrimmedModel() {
        assertEquals("openai/gpt-4o", ProviderRepository.withModel(openRouter, " openai/gpt-4o ").model)
    }

    @Test
    fun withModel_blankKeepsTheDefault() {
        assertEquals(openRouter, ProviderRepository.withModel(openRouter, " "))
    }
}
