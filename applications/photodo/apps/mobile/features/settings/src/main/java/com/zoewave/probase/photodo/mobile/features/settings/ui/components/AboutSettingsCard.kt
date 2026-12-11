package com.zoewave.probase.photodo.mobile.features.settings.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.photodo.mobile.features.settings.R

@Composable
fun AboutSettingsCard(
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    appVersion: String,
    firebaseDeviceId: String,
    ageVerificationStatus: String,
    isAgeVerified: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val privacyPolicyUrl = stringResource(R.string.applications_photodo_apps_mobile_features_settings_privacy_policy_url)
    val eulaUrl = stringResource(R.string.applications_photodo_apps_mobile_features_settings_eula_url)

    Card(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .clickable { onExpandToggle() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(if (expanded) R.string.applications_photodo_apps_mobile_features_settings_collapse_content_description else R.string.applications_photodo_apps_mobile_features_settings_expand_content_description)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(16.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp))

                    // Version Information
                    Text(
                        text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_version_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = appVersion,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Firebase Device ID
                    Text(
                        text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_firebase_id_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val displayFirebaseId = when (firebaseDeviceId) {
                        "LOADING" -> stringResource(R.string.applications_photodo_apps_mobile_features_settings_status_loading)
                        "UNAVAILABLE" -> stringResource(R.string.applications_photodo_apps_mobile_features_settings_status_unavailable)
                        else -> firebaseDeviceId
                    }
                    Text(
                        text = displayFirebaseId,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_firebase_id_description),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText(
                                context.getString(R.string.applications_photodo_apps_mobile_features_settings_about_id_label_clipboard), 
                                displayFirebaseId
                            )
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, R.string.applications_photodo_apps_mobile_features_settings_about_id_copied, Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text(stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_copy_id))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // NEW: Regulatory Compliance Section
                    Text(
                        text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_regulatory_compliance_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    val displayAgeStatus = when (ageVerificationStatus) {
                        "NOT_APPLICABLE" -> stringResource(R.string.applications_photodo_apps_mobile_features_settings_status_not_applicable)
                        else -> ageVerificationStatus
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isAgeVerified) Icons.Default.CheckCircle else Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (isAgeVerified) Color(0xFF4CAF50) else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_age_verification_status_label),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = displayAgeStatus,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_age_verification_description),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Legal Section
                    Text(
                        text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_legal_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Text(
                        text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_privacy_policy),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { uriHandler.openUri(privacyPolicyUrl) }
                            .padding(vertical = 8.dp)
                            .fillMaxWidth()
                    )
                    
                    Text(
                        text = stringResource(R.string.applications_photodo_apps_mobile_features_settings_about_eula),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { uriHandler.openUri(eulaUrl) }
                            .padding(vertical = 8.dp)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}
