package com.example.mtgcheck

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import android.graphics.Color
import coil.imageLoader
import coil.load
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import android.widget.Toast
import kotlinx.coroutines.launch


object CardUiHelper {

    fun isBitmapValidImage(bitmap: Bitmap?): Boolean {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 10 || bitmap.height <= 10) {
            return false
        }
        return try {
            val width = bitmap.width
            val height = bitmap.height
            val sampleColor = bitmap.getPixel(width / 2, height / 2)
            var hasVariation = false

            val stepX = (width / 6).coerceAtLeast(1)
            val stepY = (height / 6).coerceAtLeast(1)

            for (x in stepX until width step stepX) {
                for (y in stepY until height step stepY) {
                    val pixel = bitmap.getPixel(x, y)
                    val alpha = (pixel shr 24) and 0xFF
                    if (alpha > 30 && pixel != sampleColor && pixel != Color.WHITE && pixel != 0) {
                        hasVariation = true
                        break
                    }
                }
                if (hasVariation) break
            }
            hasVariation
        } catch (_: Exception) {
            true
        }
    }

    private suspend fun downloadArtwork(
        context: Context,
        url: String
    ): Bitmap? {
        return try {
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .build()

            val result = context.imageLoader.execute(request)

            if (result is SuccessResult) {
                result.drawable.toBitmap(
                    config = Bitmap.Config.ARGB_8888
                )
            } else {
                android.util.Log.e("SCRYFALL_IMAGE", "Coil image execute failed for $url")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("SCRYFALL_IMAGE", "Error loading image from $url: ${e.message}", e)
            null
        }
    }

    fun extractBitmapFromImageView(imageView: ImageView?): Bitmap? {
        val drawable = imageView?.drawable ?: return null
        return try {
            val bmp = if (drawable is BitmapDrawable) {
                val b = drawable.bitmap
                if (b != null && !b.isRecycled && b.width > 0 && b.height > 0) {
                    b
                } else {
                    drawable.toBitmap(config = Bitmap.Config.ARGB_8888)
                }
            } else {
                drawable.toBitmap(config = Bitmap.Config.ARGB_8888)
            }
            if (isBitmapValidImage(bmp)) bmp else null
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun createArtworkMap(
        context: Context,
        card: CardResponse,
        firstImage: ImageView? = null,
        secondImage: ImageView? = null
    ): MutableMap<String, Bitmap> {

        val artworkMap = mutableMapOf<String, Bitmap>()

        val firstBitmap = extractBitmapFromImageView(firstImage)
        val secondBitmap = extractBitmapFromImageView(secondImage)

        if (!card.card_faces.isNullOrEmpty()) {
            val frontFace = card.card_faces.getOrNull(0)
            val backFace = card.card_faces.getOrNull(1)

            if (frontFace != null && firstBitmap != null) {
                artworkMap[frontFace.name] = firstBitmap
            }
            if (backFace != null) {
                val backBitmap = secondBitmap ?: firstBitmap
                if (backBitmap != null) {
                    artworkMap[backFace.name] = backBitmap
                }
            }
        } else {
            if (firstBitmap != null) {
                artworkMap[card.name] = firstBitmap
            }
        }

        if (!card.card_faces.isNullOrEmpty()) {
            for (face in card.card_faces) {
                if (!artworkMap.containsKey(face.name)) {
                    val imageUrl = face.image_uris?.artCrop
                        ?: face.image_uris?.normal
                        ?: if (card.layout == "flip") (card.image_uris?.artCrop ?: card.image_uris?.normal) else null

                    if (imageUrl != null) {
                        val bitmap = downloadArtwork(context, imageUrl)
                        if (bitmap != null && isBitmapValidImage(bitmap)) {
                            artworkMap[face.name] = bitmap
                        }
                    }
                }
            }
        } else {
            if (!artworkMap.containsKey(card.name)) {
                val imageUrl = card.image_uris?.artCrop ?: card.image_uris?.normal
                if (imageUrl != null) {
                    val bitmap = downloadArtwork(context, imageUrl)
                    if (bitmap != null && isBitmapValidImage(bitmap)) {
                        artworkMap[card.name] = bitmap
                    }
                }
            }
        }

        return artworkMap
    }


    suspend fun displayCard(
        context: Context,
        card: CardResponse,
        topText: TextView,
        bottomText: TextView,
        secondTopText: TextView,
        secondBotText: TextView,
        firstImage: ImageView,
        secondImage: ImageView,
        previewImage: ImageView? = null
    ) {
        val showArtwork = AppSettings.isPrintArtworkEnabled(context)
        firstImage.rotation = 0f
        secondImage.rotation = 0f

        topText.visibility = android.view.View.GONE
        bottomText.visibility = android.view.View.GONE
        secondTopText.visibility = android.view.View.GONE
        secondBotText.visibility = android.view.View.GONE
        firstImage.visibility = android.view.View.GONE
        secondImage.visibility = android.view.View.GONE

        previewImage?.visibility = android.view.View.VISIBLE

        if (!card.card_faces.isNullOrEmpty()) {
            val front = card.card_faces.getOrNull(0)
            val back = card.card_faces.getOrNull(1)

            when (card.layout) {
                "transform", "modal_dfc", "reversible_card" -> {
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
        } else {
            firstImage.load(card.image_uris?.artCrop)
            secondImage.setImageDrawable(null)
        }

        val artworkMap = if (showArtwork) {
            createArtworkMap(context, card, firstImage, secondImage)
        } else {
            mutableMapOf()
        }

        val bitmap = CardRenderer.createCardBitmap(
            context = context,
            card = card,
            showArtwork = showArtwork,
            artworkMap = artworkMap
        )

        previewImage?.setImageBitmap(bitmap)
    }


    fun setupPrintButton(
        activity: androidx.appcompat.app.AppCompatActivity,
        card: CardResponse,
        printButton: Button,
        previewImage: ImageView,
        firstImage: ImageView? = null,
        secondImage: ImageView? = null
    ) {

        printButton.isEnabled = true

        printButton.setOnClickListener {

            AlertDialog.Builder(activity)
                .setTitle(card.name)
                .setMessage("Vuoi stampare questa carta?")
                .setPositiveButton("Sì") { _, _ ->

                    activity.lifecycleScope.launch {

                        try {

                            val showArtwork =
                                AppSettings.isPrintArtworkEnabled(activity)

                            val artworkMap =
                                if (showArtwork) {
                                    createArtworkMap(activity, card, firstImage, secondImage)
                                } else {
                                    mutableMapOf()
                                }

                            val bitmap = CardRenderer.createCardBitmap(
                                context = activity,
                                card = card,
                                showArtwork = showArtwork,
                                artworkMap = artworkMap
                            )

                            previewImage.setImageBitmap(bitmap)

                            PrintManager.printBitmap(
                                activity,
                                bitmap
                            )

                        } catch (e: Exception) {

                            Toast.makeText(
                                activity,
                                "Errore: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                .setNegativeButton("No", null)
                .show()
        }
    }

}