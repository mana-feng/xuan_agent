package com.xuan.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Minimalist 24dp line icons ported from open-source Lucide Icons (ISC/MIT). */
internal object HistoryIcons {
    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            circle(11f, 11f, 8f)
            moveTo(21f, 21f)
            lineTo(16.65f, 16.65f)
        }
    }

    val Sliders: ImageVector by lazy {
        strokeIcon("Sliders") {
            moveTo(21f, 4f); lineTo(14f, 4f)
            moveTo(10f, 4f); lineTo(3f, 4f)
            moveTo(21f, 12f); lineTo(12f, 12f)
            moveTo(8f, 12f); lineTo(3f, 12f)
            moveTo(21f, 20f); lineTo(16f, 20f)
            moveTo(12f, 20f); lineTo(3f, 20f)
            moveTo(14f, 2f); lineTo(14f, 6f)
            moveTo(8f, 10f); lineTo(8f, 14f)
            moveTo(16f, 18f); lineTo(16f, 22f)
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, true, true, 18.36f, 5.64f)
            lineTo(21f, 8f)
            moveTo(21f, 3f)
            lineTo(21f, 8f)
            lineTo(16f, 8f)
        }
    }

    val MoreVertical: ImageVector by lazy {
        ImageVector.Builder("MoreVertical", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                circle(12f, 5f, 1.25f)
                circle(12f, 12f, 1.25f)
                circle(12f, 19f, 1.25f)
            }
        }.build()
    }

    val Upload: ImageVector by lazy {
        strokeIcon("Upload") {
            moveTo(21f, 15f)
            lineTo(21f, 19f)
            arcTo(2f, 2f, 0f, false, true, 19f, 21f)
            lineTo(5f, 21f)
            arcTo(2f, 2f, 0f, false, true, 3f, 19f)
            lineTo(3f, 15f)
            moveTo(17f, 8f)
            lineTo(12f, 3f)
            lineTo(7f, 8f)
            moveTo(12f, 3f)
            lineTo(12f, 15f)
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download") {
            moveTo(21f, 15f)
            lineTo(21f, 19f)
            arcTo(2f, 2f, 0f, false, true, 19f, 21f)
            lineTo(5f, 21f)
            arcTo(2f, 2f, 0f, false, true, 3f, 19f)
            lineTo(3f, 15f)
            moveTo(7f, 10f)
            lineTo(12f, 15f)
            lineTo(17f, 10f)
            moveTo(12f, 15f)
            lineTo(12f, 3f)
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("Trash") {
            moveTo(3f, 6f); lineTo(21f, 6f)
            moveTo(19f, 6f)
            lineTo(19f, 20f)
            arcTo(2f, 2f, 0f, false, true, 17f, 22f)
            lineTo(7f, 22f)
            arcTo(2f, 2f, 0f, false, true, 5f, 20f)
            lineTo(5f, 6f)
            moveTo(8f, 6f)
            lineTo(8f, 4f)
            arcTo(2f, 2f, 0f, false, true, 10f, 2f)
            lineTo(14f, 2f)
            arcTo(2f, 2f, 0f, false, true, 16f, 4f)
            lineTo(16f, 6f)
            moveTo(10f, 11f); lineTo(10f, 17f)
            moveTo(14f, 11f); lineTo(14f, 17f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            moveTo(18f, 6f); lineTo(6f, 18f)
            moveTo(6f, 6f); lineTo(18f, 18f)
        }
    }

    val ChatBubble: ImageVector by lazy {
        strokeIcon("ChatBubble") {
            moveTo(21f, 15f)
            arcTo(2f, 2f, 0f, false, true, 19f, 17f)
            lineTo(7f, 17f)
            lineTo(3f, 21f)
            lineTo(3f, 5f)
            arcTo(2f, 2f, 0f, false, true, 5f, 3f)
            lineTo(19f, 3f)
            arcTo(2f, 2f, 0f, false, true, 21f, 5f)
            close()
        }
    }

    private fun strokeIcon(name: String, body: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = body,
            )
        }.build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, false, true, cx - r, cy)
        arcTo(r, r, 0f, false, true, cx + r, cy)
        close()
    }
}
