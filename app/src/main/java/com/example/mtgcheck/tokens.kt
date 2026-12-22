package com.example.mtgcheck
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.widget.Button
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import android.widget.SearchView
import com.example.mtgcheck.PrintManager.printBitmap

class tokens : AppCompatActivity() {
    private lateinit var preview: ImageView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_tokens)

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val recycler = findViewById<RecyclerView>(R.id.tokenRecycler)
        recycler.layoutManager = LinearLayoutManager(this)

        preview = findViewById(R.id.previewImage)
        val button = findViewById<Button>(R.id.searchButton)
        val input = findViewById<SearchView>(R.id.cardNameInput)
        button.setOnClickListener {

            lifecycleScope.launch {

                try {


                    val query = input.query.toString()

                    val result = RetrofitClient.api.searchCards(
                        " is:token is:first-printing game:paper -set_type:memorabilia $query"
                    )

                    recycler.adapter =
                        TokenAdapter(result.data) { token, imageView ->

                            showPrintDialog(
                                token,
                                imageView
                            )

                        }



                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun showPrintDialog(
        card: CardResponse,
        imageView: ImageView
    ) {

        AlertDialog.Builder(this)

            .setTitle(card.name)

            .setMessage("Vuoi stampare questo token?")

            .setPositiveButton("Sì") { _, _ ->

                val artworkMap =
                    mutableMapOf<String, Bitmap>()

                val bitmap =
                    (imageView.drawable as? BitmapDrawable)
                        ?.bitmap

                bitmap?.let {
                    artworkMap[card.name] = it
                }

                val rendered =
                    CardRenderer.createCardBitmap(
                        context = this,
                        card = card,
                        showArtwork = true,
                        artworkMap = artworkMap
                    )

                printBitmap(this,rendered)

                preview.setImageBitmap(rendered)
            }

            .setNegativeButton("No", null)

            .show()
    }


}



