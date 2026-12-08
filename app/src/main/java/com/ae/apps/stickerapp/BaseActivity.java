/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;

public abstract class BaseActivity extends AppCompatActivity {
    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    /**
     * Called after every setContentView. Android 15+ always draws apps edge-to-edge when they
     * target SDK 35 or higher, so enable it on all versions and keep the content clear of the
     * system bars: the toolbar extends under the status bar, the rest of the layout is padded.
     */
    @Override
    public void onContentChanged() {
        super.onContentChanged();
        final ViewGroup content = findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) {
            return;
        }
        final View root = content.getChildAt(0);
        final Toolbar toolbar = findToolbar(root);

        // The toolbar is dark pink in both themes, so it needs light status bar icons
        EdgeToEdge.enable(this, toolbar != null
                ? SystemBarStyle.dark(Color.TRANSPARENT)
                : SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT));

        final int rootLeft = root.getPaddingLeft();
        final int rootTop = root.getPaddingTop();
        final int rootRight = root.getPaddingRight();
        final int rootBottom = root.getPaddingBottom();
        final int toolbarTop = toolbar != null ? toolbar.getPaddingTop() : 0;

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            final Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            if (toolbar != null) {
                toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                        toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            }
            view.setPadding(rootLeft + bars.left,
                    rootTop + (toolbar != null ? 0 : bars.top),
                    rootRight + bars.right,
                    rootBottom + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    @Nullable
    private static Toolbar findToolbar(@NonNull View root) {
        // The pack list screen gives the included toolbar its own id
        View view = root.findViewById(R.id.app_toolbar);
        if (!(view instanceof Toolbar)) {
            view = root.findViewById(R.id.include);
        }
        return view instanceof Toolbar ? (Toolbar) view : null;
    }

    public static final class MessageDialogFragment extends DialogFragment {
        private static final String ARG_TITLE_ID = "title_id";
        private static final String ARG_MESSAGE = "message";

        public static DialogFragment newInstance(@StringRes int titleId, String message) {
            DialogFragment fragment = new MessageDialogFragment();
            Bundle arguments = new Bundle();
            arguments.putInt(ARG_TITLE_ID, titleId);
            arguments.putString(ARG_MESSAGE, message);
            fragment.setArguments(arguments);
            return fragment;
        }

        @NonNull
        @Override
        public Dialog onCreateDialog(Bundle savedInstanceState) {
            assert getArguments() != null;
            @StringRes final int title = getArguments().getInt(ARG_TITLE_ID);
            String message = getArguments().getString(ARG_MESSAGE);

            AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(getActivity())
                    .setMessage(message)
                    .setCancelable(true)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> dismiss());

            if (title != 0) {
                dialogBuilder.setTitle(title);
            }
            return dialogBuilder.create();
        }
    }
}
