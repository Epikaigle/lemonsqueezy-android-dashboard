package com.epikaigle.lemondashboard

import org.junit.Assert.*
import org.junit.Test

class SnapshotCodecTest {
    @Test fun survivesRoundTripWithCustomerDetails() {
        val snapshot = Snapshot(
            listOf(Store("7", "Ma boutique")),
            listOf(Sale("order:1", "7", "Commande", "Produit", "paid", "EUR",
                1000, 100, 1090, 109, "2026-10-16T09:00:00Z", false,
                taxUsdCents = 180, taxName = "VAT", taxRate = 20.0, taxInclusive = true,
                userName = "Jean Dupont", userEmail = "jean@example.com",
                country = "FR", paymentMethod = "card")),
            listOf(Subscription("sub:1", "7", "Produit", "Mensuel", "active",
                "2026-11-16T00:00:00Z", "", false, 1090L,
                userName = "Jean Dupont", userEmail = "jean@example.com")),
            "2026-10-16T20:00:00Z", 0.92, "2026-10-16", "2026-10-16T20:00:00Z",
            licenseKeys = listOf(
                LicenseKey(
                    id = "key:1",
                    storeId = "7",
                    orderId = "100",
                    orderItemId = "200",
                    productId = "300",
                    key = "XXXX-YYYY-ZZZZ",
                    keyShort = "XXXX-...",
                    activationLimit = 3,
                    instancesCount = 1,
                    disabled = false,
                    status = "active",
                    expiresAt = "2027-10-16T00:00:00Z",
                    createdAt = "2026-10-16T09:00:00Z",
                    userName = "Jean Dupont",
                    userEmail = "jean@example.com"
                )
            ),
            historicalFx = mapOf("2026-10-28" to 0.89823, "2026-11-28" to 0.91266),
            enrichmentVersion = SnapshotCodec.CURRENT_ENRICHMENT_VERSION
        )
        val encoded = SnapshotCodec.encode(snapshot)
        assertTrue(encoded.contains("Jean Dupont"))
        assertTrue(encoded.contains("jean@example.com"))
        val decoded = SnapshotCodec.decode(encoded)
        assertEquals(snapshot, decoded)
        assertEquals(1, decoded.licenseKeys.size)
        assertEquals("XXXX-YYYY-ZZZZ", decoded.licenseKeys.first().key)
        assertEquals("Jean Dupont", decoded.licenseKeys.first().userName)
        assertEquals("jean@example.com", decoded.licenseKeys.first().userEmail)
    }

    @Test fun oldCacheWithoutNewFieldsCanStillBeRead() {
        val snapshot = Snapshot(emptyList(), listOf(
            Sale("order:1", "1", "Commande", "App", "paid", "USD",
                1000, 0, 1000, 0, "2026-10-16T12:00:00Z", false)), emptyList(), "2026-10-16T13:00:00Z")
        val oldJson = org.json.JSONObject(SnapshotCodec.encode(snapshot))
        oldJson.remove("lastFullSyncAt")
        oldJson.remove("licenseKeys")
        oldJson.remove("historicalFx")
        oldJson.remove("enrichmentVersion")
        oldJson.getJSONArray("sales").getJSONObject(0).apply {
            remove("refundedAt")
            listOf("subtotalCents", "discountCents", "taxCents", "subtotalUsdCents",
                "discountUsdCents", "taxUsdCents", "taxName", "taxRate", "taxInclusive",
                "country", "paymentMethod")
                .forEach { remove(it) }
        }
        val restored = SnapshotCodec.decode(oldJson.toString())
        assertEquals("", restored.lastFullSyncAt)
        assertEquals("", restored.sales.first().refundedAt)
        assertEquals("", restored.sales.first().country)
        assertEquals("", restored.sales.first().paymentMethod)
        assertNull(restored.sales.first().taxUsdCents)
        assertTrue(restored.licenseKeys.isEmpty())
        assertTrue(restored.historicalFx.isEmpty())
        assertEquals(1, restored.enrichmentVersion)
    }
}
