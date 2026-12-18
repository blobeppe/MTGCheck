package com.example.mtgcheck

import retrofit2.http.GET
import retrofit2.http.Query

interface ScryfallApi {

    @GET("cards/named")
    suspend fun getCard(
        @Query("exact") name: String
    ): CardResponse

    @GET("cards/autocomplete")
    suspend fun autocomplete(
        @Query("q") query: String
    ): AutocompleteResponse


    @GET("cards/random")
    suspend fun getRandomCard(
        @Query("q") query: String
    ): CardResponse

    @GET("cards/search")
    suspend fun searchCards(
        @Query("q") query: String,
        @Query("order") order: String = "name"
    ): SearchResponse

}
