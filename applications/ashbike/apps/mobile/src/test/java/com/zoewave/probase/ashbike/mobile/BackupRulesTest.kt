package com.zoewave.probase.ashbike.mobile

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The privacy policy says nothing is backed up. Profile and settings live in DataStore, under files/. */
class BackupRulesTest {

    private val everything = setOf(
        "root", "file", "database", "sharedpref", "external",
        "device_root", "device_file", "device_database", "device_sharedpref"
    )

    @Test
    fun `phone and watch exclude all app data from backup and transfer`() {
        for (app in listOf(".", "../wear")) {
            assertEquals(everything, excluded("$app/src/main/res/xml/backup_rules.xml", "full-backup-content"))
            for (section in listOf("cloud-backup", "device-transfer")) {
                assertEquals(everything, excluded("$app/src/main/res/xml/data_extraction_rules.xml", section))
            }
        }
    }

    private fun excluded(path: String, section: String): Set<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))
        val children = document.getElementsByTagName(section).item(0).childNodes
        return (0 until children.length).map { children.item(it) }
            .filter { it.nodeName == "exclude" && it.attributes.getNamedItem("path").nodeValue == "." }
            .map { it.attributes.getNamedItem("domain").nodeValue }
            .toSet()
    }
}
