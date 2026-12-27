package com.zoewave.probase.ashbike.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.zoewave.probase.ashbike.features.main.PrivacyPolicy

/** Opened by Android's permission settings to explain how AshBike uses heart rate. */
class PrivacyInfoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
                item { ListHeader { Text(stringResource(R.string.applications_ashbike_apps_wear_privacy_title)) } }
                item {
                    Text(
                        text = stringResource(R.string.applications_ashbike_apps_wear_privacy_body, PrivacyPolicy.URL),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
