package com.example.mtgcheck

import android.graphics.Bitmap
import com.google.gson.annotations.SerializedName

data class ImageUris(

    val normal: String?,

    @SerializedName("art_crop")
    val artCrop: String?,



    @SerializedName("border_crop")
    val borderCrop: String?
)

data class CustomCardFace(
    val name: String,
    val manaCost: String,
    val typeLine: String,
    val oracleText: String,
    val power: String?,
    val toughness: String?,
    val artwork: Bitmap?
)
data class CardFace(
    val name: String,
    val mana_cost: String?,
    val type_line: String?,
    val oracle_text: String?,
    val image_uris: ImageUris?,
    val power: String?,
    val toughness: String?,
    val loyalty: String?,
    val defense: String?,

)
data class CardResponse(
    val name: String,
    val mana_cost: String?,
    val type_line: String?,
    val oracle_text: String?,
    val image_uris: ImageUris?,
    val power: String?,
    val toughness: String?,
    val loyalty: String?,
    val defense: String?,
    val card_faces: List<CardFace>?,
    val layout: String?,
    val keywords: List<String>?
)

data class AutocompleteResponse(
    val data: List<String>
)
data class SearchResponse(
    val data: List<CardResponse>
)