package com.zoewave.probase.zoebrew.features.orders

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.zoewave.probase.zoebrew.model.navigation.QrScanPurpose

/**
 * Scans with Google Play services' own scanner, which needs no camera permission in this app.
 * Typing the code always works too, for phones without Play services or with a damaged code.
 */
@Composable
fun QrScannerScreen(
    uiState: QrScannerUiState,
    onEvent: (QrScannerEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var code by remember { mutableStateOf("") }
    val isArrival = uiState.purpose == QrScanPurpose.DRIVE_THROUGH_ARRIVAL
    val orderId = uiState.targetOrderId

    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(if (isArrival) "Confirm Arrival" else "Table Code", { navTo(ZoeBrewRoute.Back) }) },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isArrival) {
                ZoeBrewNotice("Only scan when you are parked or fully stopped.", tone = NoticeTone.WARNING)
            }
            Text(
                if (isArrival) "Scan the code at the arrival point, or enter your 4-digit pickup code."
                else "Scan the code on your table, or type the code printed under it.",
                style = MaterialTheme.typography.bodyLarge
            )
            uiState.error?.let { ZoeBrewNotice(it, tone = NoticeTone.ERROR) }
            ZoeBrewPrimaryButton(
                text = "Scan QR Code",
                leadingIcon = ZoeBrewIcons.QrCode,
                enabled = !uiState.isWorking,
                onClick = {
                    val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
                    GmsBarcodeScanning.getClient(context, options).startScan()
                        .addOnSuccessListener { barcode ->
                            val value = barcode.rawValue
                            onEvent(
                                when {
                                    value.isNullOrBlank() -> QrScannerEvent.ScanFailed("That code couldn't be read.")
                                    orderId != null -> QrScannerEvent.ArrivalScanned(orderId, value)
                                    else -> QrScannerEvent.TableCodeSubmitted(value)
                                }
                            )
                        }
                        .addOnFailureListener { error ->
                            // Closing the scanner is reported as a failure too: CANCELLED from its X button,
                            // but only a generic INTERNAL from the Back gesture.
                            val wasClosed = (error as? MlKitException)?.errorCode in
                                setOf(MlKitException.CODE_SCANNER_CANCELLED, MlKitException.INTERNAL)
                            if (!wasClosed) {
                                onEvent(QrScannerEvent.ScanFailed("The scanner isn't available right now. Type the code instead."))
                            }
                        }
                }
            )
            ZoeBrewTextField(
                initialValue = code,
                onValueChange = { code = it },
                label = if (isArrival) "4-digit pickup code" else "Table code, e.g. ZB-TABLE-04"
            )
            Button(
                onClick = {
                    onEvent(
                        if (orderId != null) QrScannerEvent.PickupCodeEntered(orderId, code)
                        else QrScannerEvent.TableCodeSubmitted(code)
                    )
                },
                enabled = code.isNotBlank() && !uiState.isWorking
            ) { Text("Use This Code") }
        }
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun QrScannerScreenTablePreview() {
    ZoeBrewTheme {
        QrScannerScreen(uiState = QrScannerUiState(), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun QrScannerScreenArrivalErrorPreview() {
    ZoeBrewTheme {
        QrScannerScreen(
            uiState = QrScannerUiState(
                purpose = QrScanPurpose.DRIVE_THROUGH_ARRIVAL,
                targetOrderId = "preview",
                error = "That isn't the pickup code for this order."
            ),
            onEvent = {}, navTo = {}
        )
    }
}

// endregion
