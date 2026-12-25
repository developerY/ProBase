package com.zoewave.probase.zoebrew.features.account

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.model.SupportCase
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import com.zoewave.probase.zoebrew.model.SupportIssueType

@Composable
fun SupportScreen(
    uiState: SupportUiState,
    onEvent: (SupportEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    var issue by rememberSaveable { mutableStateOf<SupportIssueType?>(null) }
    var notes by rememberSaveable { mutableStateOf("") }
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "Help & Support", onBackClick = { navTo(ZoeBrewRoute.Back) }) },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ZoeBrewNotice(
                "Requests are only saved on this phone for now, and nobody at ZoeBrew receives them. " +
                    "For help with an order, speak to the store.",
                tone = NoticeTone.WARNING
            )
            if (uiState.savedCaseId != null) {
                ZoeBrewNotice("Saved as ${uiState.savedCaseId}.")
            } else {
                ZoeBrewCard {
                    ZoeBrewSectionTitle(if (uiState.orderNumber != null) "What went wrong with ${uiState.orderNumber}?" else "What do you need help with?")
                    SupportIssueType.entries.forEach { type ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .selectable(type == issue, role = Role.RadioButton, onClick = { issue = type }),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(selected = type == issue, onClick = null)
                            Text(type.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    ZoeBrewTextField(notes, { notes = it }, "Details (optional)", singleLine = false)
                    ZoeBrewPrimaryButton("Save Request", { issue?.let { onEvent(SupportEvent.Submit(uiState.orderNumber, it, notes)) } }, enabled = issue != null)
                }
            }
            if (uiState.cases.isNotEmpty()) {
                ZoeBrewSectionTitle("Your Requests")
                uiState.cases.forEach { case ->
                    ZoeBrewCard {
                        Text(listOfNotNull(case.caseId, case.orderNumber).joinToString(" · "), style = MaterialTheme.typography.titleSmall)
                        Text(case.issueType.label, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${case.statusLabel} · ${formatDateTime(case.createdAtEpochMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZoeBrewPalette.MutedText
                        )
                    }
                }
            }
        }
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SupportScreenPreview() {
    ZoeBrewTheme {
        SupportScreen(uiState = SupportUiState(orderNumber = "ZB-1043A98C"), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SupportScreenSavedPreview() {
    ZoeBrewTheme {
        SupportScreen(
            uiState = SupportUiState(
                cases = listOf(
                    SupportCase("CASE-1", "ZB-1043A98C", SupportIssueType.MISSING_OR_WRONG_ITEM, "", "Saved on this phone · not sent yet", 1_766_535_000_000L)
                ),
                savedCaseId = "CASE-1"
            ),
            onEvent = {}, navTo = {}
        )
    }
}

// endregion
