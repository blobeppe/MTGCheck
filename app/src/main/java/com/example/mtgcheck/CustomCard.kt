package com.example.mtgcheck

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mtgcheck.PrintManager.printBitmap

class CustomCard : AppCompatActivity() {

    private var selectedArtwork: Bitmap? = null

    private val pickImage =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->

            uri?.let {

                contentResolver
                    .openInputStream(it)
                    ?.use { stream ->

                        selectedArtwork =
                            BitmapFactory.decodeStream(stream)
                    }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContentView(R.layout.activity_custom_card)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        val nameInput =
            findViewById<EditText>(R.id.nameInput)

        val manaInput =
            findViewById<EditText>(R.id.manaInput)

        val typeInput =
            findViewById<EditText>(R.id.typeInput)

        val rulesInput =
            findViewById<EditText>(R.id.rulesInput)

        val powerInput =
            findViewById<EditText>(R.id.powerInput)

        val toughnessInput =
            findViewById<EditText>(R.id.toughnessInput)

        val selectImageButton =
            findViewById<Button>(R.id.selectImageButton)

        val generateButton =
            findViewById<Button>(R.id.generateButton)

        val preview =
            findViewById<ImageView>(R.id.previewImage)
        val removeImageButton =
            findViewById<Button>(R.id.removeImageButton)



        selectImageButton.setOnClickListener {

            pickImage.launch("image/*")
        }

        removeImageButton.setOnClickListener {

            selectedArtwork = null


        }

        generateButton.setOnClickListener @androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT) {

            val custom = CustomCardFace(
                name = nameInput.text.toString(),
                manaCost = manaInput.text.toString(),
                typeLine = typeInput.text.toString(),
                oracleText = rulesInput.text.toString(),
                power = powerInput.text.toString(),
                toughness = toughnessInput.text.toString(),
                artwork = selectedArtwork
            )

            val card = CardResponse(
                name = custom.name,
                mana_cost = custom.manaCost,
                type_line = custom.typeLine,
                oracle_text = custom.oracleText,
                power = custom.power,
                toughness = custom.toughness,
                image_uris = null,
                card_faces = null,
                loyalty = null,
                defense = null,
                layout = "normal",
                keywords = null
            )

            val artworkMap =
                mutableMapOf<String, Bitmap>()

            selectedArtwork?.let {

                artworkMap[card.name] = it
            }

            val bitmap =
                CardRenderer.createCardBitmap(
                    context = this,
                    card = card,
                    showArtwork = true,
                    artworkMap = artworkMap
                )

             printBitmap(this@CustomCard, bitmap)



        }
    }
}