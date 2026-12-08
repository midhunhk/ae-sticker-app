/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.Formatter
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.stickerapp.analytics.Analytics
import com.ae.apps.stickerapp.databinding.StickerPackDetailsBinding
import com.ae.apps.stickerapp.reviews.AppReview
import kotlinx.coroutines.launch

class StickerPackDetailsActivity : BaseActivity() {

    private val viewModel: StickerPackDetailsViewModel by viewModels()
    private lateinit var binding: StickerPackDetailsBinding
    private lateinit var layoutManager: GridLayoutManager
    private var previewAdapter: StickerPreviewAdapter? = null
    private var numColumns = 0
    private var stickerPack: StickerPack? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = StickerPackDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(findViewById<Toolbar>(R.id.app_toolbar))

        val showUpButton = intent.getBooleanExtra(EXTRA_SHOW_UP_BUTTON, false)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(showUpButton)
            setTitle(
                if (showUpButton) {
                    R.string.title_activity_sticker_pack_details_multiple_pack
                } else {
                    R.string.title_activity_sticker_pack_details_single_pack
                },
            )
        }

        layoutManager = GridLayoutManager(this, 1)
        binding.stickerList.layoutManager = layoutManager
        binding.stickerList.viewTreeObserver.addOnGlobalLayoutListener {
            setNumColumns(binding.stickerList.width / resources.getDimensionPixelSize(R.dimen.sticker_pack_details_image_size))
        }
        binding.stickerList.addOnScrollListener(dividerScrollListener)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        ScreenState.Loading -> Unit
                        is ScreenState.Loaded -> showPack(state.value)
                        is ScreenState.Error -> {
                            Toast.makeText(this@StickerPackDetailsActivity, state.message, Toast.LENGTH_LONG).show()
                            finish()
                        }
                    }
                }
            }
        }

        AppReview.launchReviewFlow(this)
    }

    override fun onResume() {
        super.onResume()
        // Also picks up the pack being added in WhatsApp
        viewModel.refresh()
    }

    private fun showPack(item: PackItem) {
        val pack = item.pack
        if (stickerPack == null) {
            stickerPack = pack
            binding.packName.text = pack.name
            binding.author.text = pack.publisher
            binding.trayImage.setImageURI(StickerPackRepository.stickerAssetUri(pack.identifier, pack.trayImageFile))
            binding.packSize.text = Formatter.formatShortFileSize(this, pack.totalSize)
            binding.addToWhatsappButton.setOnClickListener { addStickerPackToWhatsApp(pack) }
            previewAdapter = StickerPreviewAdapter(
                context = this,
                stickerPack = pack,
                errorResource = R.drawable.sticker_error,
                cellSize = resources.getDimensionPixelSize(R.dimen.sticker_pack_details_image_size),
                cellPadding = resources.getDimensionPixelSize(R.dimen.sticker_pack_details_image_padding),
                analytics = Analytics.getInstance(this),
            )
            binding.stickerList.adapter = previewAdapter
            invalidateOptionsMenu()
        }
        binding.addToWhatsappButton.visibility = if (item.addedToWhatsApp) View.GONE else View.VISIBLE
        binding.alreadyAddedText.visibility = if (item.addedToWhatsApp) View.VISIBLE else View.GONE
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.toolbar, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val pack = stickerPack
        if (item.itemId == R.id.action_info && pack != null) {
            startActivity(StickerPackInfoActivity.newIntent(this, pack.identifier))
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun setNumColumns(count: Int) {
        if (count > 0 && numColumns != count) {
            numColumns = count
            layoutManager.spanCount = count
        }
    }

    private val dividerScrollListener = object : RecyclerView.OnScrollListener() {
        override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) = updateDivider(recyclerView)

        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = updateDivider(recyclerView)

        private fun updateDivider(recyclerView: RecyclerView) {
            val showDivider = recyclerView.computeVerticalScrollOffset() > 0
            binding.divider.visibility = if (showDivider) View.VISIBLE else View.INVISIBLE
        }
    }

    companion object {
        private const val EXTRA_SHOW_UP_BUTTON = "show_up_button"

        fun newIntent(context: Context, packId: String, showUpButton: Boolean): Intent =
            Intent(context, StickerPackDetailsActivity::class.java)
                .putExtra(EXTRA_STICKER_PACK_ID, packId)
                .putExtra(EXTRA_SHOW_UP_BUTTON, showUpButton)
    }
}
