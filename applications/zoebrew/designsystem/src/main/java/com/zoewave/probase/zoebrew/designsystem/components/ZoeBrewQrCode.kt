package com.zoewave.probase.zoebrew.designsystem.components

import androidx.compose.foundation.layout.size
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.math.ceil

private const val QUIET_ZONE_MODULES = 4

/** Scannable QR code for an opaque token. Never pass customer or payment data (Spec §15.4). */
@Composable
fun ZoeBrewQrCode(
    token: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(token) {
        QRCodeWriter().encode(
            token, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to QUIET_ZONE_MODULES)
        )
    }
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val cell = size.width / matrix.width
        // Rounding up hides hairline gaps between neighbouring modules.
        val drawn = Size(ceil(cell), ceil(cell))
        for (row in 0 until matrix.height) {
            for (column in 0 until matrix.width) {
                if (matrix[column, row]) drawRect(Color.Black, Offset(column * cell, row * cell), drawn)
            }
        }
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewQrCodePreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewQrCode("ZB-PKP-PREVIEW", "Pickup QR code", Modifier.size(150.dp))
    }
}

// endregion
