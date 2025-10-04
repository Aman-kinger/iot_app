package com.example.iotapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody


class BlynkRepository(private val baseUrl: String, private val apiKey: String) {
    private val client = OkHttpClient()
    private val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()


    private suspend fun postJsonSuspend(url: String, json: String): Boolean = withContext(Dispatchers.IO) {
        val body = RequestBody.create(mediaType, json)
        val req = Request.Builder().url(url).post(body).addHeader("x-api-key", apiKey).build()
        try {
            client.newCall(req).execute().use { resp ->
                return@withContext resp.isSuccessful
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext false
        }
    }


    suspend fun setPin(deviceId: String, pin: Int, value: String): Boolean {
        val payload = "{\"deviceId\":\"$deviceId\",\"pin\":$pin,\"value\":\"$value\"}"
        return postJsonSuspend("$baseUrl/setPin", payload)
    }


    suspend fun blink(deviceId: String, pin: Int, intervalMs: Long, durationMs: Long): Boolean {
        val payload = "{\"deviceId\":\"$deviceId\",\"pin\":$pin,\"intervalMs\":$intervalMs,\"durationMs\":$durationMs}"
        return postJsonSuspend("$baseUrl/blink", payload)
    }


    suspend fun setTimer(deviceId: String, pin: Int, action: String, whenEpochMs: Long): Boolean {
        val payload = "{\"deviceId\":\"$deviceId\",\"pin\":$pin,\"action\":\"$action\",\"whenEpochMs\":$whenEpochMs}"
        return postJsonSuspend("$baseUrl/setTimer", payload)
    }
}