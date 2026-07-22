package com.example.mtgcheck

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import coil.load

object CardUiHelper {

    fun displayCard(
        context: Context,
        card: CardResponse,
        topText: TextView,
        bottomText: TextView,
        secondTopText: TextView,
        secondBotText: TextView,
        firstImage: ImageView,
        secondImage: ImageView
    ) {

        val showArtwork =
            AppSettings.isPrintArtworkEnabled(context)

        val grayscale =
            AppSettings.isGrayscaleEnabled(context)
        firstImage.rotation = 0f
        secondImage.rotation = 0f

        if (!card.card_faces.isNullOrEmpty()) {

            val front = card.card_faces.getOrNull(0)
            val back = card.card_faces.getOrNull(1)

            when (card.layout) {

                "transform",
                "modal_dfc",
                "reversible_card" -> {
                    firstImage.load(front?.image_uris?.artCrop)
                    secondImage.load(back?.image_uris?.artCrop)
                }

                "flip" -> {
                    firstImage.load(card.image_uris?.artCrop)
                    secondImage.load(card.image_uris?.artCrop)
                    secondImage.rotation = 180f
                }

                else -> {
                    firstImage.load(card.image_uris?.artCrop)
                    secondImage.setImageDrawable(null)
                }
            }

            val stats1 = buildStats(
                front?.power,
                front?.toughness,
                front?.loyalty,
                front?.defense
            )

            val stats2 = buildStats(
                back?.power,
                back?.toughness,
                back?.loyalty,
                back?.defense
            )

            topText.text =
                "${front?.name ?: ""}    ${front?.mana_cost ?: ""}"

            bottomText.text = buildString {

                append(front?.type_line ?: "")

                if (!front?.oracle_text.isNullOrBlank()) {
                    append("\n\n")
                    append(front?.oracle_text)
                }

                if (stats1.isNotBlank()) {
                    append("\n\n")
                    append(stats1)
                }
            }

            secondTopText.text =
                "${back?.name ?: ""}    ${back?.mana_cost ?: ""}"

            secondBotText.text = buildString {

                append(back?.type_line ?: "")

                if (!back?.oracle_text.isNullOrBlank()) {
                    append("\n\n")
                    append(back?.oracle_text)
                }

                if (stats2.isNotBlank()) {
                    append("\n\n")
                    append(stats2)
                }
            }

        } else {

            firstImage.load(card.image_uris?.artCrop)

            secondImage.setImageDrawable(null)

            secondTopText.text = ""
            secondBotText.text = ""

            val stats = buildStats(
                card.power,
                card.toughness,
                card.loyalty,
                card.defense
            )

            topText.text =
                "${card.name}    ${card.mana_cost ?: ""}"

            bottomText.text = buildString {

                append(card.type_line ?: "")

                if (!card.oracle_text.isNullOrBlank()) {
                    append("\n\n")
                    append(card.oracle_text)
                }

                if (stats.isNotBlank()) {
                    append("\n\n")
                    append(stats)
                }
            }
        }
    }

    fun setupPrintButton(
        activity: androidx.appcompat.app.AppCompatActivity,
        card: CardResponse,
        printButton: Button,
        firstImage: ImageView,
        secondImage: ImageView,
        previewImage: ImageView
    ) {

        printButton.isEnabled = true

        printButton.setOnClickListener {

            AlertDialog.Builder(activity)
                .setTitle(card.name)
                .setMessage("Vuoi stampare questa carta?")
                .setPositiveButton("Sì") { _, _ ->

                    val artworkMap =
                        mutableMapOf<String, Bitmap>()

                    val firstBitmap =
                        (firstImage.drawable as? BitmapDrawable)
                            ?.bitmap

                    val secondBitmap =
                        (secondImage.drawable as? BitmapDrawable)
                            ?.bitmap

                    if (!card.card_faces.isNullOrEmpty()) {

                        card.card_faces.getOrNull(0)?.let { face ->
                            firstBitmap?.let {
                                artworkMap[face.name] = it
                            }
                        }

                        card.card_faces.getOrNull(1)?.let { face ->
                            secondBitmap?.let {
                                artworkMap[face.name] = it
                            }
                        }

                    } else {

                        firstBitmap?.let {
                            artworkMap[card.name] = it
                        }
                    }

                    val bitmap =
                        CardRenderer.createCardBitmap(
                            context = activity,
                            card = card,
                            showArtwork = true,
                            artworkMap = artworkMap
                        )

                    previewImage.setImageBitmap(bitmap)
                }
                .setNegativeButton("No", null)
                .show()
        }
    }
}