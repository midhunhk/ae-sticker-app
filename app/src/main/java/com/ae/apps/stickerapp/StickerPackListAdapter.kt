/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import android.annotation.SuppressLint
import android.text.format.Formatter
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.stickerapp.analytics.Analytics
import com.ae.apps.stickerapp.databinding.StickerPacksListItemBinding
import com.facebook.drawee.view.SimpleDraweeView

class StickerPackListAdapter(
    private val analytics: Analytics,
    private val onAddClicked: (StickerPack) -> Unit,
    private val onPackClicked: (StickerPack) -> Unit,
) : ListAdapter<PackItem, StickerPackListAdapter.ViewHolder>(DIFF) {

    private var maxNumberOfStickersInARow = 0
    private var rowWidth = 0

    class ViewHolder(val binding: StickerPacksListItemBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(StickerPacksListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val pack = item.pack
        val binding = holder.binding
        val context = binding.root.context

        binding.stickerPackPublisher.text = pack.publisher
        binding.stickerPackFilesize.text = Formatter.formatShortFileSize(context, pack.totalSize)
        binding.stickerPackTitle.text = pack.name
        binding.root.setOnClickListener {
            analytics.logEvent(Analytics.VIEW_ITEM, "sticker_pack", pack.name)
            onPackClicked(pack)
        }

        val imageRow = binding.stickerPacksListItemImageList
        imageRow.removeAllViews()
        // if this sticker pack contains less stickers than the max, then take the smaller size
        val stickersToShow = minOf(maxNumberOfStickersInARow, pack.stickers.size)
        val previewSize = context.resources.getDimensionPixelSize(R.dimen.sticker_pack_list_item_preview_image_size)
        val inflater = LayoutInflater.from(context)
        for (i in 0 until stickersToShow) {
            val rowImage = inflater.inflate(R.layout.sticker_pack_list_item_image, imageRow, false) as SimpleDraweeView
            rowImage.setImageURI(StickerPackRepository.stickerAssetUri(pack.identifier, pack.stickers[i].imageFileName))
            val lp = rowImage.layoutParams as LinearLayout.LayoutParams
            val marginBetweenImages = if (maxNumberOfStickersInARow > 1) {
                (rowWidth - maxNumberOfStickersInARow * previewSize) / (maxNumberOfStickersInARow - 1) -
                    lp.leftMargin - lp.rightMargin
            } else {
                0
            }
            // no extra margin after the last image
            if (i != stickersToShow - 1 && marginBetweenImages > 0) {
                lp.setMargins(lp.leftMargin, lp.topMargin, lp.rightMargin + marginBetweenImages, lp.bottomMargin)
                rowImage.layoutParams = lp
            }
            imageRow.addView(rowImage)
        }
        setAddButtonAppearance(binding.addButtonOnList, item)
    }

    private fun setAddButtonAppearance(addButton: ImageView, item: PackItem) {
        if (item.addedToWhatsApp) {
            addButton.setImageResource(R.drawable.sticker_3rdparty_added)
            addButton.setOnClickListener(null)
            addButton.isClickable = false
            addButton.background = null
        } else {
            addButton.setImageResource(R.drawable.sticker_3rdparty_add)
            addButton.setOnClickListener { onAddClicked(item.pack) }
            val outValue = TypedValue()
            addButton.context.theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
            addButton.setBackgroundResource(outValue.resourceId)
        }
    }

    /**
     * Sets how many previews fit in a row of [width] pixels. The previews of every row depend on
     * it, so all rows are rebound. The width is passed in because a row being bound may not be
     * measured yet.
     */
    @SuppressLint("NotifyDataSetChanged")
    fun setPreviewRow(count: Int, width: Int) {
        if (maxNumberOfStickersInARow != count || rowWidth != width) {
            maxNumberOfStickersInARow = count
            rowWidth = width
            notifyDataSetChanged()
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<PackItem>() {
            override fun areItemsTheSame(oldItem: PackItem, newItem: PackItem) =
                oldItem.pack.identifier == newItem.pack.identifier

            override fun areContentsTheSame(oldItem: PackItem, newItem: PackItem) = oldItem == newItem
        }
    }
}
