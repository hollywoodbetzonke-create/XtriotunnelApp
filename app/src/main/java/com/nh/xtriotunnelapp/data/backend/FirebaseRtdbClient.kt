package com.nh.xtriotunnelapp.data.backend

import com.nh.xtriotunnelapp.BackendConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class RestResponse(
    val isSuccess: Boolean,
    val statusCode: Int,
    val body: String,
    val errorMessage: String? = null
)

/**
 * Lightweight Firebase RTDB REST client backed by java.net.HttpURLConnection.
 * Works with zero external Firebase SDKs and zero google-services.json.
 */
object FirebaseRtdbClient {

    suspend fun get(path: String): RestResponse = request("GET", path, null)

    suspend fun put(path: String, jsonBody: String): RestResponse = request("PUT", path, jsonBody)

    suspend fun post(path: String, jsonBody: String): RestResponse = request("POST", path, jsonBody)

    suspend fun patch(path: String, jsonBody: String): RestResponse = request("PATCH", path, jsonBody)

    suspend fun delete(path: String): RestResponse = request("DELETE", path, null)

    private suspend fun request(
        method: String,
        path: String,
        jsonBody: String?
    ): RestResponse = withContext(Dispatchers.IO) {
        if (BackendConfig.isPlaceholderUrl) {
            return@withContext RestResponse(
                isSuccess = false,
                statusCode = 0,
                body = "",
                errorMessage = "Configure BASE_URL in BackendConfig.kt to sync live with Firebase RTDB."
            )
        }

        var connection: HttpURLConnection? = null
        try {
            val url = URL(BackendConfig.buildUrl(path))
            val effectiveMethod = if (method == "PATCH") "POST" else method
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = effectiveMethod
                if (method == "PATCH") {
                    setRequestProperty("X-HTTP-Method-Override", "PATCH")
                }
                connectTimeout = BackendConfig.CONNECT_TIMEOUT_MS
                readTimeout = BackendConfig.READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                if (jsonBody != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
            }

            if (jsonBody != null) {
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                    writer.flush()
                }
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.let { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (code in 200..299) {
                RestResponse(isSuccess = true, statusCode = code, body = text)
            } else {
                RestResponse(
                    isSuccess = false,
                    statusCode = code,
                    body = text,
                    errorMessage = "HTTP $code: ${text.take(140).ifBlank { "Request rejected" }}"
                )
            }
        } catch (ex: Exception) {
            RestResponse(
                isSuccess = false,
                statusCode = -1,
                body = "",
                errorMessage = ex.localizedMessage ?: "Network request failed"
            )
        } finally {
            connection?.disconnect()
        }
    }
}
