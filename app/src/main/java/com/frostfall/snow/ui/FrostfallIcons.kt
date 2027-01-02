// Source: Miuix 0.9.4 (Apache-2.0). Keep these vector paths unchanged so the
// Miuix 0.9.5 symbol migration does not alter the existing settings icons.
package com.frostfall.snow.ui

import androidx.compose.foundation.Image
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Copyright 2025, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

object FrostfallIcons {



val ArrowRight: ImageVector
    get() {
        if (_arrowRight != null) return _arrowRight!!
        _arrowRight = ImageVector.Builder("ArrowRight", 10.dp, 16.dp, 10f, 16f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(1.65f, 1.469f)
                curveTo(1.929f, 1.19f, 2.381f, 1.19f, 2.66f, 1.469f)
                lineTo(8.721f, 7.53f)
                curveTo(9.0f, 7.809f, 9.0f, 8.261f, 8.721f, 8.54f)
                lineTo(2.66f, 14.601f)
                curveTo(2.381f, 14.88f, 1.929f, 14.88f, 1.65f, 14.601f)
                curveTo(1.371f, 14.322f, 1.371f, 13.87f, 1.65f, 13.591f)
                lineTo(7.205f, 8.035f)
                lineTo(1.65f, 2.479f)
                curveTo(1.371f, 2.2f, 1.371f, 1.748f, 1.65f, 1.469f)
                close()
            }
        }.build()
        return _arrowRight!!
    }

private var _arrowRight: ImageVector? = null

val Close2: ImageVector
    get() {
        if (_close2Regular != null) return _close2Regular!!
        _close2Regular = ImageVector.Builder(
            name = "Close2.Regular",
            defaultWidth = 24.0f.dp,
            defaultHeight = 24.0f.dp,
            viewportWidth = 1234.8f,
            viewportHeight = 1234.8f,
        ).apply {
            group(scaleY = -1.0f, translationY = 1234.8f) {
                addPath(
                    pathData = listOf(
                        PathNode.MoveTo(1115.9f, 600.9f),
                        PathNode.QuadTo(1115.9f, 725.9f, 1058.4f, 834.4f),
                        PathNode.QuadTo(1000.9f, 942.9f, 899.9f, 1011.9f),
                        PathNode.QuadTo(889.9f, 1018.9f, 877.4f, 1017.4f),
                        PathNode.QuadTo(864.9f, 1015.9f, 859.9f, 1006.9f),
                        PathNode.LineTo(845.9f, 984.9f),
                        PathNode.QuadTo(837.9f, 971.9f, 839.4f, 960.9f),
                        PathNode.QuadTo(840.9f, 949.9f, 852.9f, 940.9f),
                        PathNode.QuadTo(936.9f, 881.9f, 983.9f, 792.4f),
                        PathNode.QuadTo(1030.9f, 702.9f, 1030.9f, 600.9f),
                        PathNode.QuadTo(1030.9f, 488.9f, 975.4f, 393.9f),
                        PathNode.QuadTo(919.9f, 298.9f, 824.9f, 243.4f),
                        PathNode.QuadTo(729.9f, 187.9f, 617.9f, 187.9f),
                        PathNode.QuadTo(505.9f, 187.9f, 410.9f, 243.4f),
                        PathNode.QuadTo(315.9f, 298.9f, 260.4f, 393.9f),
                        PathNode.QuadTo(204.9f, 488.9f, 204.9f, 600.9f),
                        PathNode.QuadTo(204.9f, 697.9f, 247.4f, 784.9f),
                        PathNode.QuadTo(289.9f, 871.9f, 367.9f, 929.9f),
                        PathNode.QuadTo(380.9f, 939.9f, 384.9f, 950.9f),
                        PathNode.QuadTo(388.9f, 961.9f, 380.9f, 974.9f),
                        PathNode.LineTo(364.9f, 999.9f),
                        PathNode.QuadTo(358.9f, 1009.9f, 347.9f, 1011.4f),
                        PathNode.QuadTo(336.9f, 1012.9f, 326.9f, 1005.9f),
                        PathNode.QuadTo(225.9f, 931.9f, 172.4f, 827.4f),
                        PathNode.QuadTo(118.9f, 722.9f, 118.9f, 600.9f),
                        PathNode.QuadTo(118.9f, 465.9f, 185.9f, 351.4f),
                        PathNode.QuadTo(252.9f, 236.9f, 367.4f, 169.9f),
                        PathNode.QuadTo(481.9f, 102.9f, 617.9f, 102.9f),
                        PathNode.QuadTo(752.9f, 102.9f, 867.4f, 169.9f),
                        PathNode.QuadTo(981.9f, 236.9f, 1048.9f, 351.4f),
                        PathNode.QuadTo(1115.9f, 465.9f, 1115.9f, 600.9f),
                        PathNode.Close,
                        PathNode.MoveTo(660.9f, 565.9f),
                        PathNode.VerticalTo(1104.9f),
                        PathNode.QuadTo(660.9f, 1116.9f, 653.9f, 1124.4f),
                        PathNode.QuadTo(646.9f, 1131.9f, 631.9f, 1131.9f),
                        PathNode.HorizontalTo(603.9f),
                        PathNode.QuadTo(590.9f, 1131.9f, 583.4f, 1123.9f),
                        PathNode.QuadTo(575.9f, 1115.9f, 575.9f, 1104.9f),
                        PathNode.VerticalTo(565.9f),
                        PathNode.QuadTo(575.9f, 552.9f, 583.9f, 545.9f),
                        PathNode.QuadTo(591.9f, 538.9f, 604.9f, 538.9f),
                        PathNode.HorizontalTo(632.9f),
                        PathNode.QuadTo(645.9f, 538.9f, 653.4f, 545.9f),
                        PathNode.QuadTo(660.9f, 552.9f, 660.9f, 565.9f),
                        PathNode.Close,
                    ),
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    pathFillType = PathFillType.NonZero,
                )
            }
        }.build()
        return _close2Regular!!
    }

private var _close2Regular: ImageVector? = null

}

@Composable
fun FrostfallIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val painter = rememberVectorPainter(imageVector)
    val colorFilter = if (tint == Color.Unspecified) null else ColorFilter.tint(tint)
    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier
    }
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier.then(semantics),
        colorFilter = colorFilter,
        contentScale = ContentScale.Fit,
    )
}
