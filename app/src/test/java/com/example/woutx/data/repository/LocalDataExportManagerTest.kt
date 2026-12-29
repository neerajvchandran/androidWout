package com.example.woutx.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalDataExportManagerTest {
    @Test
    fun csvCellPrefixesFormulaLikeValues() {
        listOf("=1+1", "+1", "-1", "@SUM(A1:A2)", " \t=1+1").forEach { value ->
            assertEquals("\"'$value\"", csvCell(value))
        }
    }

    @Test
    fun csvCellPreservesNormalCsvEscaping() {
        assertEquals("\"Press, \"\"hard\"\"\"", csvCell("Press, \"hard\""))
        assertEquals("\"  workout\"", csvCell("  workout"))
    }
}
