package com.example.ui.adaptive

import android.app.Activity
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

sealed interface FoldablePosture {
    data object Normal : FoldablePosture
    data class Tabletop(val hingeBounds: Rect) : FoldablePosture
    data class Book(val hingeBounds: Rect) : FoldablePosture
    data class FlatSeparating(val hingeBounds: Rect) : FoldablePosture
}

@Composable
fun rememberFoldablePosture(): State<FoldablePosture> {
    val context = LocalContext.current
    val activity = context as? Activity
    return produceState<FoldablePosture>(initialValue = FoldablePosture.Normal, key1 = activity) {
        if (activity == null) return@produceState
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .collect { layoutInfo ->
                val fold = layoutInfo.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull()
                value = when {
                    fold == null -> FoldablePosture.Normal
                    fold.state == FoldingFeature.State.HALF_OPENED &&
                        fold.orientation == FoldingFeature.Orientation.HORIZONTAL ->
                        FoldablePosture.Tabletop(fold.bounds)
                    fold.state == FoldingFeature.State.HALF_OPENED &&
                        fold.orientation == FoldingFeature.Orientation.VERTICAL ->
                        FoldablePosture.Book(fold.bounds)
                    fold.isSeparating ->
                        FoldablePosture.FlatSeparating(fold.bounds)
                    else -> FoldablePosture.Normal
                }
            }
    }
}
