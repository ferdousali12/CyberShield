package com.example.cybershield.ui.password

import org.junit.Assert.assertEquals
import org.junit.Test

class EmailBreachDemoTest {
    @Test
    fun returnsOnlyResultsFromTheFictionalDataset() {
        assertEquals(DemoBreachResult.SIMULATED_MATCH, checkDemoBreach(" ALEX@EXAMPLE.COM "))
        assertEquals(DemoBreachResult.NO_SAMPLE_MATCH, checkDemoBreach("sam@example.com"))
        assertEquals(DemoBreachResult.INVALID, checkDemoBreach("not-an-email"))
    }
}
