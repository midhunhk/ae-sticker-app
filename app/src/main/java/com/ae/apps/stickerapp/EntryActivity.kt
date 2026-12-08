/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.lifecycle.lifecycleScope
import com.ae.apps.stickerapp.databinding.ActivityEntryBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Launcher screen: loads the packs, then opens the list, or the pack itself when there is one */
class EntryActivity : BaseActivity() {

    private lateinit var binding: ActivityEntryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEntryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        noTransition(Activity.OVERRIDE_TRANSITION_OPEN)

        lifecycleScope.launch {
            try {
                showStickerPacks(repository.packs())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showErrorMessage(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private fun showStickerPacks(packs: List<StickerPack>) {
        binding.entryActivityProgress.visibility = View.GONE
        val intent = if (packs.size > 1) {
            StickerPackListActivity.newIntent(this)
        } else {
            StickerPackDetailsActivity.newIntent(this, packs.first().identifier, showUpButton = false)
        }
        startActivity(intent)
        finish()
        noTransition(Activity.OVERRIDE_TRANSITION_CLOSE)
    }

    private fun showErrorMessage(errorMessage: String) {
        binding.entryActivityProgress.visibility = View.GONE
        Log.e(TAG, "error fetching sticker packs, $errorMessage")
        binding.errorMessage.text = getString(R.string.error_message, errorMessage)
    }

    private fun noTransition(type: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(type, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private companion object {
        const val TAG = "EntryActivity"
    }
}
