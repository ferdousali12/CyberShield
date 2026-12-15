package com.example.cybershield.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlReputationLookupTest {
    @Test
    fun filteredDomainIsFlagged() {
        val result = requireNotNull(UrlReputationLookup.classifyDomain(0, listOf("0.0.0.0")))
        assertTrue(result.blocked)
        assertEquals("cloudflare_dns", result.source)
    }

    @Test
    fun resolvedDomainIsReportedAsACompletedDomainCheck() {
        val result = requireNotNull(UrlReputationLookup.classifyDomain(0, listOf("192.0.2.10")))
        assertFalse(result.blocked)
        assertEquals("cloudflare_dns", result.source)
    }

    @Test
    fun unresolvedOrFailedLookupDoesNotProduceACleanReputation() {
        assertNull(UrlReputationLookup.classifyDomain(0, emptyList()))
        assertNull(UrlReputationLookup.classifyDomain(2, emptyList()))
        assertNull(UrlReputationLookup.classifyDomain(3, emptyList()))
    }
}
