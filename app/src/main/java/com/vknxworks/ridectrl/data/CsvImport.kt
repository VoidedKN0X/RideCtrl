package com.vknxworks.ridectrl.data

import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

/**
 * Reads a fuel log from a spreadsheet file (CSV): RideCtrl's own export, or what another app or a spreadsheet wrote.
 * The columns are recognised by their names in the first row that has a date and an amount; nothing is guessed
 * without one. Reading changes nothing: [Plan] says what would be added, and [plan] leaves out what's already there.
 */
object CsvImport {
    const val MAX_BYTES = 5 * 1024 * 1024
    private const val MAX_ROWS = 20_000

    enum class Column { VEHICLE, DATE, ODOMETER, AMOUNT, KWH, UNIT_PRICE, KWH_PRICE, TOTAL, PRICE, FULL, RATIO, OIL_ML, OIL_COST, STATION, NOTES, AT_HOME }

    /** One line of the file, in the file's own units. */
    data class Row(
        val vehicle: String, val date: LocalDate, val odometer: Double?, val amount: Double, val electric: Boolean,
        val unitPrice: Double?, val total: Double?, val price: Double?, val full: Boolean,
        val ratio: Int?, val oilMl: Double?, val oilCost: Double?, val station: String, val notes: String, val atHome: Boolean?,
    )

    /**
     * @param unreadable lines without a usable date or amount
     * @param miles the odometer column says miles; null when it says nothing
     * @param plainPrice the file only has a column called "Price": it may be per litre or the total
     */
    data class File(val rows: List<Row>, val unreadable: Int, val miles: Boolean?, val volume: Volume?, val plainPrice: Boolean, val vehicles: List<String>)

    enum class Volume(val litres: Double) { LITRE(1.0), US_GALLON(LITRES_PER_US_GAL), UK_GALLON(LITRES_PER_UK_GAL) }

    /** What the user can change before importing. */
    data class Options(val vehicleId: String, val miles: Boolean, val volume: Volume, val priceIsTotal: Boolean)

    data class Plan(val add: List<FuelEntry>, val already: Int, val otherVehicle: Int)

    // ---------------------------------------------------------------- reading

    /** Cells of a CSV text, with quotes, doubled quotes and line breaks inside quotes; the separator is found by itself. */
    fun cells(text: String): List<List<String>> {
        val t = text.removePrefix("﻿")
        val sep = separator(t)
        val out = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        fun endCell() { row += clean(cell.toString()); cell.setLength(0) }
        fun endRow() { endCell(); if (row.any { it.isNotEmpty() }) out += row; row = mutableListOf() }
        while (i < t.length && out.size <= MAX_ROWS) {
            val ch = t[i]
            when {
                quoted && ch == '"' && t.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                quoted && ch == '"' -> quoted = false
                quoted -> cell.append(ch)
                ch == '"' && cell.isBlank() -> { cell.setLength(0); quoted = true }
                ch == sep -> endCell()
                ch == '\n' -> endRow()
                ch == '\r' -> Unit
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) endRow()
        return out
    }

    /** RideCtrl's own export puts an apostrophe before text a spreadsheet could run as a formula: take it off again. */
    private fun clean(s: String): String {
        val t = s.trim()
        return if (t.length > 1 && t[0] == '\'' && t[1] in "=+-@") t.drop(1) else t
    }

    private fun separator(t: String): Char {
        val head = t.lineSequence().filter { it.isNotBlank() }.take(20).toList()
        return listOf(',', ';', '\t').maxByOrNull { c -> head.count { l -> l.count { it == c } >= 2 } * 1000 + head.sumOf { l -> l.count { it == c } } } ?: ','
    }

    /** A column name without its unit, currency and punctuation: "Fuel (litres)" is "fuel", "price_per_litre_EUR" "price per litre eur". */
    private fun words(name: String): String =
        name.lowercase(Locale.ROOT).replace(Regex("\\((optional|[^)]*)\\)"), " ").replace(Regex("[^\\p{L}\\p{N}/]+"), " ").trim()

    internal fun column(name: String): Column? {
        val w = words(name)
        val all = name.lowercase(Locale.ROOT)
        fun has(vararg s: String) = s.any { it in w }
        fun starts(vararg s: String) = s.any { w == it || w.startsWith("$it ") }
        return when {
            w.isEmpty() -> null
            // Worked out by the other app (its own consumption): not a value of the fill.
            has("/100", "l/100", "mpg", "km/l", "verbrauch", "consumption", "verbruik", "consommation", "economy", "average") -> null
            starts("vehicle", "fahrzeug", "voertuig", "véhicule", "car", "bike") -> Column.VEHICLE
            starts("date", "data", "datum", "day", "fuelup date") -> Column.DATE
            has("odometer", "odo", "mileage", "kilometerstand", "km stand", "kilométrage", "compteur", "tachostand") || w == "km" || w == "miles" -> Column.ODOMETER
            has("oil cost", "ölkosten", "olie kost") -> Column.OIL_COST
            has("oil ml", "öl ml") || w == "oil" -> Column.OIL_ML
            has("ratio") -> Column.RATIO
            has("price per kwh", "price/kwh", "cost per kwh", "preis pro kwh", "prijs per kwh", "prix par kwh") -> Column.KWH_PRICE
            has("price per", "price/", "cost per", "cost/", "preis pro", "preis/", "prijs per", "prix par", "prix/", "unit price", "volumeprice", "literpreis", "literprijs", "prix au litre") -> Column.UNIT_PRICE
            has("total", "gesamt", "totaal", "betrag", "montant", "amount paid", "kosten", "bedrag") || w == "cost" || starts("cost") -> Column.TOTAL
            starts("price", "preis", "prijs", "prix") -> Column.PRICE
            starts("full", "voll", "vol", "plein", "filled up", "full tank", "volgetankt", "vollgetankt") && !has("volume") -> Column.FULL
            starts("at home") -> Column.AT_HOME
            starts("kwh", "energy", "energie", "énergie") || "(kwh)" in all -> Column.KWH
            starts("litres", "liters", "litre", "liter", "l", "fuel", "volume", "gallons", "gal", "quantity", "menge", "hoeveelheid", "quantité", "kraftstoff", "brandstof", "carburant") -> Column.AMOUNT
            starts("station", "city", "place", "location", "tankstelle", "tankstation", "where", "ort", "plaats", "lieu", "gas station") -> Column.STATION
            starts("notes", "note", "notiz", "notizen", "notities", "opmerking", "remarque", "comment", "comments", "description") -> Column.NOTES
            else -> null
        }
    }

    /** Reads [text]; null when no row names a date and an amount column. [monthFirst]: how to read 03/04/2025 when the file doesn't settle it. */
    fun read(text: String, monthFirst: Boolean = false): File? {
        val table = cells(text)
        var head = -1
        var cols = emptyMap<Column, Int>()
        for ((i, r) in table.withIndex()) {
            if (i > 200) break
            val found = LinkedHashMap<Column, Int>()
            r.forEachIndexed { k, name -> column(name)?.let { found.putIfAbsent(it, k) } }
            if (Column.DATE in found && (Column.AMOUNT in found || Column.KWH in found)) { head = i; cols = found; break }
        }
        if (head < 0) return null
        val names = table[head]
        // Other sections of the same file (Fuelio writes "## CostCategories" and so on) aren't fills.
        val body = table.drop(head + 1).takeWhile { !it[0].startsWith("##") }
        fun at(r: List<String>, c: Column): String = cols[c]?.let { r.getOrNull(it) }.orEmpty()
        val order = dateOrder(body.map { at(it, Column.DATE) }, monthFirst)
        val rows = mutableListOf<Row>()
        var bad = 0
        for (r in body) {
            val date = date(at(r, Column.DATE), order)
            val kwh = number(at(r, Column.KWH))?.takeIf { it > 0 }
            val amount = kwh ?: number(at(r, Column.AMOUNT))?.takeIf { it > 0 }
            if (date == null || amount == null || amount > 100_000) { bad++; continue }
            rows += Row(
                vehicle = at(r, Column.VEHICLE),
                date = date,
                odometer = number(at(r, Column.ODOMETER))?.takeIf { it > 0 && it < 10_000_000 },
                amount = amount,
                electric = kwh != null,
                unitPrice = money(at(r, if (kwh != null) Column.KWH_PRICE else Column.UNIT_PRICE)),
                total = money(at(r, Column.TOTAL)),
                price = money(at(r, Column.PRICE)),
                full = yes(at(r, Column.FULL)) ?: true,
                ratio = number(at(r, Column.RATIO).substringBefore(':'))?.toInt()?.takeIf { it in 10..200 },
                oilMl = number(at(r, Column.OIL_ML))?.takeIf { it > 0 && it < 100_000 },
                oilCost = money(at(r, Column.OIL_COST)),
                station = at(r, Column.STATION).take(60),
                notes = at(r, Column.NOTES).take(1000),
                atHome = yes(at(r, Column.AT_HOME)),
            )
        }
        val odo = cols[Column.ODOMETER]?.let { names[it].lowercase(Locale.ROOT) }.orEmpty()
        val vol = cols[Column.AMOUNT]?.let { names[it].lowercase(Locale.ROOT) }.orEmpty()
        return File(
            rows = rows,
            unreadable = bad,
            miles = when { Regex("\\b(mi|miles)\\b").containsMatchIn(odo.replace('_', ' ')) -> true; "km" in odo || "kilom" in odo -> false; else -> null },
            volume = when {
                Regex("\\buk\\b|imp").containsMatchIn(vol.replace('_', ' ')) -> Volume.UK_GALLON
                "gal" in vol -> Volume.US_GALLON
                "lit" in vol || Regex("\\bl\\b").containsMatchIn(vol) -> Volume.LITRE
                else -> null
            },
            plainPrice = Column.PRICE in cols && Column.TOTAL !in cols && Column.UNIT_PRICE !in cols && rows.any { it.price != null },
            vehicles = rows.map { it.vehicle }.filter { it.isNotEmpty() }.distinct(),
        )
    }

    /** The first number in a cell ("€ 1,85", "4.2 L"). */
    private fun number(s: String): Double? = parseNumber(s.filter { it.isDigit() || it in ".,-" })
    private fun money(s: String): Double? = number(s)?.takeIf { it >= 0 && it < 10_000_000 }

    private fun yes(s: String): Boolean? = when (s.lowercase(Locale.ROOT)) {
        "1", "true", "yes", "y", "x", "ja", "j", "oui", "full", "voll", "vol", "plein" -> true
        "0", "false", "no", "n", "nein", "nee", "non", "partial", "teilweise", "deels", "partiel" -> false
        else -> null
    }

    private enum class Order { DAY, MONTH }

    private val numericDate = Regex("(\\d{1,2})[./-](\\d{1,2})[./-](\\d{2,4})(\\D.*)?")
    private val isoDate = Regex("(\\d{4})[./-](\\d{1,2})[./-](\\d{1,2})(\\D.*)?")

    /** 25/12 can only be day first and 12/25 month first: one such date settles the whole file. */
    private fun dateOrder(dates: List<String>, monthFirst: Boolean): Order {
        val m = dates.mapNotNull { numericDate.matchEntire(it.trim()) }
        return when {
            m.any { it.groupValues[1].toInt() > 12 } -> Order.DAY
            m.any { it.groupValues[2].toInt() > 12 } -> Order.MONTH
            m.any { '.' in it.value } -> Order.DAY
            else -> if (monthFirst) Order.MONTH else Order.DAY
        }
    }

    private fun date(s: String, order: Order): LocalDate? {
        val t = s.trim()
        val (y, mo, d) = isoDate.matchEntire(t)?.let { Triple(it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt()) }
            ?: numericDate.matchEntire(t)?.let {
                val (a, b, c) = Triple(it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt())
                val year = if (c < 100) 2000 + c else c
                if (order == Order.DAY) Triple(year, b, a) else Triple(year, a, b)
            } ?: return null
        return runCatching { LocalDate.of(y, mo, d) }.getOrNull()?.takeIf { it.year in 1900..2200 }
    }

    // ---------------------------------------------------------------- what would be added

    /** The file names more than one vehicle: each line goes to the vehicle of that name, and lines of others stay out. */
    fun byName(f: File): Boolean = f.vehicles.size > 1

    /** The likely meaning of a plain "Price" column: a litre costs a few coins, a tank more. */
    fun looksLikeTotal(f: File): Boolean {
        val prices = f.rows.mapNotNull { r -> r.price?.takeIf { it > 0 } }.sorted()
        return prices.isNotEmpty() && prices[prices.size / 2] > 4.0
    }

    fun plan(f: File, data: AppData, o: Options): Plan {
        val byName = data.vehicles.associateBy { it.name.trim().lowercase(Locale.ROOT) }
        val seen = data.fuel.groupBy { it.vehicleId to it.date }.mapValues { it.value.toMutableList() }.toMutableMap()
        val add = mutableListOf<FuelEntry>()
        var already = 0
        var other = 0
        for (r in f.rows) {
            val v = if (byName(f)) byName[r.vehicle.lowercase(Locale.ROOT)] else data.vehicles.firstOrNull { it.id == o.vehicleId }
            if (v == null) { other++; continue }
            // Kilowatt-hours have no gallons; an electric vehicle's amounts are always kWh.
            val unit = if (r.electric || v.isElectric) 1.0 else o.volume.litres
            val amount = r.amount * unit
            val perUnit = r.unitPrice ?: r.price?.takeIf { !o.priceIsTotal }
            val total = r.total ?: r.price?.takeIf { o.priceIsTotal } ?: perUnit?.let { it * r.amount }
            val e = FuelEntry(
                id = newId(), vehicleId = v.id, date = r.date.toString(),
                odometer = r.odometer?.let { if (o.miles) it * KM_PER_MILE else it },
                litres = amount,
                pricePerLitre = (perUnit ?: total?.let { it / r.amount })?.let { it / unit },
                total = total,
                station = r.station, fullTank = r.full, premixRatio = r.ratio, oilMl = r.oilMl, oilCost = r.oilCost, notes = r.notes, atHome = r.atHome,
            )
            val same = seen.getOrPut(v.id to e.date) { mutableListOf() }
            // The same day, amount and odometer: already in the log (or twice in the file).
            if (same.any { abs(it.litres - e.litres) < 0.01 && near(it.odometer, e.odometer) }) { already++; continue }
            same += e
            add += e
        }
        return Plan(add, already, other)
    }

    private fun near(a: Double?, b: Double?): Boolean = if (a == null || b == null) a == b else abs(a - b) < 0.6
}
