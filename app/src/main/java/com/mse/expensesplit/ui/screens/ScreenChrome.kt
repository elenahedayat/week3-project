package com.mse.expensesplit.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mse.expensesplit.ui.theme.Dimens

/** Material's ArrowBack glyph is 16x16dp; the Figma back glyph is 15x14dp. */
private const val BackGlyphScaleX = 15f / 16f
private const val BackGlyphScaleY = 14f / 16f

/** Shifts only the glyph right to match the Figma back icon position. */
private val BackGlyphOffset = 0.5.dp

/**
 * Top bar shared by the group screens: a 48dp back button followed by a
 * title-large screen title, matching the Figma "Add expense" and "Receipt"
 * app bars.
 */
@Composable
internal fun BackTitleTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(Dimens.RowHeight)
            .padding(start = Dimens.spacingSm, end = Dimens.spacingMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(Dimens.ButtonHeight),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                modifier = Modifier.graphicsLayer {
                    scaleX = BackGlyphScaleX
                    scaleY = BackGlyphScaleY
                    translationX = BackGlyphOffset.toPx()
                },
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.width(Dimens.spacingMd))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Bottom action area shared by the group screens. Holds one full-width
 * primary action pinned 16dp above the bottom edge, matching the Figma
 * "Save expense" and "Add expense" buttons.
 */
@Composable
internal fun BottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            modifier = Modifier.padding(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = Dimens.spacingMd,
                bottom = Dimens.spacingMd,
            ),
        ) {
            content()
        }
    }
}

/**
 * Safe fallback shown when the requested group id does not exist in the
 * in-memory store. Keeps the back action available instead of crashing.
 */
@Composable
internal fun MissingGroupScreen(
    title: String,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { BackTitleTopBar(title = title, onBack = onBack) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Dimens.ScreenPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Group not found.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}
