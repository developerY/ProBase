package com.zoewave.probase.photodo.mobile.core.financial

import com.zoewave.probase.applications.photodo.db.repo.PhotoDoRepo
import com.zoewave.probase.core.model.FinancialContextProvider
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.util.Currency
import java.util.Locale
import javax.inject.Inject

class PhotoDoFinancialContextProvider(
    private val repo: PhotoDoRepo,
    private val localeProvider: () -> Locale = { Locale.getDefault() }
) : FinancialContextProvider {

    @Inject
    constructor(repo: PhotoDoRepo) : this(repo, { Locale.getDefault() })

    override suspend fun getFinancialContext(): String? {
        val categories = repo.getCategoriesWithProjectsAndTasks().first()
        if (categories.isEmpty()) return null

        val currentLocale = localeProvider()
        val currencyCode = runCatching {
            Currency.getInstance(currentLocale).currencyCode
        }.getOrDefault("USD")

        return buildJsonObject {
            put("currency", currencyCode)
            putJsonObject("projects") {
                categories.forEach { categoryWithData ->
                    categoryWithData.projects.forEach { projectWithTasks ->
                        val project = projectWithTasks.project
                        val key = "${project.categoryId}_${project.name.lowercase()}"
                        put(key, project.projectBudget - project.currentSpend)
                    }
                }
            }
        }.toString()
    }
}
