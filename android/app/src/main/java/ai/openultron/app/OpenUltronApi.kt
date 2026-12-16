package ai.openultron.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class OpenUltronApi(private val baseUrl: String) {
    private val client = OkHttpClient()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun chat(history: List<Pair<String, String>>, useMemory: Boolean): String =
        withContext(Dispatchers.IO) {
            val messages = JSONArray()
            history.forEach { (role, content) ->
                messages.put(JSONObject().put("role", role).put("content", content))
            }
            val payload = JSONObject()
                .put("messages", messages)
                .put("use_memory", useMemory)
                .put("temperature", 0.3)
            post("/v1/chat", payload).getString("content")
        }

    suspend fun plan(task: String, context: String? = null): String =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().put("task", task)
            if (!context.isNullOrBlank()) payload.put("project_context", context)
            post("/v1/agent/plan", payload).getString("plan")
        }

    suspend fun health(): Boolean = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url("/health")).get().build()
        client.newCall(request).execute().use { it.isSuccessful }
    }

    private fun post(path: String, payload: JSONObject): JSONObject {
        val request = Request.Builder()
            .url(url(path))
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(body).optString("detail") }.getOrNull()
                error(detail?.takeIf { it.isNotBlank() } ?: "Backend error: HTTP ${response.code}")
            }
            return JSONObject(body)
        }
    }

    private fun url(path: String): String = baseUrl.trimEnd('/') + path
}
