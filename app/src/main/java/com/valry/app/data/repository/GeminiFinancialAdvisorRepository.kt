package com.valry.app.data.repository

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.valry.app.core.i18n.pick
import com.valry.app.domain.ai.FinancialAdvisorSnapshot
import com.valry.app.domain.ai.FinancialPromptBuilder
import com.valry.app.domain.ai.GeminiAnalysisLens
import com.valry.app.domain.ai.GeminiAnalysisSource
import com.valry.app.domain.ai.LocalDeepAdvisorFallback
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CachedAdvisorEntry(
    val fingerprint: String,
    val text: String,
    val modelLabel: String,
    val generatedAtMillis: Long,
)

sealed interface GeminiStreamEvent {
    data class Partial(
        val text: String,
        val modelLabel: String,
    ) : GeminiStreamEvent

    data class Completed(
        val text: String,
        val source: GeminiAnalysisSource,
        val modelLabel: String,
        val generatedAtMillis: Long,
        val notice: String? = null,
    ) : GeminiStreamEvent
}

fun interface GeminiStreamDataSource {
    fun streamAnalysis(
        modelName: String,
        systemInstruction: String,
        userPrompt: String,
    ): Flow<String>
}

interface AdvisorCacheStore {
    fun get(fingerprint: String): CachedAdvisorEntry?
    fun put(entry: CachedAdvisorEntry)
    fun clearAll()
}

class InMemoryAdvisorCacheStore : AdvisorCacheStore {
    private val map = linkedMapOf<String, CachedAdvisorEntry>()

    override fun get(fingerprint: String): CachedAdvisorEntry? = synchronized(map) {
        map[fingerprint]
    }

    override fun put(entry: CachedAdvisorEntry) {
        synchronized(map) {
            map[entry.fingerprint] = entry
            if (map.size > MAX_CACHE_ENTRIES) {
                val oldestKey = map.values.minByOrNull { it.generatedAtMillis }?.fingerprint
                if (oldestKey != null) {
                    map.remove(oldestKey)
                }
            }
        }
    }

    override fun clearAll() {
        synchronized(map) {
            map.clear()
        }
    }

    private companion object {
        const val MAX_CACHE_ENTRIES = 12
    }
}

private class SharedPreferencesAdvisorCacheStore(
    context: Context,
) : AdvisorCacheStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()

    override fun get(fingerprint: String): CachedAdvisorEntry? = synchronized(lock) {
        readEntries().firstOrNull { it.fingerprint == fingerprint }
    }

    override fun put(entry: CachedAdvisorEntry) {
        synchronized(lock) {
            val filtered = readEntries()
                .filterNot { it.fingerprint == entry.fingerprint }
                .toMutableList()
            filtered.add(entry)
            val trimmed = filtered
                .sortedByDescending { it.generatedAtMillis }
                .take(MAX_CACHE_ENTRIES)
            val encoded = runCatching { json.encodeToString(trimmed) }.getOrNull() ?: return
            prefs.edit { putString(KEY_ENTRIES, encoded) }
        }
    }

    override fun clearAll() {
        synchronized(lock) {
            prefs.edit { remove(KEY_ENTRIES) }
        }
    }

    private fun readEntries(): List<CachedAdvisorEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<CachedAdvisorEntry>>(raw) }
            .getOrDefault(emptyList())
    }

    private companion object {
        const val PREFS_NAME = "valry_ai_advisor_cache"
        const val KEY_ENTRIES = "cached_entries_json"
        const val MAX_CACHE_ENTRIES = 12
    }
}

private class FirebaseAiStreamDataSource : GeminiStreamDataSource {
    override fun streamAnalysis(
        modelName: String,
        systemInstruction: String,
        userPrompt: String,
    ): Flow<String> = flow {
        var emittedAny = false
        try {
            streamWithModel(
                modelName = modelName,
                systemInstruction = systemInstruction,
                userPrompt = userPrompt,
                useLimitedUseAppCheckTokens = false,
            ).collect { chunk ->
                if (chunk.isNotEmpty()) {
                    emittedAny = true
                    emit(chunk)
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            if (emittedAny || !isReplayProtectionError(error)) {
                throw error
            }
            streamWithModel(
                modelName = modelName,
                systemInstruction = systemInstruction,
                userPrompt = userPrompt,
                useLimitedUseAppCheckTokens = true,
            ).collect { chunk ->
                if (chunk.isNotEmpty()) {
                    emit(chunk)
                }
            }
        }
    }

    private fun streamWithModel(
        modelName: String,
        systemInstruction: String,
        userPrompt: String,
        useLimitedUseAppCheckTokens: Boolean,
    ): Flow<String> {
        val model = Firebase.ai(
            backend = GenerativeBackend.googleAI(),
            useLimitedUseAppCheckTokens = useLimitedUseAppCheckTokens,
        ).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 768
            },
            systemInstruction = content {
                text(systemInstruction)
            },
        )
        return model.generateContentStream(userPrompt)
            .mapNotNull { chunk -> chunk.text }
    }

    private fun isReplayProtectionError(error: Throwable): Boolean {
        val msg = error.message.orEmpty().lowercase()
        return msg.contains("limited-use") ||
            msg.contains("limited use") ||
            msg.contains("replay")
    }
}

internal fun isProjectOrOfflineFatalError(error: Throwable): Boolean {
    if (error is UnknownHostException || error is IOException) {
        return true
    }
    val msg = error.message.orEmpty().lowercase()
    return msg.contains("app check") ||
        msg.contains("appcheck") ||
        msg.contains("api key not valid") ||
        msg.contains("api_key_service_blocked") ||
        msg.contains("unable to resolve host")
}

@Singleton
class GeminiFinancialAdvisorRepository internal constructor(
    private val streamDataSource: GeminiStreamDataSource,
    private val cacheStore: AdvisorCacheStore,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val models: List<String> = FREE_TIER_MODELS,
) {

    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : this(
        streamDataSource = FirebaseAiStreamDataSource(),
        cacheStore = SharedPreferencesAdvisorCacheStore(context),
    )

    fun observeAnalysis(
        snapshot: FinancialAdvisorSnapshot,
        lens: GeminiAnalysisLens,
        forceRefresh: Boolean = false,
    ): Flow<GeminiStreamEvent> = flow {
        val fingerprint = snapshot.fingerprint(lens)
        val cached = cacheStore.get(fingerprint)
        val now = clock()

        if (cached != null && !forceRefresh) {
            emit(
                GeminiStreamEvent.Completed(
                    text = cached.text,
                    source = GeminiAnalysisSource.LOCAL_CACHE,
                    modelLabel = cached.modelLabel,
                    generatedAtMillis = cached.generatedAtMillis,
                ),
            )
            return@flow
        }

        if (cached != null && forceRefresh && (now - cached.generatedAtMillis) < REFRESH_COOLDOWN_MS) {
            val waitSeconds = ((REFRESH_COOLDOWN_MS - (now - cached.generatedAtMillis)) / 1000L)
                .coerceAtLeast(1L)
            val cooldownNotice = snapshot.language.pick(
                "Menampilkan analisis terbaru. Tunggu ${waitSeconds}d sebelum menyegarkan ulang.",
                "Showing your latest analysis. Wait ${waitSeconds}s before refreshing again.",
            )
            emit(
                GeminiStreamEvent.Completed(
                    text = cached.text,
                    source = GeminiAnalysisSource.LOCAL_CACHE,
                    modelLabel = cached.modelLabel,
                    generatedAtMillis = cached.generatedAtMillis,
                    notice = cooldownNotice,
                ),
            )
            return@flow
        }

        val systemInstruction = FinancialPromptBuilder.buildSystemInstruction(snapshot.language)
        val userPrompt = FinancialPromptBuilder.buildUserPrompt(snapshot, lens)
        var lastError: Throwable? = null

        for (modelName in models) {
            val builder = StringBuilder()
            var succeeded = false
            try {
                streamDataSource.streamAnalysis(
                    modelName = modelName,
                    systemInstruction = systemInstruction,
                    userPrompt = userPrompt,
                ).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        builder.append(chunk)
                        val partial = FinancialPromptBuilder.sanitizeAiText(builder.toString())
                        if (partial.isNotEmpty()) {
                            emit(
                                GeminiStreamEvent.Partial(
                                    text = partial,
                                    modelLabel = modelName,
                                ),
                            )
                        }
                    }
                }
                val finalText = FinancialPromptBuilder.sanitizeAiText(builder.toString())
                if (finalText.isNotBlank()) {
                    val completedAt = clock()
                    cacheStore.put(
                        CachedAdvisorEntry(
                            fingerprint = fingerprint,
                            text = finalText,
                            modelLabel = modelName,
                            generatedAtMillis = completedAt,
                        ),
                    )
                    emit(
                        GeminiStreamEvent.Completed(
                            text = finalText,
                            source = GeminiAnalysisSource.GEMINI_CLOUD,
                            modelLabel = modelName,
                            generatedAtMillis = completedAt,
                        ),
                    )
                    succeeded = true
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                lastError = error
                if (isProjectOrOfflineFatalError(error)) {
                    break
                }
            }

            if (succeeded) {
                return@flow
            }
        }

        val fallbackText = LocalDeepAdvisorFallback.generate(snapshot, lens)
        val notice = buildFallbackNotice(snapshot, lastError)
        emit(
            GeminiStreamEvent.Completed(
                text = fallbackText,
                source = GeminiAnalysisSource.LOCAL_DIAGNOSTIC,
                modelLabel = "Valry Local Engine",
                generatedAtMillis = clock(),
                notice = notice,
            ),
        )
    }

    fun clearCache() {
        cacheStore.clearAll()
    }

    private fun buildFallbackNotice(
        snapshot: FinancialAdvisorSnapshot,
        error: Throwable?,
    ): String {
        val message = error?.message.orEmpty().lowercase()
        val isAppCheckError = message.contains("app check") ||
            message.contains("appcheck") ||
            message.contains("attestation")
        val isQuotaError = message.contains("429") ||
            message.contains("quota") ||
            message.contains("resource_exhausted") ||
            message.contains("rate limit")
        val isOfflineError = error is UnknownHostException ||
            error is IOException ||
            message.contains("unable to resolve host") ||
            message.contains("network")

        return when {
            isAppCheckError -> snapshot.language.pick(
                "Verifikasi Firebase App Check belum aktif atau masih diproses Google (5-15 menit), menampilkan diagnosis lokal terverifikasi.",
                "Firebase App Check verification is not active or still propagating (5-15 min), showing Valry's verified local diagnosis.",
            )
            isQuotaError -> snapshot.language.pick(
                "Kuota gratis Cloud Gemini sedang penuh sementara, menampilkan diagnosis lokal terverifikasi.",
                "Free Cloud Gemini quota is temporarily full, showing Valry's verified local diagnosis.",
            )
            isOfflineError -> snapshot.language.pick(
                "Koneksi internet tidak tersedia, menampilkan diagnosis lokal offline.",
                "No internet connection, showing Valry's offline local diagnosis.",
            )
            else -> snapshot.language.pick(
                "Cloud Gemini belum merespons saat ini, menampilkan diagnosis lokal dari data terverifikasi.",
                "Cloud Gemini is unavailable right now, showing Valry's verified local diagnosis.",
            )
        }
    }

    companion object {
        val FREE_TIER_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash",
            "gemini-4-hydrogen",
            "gemini-2.5-flash-lite",
        )
        const val REFRESH_COOLDOWN_MS = 15_000L
    }
}
