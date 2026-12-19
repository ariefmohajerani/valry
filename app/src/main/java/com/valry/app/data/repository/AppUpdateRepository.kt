package com.valry.app.data.repository

import android.content.Context
import com.valry.app.BuildConfig
import com.valry.app.domain.update.AppReleaseInfo
import com.valry.app.domain.update.AppVersionHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String = "",
    val digest: String? = null,
)

internal object GitHubReleaseParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseReleaseJson(
        rawJson: String,
        requireApkAsset: Boolean = true,
    ): AppReleaseInfo {
        val dto = json.decodeFromString(GitHubReleaseDto.serializer(), rawJson)
        val tagName = dto.tagName.trim()
        require(tagName.isNotEmpty()) { "Tag rilis GitHub tidak ditemukan." }

        val apkAsset = dto.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) ||
                asset.contentType.equals("application/vnd.android.package-archive", ignoreCase = true)
        }
        if (requireApkAsset && apkAsset == null) {
            throw IllegalStateException("Berkas APK belum tersedia pada rilis $tagName.")
        }

        val downloadUrl = apkAsset?.browserDownloadUrl?.trim().orEmpty()
        if (requireApkAsset) {
            require(downloadUrl.startsWith("https://")) {
                "Tautan unduhan APK tidak valid untuk rilis $tagName."
            }
        }

        val sha256Hex = apkAsset?.digest
            ?.trim()
            ?.removePrefix("sha256:")
            ?.lowercase()
            ?.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' } }

        val cleanNotes = AppVersionHelper.cleanReleaseNotes(dto.body)

        return AppReleaseInfo(
            tagName = tagName,
            versionName = AppVersionHelper.normalizeVersion(tagName).ifEmpty { tagName },
            title = dto.name.trim().ifEmpty { "Valry $tagName" },
            releaseNotes = cleanNotes,
            apkFileName = apkAsset?.name?.trim().orEmpty().ifEmpty {
                if (requireApkAsset) "valry-$tagName.apk" else ""
            },
            apkDownloadUrl = downloadUrl,
            apkSizeBytes = apkAsset?.size ?: 0L,
            sha256Hex = sha256Hex,
            htmlUrl = dto.htmlUrl.trim().ifEmpty { "https://github.com/ariefmohajerani/valry/releases/tag/$tagName" },
        )
    }
}

@Singleton
class AppUpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { mkdirs() }

    fun purgeStaleCachedApks(currentVersionName: String) {
        val dir = File(context.cacheDir, "updates")
        if (!dir.exists()) return
        dir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".part")) {
                file.delete()
                return@forEach
            }
            if (file.name.endsWith(".apk", ignoreCase = true)) {
                val versionHint = file.nameWithoutExtension
                    .removePrefix("valry-")
                    .removePrefix("v")
                if (!AppVersionHelper.isRemoteNewer(currentVersionName, versionHint)) {
                    file.delete()
                }
            }
        }
    }

    fun getCachedVerifiedApk(release: AppReleaseInfo): File? {
        val target = targetFileFor(release)
        if (!target.exists() || target.length() <= 0L) return null
        if (release.apkSizeBytes > 0L && target.length() != release.apkSizeBytes) {
            target.delete()
            return null
        }
        val expectedSha = release.sha256Hex
        if (expectedSha != null) {
            val actualSha = computeSha256Hex(target)
            if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                target.delete()
                return null
            }
        }
        return target
    }

    suspend fun fetchLatestRelease(
        requireApkAsset: Boolean = BuildConfig.ENABLE_SELF_UPDATE,
    ): AppReleaseInfo = withContext(Dispatchers.IO) {
        val conn = openConnection(
            urlString = LATEST_RELEASE_API_URL,
            acceptHeader = "application/vnd.github+json",
            followRedirects = true,
        )
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IOException(mapHttpErrorMessage(code, conn.getHeaderField("X-RateLimit-Remaining")))
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            GitHubReleaseParser.parseReleaseJson(body, requireApkAsset = requireApkAsset)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadReleaseApk(
        release: AppReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        getCachedVerifiedApk(release)?.let { cached ->
            val resolvedSize = if (release.apkSizeBytes > 0L) release.apkSizeBytes else cached.length()
            onProgress(resolvedSize, resolvedSize)
            return@withContext cached
        }

        val dir = updatesDir
        dir.listFiles()?.forEach { existing ->
            existing.delete()
        }

        val targetFile = targetFileFor(release)
        val partFile = File(dir, "${targetFile.name}.part")
        var currentUrl = release.apkDownloadUrl
        var redirects = 0
        var connection: HttpURLConnection? = null

        try {
            while (true) {
                coroutineContext.ensureActive()
                val conn = openConnection(
                    urlString = currentUrl,
                    acceptHeader = "*/*",
                    followRedirects = false,
                )
                val code = conn.responseCode
                if (code in setOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
                        throw IOException("Gagal mengikuti tautan unduhan APK dari GitHub.")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    conn.disconnect()
                    throw IOException(mapHttpErrorMessage(code, conn.getHeaderField("X-RateLimit-Remaining")))
                }
                connection = conn
                break
            }

            val activeConnection = checkNotNull(connection)
            val totalBytes = release.apkSizeBytes.takeIf { it > 0L }
                ?: activeConnection.contentLengthLong.takeIf { it > 0L }
                ?: -1L

            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            var downloadedBytes = 0L
            var lastReportedBytes = 0L

            onProgress(0L, totalBytes)

            activeConnection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloadedBytes += read
                        if (downloadedBytes - lastReportedBytes >= PROGRESS_STEP_BYTES) {
                            lastReportedBytes = downloadedBytes
                            onProgress(downloadedBytes, totalBytes)
                        }
                    }
                    output.fd.sync()
                }
            }

            onProgress(downloadedBytes, if (totalBytes > 0L) totalBytes else downloadedBytes)

            if (downloadedBytes <= 0L) {
                throw IOException("Berkas APK yang diunduh kosong.")
            }
            if (release.apkSizeBytes > 0L && downloadedBytes != release.apkSizeBytes) {
                throw IOException("Ukuran berkas APK tidak lengkap ($downloadedBytes/${release.apkSizeBytes} byte).")
            }

            val expectedSha = release.sha256Hex
            if (expectedSha != null) {
                val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                    throw IOException("Verifikasi checksum SHA-256 berkas APK gagal.")
                }
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            targetFile
        } catch (t: Throwable) {
            partFile.delete()
            throw t
        } finally {
            connection?.disconnect()
        }
    }

    private fun targetFileFor(release: AppReleaseInfo): File {
        val safeName = release.apkFileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "valry-${release.tagName}.apk" }
        return File(updatesDir, safeName)
    }

    private fun openConnection(
        urlString: String,
        acceptHeader: String,
        followRedirects: Boolean,
    ): HttpURLConnection {
        return (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = followRedirects
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", acceptHeader)
            setRequestProperty("User-Agent", "Valry-Android/${BuildConfig.VERSION_NAME}")
        }
    }

    private fun computeSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun mapHttpErrorMessage(code: Int, rateRemaining: String?): String {
        return when {
            code == 403 && rateRemaining == "0" -> "Batas permintaan GitHub tercapai. Coba lagi nanti atau unduh lewat browser."
            code == 404 -> "Rilis terbaru belum ditemukan di GitHub."
            code >= 500 -> "Server GitHub sedang bermasalah (HTTP $code)."
            else -> "Gagal terhubung ke GitHub (HTTP $code)."
        }
    }

    companion object {
        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/ariefmohajerani/valry/releases/latest"
        const val RELEASES_PAGE_URL =
            "https://github.com/ariefmohajerani/valry/releases"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val MAX_REDIRECTS = 6
        private const val PROGRESS_STEP_BYTES = 32 * 1024L
    }
}
