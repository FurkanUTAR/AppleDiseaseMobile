package com.agricolae.applediseasemobile

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

// Sunucudan dönecek JSON cevabının modeli
data class AnalizSonucu(
    val durum: String,
    val hastalik_adi: String,
    val dogruluk_orani: String
)

interface ApiService {
    @Multipart
    @POST("analiz") // Bizim endpoints'imiz
    suspend fun resmiYukle(
        @Part file: MultipartBody.Part
    ): Response<AnalizSonucu>

    companion object {
        // !!! BURAYA RENDER'IN SANA VERDİĞİ ADRESİ YAZIYORSUN !!!
        private const val BASE_URL = "https://apple-disease-api.onrender.com/"

        fun create(): ApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)
        }
    }
}