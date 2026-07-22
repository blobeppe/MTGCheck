package com.example.mtgcheck

import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->

            val request: Request = chain.request()
                .newBuilder()
                .addHeader("User-Agent", "MTGCheck/1.0")
                .addHeader("Accept", "application/json")
                .build()

            chain.proceed(request)
        }
        .build()

    val api: ScryfallApi by lazy {

        Retrofit.Builder()
            .baseUrl("https://api.scryfall.com/")
            .client(client)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(ScryfallApi::class.java)
    }
}