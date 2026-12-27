package com.zoewave.probase.ashbike.wear

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Libraries can add permissions without anyone noticing. Every one that ships must be listed here. */
class WearManifestTest {

    @Test
    fun `the watch app ships only the permissions it uses`() {
        val manifest = File("build/intermediates/merged_manifest/debug").walk()
            .first { it.name == "AndroidManifest.xml" }
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifest)
            .getElementsByTagName("uses-permission")
        val shipped = (0 until nodes.length)
            .map { nodes.item(it).attributes.getNamedItem("android:name").nodeValue }
            .filterNot { it.endsWith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") }

        assertEquals(expected.sorted(), shipped.sorted())
    }

    private val expected = listOf(
        // Recording a ride
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACTIVITY_RECOGNITION",
        "android.permission.BODY_SENSORS",
        "android.permission.health.READ_HEART_RATE",
        "android.permission.FOREGROUND_SERVICE",
        "android.permission.FOREGROUND_SERVICE_HEALTH",
        "android.permission.FOREGROUND_SERVICE_LOCATION",
        "android.permission.POST_NOTIFICATIONS",
        "android.permission.WAKE_LOCK",
        // From Google and AndroidX libraries; none of these prompts the user
        "android.permission.ACCESS_NETWORK_STATE",
        "android.permission.INTERNET",
        "android.permission.RECEIVE_BOOT_COMPLETED",
        "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
        "com.google.android.providers.gsf.permission.READ_GSERVICES"
    )
}
