package com.zoewave.probase.zoebrew.designsystem.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight bespoke vector icon set for ZoeBrew avoiding heavy deprecated Material icon packs.
 */
object ZoeBrewIcons {

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 2f,
        block: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    val Home: ImageVector by lazy {
        strokeIcon("Home") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                verticalLineTo(20f)
                horizontalLineTo(15f)
                verticalLineTo(14f)
                horizontalLineTo(9f)
                verticalLineTo(20f)
                horizontalLineTo(3f)
                close()
            }
        }
    }

    val Cup: ImageVector by lazy {
        strokeIcon("Cup") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                horizontalLineTo(17f)
                verticalLineTo(13f)
                curveTo(17f, 16.5f, 14.5f, 18.5f, 10.5f, 18.5f)
                curveTo(6.5f, 18.5f, 4f, 16.5f, 4f, 13f)
                close()
                moveTo(17f, 8f)
                horizontalLineTo(19.5f)
                curveTo(20.8f, 8f, 21.5f, 9f, 21.5f, 10.5f)
                curveTo(21.5f, 12f, 20.8f, 13f, 19.5f, 13f)
                horizontalLineTo(17f)
                moveTo(4f, 21f)
                horizontalLineTo(18f)
            }
        }
    }

    val Receipt: ImageVector by lazy {
        strokeIcon("Receipt") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 3f)
                horizontalLineTo(18f)
                verticalLineTo(21f)
                lineTo(15f, 19f)
                lineTo(12f, 21f)
                lineTo(9f, 19f)
                lineTo(6f, 21f)
                close()
                moveTo(9f, 8f)
                horizontalLineTo(15f)
                moveTo(9f, 12f)
                horizontalLineTo(15f)
                moveTo(9f, 16f)
                horizontalLineTo(13f)
            }
        }
    }

    val Tag: ImageVector by lazy {
        strokeIcon("Tag") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 12f)
                verticalLineTo(4f)
                horizontalLineTo(11f)
                lineTo(21f, 14f)
                lineTo(13f, 22f)
                close()
                moveTo(7.5f, 7.5f)
                lineTo(7.55f, 7.55f)
            }
        }
    }

    val Person: ImageVector by lazy {
        strokeIcon("Person") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 11f)
                curveTo(14.2f, 11f, 16f, 9.2f, 16f, 7f)
                curveTo(16f, 4.8f, 14.2f, 3f, 12f, 3f)
                curveTo(9.8f, 3f, 8f, 4.8f, 8f, 7f)
                curveTo(8f, 9.2f, 9.8f, 11f, 12f, 11f)
                moveTo(5f, 20f)
                curveTo(5f, 16.5f, 8f, 14f, 12f, 14f)
                curveTo(16f, 14f, 19f, 16.5f, 19f, 20f)
            }
        }
    }

    val Car: ImageVector by lazy {
        strokeIcon("Car") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 11f)
                lineTo(7f, 6f)
                horizontalLineTo(17f)
                lineTo(19f, 11f)
                moveTo(3f, 11f)
                horizontalLineTo(21f)
                verticalLineTo(17f)
                horizontalLineTo(3f)
                close()
                moveTo(5f, 17f)
                verticalLineTo(19f)
                moveTo(19f, 17f)
                verticalLineTo(19f)
                moveTo(7f, 14f)
                horizontalLineTo(7.1f)
                moveTo(17f, 14f)
                horizontalLineTo(17.1f)
            }
        }
    }

    val Storefront: ImageVector by lazy {
        strokeIcon("Storefront") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f)
                horizontalLineTo(20f)
                lineTo(21.5f, 9f)
                horizontalLineTo(2.5f)
                close()
                moveTo(4f, 9f)
                verticalLineTo(20f)
                horizontalLineTo(20f)
                verticalLineTo(9f)
                moveTo(10f, 20f)
                verticalLineTo(14f)
                horizontalLineTo(14f)
                verticalLineTo(20f)
            }
        }
    }

    val LocationPin: ImageVector by lazy {
        strokeIcon("LocationPin") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                curveTo(12f, 21f, 18f, 15.2f, 18f, 10f)
                curveTo(18f, 6.7f, 15.3f, 4f, 12f, 4f)
                curveTo(8.7f, 4f, 6f, 6.7f, 6f, 10f)
                curveTo(6f, 15.2f, 12f, 21f, 12f, 21f)
                moveTo(12f, 12f)
                curveTo(13.1f, 12f, 14f, 11.1f, 14f, 10f)
                curveTo(14f, 8.9f, 13.1f, 8f, 12f, 8f)
                curveTo(10.9f, 8f, 10f, 8.9f, 10f, 10f)
                curveTo(10f, 11.1f, 10.9f, 12f, 12f, 12f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(11f, 18f)
                curveTo(14.87f, 18f, 18f, 14.87f, 18f, 11f)
                curveTo(18f, 7.13f, 14.87f, 4f, 11f, 4f)
                curveTo(7.13f, 4f, 4f, 7.13f, 4f, 11f)
                curveTo(4f, 14.87f, 7.13f, 18f, 11f, 18f)
                moveTo(16.2f, 16.2f)
                lineTo(20f, 20f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        strokeIcon("ArrowBack") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val ArrowForward: ImageVector by lazy {
        strokeIcon("ArrowForward") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
                moveTo(13f, 6f)
                lineTo(19f, 12f)
                lineTo(13f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
            }
        }
    }

    val ShoppingBag: ImageVector by lazy {
        strokeIcon("ShoppingBag") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 8f)
                horizontalLineTo(18f)
                lineTo(19f, 20f)
                horizontalLineTo(5f)
                close()
                moveTo(9f, 8f)
                curveTo(9f, 5.8f, 10.3f, 4f, 12f, 4f)
                curveTo(13.7f, 4f, 15f, 5.8f, 15f, 8f)
            }
        }
    }

    val Star: ImageVector by lazy {
        strokeIcon("Star") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                lineTo(14.6f, 8.8f)
                lineTo(20.5f, 9.6f)
                lineTo(16.2f, 13.8f)
                lineTo(17.2f, 19.6f)
                lineTo(12f, 16.9f)
                lineTo(6.8f, 19.6f)
                lineTo(7.8f, 13.8f)
                lineTo(3.5f, 9.6f)
                lineTo(9.4f, 8.8f)
                close()
            }
        }
    }

    val QrCode: ImageVector by lazy {
        strokeIcon("QrCode") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                horizontalLineTo(14f)
                close()
                moveTo(4f, 14f)
                horizontalLineTo(10f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 14f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                moveTo(17f, 20f)
                horizontalLineTo(20f)
                verticalLineTo(17f)
            }
        }
    }

    val HeartOutline: ImageVector by lazy {
        strokeIcon("HeartOutline") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20.5f)
                curveTo(12f, 20.5f, 4f, 15f, 4f, 9.2f)
                curveTo(4f, 6.4f, 6.2f, 4.5f, 8.6f, 4.5f)
                curveTo(10.3f, 4.5f, 11.4f, 5.4f, 12f, 6.6f)
                curveTo(12.6f, 5.4f, 13.7f, 4.5f, 15.4f, 4.5f)
                curveTo(17.8f, 4.5f, 20f, 6.4f, 20f, 9.2f)
                curveTo(20f, 15f, 12f, 20.5f, 12f, 20.5f)
            }
        }
    }

    val HeartFilled: ImageVector by lazy {
        strokeIcon("HeartFilled") {
            path(
                fill = SolidColor(Color.Black)
            ) {
                moveTo(12f, 20.5f)
                curveTo(12f, 20.5f, 4f, 15f, 4f, 9.2f)
                curveTo(4f, 6.4f, 6.2f, 4.5f, 8.6f, 4.5f)
                curveTo(10.3f, 4.5f, 11.4f, 5.4f, 12f, 6.6f)
                curveTo(12.6f, 5.4f, 13.7f, 4.5f, 15.4f, 4.5f)
                curveTo(17.8f, 4.5f, 20f, 6.4f, 20f, 9.2f)
                curveTo(20f, 15f, 12f, 20.5f, 12f, 20.5f)
            }
        }
    }

    val AcademyCap: ImageVector by lazy {
        strokeIcon("AcademyCap") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 9f)
                lineTo(12f, 4.5f)
                lineTo(22f, 9f)
                lineTo(12f, 13.5f)
                close()
                moveTo(6f, 11.5f)
                verticalLineTo(16.5f)
                curveTo(6f, 18.2f, 8.7f, 19.5f, 12f, 19.5f)
                curveTo(15.3f, 19.5f, 18f, 18.2f, 18f, 16.5f)
                verticalLineTo(11.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("Lock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 11f)
                horizontalLineTo(18f)
                verticalLineTo(20f)
                horizontalLineTo(6f)
                close()
                moveTo(8.5f, 11f)
                verticalLineTo(7.5f)
                curveTo(8.5f, 5.5f, 10f, 4f, 12f, 4f)
                curveTo(14f, 4f, 15.5f, 5.5f, 15.5f, 7.5f)
                verticalLineTo(11f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        strokeIcon("CheckCircle") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                moveTo(8.5f, 12.2f)
                lineTo(11f, 14.7f)
                lineTo(15.8f, 9.5f)
            }
        }
    }

    val InfoCircle: ImageVector by lazy {
        strokeIcon("InfoCircle") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 21f)
                curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                moveTo(12f, 16f)
                verticalLineTo(11.5f)
                moveTo(12f, 8f)
                horizontalLineTo(12.05f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 15.9f, 19.6f, 12f, 21f)
                curveTo(8.1f, 19.6f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
            }
        }
    }

    val CreditCard: ImageVector by lazy {
        strokeIcon("CreditCard") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                verticalLineTo(18f)
                horizontalLineTo(3f)
                close()
                moveTo(3f, 10f)
                horizontalLineTo(21f)
                moveTo(7f, 14.5f)
                horizontalLineTo(11f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("Bell") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 15f)
                verticalLineTo(10f)
                curveTo(18f, 6.7f, 15.3f, 4f, 12f, 4f)
                curveTo(8.7f, 4f, 6f, 6.7f, 6f, 10f)
                verticalLineTo(15f)
                lineTo(4f, 17f)
                horizontalLineTo(20f)
                close()
                moveTo(10f, 20f)
                curveTo(10.5f, 20.8f, 11.2f, 21f, 12f, 21f)
                curveTo(12.8f, 21f, 13.5f, 20.8f, 14f, 20f)
            }
        }
    }

    val Headset: ImageVector by lazy {
        strokeIcon("Headset") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 13f)
                verticalLineTo(11f)
                curveTo(4f, 6.6f, 7.6f, 3f, 12f, 3f)
                curveTo(16.4f, 3f, 20f, 6.6f, 20f, 11f)
                verticalLineTo(15f)
                curveTo(20f, 17.8f, 17.8f, 20f, 15f, 20f)
                horizontalLineTo(13f)
                moveTo(4f, 12f)
                horizontalLineTo(7f)
                verticalLineTo(17f)
                horizontalLineTo(4f)
                close()
                moveTo(17f, 12f)
                horizontalLineTo(20f)
                verticalLineTo(17f)
                horizontalLineTo(17f)
                close()
            }
        }
    }

    val BotanicalLeaf: ImageVector by lazy {
        strokeIcon("BotanicalLeaf") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20f)
                curveTo(7.5f, 20f, 5f, 16.5f, 5f, 12.5f)
                curveTo(5f, 8f, 12f, 3.5f, 12f, 3.5f)
                curveTo(12f, 3.5f, 19f, 8f, 19f, 12.5f)
                curveTo(19f, 16.5f, 16.5f, 20f, 12f, 20f)
                moveTo(12f, 9f)
                verticalLineTo(20f)
            }
        }
    }
}

val ZoeBrewIcons.CloudOff: ImageVector by lazy {
    ImageVector.Builder(
        name = "CloudOff",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(androidx.compose.ui.graphics.Color(0xFF1B3629)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(2f, 2f)
            lineTo(22f, 22f)
            moveTo(19.35f, 10.04f)
            curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
            curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
            curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f)
            curveTo(0f, 17.31f, 2.69f, 20f, 6f, 20f)
            lineTo(19f, 20f)
        }
    }.build()
}
