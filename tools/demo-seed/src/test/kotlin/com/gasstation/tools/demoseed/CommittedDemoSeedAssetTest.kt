package com.gasstation.tools.demoseed

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFailsWith

class CommittedDemoSeedAssetTest {
    private fun loadDocument(): DemoSeedDocument {
        val assetPath = requireNotNull(System.getProperty("demo.seed.asset.path")) {
            "demo.seed.asset.path must point to the committed asset"
        }
        return DemoSeedJsonWriter.gson.fromJson(
            File(assetPath).readText(Charsets.UTF_8),
            DemoSeedDocument::class.java,
        )
    }

    @Test
    fun `each petrol radius rejects a missing or altered example`() {
        val document = loadDocument()
        val target = document.queries.single { it.radiusMeters == 5000 && it.fuelType == "GASOLINE" }
        val row = target.stations.single { it.stationId == "DEMO-RTO-001" }
        val other = target.stations - row
        for (stations in listOf(
            other,
            target.stations + row,
            other + row.copy(name = "Changed"),
            other + row.copy(brandCode = "GSC"),
            other + row.copy(priceWon = row.priceWon + 1),
            other + row.copy(latitude = row.latitude + 0.01),
            other + row.copy(longitude = row.longitude + 0.01),
        )) {
            val altered = document.queries.map { if (it === target) it.copy(stations = stations) else it }
            assertFailsWith<IllegalArgumentException> { DemoSeedAssetVerifier.verify(document.copy(queries = altered)) }
        }
    }

    @Test
    fun `committed demo asset satisfies generator invariants`() {
        val document = loadDocument()
        val ids = setOf("DEMO-RTO-001", "DEMO-ETC-001")
        document.queries.forEach { query ->
            val samples = query.stations.filter { it.stationId in ids }
            if (query.fuelType == "GASOLINE") {
                check(samples.size == 2 && samples.map { it.stationId }.toSet() == ids)
                check(query.stations.minOf { it.priceWon } == 1968)
                samples.forEach { sample ->
                    val history = document.history.single { it.stationId == sample.stationId && it.fuelType == query.fuelType }
                    check(history.entries.last().priceWon == sample.priceWon)
                }
            } else {
                check(samples.isEmpty())
            }
        }
        DemoSeedAssetVerifier.verify(document)
    }
}
