package com.example.mtgcheck

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import coil.imageLoader
import coil.load
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.launch

/**
 * Helper per l'interfaccia utente che gestisce la visualizzazione delle carte,
 * l'estrazione sicura delle immagini dagli ImageView, il caching di Coil e la preparazione alla stampa.
 */
object CardUiHelper {

    /**
     * Verifica che una Bitmap sia valida e non sia un'immagine completamente bianca, vuota o corrotta.
     */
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

            // Campiona pixel attraverso l'immagine per verificare la presenza di variazioni di colore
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

    /**
     * Scarica o recupera dalla cache di Coil l'artwork di una carta tramite URL.
     */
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
                result.drawable.toBitmap(config = Bitmap.Config.ARGB_8888)
            } else {
                Log.e("SCRYFALL_IMAGE", "Download immagine Coil fallito per $url")
                null
            }
        } catch (e: Exception) {
            Log.e("SCRYFALL_IMAGE", "Errore nel caricamento dell'immagine $url: ${e.message}", e)
            null
        }
    }

    /**
     * Estrae la Bitmap direttamente da un ImageView sullo schermo, gestendo sia BitmapDrawable che CrossfadeDrawable.
     */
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

    /**
     * Crea la mappa delle immagini per ciascuna faccia della carta, tentando prima l'estrazione
     * dagli ImageView a schermo e ricorrendo poi al recupero da Coil.
     */
    private suspend fun createArtworkMap(
        context: Context,
        card: CardResponse,
        firstImage: ImageView? = null,
        secondImage: ImageView? = null
    ): MutableMap<String, Bitmap> {

        val artworkMap = mutableMapOf<String, Bitmap>()

        // 1. Estrazione diretta dagli ImageView sullo schermo (senza richieste di rete aggiuntive)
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

        // 2. Se una o più facce mancano nella mappa, recupera tramite Coil (che controlla prima la memoria cache)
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

    /**
     * Prepara e mostra la carta renderizzando l'anteprima bitmap direttamente in `previewImage`
     * e nascondendo le viste di testo e immagini grezze.
     */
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

        // Nasconde le viste grezze di testo per mostrare unicamente la preview della carta
        topText.visibility = View.GONE
        bottomText.visibility = View.GONE
        secondTopText.visibility = View.GONE
        secondBotText.visibility = View.GONE
        firstImage.visibility = View.GONE
        secondImage.visibility = View.GONE

        previewImage?.visibility = View.VISIBLE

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

    /**
     * Configura il pulsante di stampa della carta associandovi la finestra di dialogo e l'invio a PrintManager.
     */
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
                            val showArtwork = AppSettings.isPrintArtworkEnabled(activity)

                            val artworkMap = if (showArtwork) {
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
                .setNeutralButton("Salva / Condividi") { _, _ ->
                    activity.lifecycleScope.launch {
                        val showArtwork = AppSettings.isPrintArtworkEnabled(activity)
                        val artworkMap = if (showArtwork) {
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
                        AlertDialog.Builder(activity)
                            .setTitle(card.name)
                            .setPositiveButton("Salva in Galleria") { _, _ ->
                                saveBitmapToGallery(activity, bitmap, card.name)
                            }
                            .setNegativeButton("Condividi") { _, _ ->
                                shareBitmap(activity, bitmap, card.name)
                            }
                            .show()
                    }
                }
                .setNegativeButton("No", null)
                .show()
        }
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        return try {
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "${fileName}_${System.currentTimeMillis()}.png")
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MTGCheck")
                }
            }
            val uri = context.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                Toast.makeText(context, "Immagine salvata in Galleria!", Toast.LENGTH_SHORT).show()
                true
            } else false
        } catch (e: Exception) {
            Toast.makeText(context, "Errore salvataggio: ${e.message}", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String) {
        try {
            val imagesFolder = java.io.File(context.cacheDir, "images")
            imagesFolder.mkdirs()
            val file = java.io.File(imagesFolder, "${fileName}_shared.png")
            java.io.FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(android.content.Intent.createChooser(intent, "Condividi Carta"))
        } catch (e: Exception) {
            Toast.makeText(context, "Errore condivisione: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
