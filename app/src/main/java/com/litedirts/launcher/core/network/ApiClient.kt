package com.litedirts.launcher.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

object ApiClient {
    private const val USER_AGENT = "LitedirtLauncher/1.0.4 (@litedirts; Android)"

    suspend fun fetchJson(
        urlStr: String,
        headers: Map<String, String> = emptyMap(),
        maxRetries: Int = 2
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        withRetry(maxRetries) {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            try {
                if (conn.responseCode !in 200..299) {
                    val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                    throw Exception("HTTP ${conn.responseCode} on $urlStr: $errBody")
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(text)
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun fetchJsonArray(urlStr: String, maxRetries: Int = 2): Result<JSONArray> = withContext(Dispatchers.IO) {
        withRetry(maxRetries) {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw Exception("HTTP ${conn.responseCode} on $urlStr")
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                JSONArray(text)
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun fetchText(urlStr: String, maxRetries: Int = 2): Result<String> = withContext(Dispatchers.IO) {
        withRetry(maxRetries) {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw Exception("HTTP ${conn.responseCode} on $urlStr")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun postForm(urlStr: String, params: Map<String, String>): Result<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val body = params.map { (k, v) ->
                    "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
                }.joinToString("&")
                OutputStreamWriter(conn.outputStream).use { it.write(body) }

                val responseCode = conn.responseCode
                val text = (if (responseCode in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: "{}"
                Result.success(JSONObject(text))
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postJson(
        urlStr: String,
        payload: JSONObject,
        headers: Map<String, String> = emptyMap()
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            try {
                OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
                val responseCode = conn.responseCode
                val text = (if (responseCode in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: "{}"

                if (responseCode !in 200..299) {
                    return@withContext Result.failure(Exception("HTTP $responseCode from $urlStr: $text"))
                }
                Result.success(JSONObject(text))
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Downloads [urlStr] to [targetFile] using a `.part` staging file, supporting automatic retries,
     * HTTP Range byte-resume, SHA-1 integrity verification, pause hooks, and coroutine cancellation.
     */
    suspend fun downloadFile(
        urlStr: String,
        targetFile: File,
        expectedSha1: String? = null,
        expectedSize: Long? = null,
        maxRetries: Int = 3,
        allowResume: Boolean = true,
        isPaused: () -> Boolean = { false },
        onProgress: (Long, Long) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        targetFile.parentFile?.mkdirs()
        val partFile = File(targetFile.parentFile, "${targetFile.name}.part")

        withRetry(maxRetries) {
            if (expectedSize != null && expectedSize > 0L && partFile.exists() && partFile.length() > expectedSize) {
                partFile.delete()
            }
            val existingBytes = if (allowResume && partFile.exists()) partFile.length() else 0L
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                if (existingBytes > 0L) {
                    setRequestProperty("Range", "bytes=$existingBytes-")
                }
            }

            try {
                val code = conn.responseCode
                if (code == 416 && partFile.exists()) {
                    partFile.delete()
                    throw Exception("Range not satisfiable; resetting partial file")
                }
                if (code !in 200..299) {
                    throw Exception("HTTP $code downloading $urlStr")
                }

                val isResumed = (code == HttpURLConnection.HTTP_PARTIAL && existingBytes > 0L)
                val baseOffset = if (isResumed) existingBytes else 0L
                val remainingLength = conn.contentLengthLong
                val totalBytes = if (remainingLength > 0L) baseOffset + remainingLength else -1L
                var downloaded = baseOffset

                conn.inputStream.use { input ->
                    FileOutputStream(partFile, isResumed).use { output ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            while (isPaused()) {
                                delay(250)
                                currentCoroutineContext().ensureActive()
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress(downloaded, totalBytes)
                        }
                    }
                }

                if (expectedSize != null && expectedSize > 0L && partFile.length() != expectedSize) {
                    val actualSize = partFile.length()
                    partFile.delete()
                    throw Exception("Size verification failed for ${targetFile.name}: expected $expectedSize bytes, got $actualSize bytes")
                }

                if (!expectedSha1.isNullOrBlank()) {
                    val hash = computeSha1(partFile)
                    if (!hash.equals(expectedSha1, ignoreCase = true)) {
                        partFile.delete()
                        throw Exception("Checksum verification failed for ${targetFile.name}")
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                targetFile
            } finally {
                conn.disconnect()
            }
        }
    }

    private suspend inline fun <T> withRetry(
        maxRetries: Int,
        crossinline block: suspend () -> T
    ): Result<T> {
        var lastError: Throwable? = null
        val attempts = maxRetries.coerceAtLeast(1)
        for (attempt in 0 until attempts) {
            currentCoroutineContext().ensureActive()
            try {
                return Result.success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                lastError = t
                if (attempt < attempts - 1) {
                    delay(450L * (attempt + 1))
                }
            }
        }
        return Result.failure(lastError ?: Exception("Network operation failed"))
    }

    fun computeSha1(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun computeSha1(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-1")
        return digest.digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
