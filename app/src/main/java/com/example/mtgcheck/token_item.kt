package com.example.mtgcheck

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

import android.widget.Button
import android.widget.ImageView
import coil.load

class TokenAdapter(
    private val tokens: List<CardResponse>,
    private val onPrintClick: (
        CardResponse,
        ImageView
    ) -> Unit
): RecyclerView.Adapter<TokenAdapter.TokenViewHolder>() {

    class TokenViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val tokenName: TextView =
            view.findViewById(R.id.tokenName)

        val tokenStats: TextView =
            view.findViewById(R.id.tokenStats)

        val tokenKeywords: TextView =
            view.findViewById(R.id.tokenKeywords)

        val tokenType: TextView =
            view.findViewById(R.id.tokenType)

        val tokenImage: ImageView =
            view.findViewById(R.id.tokenImage)

        val printButton: Button =
            view.findViewById(R.id.printButton)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): TokenViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_token,
                parent,
                false
            )

        return TokenViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: TokenViewHolder,
        position: Int
    ) {
        val token = tokens[position]

        holder.tokenName.text = token.name
        holder.tokenType.text = token.type_line

        holder.tokenImage.load(
            token.image_uris?.artCrop
        )

        holder.tokenStats.text =
            buildStats(
                token.power,
                token.toughness,
                token.loyalty,
                token.defense
            )

        holder.tokenKeywords.text =
            token.keywords?.joinToString(", ")
                ?: ""

        holder.printButton.setOnClickListener {
            onPrintClick(
                token,
                holder.tokenImage
            )
        }
    }



    override fun getItemCount() =
        tokens.size
}