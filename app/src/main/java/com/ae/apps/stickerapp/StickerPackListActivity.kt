/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.ae.apps.stickerapp.analytics.Analytics
import com.ae.apps.stickerapp.databinding.ActivityStickerPackListBinding
import kotlinx.coroutines.launch

class StickerPackListActivity : BaseActivity() {

    private val viewModel: StickerPackListViewModel by viewModels()
    private lateinit var binding: ActivityStickerPackListBinding
    private lateinit var adapter: StickerPackListAdapter
    private lateinit var layoutManager: LinearLayoutManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStickerPackListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.include.root)

        adapter = StickerPackListAdapter(
            analytics = Analytics.getInstance(this),
            onAddClicked = ::addStickerPackToWhatsApp,
            onPackClicked = { pack ->
                startActivity(StickerPackDetailsActivity.newIntent(this, pack.identifier, showUpButton = true))
            },
        )
        layoutManager = LinearLayoutManager(this)
        binding.stickerPackList.layoutManager = layoutManager
        binding.stickerPackList.adapter = adapter
        binding.stickerPackList.viewTreeObserver.addOnGlobalLayoutListener { recalculateColumnCount() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        ScreenState.Loading -> Unit
                        is ScreenState.Loaded -> adapter.submitList(state.value)
                        is ScreenState.Error -> binding.errorMessage.text = getString(R.string.error_message, state.message)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Also picks up packs that were just added in WhatsApp
        viewModel.refresh()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.menu_privacy_policy) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, getString(R.string.url_app_privacy_policy).toUri()))
            } catch (_: ActivityNotFoundException) {
                // no browser installed
            }
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    /** Fits as many sticker previews in a row as the width allows, up to the limit */
    private fun recalculateColumnCount() {
        val previewSize = resources.getDimensionPixelSize(R.dimen.sticker_pack_list_item_preview_image_size)
        val position = layoutManager.findFirstVisibleItemPosition()
        val viewHolder = binding.stickerPackList.findViewHolderForAdapterPosition(position)
            as? StickerPackListAdapter.ViewHolder ?: return
        val rowWidth = viewHolder.binding.stickerPacksListItemImageList.measuredWidth
        val max = maxOf(rowWidth / previewSize, 1)
        adapter.setPreviewRow(minOf(STICKER_PREVIEW_DISPLAY_LIMIT, max), rowWidth)
    }

    companion object {
        private const val STICKER_PREVIEW_DISPLAY_LIMIT = 5

        fun newIntent(context: Context) = Intent(context, StickerPackListActivity::class.java)
    }
}
