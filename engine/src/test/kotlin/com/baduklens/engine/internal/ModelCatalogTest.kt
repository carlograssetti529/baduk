package com.baduklens.engine.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModelCatalogTest {

    @Test
    fun `a network packed under its own name is found`() {
        assertEquals("net.bin.gz", ModelCatalog.packedName("net.bin.gz", setOf("net.bin.gz", "other.txt")))
    }

    @Test
    fun `a network that Android unpacked is found without its gz ending`() {
        assertEquals("net.bin", ModelCatalog.packedName("net.bin.gz", setOf("net.bin", "other.txt")))
    }

    @Test
    fun `a network that is not in the APK is left out`() {
        assertNull(ModelCatalog.packedName("net.bin.gz", setOf("other.txt")))
    }
}
