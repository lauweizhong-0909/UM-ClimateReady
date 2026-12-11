package com.um.climateready.feature.quiz

import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AiQuestionClient(
    private val apiKey: String
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .build()

//    fun postForm(url : String) {
//        val formBody = FormBody.Builder()
//            .add("username", "user123")
//            .add("role", "admin")
//            .build()
//
//        val request = Request.Builder()
//            .url(url)
//            .post(formBody)
//            .addHeader("x-goog-api-key", apiKey)
//            .addHeader("Content-Type", "application/json")
//            .build()
//
//        client.newCall(request).execute().use { response ->
//            if (response.isSuccessful) {
//                println(response.body?.string())
//            }
//        }
//    }

    fun generateQuestion(
        scenario: String,
        model: String = "gemini-2.5-flash"
    ): String? {
        if (apiKey.isBlank()) return null

        val prompt = """
    Generate ONE climate preparedness multiple-choice
    question based on this scenario:

    $scenario

    Return ONLY a JSON object with these fields:

    {
        "status": "ok",
        "category": "HEAVY_RAIN",
        "scenario": "Scenario narrative and question",
        "options": {
            "A": "Option A",
            "B": "Option B",
            "C": "Option C",
            "D": "Option D"
        },
        "correctOptionId": "B",
        "explanation": "Explanation of the correct answer",
        "relatedLearningUnitId": "RAIN_01"
    }

    Requirements:
    - Choose the category based on the scenario.
    - HEAVY_RAIN: RAIN_01 to RAIN_04.
    - EXTREME_HEAT: HEAT_01 to HEAT_04.
    - HAZE_AIR_QUALITY: HAZE_01 to HAZE_04.
    - Scenario narrative must contain 50-80 words.
    - Provide exactly four distinct options.
    - Only one answer can be correct.
    - Explanation must be non-empty.
    - Learning unit must match the category.
    - No markdown formatting.
    - Return valid JSON only.
""".trimIndent()

        return try {
            val payload = JSONObject()
                .put("contents", org.json.JSONArray().put(
                    JSONObject().put(
                        "parts",
                        org.json.JSONArray().put(
                            JSONObject().put("text", prompt)
                        )
                    )
                ))

            val body = payload.toString().toRequestBody(
                "application/json".toMediaType()
            )

            val request = Request.Builder()
                .url(
                    "https://generativelanguage.googleapis.com/" +
                            "v1beta/models/$model:generateContent"
                )
                .header("x-goog-api-key", apiKey)
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null

                val responseJson = JSONObject(
                    response.body?.string() ?: return null
                )

                val text = responseJson
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()

                if (AiJsonValidator.validate(text)) {
                    text
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}
