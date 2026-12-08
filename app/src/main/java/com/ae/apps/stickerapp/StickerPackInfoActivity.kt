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
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.ae.apps.stickerapp.databinding.ActivityStickerPackInfoBinding
import kotlinx.coroutines.launch
import java.io.IOException

/** Publisher details of a pack: tray icon, website, email and privacy policy */
class StickerPackInfoActivity : BaseActivity() {

    private lateinit var binding: ActivityStickerPackInfoBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStickerPackInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(findViewById<Toolbar>(R.id.app_toolbar))
        supportActionBar?.apply {
            setDisplayShowHomeEnabled(true)
            setDisplayHomeAsUpEnabled(true)
        }

        val packId = intent.getStringExtra(EXTRA_STICKER_PACK_ID)
        lifecycleScope.launch {
            val pack = packId?.let { runCatching { repository.pack(it) }.getOrNull() }
            if (pack == null) finish() else showPack(pack)
        }
    }

    private fun showPack(pack: StickerPack) {
        showTrayIcon(pack)
        bindLink(binding.viewWebpage, pack.publisherWebsite) { launchWebpage(it) }
        bindLink(binding.sendEmail, pack.publisherEmail) { launchEmailClient(it) }
        bindLink(binding.privacyPolicy, pack.privacyPolicyWebsite) { launchWebpage(it) }
    }

    private fun showTrayIcon(pack: StickerPack) {
        val uri = StickerPackRepository.stickerAssetUri(pack.identifier, pack.trayImageFile)
        try {
            val trayDrawable = contentResolver.openInputStream(uri)?.use { BitmapDrawable(resources, it) } ?: return
            // Same size as the other icons on this screen
            val emailDrawable = ContextCompat.getDrawable(this, R.drawable.sticker_3rdparty_email) ?: return
            trayDrawable.setBounds(0, 0, emailDrawable.intrinsicWidth, emailDrawable.intrinsicHeight)
            binding.trayIcon.setCompoundDrawablesRelative(trayDrawable, null, null, null)
        } catch (e: IOException) {
            Log.e(TAG, "could not read the tray image: $uri", e)
        }
    }

    private fun bindLink(view: TextView, value: String?, open: (String) -> Unit) {
        if (value.isNullOrEmpty()) {
            view.visibility = View.GONE
        } else {
            view.setOnClickListener { open(value) }
        }
    }

    private fun launchEmailClient(email: String) {
        startSafely(Intent(Intent.ACTION_SENDTO, "mailto:$email".toUri()))
    }

    private fun launchWebpage(website: String) {
        startSafely(Intent(Intent.ACTION_VIEW, website.toUri()))
    }

    private fun startSafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "no app can open $intent", e)
        }
    }

    companion object {
        private const val TAG = "StickerPackInfoActivity"

        fun newIntent(context: Context, packId: String): Intent =
            Intent(context, StickerPackInfoActivity::class.java).putExtra(EXTRA_STICKER_PACK_ID, packId)
    }
}
