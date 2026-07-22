package com.example.mtgcheck

import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.NumberPicker
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.appcompat.app.AlertDialog
import kotlinx.coroutines.launch
class momirvigsionary : AppCompatActivity() {
    private var currentCard: CardResponse? = null
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_momirvigsionary)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val costSelector = findViewById<NumberPicker>(R.id.costSelector)
        val button = findViewById<Button>(R.id.mimir)
        val topText = findViewById<TextView>(R.id.topText)
        val bottomText = findViewById<TextView>(R.id.bottomText)
        val secondTopText = findViewById<TextView>(R.id.secondTopText)
        val secondBotText = findViewById<TextView>(R.id.secondBotText)
        val firstImage = findViewById<ImageView>(R.id.firstImage)
        val secondImage = findViewById<ImageView>(R.id.secondImage)
        val printButton = findViewById<Button>(R.id.print)
        val preview = findViewById<ImageView>(R.id.previewImage)

        printButton.isEnabled=false

        costSelector.minValue = 0
        costSelector.maxValue = 16




        button.setOnClickListener {

            lifecycleScope.launch {
                topText.background = null
                bottomText.background = null
                secondBotText.background = null
                secondTopText.background = null

                try {
                    val mv = costSelector.value
                    val card = RetrofitClient.api.getRandomCard("t:creature mv:$mv -is:unset game:paper")
                    currentCard = card

                    CardUiHelper.displayCard(
                        this@momirvigsionary,
                        card,
                        topText,
                        bottomText,
                        secondTopText,
                        secondBotText,
                        firstImage,
                        secondImage
                    )

                    CardUiHelper.setupPrintButton(
                        this@momirvigsionary,
                        card,
                        printButton,
                        firstImage,
                        secondImage,
                        preview
                    )

                    printButton.setOnClickListener @androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT) {
                        printCard(
                            this@momirvigsionary,
                            card,
                            firstImage,
                            secondImage
                        )
                    }

                } catch (e: Exception) {
                    printButton.isEnabled = false
                    topText.background = null
                    topText.text = "carta non trovata"
                    //topText.text = e.toString()
                    firstImage.setImageDrawable(null)
                    bottomText.text = ""
                    secondTopText.text = ""
                    secondBotText.text = ""
                }


            }



        }}

    private fun showPrintDialog(
        card: CardResponse,
        firstImage: ImageView,
        secondImage: ImageView
    ) {

        AlertDialog.Builder(this)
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
                        context = this,
                        card = card,
                        showArtwork = true,
                        artworkMap = artworkMap
                    )

                findViewById<ImageView>(
                    R.id.previewImage
                ).setImageBitmap(bitmap)
            }
            .setNegativeButton("No", null)
            .show()
    }

}
