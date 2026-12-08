/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.stickerapp.analytics.Analytics
import com.ae.apps.stickerapp.databinding.StickerDialogBinding
import com.ae.apps.stickerapp.databinding.StickerImageBinding

/** The sticker grid of the details screen; tapping a sticker shows it larger in a dialog */
class StickerPreviewAdapter(
    private val context: Context,
    private val stickerPack: StickerPack,
    private val errorResource: Int,
    private val cellSize: Int,
    private val cellPadding: Int,
    private val analytics: Analytics,
) : RecyclerView.Adapter<StickerPreviewAdapter.ViewHolder>() {

    class ViewHolder(val binding: StickerImageBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = StickerImageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        val preview = binding.stickerPreview
        preview.layoutParams = preview.layoutParams.apply {
            height = cellSize
            width = cellSize
        }
        preview.setPadding(cellPadding, cellPadding, cellPadding, cellPadding)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val preview = holder.binding.stickerPreview
        val uri = StickerPackRepository.stickerAssetUri(stickerPack.identifier, stickerPack.stickers[position].imageFileName)
        preview.setImageResource(errorResource)
        preview.setImageURI(uri)
        preview.setOnClickListener {
            analytics.logEvent(Analytics.VIEW_ITEM, "icon_preview", stickerPack.name)

            val dialogBinding = StickerDialogBinding.inflate(LayoutInflater.from(context))
            dialogBinding.stickerPreviewInDialog.setImageURI(uri)
            val dialog = AlertDialog.Builder(context).setView(dialogBinding.root).create()
            dialogBinding.btnClose.setOnClickListener { dialog.dismiss() }
            dialog.show()
        }
    }

    override fun getItemCount(): Int = stickerPack.stickers.size
}
