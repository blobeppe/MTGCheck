package com.example.mtgcheck

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.widget.Button

import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import androidx.annotation.RequiresPermission

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay


class MainActivity : AppCompatActivity() {
    private var autocompleteJob: Job? = null
    private var autocompleteEnabled = true
    private var selectedCardName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val input =
            findViewById<AutoCompleteTextView>(
                R.id.cardNameInput
            )

        val button = findViewById<Button>(R.id.searchButton)
        val topText = findViewById<TextView>(R.id.topText)
        val bottomText = findViewById<TextView>(R.id.bottomText)
        val secondTopText = findViewById<TextView>(R.id.secondTopText)
        val secondBotText = findViewById<TextView>(R.id.secondBotText)
        val firstImage = findViewById<ImageView>(R.id.firstImage)
        val secondImage = findViewById<ImageView>(R.id.secondImage)
        val printButton = findViewById<Button>(R.id.print)
        val preview =
            findViewById<ImageView>(R.id.previewImage)





        printButton.isEnabled=false

        input.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {}

                override fun afterTextChanged(s: Editable?) {
                    val query = s.toString()

                    if (query == selectedCardName) {
                        return
                    }

                    if (query.length < 2) {
                        autocompleteJob?.cancel()
                        return
                    }




                    autocompleteJob?.cancel()

                    autocompleteJob = lifecycleScope.launch {

                        delay(400)

                        try {

                            val result =
                                RetrofitClient.api.autocomplete(
                                    query
                                )

                            val adapter =
                                ArrayAdapter(
                                    this@MainActivity,
                                    android.R.layout.simple_dropdown_item_1line,
                                    result.data
                                )

                            input.setAdapter(adapter)
                            input.showDropDown()

                        } catch (_: Exception) {
                        }
                    }
                }
            }
        )

        input.setOnItemClickListener { _, _, position, _ ->

            selectedCardName =
                input.adapter.getItem(position).toString()

            input.dismissDropDown()
        }



        button.setOnClickListener {

            lifecycleScope.launch {

                try {



                    val card = if (input.text.toString().isBlank()) {
                        RetrofitClient.api.getRandomCard("")
                    } else {
                        RetrofitClient.api.getCard(
                            input.text.toString()
                        )
                    }

                    CardUiHelper.displayCard(
                        this@MainActivity,
                        card,
                        topText,
                        bottomText,
                        secondTopText,
                        secondBotText,
                        firstImage,
                        secondImage
                    )

                    CardUiHelper.setupPrintButton(
                        this@MainActivity,
                        card,
                        printButton,
                        firstImage,
                        secondImage,
                        preview
                    )

                    printButton.setOnClickListener @androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT) {
                        printCard(
                            this@MainActivity,
                            card,
                            firstImage,
                            secondImage
                        )
                    }
                } catch (e: Exception) {
                    preview.setImageDrawable(null)
                    printButton.isEnabled=false
                    topText.text = "carta non trovata"
                    //topText.text = e.toString()
                    firstImage.setImageDrawable(null)
                    secondImage.setImageDrawable(null)
                    bottomText.text = ""
                    secondTopText.text = ""
                    secondBotText.text = ""
                }
            }
        }
    }



}





fun buildStats(
    power: String?,
    toughness: String?,
    loyalty: String?,
    defense: String?
): String {

    return when {
        !power.isNullOrBlank() &&
                !toughness.isNullOrBlank() ->
            "$power/$toughness"

        !loyalty.isNullOrBlank() ->
            "{ $loyalty }"

        !defense.isNullOrBlank() ->
            "{ $defense }"

        else -> ""
    }
}

@RequiresPermission(
    Manifest.permission.BLUETOOTH_CONNECT
)
fun printCard(
    context: Context,
    card: CardResponse,
    firstImage: ImageView?,
    secondImage: ImageView?
) {

    val artworkMap = mutableMapOf<String, Bitmap>()

    val firstBitmap =
        (firstImage?.drawable as? BitmapDrawable)?.bitmap

    val secondBitmap =
        (secondImage?.drawable as? BitmapDrawable)?.bitmap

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

    val bitmap = CardRenderer.createCardBitmap(
        context = context,
        card = card,
        showArtwork = true,
        artworkMap = artworkMap
    )

    PrintManager.printBitmap(
        context,
        bitmap
    )
}