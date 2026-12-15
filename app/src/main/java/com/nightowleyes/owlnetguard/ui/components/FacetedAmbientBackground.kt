package com.nightowleyes.owlnetguard.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

@Composable
fun FacetedAmbientBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height

                val leftPrism = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.58f, 0f)
                    lineTo(w * 0.32f, h * 0.18f)
                    lineTo(0f, h * 0.12f)
                    close()
                }
                val rightPrism = Path().apply {
                    moveTo(w * 0.58f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.22f)
                    lineTo(w * 0.72f, h * 0.15f)
                    lineTo(w * 0.32f, h * 0.18f)
                    close()
                }
                val centerFacet = Path().apply {
                    moveTo(w * 0.32f, h * 0.18f)
                    lineTo(w * 0.72f, h * 0.15f)
                    lineTo(w * 0.52f, h * 0.28f)
                    close()
                }

                onDrawBehind {
                    drawPath(path = leftPrism, color = Color(0xFF161130))
                    drawPath(path = rightPrism, color = Color(0xFF121833))
                    drawPath(path = centerFacet, color = Color(0xFF191438).copy(alpha = 0.65f))
                }
            }
    )
}
