package com.valry.app.data.local

import android.content.Context
import androidx.core.content.edit
import com.valry.app.domain.category.CategoryLearningProfile
import com.valry.app.domain.category.SmartCategoryClassifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryLearningStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Volatile
    private var cachedProfile: CategoryLearningProfile? = null

    fun readProfile(): CategoryLearningProfile {
        cachedProfile?.let { return it }
        val raw = prefs.getString(KEY_PROFILE_JSON, "{}").orEmpty()
        val decoded = runCatching {
            json.decodeFromString<CategoryLearningProfile>(raw)
        }.getOrDefault(CategoryLearningProfile())
        cachedProfile = decoded
        return decoded
    }

    fun recordSelection(text: String, categoryId: Long) {
        if (text.isBlank() || categoryId <= 0L) return
        val updated = SmartCategoryClassifier.recordLearning(
            profile = readProfile(),
            text = text,
            categoryId = categoryId,
        )
        cachedProfile = updated
        val encoded = runCatching { json.encodeToString(updated) }.getOrDefault("{}")
        prefs.edit { putString(KEY_PROFILE_JSON, encoded) }
    }

    companion object {
        private const val PREFS_NAME = "valry_category_learning_prefs"
        private const val KEY_PROFILE_JSON = "profile_json"
    }
}
