package com.example.mtgcheck

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import android.util.Log
import androidx.core.content.res.ResourcesCompat

/**
 * Oggetto responsabile del rendering grafico delle carte Magic in formato Bitmap.
 * Gestisce il calcolo del layout, la conversione dei simboli mana con font dedicato,
 * la formattazione della linea del tipo e gli algoritmi di dithering per la stampa termica.
 */
object CardRenderer {

    /**
     * Genera la Bitmap completa di una carta (singola o a più facce) pronta per l'anteprima e la stampa.
     */
    fun createCardBitmap(
        context: Context,
        card: CardResponse,
        showArtwork: Boolean = true,
        artworkMap: Map<String, Bitmap>? = emptyMap()
    ): Bitmap {
        val faces = getPrintableFaces(card)

        val baseWidth = 384
        val scaleFactor = 3f   // Fattore di scala per la nitidezza dell'anteprima (384 * 3 = 1152px)

        val width = (baseWidth * scaleFactor).toInt()
        val scale = scaleFactor
        val manaTypeface = ResourcesCompat.getFont(context, R.font.mana)

        // Calcola l'altezza totale richiesta per tutte le facce della carta
        val totalHeight = faces.sumOf {
            calculateFaceHeight(it, width, scale, showArtwork, context)
        } + ((faces.size - 1) * (20 * scale).toInt())

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Sfondo bianco per la carta
        canvas.drawColor(Color.WHITE)

        var currentY = 0

        // Disegna ciascuna faccia della carta
        faces.forEachIndexed { index, face ->
            val artBitmap = if (showArtwork) {
                artworkMap?.get(face.name)
                    ?: artworkMap?.get(card.name)
                    ?: artworkMap?.values?.firstOrNull()
            } else null

            currentY = drawFace(
                context,
                canvas,
                face,
                artBitmap,
                currentY,
                width,
                scale,
                manaTypeface,
                showArtwork
            )

            // Linea divisoria tra le facce per carte trasformabili o bifacciali
            if (index < faces.lastIndex) {
                canvas.drawLine(
                    0f,
                    currentY.toFloat(),
                    width.toFloat(),
                    currentY.toFloat(),
                    Paint().apply {
                        color = Color.BLACK
                        strokeWidth = 2f * scale
                    }
                )
                currentY += (20 * scale).toInt()
            }
        }

        // Se abilitata nelle impostazioni, converte l'intera carta in scala di grigi
        if (AppSettings.isGrayscaleEnabled(context)) {
            return toGrayscale(bitmap)
        }

        return bitmap
    }

    /**
     * Genera una Bitmap contenente unicamente l'artwork ridimensionata nelle proporzioni di una carta Magic (63mm x 88mm).
     */
    fun createArtworkOnlyBitmap(
        context: Context,
        artwork: Bitmap
    ): Bitmap {
        val targetWidth = 384
        val targetHeight = 536 // Proporzioni carta Magic (63mm x 88mm)

        val softwareSource = ensureSoftwareBitmap(artwork)

        val innerWidth = targetWidth - 16
        val innerHeight = targetHeight - 16

        // Applica lo stile di dithering selezionato nelle opzioni
        val bitmapStyle = AppSettings.getBitmapStyle(context)
        val ditheredArt = applyBitmapStyleToArtwork(
            source = softwareSource,
            style = bitmapStyle,
            targetWidth = innerWidth,
            targetHeight = innerHeight
        )

        val cardBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(cardBitmap)
        canvas.drawColor(Color.WHITE)

        // Disegna l'artwork ditherata riempiendo la cornice
        val artRect = Rect(8, 8, targetWidth - 8, targetHeight - 8)
        canvas.drawBitmap(ditheredArt, null, artRect, null)

        // Bordo esterno nero sottile
        val borderPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRect(Rect(4, 4, targetWidth - 4, targetHeight - 4), borderPaint)

        if (AppSettings.isGrayscaleEnabled(context)) {
            return toGrayscale(cardBitmap)
        }

        return cardBitmap
    }
}

/**
 * Calcola l'altezza dinamica in pixel necessaria per renderizzare una faccia della carta.
 */
private fun calculateFaceHeight(
    face: CardFace,
    width: Int,
    scale: Float,
    showArtwork: Boolean,
    context: Context
): Int {

    val margin = (4 * scale).toInt()

    val typePaint = TextPaint().apply {
        textSize = 22f * scale
        isAntiAlias = true
        isFakeBoldText = true
    }

    val rulesPaint = TextPaint().apply {
        textSize = 18f * scale
        isAntiAlias = true
        isFakeBoldText = true
    }

    val artHeight = (300 * scale).toInt()

    val typeText = formatTypeLine(face.type_line)

    val typeLayout = StaticLayout.Builder
        .obtain(typeText, 0, typeText.length, typePaint, width - margin * 2)
        .build()

    val spannable = createManaSpannable(context, face.oracle_text ?: "")

    val oracleLayout = StaticLayout.Builder
        .obtain(spannable, 0, spannable.length, rulesPaint, width - margin * 2)
        .build()

    var height = 0

    height += (40 * scale).toInt() // Nome
    height += (20 * scale).toInt() // Spazio nome
    height += artHeight            // Artwork frame
    height += (10 * scale).toInt() // Spazio artwork
    height += typeLayout.height    // Linea tipo
    height += (20 * scale).toInt() // Spazio tipo
    height += oracleLayout.height  // Testo oracolo / regole
    height += (30 * scale).toInt() // Spazio oracolo

    if (buildStats(face.power, face.toughness, face.loyalty, face.defense).isNotBlank()) {
        height += (40 * scale).toInt() // Forza / Costituzione / Lealtà
    }

    height += (20 * scale).toInt() // Margine finale

    return height
}

/**
 * Disegna la grafica completa di una singola faccia della carta sul Canvas.
 */
private fun drawFace(
    context: Context,
    canvas: Canvas,
    face: CardFace,
    artBitmap: Bitmap?,
    startY: Int,
    width: Int,
    scale: Float,
    manaTypeface: Typeface?,
    showArtwork: Boolean = true
): Int {

    val margin = (4 * scale).toInt()

    val titlePaint = Paint().apply {
        color = Color.BLACK
        textSize = 22f * scale
        isAntiAlias = true
        isFakeBoldText = true
    }

    val typePaint = TextPaint().apply {
        color = Color.BLACK
        textSize = 22f * scale
        isAntiAlias = true
        isFakeBoldText = true
    }

    val rulesPaint = TextPaint().apply {
        color = Color.BLACK
        textSize = 18f * scale
        isAntiAlias = true
        isFakeBoldText = true
    }

    val manaPaint = Paint().apply {
        color = Color.BLACK
        textSize = 20f * scale
        isAntiAlias = true
        typeface = manaTypeface
    }

    var currentY = startY

    // -------------------
    // Nome + Costo di Mana
    // -------------------
    val manaCost = convertManaSymbols(face.mana_cost ?: "")
    val manaWidth = manaPaint.measureText(manaCost)
    val maxNameWidth = width - manaWidth - (margin * 2)

    var displayName = face.name
    while (titlePaint.measureText(displayName) > maxNameWidth && displayName.length > 3) {
        displayName = displayName.dropLast(1)
    }
    if (displayName != face.name) {
        displayName += "..."
    }

    currentY += (40 * scale).toInt()

    canvas.drawText(displayName, margin.toFloat(), currentY.toFloat(), titlePaint)
    canvas.drawText(manaCost, width - manaWidth - margin.toFloat(), currentY.toFloat(), manaPaint)

    currentY += (20 * scale).toInt()

    // -------------------
    // Quadro Artwork
    // -------------------
    val artHeight = (300 * scale).toInt()
    val artRect = Rect(margin, currentY, width - margin, currentY + artHeight)

    if (showArtwork && artBitmap != null) {
        val bitmapStyle = AppSettings.getBitmapStyle(context)
        val dithArt = applyBitmapStyleToArtwork(artBitmap, bitmapStyle)

        canvas.drawBitmap(dithArt, null, artRect, null)
        canvas.drawRect(artRect, Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f * scale
        })
    } else {
        // Se showArtwork è false o artBitmap è null, disegna la cornice vuota
        canvas.drawRect(artRect, Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        })
        canvas.drawRect(artRect, Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f * scale
        })
    }

    currentY += artHeight + (10 * scale).toInt()

    // -------------------
    // Linea del Tipo (Tipo — Sottotipo)
    // -------------------
    val typeText = formatTypeLine(face.type_line)
    val typeLayout = StaticLayout.Builder
        .obtain(typeText, 0, typeText.length, typePaint, width - margin * 2)
        .build()

    canvas.save()
    canvas.translate(margin.toFloat(), currentY.toFloat())
    typeLayout.draw(canvas)
    canvas.restore()

    currentY += typeLayout.height + (20 * scale).toInt()

    // -------------------
    // Testo Oracolo / Regole
    // -------------------
    val spannable = createManaSpannable(context, face.oracle_text ?: "")
    val oracleLayout = StaticLayout.Builder
        .obtain(spannable, 0, spannable.length, rulesPaint, width - margin * 2)
        .build()

    canvas.save()
    canvas.translate(margin.toFloat(), currentY.toFloat())
    oracleLayout.draw(canvas)
    canvas.restore()

    currentY += oracleLayout.height + (30 * scale).toInt()

    // -------------------
    // Forza / Costituzione / Lealtà
    // -------------------
    val stats = buildStats(face.power, face.toughness, face.loyalty, face.defense)
    if (stats.isNotBlank()) {
        val statsWidth = titlePaint.measureText(stats)
        canvas.drawText(stats, width - statsWidth - margin.toFloat(), currentY.toFloat(), titlePaint)
        currentY += (40 * scale).toInt()
    }

    return currentY + (20 * scale).toInt()
}

/**
 * Estrae le facce stampabili da un oggetto CardResponse.
 */
private fun getPrintableFaces(card: CardResponse): List<CardFace> {
    if (!card.card_faces.isNullOrEmpty()) {
        return card.card_faces
    }
    return listOf(
        CardFace(
            card.name,
            card.mana_cost,
            card.type_line,
            card.oracle_text,
            card.image_uris,
            card.power,
            card.toughness,
            card.loyalty,
            card.defense
        )
    )
}

/**
 * Formatta la riga del tipo separando il tipo principale dal sottotipo con il trattino lungo ` — `.
 * Se non è presente un tipo secondario, il trattino non viene aggiunto.
 */
fun formatTypeLine(typeLine: String?): String {
    if (typeLine.isNullOrBlank()) return ""
    val text = typeLine.trim()

    if (text.contains("—")) {
        val parts = text.split("—")
        val main = parts[0].trim()
        val sub = parts.getOrNull(1)?.trim() ?: ""
        return if (sub.isNotBlank()) "$main — $sub" else main
    }

    if (text.contains("-")) {
        val parts = text.split("-")
        val main = parts[0].trim()
        val sub = parts.getOrNull(1)?.trim() ?: ""
        return if (sub.isNotBlank()) "$main — $sub" else main
    }

    val primaryTypes = setOf(
        "CREATURE", "ARTIFACT", "ENCHANTMENT", "PLANESWALKER", "LAND",
        "INSTANT", "SORCERY", "BATTLE", "TRIBAL", "KINDRED"
    )

    val words = text.split(Regex("\\s+"))
    var splitIndex = -1

    for (i in words.indices) {
        if (primaryTypes.contains(words[i].uppercase())) {
            splitIndex = i
        }
    }

    if (splitIndex >= 0 && splitIndex < words.lastIndex) {
        val mainType = words.subList(0, splitIndex + 1).joinToString(" ")
        val subType = words.subList(splitIndex + 1, words.size).joinToString(" ")
        if (subType.isNotBlank()) {
            return "$mainType — $subType"
        }
    }

    return text
}

/**
 * Span personalizzato per applicare il font dedicato dei simboli mana.
 */
class CustomTypefaceSpan(
    private val typeface: Typeface
) : MetricAffectingSpan() {

    override fun updateDrawState(tp: TextPaint) {
        tp.typeface = typeface
    }

    override fun updateMeasureState(tp: TextPaint) {
        tp.typeface = typeface
    }
}

/**
 * Converte la notazione testuale dei simboli mana (es. {W}, {U}, {B}, {T}, {W/P}, {W/U})
 * nei caratteri Unicode del font dedicato `mana.ttf`.
 */
fun convertManaSymbols(text: String): String {

    val phyrexianSymbols = mapOf(
        "W/P" to Pair(0xE600, 0xE618),
        "U/P" to Pair(0xE601, 0xE618),
        "B/P" to Pair(0xE602, 0xE618),
        "R/P" to Pair(0xE603, 0xE618),
        "G/P" to Pair(0xE604, 0xE618)
    )

    val hybridSymbols = mapOf(
        "W/U" to Pair(0xE600, 0xE601),
        "U/W" to Pair(0xE601, 0xE600),
        "W/B" to Pair(0xE600, 0xE602),
        "B/W" to Pair(0xE602, 0xE600),
        "U/B" to Pair(0xE601, 0xE602),
        "B/U" to Pair(0xE602, 0xE601),
        "U/R" to Pair(0xE601, 0xE603),
        "R/U" to Pair(0xE603, 0xE601),
        "B/R" to Pair(0xE602, 0xE603),
        "R/B" to Pair(0xE603, 0xE602),
        "B/G" to Pair(0xE602, 0xE604),
        "G/B" to Pair(0xE604, 0xE602),
        "R/G" to Pair(0xE603, 0xE604),
        "G/R" to Pair(0xE604, 0xE603),
        "R/W" to Pair(0xE603, 0xE600),
        "W/R" to Pair(0xE600, 0xE603),
        "G/W" to Pair(0xE604, 0xE600),
        "W/G" to Pair(0xE600, 0xE604),
        "G/U" to Pair(0xE604, 0xE601),
        "U/G" to Pair(0xE601, 0xE604),

        "2/W" to Pair(0xE607, 0xE600),
        "2/U" to Pair(0xE607, 0xE601),
        "2/B" to Pair(0xE607, 0xE602),
        "2/R" to Pair(0xE607, 0xE603),
        "2/G" to Pair(0xE607, 0xE604)
    )

    val symbols = mapOf(
        "W" to 0xE600,
        "U" to 0xE601,
        "B" to 0xE602,
        "R" to 0xE603,
        "G" to 0xE604,
        "C" to 0xE904,
        "P" to 0xEA32, // Pawprint

        "0" to 0xE605, "1" to 0xE606, "2" to 0xE607, "3" to 0xE608,
        "4" to 0xE609, "5" to 0xE60A, "6" to 0xE60B, "7" to 0xE60C,
        "8" to 0xE60D, "9" to 0xE60E, "10" to 0xE60F, "11" to 0xE610,
        "12" to 0xE611, "13" to 0xE612, "14" to 0xE613, "15" to 0xE614,
        "16" to 0xE62A, "17" to 0xE62B, "18" to 0xE62C, "19" to 0xE62D, "20" to 0xE62E,

        "X" to 0xE615, "Y" to 0xE616, "Z" to 0xE617,
        "T" to 0xE61A, "Q" to 0xE61B, "∞" to 0xE903
    )

    val regex = Regex("\\{([^}]+)\\}")

    return regex.replace(text) { match ->
        val symbolKey = match.groupValues[1].uppercase()

        val phyrexian = phyrexianSymbols[symbolKey]
        val hybrid = hybridSymbols[symbolKey]

        if (phyrexian != null) {
            val mana = String(Character.toChars(phyrexian.first))
            val phyrexianIcon = String(Character.toChars(phyrexian.second))
            "($mana|$phyrexianIcon)"
        } else if (hybrid != null) {
            val mana1 = String(Character.toChars(hybrid.first))
            val mana2 = String(Character.toChars(hybrid.second))
            "($mana1/$mana2)"
        } else {
            val code = symbols[symbolKey]
            if (code != null) {
                String(Character.toChars(code))
            } else {
                match.value
            }
        }
    }
}

/**
 * Crea uno SpannableString applicando il font dedicato `mana.ttf` ai simboli mana nel testo dell'oracolo.
 */
fun createManaSpannable(
    context: Context,
    text: String
): SpannableString {

    val manaTypeface = ResourcesCompat.getFont(context, R.font.mana) ?: return SpannableString(text)
    val convertedText = convertManaSymbols(text)
    val spannable = SpannableString(convertedText)

    // Regex per individuare i caratteri dei simboli mana e applicare lo span del font
    val regex = Regex("[\\uE600-\\uEAFF/|]")

    regex.findAll(convertedText).forEach { match ->
        spannable.setSpan(
            CustomTypefaceSpan(manaTypeface),
            match.range.first,
            match.range.last + 1,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
    }

    return spannable
}

/**
 * Converte una Bitmap in scala di grigi pura.
 */
fun toGrayscale(src: Bitmap): Bitmap {
    val bitmap = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    val matrix = ColorMatrix().apply {
        setSaturation(0f)
    }
    paint.colorFilter = ColorMatrixColorFilter(matrix)
    canvas.drawBitmap(src, 0f, 0f, paint)
    return bitmap
}

/**
 * Assicura che una Bitmap sia modificabile e non in formato HARDWARE per consentire operazioni di disegno e dithering.
 */
private fun ensureSoftwareBitmap(source: Bitmap): Bitmap {
    if (source.config == Bitmap.Config.HARDWARE || !source.isMutable) {
        val softwareBitmap = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(softwareBitmap)
        canvas.drawBitmap(source, 0f, 0f, null)
        return softwareBitmap
    }
    return source
}

/**
 * Applica l'algoritmo di dithering / rendering selezionato nelle opzioni per la stampa termica a 1-bit.
 */
fun applyBitmapStyleToArtwork(
    source: Bitmap,
    style: String = AppSettings.STYLE_ATKINSON,
    targetWidth: Int = 0,
    targetHeight: Int = 0
): Bitmap {
    try {
        val softwareSource = ensureSoftwareBitmap(source)
        val w = if (targetWidth > 0) targetWidth else softwareSource.width.coerceAtMost(500)
        val h = if (targetHeight > 0) targetHeight else softwareSource.height.coerceAtMost(800)

        val scaled = Bitmap.createScaledBitmap(softwareSource, w, h, true)
        val workingBitmap = scaled.copy(Bitmap.Config.ARGB_8888, true)

        val width = workingBitmap.width
        val height = workingBitmap.height
        val pixels = IntArray(width * height)
        workingBitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        when (style) {
            AppSettings.STYLE_FLOYD_STEINBERG -> {
                val errorBuffer = FloatArray(pixels.size)
                for (i in pixels.indices) {
                    val color = pixels[i]
                    val alpha = (color shr 24) and 0xFF
                    val gray = if (alpha < 128) 255 else (0.299 * ((color shr 16) and 0xFF) + 0.587 * ((color shr 8) and 0xFF) + 0.114 * (color and 0xFF)).toInt()

                    val oldPixel = (gray + errorBuffer[i]).coerceIn(0f, 255f)
                    val newPixel = if (oldPixel > 128) 255 else 0
                    pixels[i] = if (newPixel == 255) Color.WHITE else Color.BLACK

                    val quantError = oldPixel - newPixel
                    val x = i % width
                    val y = i / width

                    if (x + 1 < width) errorBuffer[i + 1] += quantError * (7f / 16f)
                    if (y + 1 < height) {
                        if (x > 0) errorBuffer[i + width - 1] += quantError * (3f / 16f)
                        errorBuffer[i + width] += quantError * (5f / 16f)
                        if (x + 1 < width) errorBuffer[i + width + 1] += quantError * (1f / 16f)
                    }
                }
            }

            AppSettings.STYLE_STUCKI -> {
                val errorBuffer = FloatArray(pixels.size)
                for (i in pixels.indices) {
                    val color = pixels[i]
                    val alpha = (color shr 24) and 0xFF
                    val gray = if (alpha < 128) 255 else (0.299 * ((color shr 16) and 0xFF) + 0.587 * ((color shr 8) and 0xFF) + 0.114 * (color and 0xFF)).toInt()

                    val oldPixel = (gray + errorBuffer[i]).coerceIn(0f, 255f)
                    val newPixel = if (oldPixel > 128) 255 else 0
                    pixels[i] = if (newPixel == 255) Color.WHITE else Color.BLACK

                    val err = (oldPixel - newPixel) / 42f
                    val x = i % width
                    val y = i / width

                    if (x + 1 < width) errorBuffer[i + 1] += err * 8f
                    if (x + 2 < width) errorBuffer[i + 2] += err * 4f
                    if (y + 1 < height) {
                        val row1 = (y + 1) * width
                        if (x - 2 >= 0) errorBuffer[row1 + x - 2] += err * 2f
                        if (x - 1 >= 0) errorBuffer[row1 + x - 1] += err * 4f
                        errorBuffer[row1 + x] += err * 8f
                        if (x + 1 < width) errorBuffer[row1 + x + 1] += err * 4f
                        if (x + 2 < width) errorBuffer[row1 + x + 2] += err * 2f
                    }
                    if (y + 2 < height) {
                        val row2 = (y + 2) * width
                        if (x - 2 >= 0) errorBuffer[row2 + x - 2] += err * 1f
                        if (x - 1 >= 0) errorBuffer[row2 + x - 1] += err * 2f
                        errorBuffer[row2 + x] += err * 4f
                        if (x + 1 < width) errorBuffer[row2 + x + 1] += err * 2f
                        if (x + 2 < width) errorBuffer[row2 + x + 2] += err * 1f
                    }
                }
            }

            AppSettings.STYLE_JARVIS -> {
                val errorBuffer = FloatArray(pixels.size)
                for (i in pixels.indices) {
                    val color = pixels[i]
                    val alpha = (color shr 24) and 0xFF
                    val gray = if (alpha < 128) 255 else (0.299 * ((color shr 16) and 0xFF) + 0.587 * ((color shr 8) and 0xFF) + 0.114 * (color and 0xFF)).toInt()

                    val oldPixel = (gray + errorBuffer[i]).coerceIn(0f, 255f)
                    val newPixel = if (oldPixel > 128) 255 else 0
                    pixels[i] = if (newPixel == 255) Color.WHITE else Color.BLACK

                    val err = (oldPixel - newPixel) / 48f
                    val x = i % width
                    val y = i / width

                    if (x + 1 < width) errorBuffer[i + 1] += err * 7f
                    if (x + 2 < width) errorBuffer[i + 2] += err * 5f
                    if (y + 1 < height) {
                        val row1 = (y + 1) * width
                        if (x - 2 >= 0) errorBuffer[row1 + x - 2] += err * 3f
                        if (x - 1 >= 0) errorBuffer[row1 + x - 1] += err * 5f
                        errorBuffer[row1 + x] += err * 7f
                        if (x + 1 < width) errorBuffer[row1 + x + 1] += err * 5f
                        if (x + 2 < width) errorBuffer[row1 + x + 2] += err * 3f
                    }
                    if (y + 2 < height) {
                        val row2 = (y + 2) * width
                        if (x - 2 >= 0) errorBuffer[row2 + x - 2] += err * 1f
                        if (x - 1 >= 0) errorBuffer[row2 + x - 1] += err * 3f
                        errorBuffer[row2 + x] += err * 5f
                        if (x + 1 < width) errorBuffer[row2 + x + 1] += err * 3f
                        if (x + 2 < width) errorBuffer[row2 + x + 2] += err * 1f
                    }
                }
            }

            AppSettings.STYLE_BURKES -> {
                val errorBuffer = FloatArray(pixels.size)
                for (i in pixels.indices) {
                    val color = pixels[i]
                    val alpha = (color shr 24) and 0xFF
                    val gray = if (alpha < 128) 255 else (0.299 * ((color shr 16) and 0xFF) + 0.587 * ((color shr 8) and 0xFF) + 0.114 * (color and 0xFF)).toInt()

                    val oldPixel = (gray + errorBuffer[i]).coerceIn(0f, 255f)
                    val newPixel = if (oldPixel > 128) 255 else 0
                    pixels[i] = if (newPixel == 255) Color.WHITE else Color.BLACK

                    val err = (oldPixel - newPixel) / 32f
                    val x = i % width
                    val y = i / width

                    if (x + 1 < width) errorBuffer[i + 1] += err * 8f
                    if (x + 2 < width) errorBuffer[i + 2] += err * 4f
                    if (y + 1 < height) {
                        val row1 = (y + 1) * width
                        if (x - 2 >= 0) errorBuffer[row1 + x - 2] += err * 2f
                        if (x - 1 >= 0) errorBuffer[row1 + x - 1] += err * 4f
                        errorBuffer[row1 + x] += err * 8f
                        if (x + 1 < width) errorBuffer[row1 + x + 1] += err * 4f
                        if (x + 2 < width) errorBuffer[row1 + x + 2] += err * 2f
                    }
                }
            }

            AppSettings.STYLE_SIERRA -> {
                val errorBuffer = FloatArray(pixels.size)
                for (i in pixels.indices) {
                    val color = pixels[i]
                    val alpha = (color shr 24) and 0xFF
                    val gray = if (alpha < 128) 255 else (0.299 * ((color shr 16) and 0xFF) + 0.587 * ((color shr 8) and 0xFF) + 0.114 * (color and 0xFF)).toInt()

                    val oldPixel = (gray + errorBuffer[i]).coerceIn(0f, 255f)
                    val newPixel = if (oldPixel > 128) 255 else 0
                    pixels[i] = if (newPixel == 255) Color.WHITE else Color.BLACK

                    val err = (oldPixel - newPixel) / 16f
                    val x = i % width
                    val y = i / width

                    if (x + 1 < width) errorBuffer[i + 1] += err * 4f
                    if (x + 2 < width) errorBuffer[i + 2] += err * 3f
                    if (y + 1 < height) {
                        val row1 = (y + 1) * width
                        if (x - 2 >= 0) errorBuffer[row1 + x - 2] += err * 1f
                        if (x - 1 >= 0) errorBuffer[row1 + x - 1] += err * 2f
                        errorBuffer[row1 + x] += err * 3f
                        if (x + 1 < width) errorBuffer[row1 + x + 1] += err * 2f
                        if (x + 2 < width) errorBuffer[row1 + x + 2] += err * 1f
                    }
                }
            }

            AppSettings.STYLE_THRESHOLD -> {
                for (i in pixels.indices) {
                    val color = pixels[i]
                    val alpha = (color shr 24) and 0xFF
                    val gray = if (alpha < 128) 255 else (0.299 * ((color shr 16) and 0xFF) + 0.587 * ((color shr 8) and 0xFF) + 0.114 * (color and 0xFF)).toInt()
                    pixels[i] = if (gray > 128) Color.WHITE else Color.BLACK
                }
            }

            AppSettings.STYLE_HALFTONE -> {
                val bayer4x4 = arrayOf(
                    intArrayOf( 0,  8,  2, 10),
                    intArrayOf(12,  4, 14,  6),
                    intArrayOf( 3, 11,  1,  9),
                    intArrayOf(15,  7, 13,  5)
                )
                for (i in pixels.indices) {
                    val x = i % width
                    val y = i / width
                    val color = pixels[i]
                    val alpha = (color shr 24) and 0xFF
                    val gray = if (alpha < 128) 255 else (0.299 * ((color shr 16) and 0xFF) + 0.587 * ((color shr 8) and 0xFF) + 0.114 * (color and 0xFF)).toInt()
                    val threshold = ((bayer4x4[y % 4][x % 4] + 1) * 16) - 1
                    pixels[i] = if (gray > threshold) Color.WHITE else Color.BLACK
                }
            }

            else -> { // STYLE_ATKINSON (Default)
                val errorBuffer = FloatArray(pixels.size)
                for (i in pixels.indices) {
                    val color = pixels[i]
                    val alpha = (color shr 24) and 0xFF
                    val gray = if (alpha < 128) 255 else (0.299 * ((color shr 16) and 0xFF) + 0.587 * ((color shr 8) and 0xFF) + 0.114 * (color and 0xFF)).toInt()

                    val oldPixel = (gray + errorBuffer[i]).coerceIn(0f, 255f)
                    val newPixel = if (oldPixel > 128) 255 else 0
                    pixels[i] = if (newPixel == 255) Color.WHITE else Color.BLACK

                    val quantError = (oldPixel - newPixel) * 0.125f
                    val x = i % width
                    val y = i / width

                    if (x + 1 < width) errorBuffer[i + 1] += quantError
                    if (x + 2 < width) errorBuffer[i + 2] += quantError
                    if (y + 1 < height) {
                        if (x > 0) errorBuffer[i + width - 1] += quantError
                        errorBuffer[i + width] += quantError
                        if (x + 1 < width) errorBuffer[i + width + 1] += quantError
                        if (y + 2 < height) errorBuffer[i + 2 * width] += quantError
                    }
                }
            }
        }

        workingBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return workingBitmap
    } catch (e: Exception) {
        Log.e("DITHER_CRASH", "Errore rendering bitmap: ${e.message}")
        return ensureSoftwareBitmap(source)
    }
}

fun applyDitheringToArtwork(source: Bitmap): Bitmap {
    return applyBitmapStyleToArtwork(source, AppSettings.STYLE_ATKINSON)
}
