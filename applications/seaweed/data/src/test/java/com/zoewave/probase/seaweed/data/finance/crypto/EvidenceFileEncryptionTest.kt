package com.zoewave.probase.seaweed.data.finance.crypto

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class EvidenceFileEncryptionTest {

    private lateinit var context: Context
    private lateinit var encryptor: TinkStreamingFileEncryptor

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        encryptor = TinkStreamingFileEncryptor(context)
    }

    @Test
    fun `Two scans produce distinct encrypted files and zero temp files in cacheDir`() {
        val outputDir = File(context.filesDir, "evidence_images").apply { mkdirs() }
        val initialCacheFiles = context.cacheDir.listFiles()?.size ?: 0

        val doc1 = UUID.randomUUID().toString()
        val doc2 = UUID.randomUUID().toString()

        val raw1 = File(outputDir, "${doc1}_raw_page_1.enc")
        val clean1 = File(outputDir, "${doc1}_clean_page_1.enc")
        
        val raw2 = File(outputDir, "${doc2}_raw_page_1.enc")
        val clean2 = File(outputDir, "${doc2}_clean_page_1.enc")

        encryptor.encryptFile("data1".byteInputStream(), raw1, doc1, 1, "raw")
        encryptor.encryptFile("data2".byteInputStream(), clean1, doc1, 1, "clean")
        
        encryptor.encryptFile("data3".byteInputStream(), raw2, doc2, 1, "raw")
        encryptor.encryptFile("data4".byteInputStream(), clean2, doc2, 1, "clean")

        assertTrue(raw1.exists())
        assertTrue(clean1.exists())
        assertTrue(raw2.exists())
        assertTrue(clean2.exists())

        assertEquals(doc1, raw1.name.substringBefore("_raw"))
        assertEquals(doc2, raw2.name.substringBefore("_raw"))

        val finalCacheFiles = context.cacheDir.listFiles()?.size ?: 0
        assertEquals(initialCacheFiles, finalCacheFiles)
    }
}
