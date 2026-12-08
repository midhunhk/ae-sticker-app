/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.DialogFragment

abstract class BaseActivity : AppCompatActivity() {

    protected val repository: StickerPackRepository
        get() = (application as StickerApp).repository

    // WhatsApp answers ENABLE_STICKER_PACK with RESULT_CANCELED and a validation_error extra when
    // it rejects a pack. Screens refresh the "added" state in onResume, after WhatsApp closes.
    private val addStickerPackLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_CANCELED) {
            val validationError = result.data?.getStringExtra(EXTRA_VALIDATION_ERROR) ?: return@registerForActivityResult
            if (BuildConfig.DEBUG) {
                // validation errors are for the developer, not for users
                MessageDialogFragment.newInstance(R.string.title_validation_error, validationError)
                    .show(supportFragmentManager, "validation error")
            }
            Log.e(TAG, "Validation failed: $validationError")
        }
    }

    /** Asks WhatsApp to add [pack]; shows a message when WhatsApp is not installed */
    protected fun addStickerPackToWhatsApp(pack: StickerPack) {
        val intent = Intent(ACTION_ENABLE_STICKER_PACK)
            .putExtra(EXTRA_STICKER_PACK_ID, pack.identifier)
            .putExtra(EXTRA_STICKER_PACK_AUTHORITY, BuildConfig.CONTENT_PROVIDER_AUTHORITY)
            .putExtra(EXTRA_STICKER_PACK_NAME, pack.name)
        try {
            addStickerPackLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_adding_sticker_pack, Toast.LENGTH_LONG).show()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    /**
     * Called after every setContentView. Android 15+ always draws apps edge-to-edge when they
     * target SDK 35 or higher, so enable it on all versions and keep the content clear of the
     * system bars: the toolbar extends under the status bar, the rest of the layout is padded.
     */
    override fun onContentChanged() {
        super.onContentChanged()
        val content = findViewById<ViewGroup>(android.R.id.content) ?: return
        val root = content.getChildAt(0) ?: return
        val toolbar = findToolbar(root)

        // The toolbar is dark pink in both themes, so it needs light status bar icons
        enableEdgeToEdge(
            statusBarStyle = if (toolbar != null) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
            },
        )

        val rootLeft = root.paddingLeft
        val rootTop = root.paddingTop
        val rootRight = root.paddingRight
        val rootBottom = root.paddingBottom
        val toolbarTop = toolbar?.paddingTop ?: 0

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            toolbar?.setPadding(toolbar.paddingLeft, toolbarTop + bars.top, toolbar.paddingRight, toolbar.paddingBottom)
            view.setPadding(
                rootLeft + bars.left,
                rootTop + if (toolbar != null) 0 else bars.top,
                rootRight + bars.right,
                rootBottom + bars.bottom,
            )
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun findToolbar(root: View): Toolbar? =
        // The pack list screen gives the included toolbar its own id
        (root.findViewById<View>(R.id.app_toolbar) as? Toolbar)
            ?: (root.findViewById<View>(R.id.include) as? Toolbar)

    class MessageDialogFragment : DialogFragment() {
        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
            val args = requireArguments()
            val builder = AlertDialog.Builder(requireContext())
                .setMessage(args.getString(ARG_MESSAGE))
                .setCancelable(true)
                .setPositiveButton(android.R.string.ok) { _, _ -> dismiss() }
            val title = args.getInt(ARG_TITLE_ID)
            if (title != 0) builder.setTitle(title)
            return builder.create()
        }

        companion object {
            private const val ARG_TITLE_ID = "title_id"
            private const val ARG_MESSAGE = "message"

            fun newInstance(@StringRes titleId: Int, message: String) = MessageDialogFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_TITLE_ID, titleId)
                    putString(ARG_MESSAGE, message)
                }
            }
        }
    }

    companion object {
        private const val TAG = "BaseActivity"

        // Do not change these: WhatsApp's interface for adding a pack
        private const val ACTION_ENABLE_STICKER_PACK = "com.whatsapp.intent.action.ENABLE_STICKER_PACK"
        const val EXTRA_STICKER_PACK_ID = "sticker_pack_id"
        private const val EXTRA_STICKER_PACK_AUTHORITY = "sticker_pack_authority"
        private const val EXTRA_STICKER_PACK_NAME = "sticker_pack_name"
        private const val EXTRA_VALIDATION_ERROR = "validation_error"
    }
}
