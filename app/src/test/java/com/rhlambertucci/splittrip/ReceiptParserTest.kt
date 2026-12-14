package com.rhlambertucci.splittrip

import com.rhlambertucci.splittrip.util.ReceiptParser
import com.rhlambertucci.splittrip.util.TripDateUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ReceiptParserTest {

    @Test
    fun parsesBrazilianReceiptItemsAndTotal() {
        val sample = """
            SUPERMERCADO PRAIA LTDA
            CNPJ 12.345.678/0001-90
            PICANHA BOVINA KG  89,90
            CERVEJA LATA 12UN  47,88
            CARVAO 5KG         24,50
            SUBTOTAL           162,28
            VALOR TOTAL        162,28
            PIX                162,28
        """.trimIndent()

        val result = ReceiptParser.parse(sample)
        assertEquals(3, result.items.size)
        assertEquals("PICANHA BOVINA KG", result.items[0].name)
        assertEquals(89.90, result.items[0].price, 0.001)
        assertNotNull(result.detectedTotal)
        assertEquals(162.28, result.detectedTotal!!, 0.001)
    }

    @Test
    fun dateAndDecimalHelpersHandlePtBrFormats() {
        assertEquals("2026-12-28", TripDateUtil.parseBrOrIsoToIso("28/12/2026"))
        assertEquals("28/12 – 03/01", TripDateUtil.formatDateRange("2026-12-28", 7))
        assertEquals(125.50, TripDateUtil.parseDecimalInput("R$ 125,50")!!, 0.001)
        assertEquals(1250.75, TripDateUtil.parseDecimalInput("1.250,75")!!, 0.001)
        assertEquals("R$ 1.250,75", TripDateUtil.formatBrl(1250.75))
    }
}
