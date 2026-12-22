package com.vknxworks.ridectrl.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvImportTest {
    private val car = Vehicle("v1", "City car", engine = EngineType.FOUR_STROKE)
    private val scooter = Vehicle("v2", "Scooter", engine = EngineType.ELECTRIC)
    private val o = CsvImport.Options("v1", miles = false, volume = CsvImport.Volume.LITRE, priceIsTotal = false)

    @Test fun ownExportComesBackUnchanged() {
        val data = AppData(
            vehicles = listOf(car, scooter),
            fuel = listOf(
                FuelEntry("a", "v1", "2026-03-01", 1000.0, 31.5, 1.7, 53.55, "Shell, north", true, notes = "=1+1 \"cold\""),
                FuelEntry("b", "v1", "2026-03-20", null, 10.0, null, null, "", false),
                FuelEntry("c", "v2", "2026-04-02", 420.0, 2.4, 0.3, 0.72, "", true, atHome = true),
            ),
        )
        val f = CsvImport.read(CsvExport.build(data, CsvExport.Log.FUEL, "EUR"))!!
        assertEquals(0, f.unreadable)
        assertEquals(false, f.miles)
        val p = CsvImport.plan(f, data.copy(fuel = emptyList()), o)
        assertEquals(data.fuel.map { it.copy(id = "") }, p.add.map { it.copy(id = "") })
        // And a second time nothing is added twice.
        val again = CsvImport.plan(f, data, o)
        assertEquals(0, again.add.size)
        assertEquals(3, again.already)
    }

    @Test fun semicolonsCommasAndDayFirst() {
        val f = CsvImport.read("Datum;Kilometerstand;Liter;Preis pro Liter;Betrag\n03.04.2025;12.345,5;40,02;1,799;71,99\n")!!
        val e = CsvImport.plan(f, AppData(vehicles = listOf(car)), o).add.single()
        assertEquals("2025-04-03", e.date)
        assertEquals(12345.5, e.odometer!!, 1e-9)
        assertEquals(40.02, e.litres, 1e-9)
        assertEquals(1.799, e.pricePerLitre!!, 1e-9)
        assertEquals(71.99, e.total!!, 1e-9)
        assertTrue(e.fullTank)
    }

    @Test fun oneDateSettlesTheOrder() {
        assertEquals("2025-04-03", CsvImport.read("date,odo,litres\n04/03/2025,1,5\n04/25/2025,2,5\n")!!.rows[0].date.toString())
        assertEquals("2025-03-04", CsvImport.read("date,odo,litres\n04/03/2025,1,5\n25/04/2025,2,5\n")!!.rows[0].date.toString())
        assertEquals("2025-04-03", CsvImport.read("date,odo,litres\n04/03/2025,1,5\n", monthFirst = true)!!.rows[0].date.toString())
    }

    @Test fun otherSectionsAroundTheLog() {
        val text = "\"## Vehicle\"\n\"Name\",\"Description\"\n\"Car\",\"\"\n\"## Log\"\n\"Data\",\"Odo (km)\",\"Fuel (litres)\",\"Full\",\"Price (optional)\",\"l/100km (optional)\",\"City (optional)\",\"Notes (optional)\"\n" +
            "\"2024-05-02 10:15\",\"500\",\"35.2\",\"1\",\"60.5\",\"6.1\",\"Ghent\",\"\"\n\"2024-05-20\",\"900\",\"20\",\"0\",\"35\",\"0\",\"\",\"\"\n\"## CostCategories\"\n\"1\",\"Service\"\n"
        val f = CsvImport.read(text)!!
        assertEquals(2, f.rows.size)
        assertEquals(0, f.unreadable)
        assertTrue(f.plainPrice)
        assertTrue(CsvImport.looksLikeTotal(f))
        val p = CsvImport.plan(f, AppData(vehicles = listOf(car)), o.copy(priceIsTotal = true))
        assertEquals(60.5, p.add[0].total!!, 1e-9)
        assertEquals(60.5 / 35.2, p.add[0].pricePerLitre!!, 1e-9)
        assertEquals("Ghent", p.add[0].station)
        assertFalse(p.add[1].fullTank)
    }

    @Test fun milesAndGallons() {
        val f = CsvImport.read("Date,Odometer (mi),Gallons,Price per gallon\n2025-01-02,100,10,3.5\n")!!
        assertEquals(true, f.miles)
        assertEquals(CsvImport.Volume.US_GALLON, f.volume)
        val e = CsvImport.plan(f, AppData(vehicles = listOf(car)), o.copy(miles = true, volume = CsvImport.Volume.US_GALLON)).add.single()
        assertEquals(160.9344, e.odometer!!, 1e-6)
        assertEquals(37.85411784, e.litres, 1e-6)
        assertEquals(35.0, e.total!!, 1e-9)
        assertEquals(3.5 / LITRES_PER_US_GAL, e.pricePerLitre!!, 1e-9)
    }

    @Test fun severalVehiclesGoByName() {
        val f = CsvImport.read("vehicle,date,litres\nCity car,2025-01-02,10\nOld van,2025-01-03,50\n")!!
        val p = CsvImport.plan(f, AppData(vehicles = listOf(car, scooter)), o)
        assertEquals(listOf("v1"), p.add.map { it.vehicleId })
        assertEquals(1, p.otherVehicle)
    }

    @Test fun notAFuelLog() {
        assertNull(CsvImport.read("hello"))
        assertNull(CsvImport.read(""))
        assertNull(CsvImport.read("name,brand,price\nPlug,NGK,5\n"))
        val f = CsvImport.read("date,litres\nsoon,5\n2025-02-30,5\n2025-02-03,\n2025-02-03,-4\n")!!
        assertEquals(0, f.rows.size)
        assertEquals(4, f.unreadable)
    }

    @Test fun electricUnits() {
        val s = com.vknxworks.ridectrl.data.settings.AppSettings()
        val f = Fmt(s, java.util.Locale.ENGLISH, electric = true)
        assertEquals("4.2 kWh", f.volume(4.2))
        assertEquals("3.5 kWh/100 km", f.consumption(3.5))
        assertEquals("28.6 km/kWh", f.economy(3.5))
        val mi = Fmt(s.copy(distance = com.vknxworks.ridectrl.data.settings.DistanceUnit.MI, volume = com.vknxworks.ridectrl.data.settings.VolumeUnit.US_GALLON), java.util.Locale.ENGLISH, electric = true)
        assertEquals("17.75 mi/kWh", mi.consumption(3.5))
        assertEquals(4.2, mi.litresToUser(4.2), 0.0)
    }

    @Test fun homeAndPublic() {
        val list = listOf(
            FuelEntry("a", "v2", "2026-01-01", litres = 2.0, total = 0.6, atHome = true),
            FuelEntry("b", "v2", "2026-01-02", litres = 2.0, atHome = true),
            FuelEntry("c", "v2", "2026-01-03", litres = 1.0, pricePerLitre = 0.7, atHome = false),
        )
        assertEquals(ChargePlace(4.0, 0.3), chargePlace(list, home = true))
        assertEquals(0.7, chargePlace(list, home = false)!!.perKwh!!, 1e-9)
        assertNull(chargePlace(list.take(1), home = false))
    }
}
