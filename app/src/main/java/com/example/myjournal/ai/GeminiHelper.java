package com.example.myjournal.ai;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiHelper {

    private static final String TAG = "GeminiHelper";
    private static final String GEMINI_API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent";

    private final String apiKey;
    private final OkHttpClient httpClient;
    private final ExecutorService executor;
    private final Handler mainHandler;

    public interface GeminiCallback {
        void onSuccess(String suggestedMood, String insight);
        void onError(String errorMessage);
    }

    public GeminiHelper(String apiKey) {
        this.apiKey = apiKey;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void analyzeMood(String journalContent, GeminiCallback callback) {
        if (journalContent == null || journalContent.trim().isEmpty()) {
            callback.onError("Teks jurnal masih kosong. Tulis jurnal terlebih dahulu.");
            return;
        }

        String prompt = "You are a mood analysis assistant for a journal app. " +
                "Analyze the following journal entry and:\n" +
                "1. Suggest the most fitting mood from this list ONLY: happy, sad, neutral, excited, calm, anxious, grateful\n" +
                "2. Write a short, warm, empathetic reflection (2-3 sentences) in Bahasa Indonesia\n\n" +
                "Respond in this EXACT JSON format (no markdown, no code block):\n" +
                "{\"mood\": \"<mood>\", \"insight\": \"<your 2-3 sentence reflection in Bahasa Indonesia>\"}\n\n" +
                "Journal entry:\n" + journalContent;


        executor.execute(() -> {
            int maxRetries = 2;
            int delayMs = 3000;
            for (int attempt = 0; attempt <= maxRetries; attempt++) {
                try {
                    if (attempt > 0) Thread.sleep(delayMs * attempt);
                    String responseStr = sendRequest(buildRequestBody(prompt).toString());
                    parseAndReturn(responseStr, callback);
                    return;
                } catch (IOException e) {
                    if (e.getMessage() != null && e.getMessage().contains("429") && attempt < maxRetries) {
                        Log.w(TAG, "Rate limited, retrying...");
                    } else {
                        Log.e(TAG, "Error calling Gemini API", e);
                        mainHandler.post(() -> callback.onError(getFriendlyErrorMessage(e.getMessage())));
                        return;
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error calling Gemini API", e);
                    mainHandler.post(() -> callback.onError(getFriendlyErrorMessage(e.getMessage())));
                    return;
                }
            }
        });
    }

    private JSONObject buildRequestBody(String prompt) throws Exception {
        JSONObject textPart = new JSONObject();
        textPart.put("text", prompt);
        JSONArray parts = new JSONArray();
        parts.put(textPart);
        JSONObject content = new JSONObject();
        content.put("parts", parts);
        JSONArray contents = new JSONArray();
        contents.put(content);
        JSONObject body = new JSONObject();
        body.put("contents", contents);
        JSONObject generationConfig = new JSONObject();
        generationConfig.put("temperature", 0.7);
        generationConfig.put("maxOutputTokens", 1024);
        body.put("generationConfig", generationConfig);
        return body;
    }

    private String sendRequest(String bodyJson) throws IOException {
        RequestBody requestBody = RequestBody.create(bodyJson, MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url(GEMINI_API_URL)
                .post(requestBody)
                .addHeader("Content-Type", "application/json")
                .addHeader("X-goog-api-key", apiKey)
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code() + ": " + response.message());
            }
            return response.body() != null ? response.body().string() : "";
        }
    }

    private void parseAndReturn(String responseStr, GeminiCallback callback) {
        try {
            JSONObject response = new JSONObject(responseStr);
            JSONArray candidates = response.getJSONArray("candidates");
            String text = candidates.getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text").trim();

            if (text.startsWith("```")) {
                text = text.replaceAll("```[a-z]*\\n?", "").replaceAll("```", "").trim();
            }

            JSONObject result = new JSONObject(text);
            String mood = result.getString("mood").toLowerCase().trim();
            String insight = result.getString("insight");
            if (!isValidMood(mood)) mood = "neutral";

            final String finalMood = mood;
            final String finalInsight = insight;
            mainHandler.post(() -> callback.onSuccess(finalMood, finalInsight));

        } catch (Exception e) {
            Log.e(TAG, "Error parsing Gemini response: " + responseStr, e);
            mainHandler.post(() -> callback.onError("Gagal membaca respons AI. Coba lagi nanti."));
        }
    }

    private String getFriendlyErrorMessage(String rawMessage) {
        if (rawMessage == null) return "Maaf, terjadi kesalahan. Coba lagi ya.";

        if (rawMessage.contains("429")) {
            return "Maaf, kuota analisis hari ini sudah habis. Coba lagi besok ya.";
        }
        if (rawMessage.contains("401") || rawMessage.contains("403")) {
            return "Maaf, akses ke layanan AI sedang bermasalah. Hubungi pengembang.";
        }
        if (rawMessage.contains("404")) {
            return "Maaf, layanan AI sedang tidak tersedia. Coba lagi nanti.";
        }
        if (rawMessage.contains("500") || rawMessage.contains("502") || rawMessage.contains("503")) {
            return "Maaf, server AI sedang sibuk. Coba lagi beberapa saat ya.";
        }
        return "Maaf, gagal menganalisis mood. Periksa koneksi internet dan coba lagi.";
    }

    private boolean isValidMood(String mood) {
        String[] validMoods = {"happy", "sad", "neutral", "excited", "calm", "anxious", "grateful"};
        for (String valid : validMoods) {
            if (valid.equals(mood)) return true;
        }
        return false;
    }
}
