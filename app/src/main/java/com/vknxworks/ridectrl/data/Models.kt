package com.vknxworks.ridectrl.data

import kotlinx.serialization.Serializable

/*
 * Everything RideCtrl stores, as plain serializable data. All distances are kilometres, volumes litres,
 * temperatures °C; dates are ISO yyyy-MM-dd strings (local dates, no time zone) and moments are epoch millis.
 * Money is stored as typed, in the currency chosen in Settings.
 */

@Serializable
enum class EngineType { TWO_STROKE_PREMIX, TWO_STROKE_INJECTION, FOUR_STROKE, ELECTRIC }

/** Electric vehicles log charges in kWh where the others log fills in litres. */
val Vehicle.isElectric: Boolean get() = engine == EngineType.ELECTRIC

val EngineType.isTwoStroke: Boolean get() = this == EngineType.TWO_STROKE_PREMIX || this == EngineType.TWO_STROKE_INJECTION

@Serializable
data class Vehicle(
    val id: String,
    val name: String,
    val make: String = "",
    val model: String = "",
    val year: Int? = null,
    val engine: EngineType = EngineType.TWO_STROKE_PREMIX,
    val plate: String = "",
    /** VIN or frame number; shown only after a tap. */
    val vin: String = "",
    val purchaseDate: String? = null,
    val purchasePrice: Double? = null,
    val photo: String? = null,
    val notes: String = "",
    /** Premix: the ratio this vehicle normally runs (40 means 40:1), and the oil used. */
    val premixRatio: Int? = null,
    val oilBrand: String = "",
    /** The specs sheet: every field is filled in by the user, nothing is "official". */
    val specs: List<SpecField> = emptyList(),
    val created: Long = 0L,
)

@Serializable
data class SpecField(val key: String, val value: String = "", val source: String = "")

@Serializable
data class FuelEntry(
    val id: String,
    val vehicleId: String,
    val date: String,
    val odometer: Double? = null,
    /** Litres; for an electric vehicle kilowatt-hours (and the price is per kWh). */
    val litres: Double,
    val pricePerLitre: Double? = null,
    val total: Double? = null,
    val station: String = "",
    val fullTank: Boolean = true,
    /** Premix ratio used for this fill (40 means 40:1), if any. */
    val premixRatio: Int? = null,
    val oilMl: Double? = null,
    val oilCost: Double? = null,
    val notes: String = "",
    /** Electric: charged at home (true) or at a public charger (false); null when not said. */
    val atHome: Boolean? = null,
)

@Serializable
data class OdometerReading(
    val id: String,
    val vehicleId: String,
    val date: String,
    val km: Double,
    val note: String = "",
)

@Serializable
data class Trip(
    val id: String,
    val vehicleId: String,
    val date: String,
    val km: Double,
    val purpose: String = "",
)

@Serializable
data class ServiceItem(
    val id: String,
    val vehicleId: String,
    val name: String,
    val intervalKm: Double? = null,
    val intervalDays: Int? = null,
    val notes: String = "",
    /** When it was last done before RideCtrl knew about it (used until a service record includes it). */
    val baselineDate: String? = null,
    val baselineKm: Double? = null,
)

@Serializable
enum class DoneBy { ME, SHOP }

@Serializable
data class PartUse(val partId: String, val quantity: Int = 1)

@Serializable
data class ServiceRecord(
    val id: String,
    val vehicleId: String,
    val date: String,
    val odometer: Double? = null,
    val itemIds: List<String> = emptyList(),
    val parts: List<PartUse> = emptyList(),
    /** Parts that didn't come from the inventory. Inventory parts are counted from their own price. */
    val otherPartsCost: Double? = null,
    val labourCost: Double? = null,
    val doneBy: DoneBy = DoneBy.ME,
    val shop: String = "",
    val photos: List<String> = emptyList(),
    val notes: String = "",
)

@Serializable
data class Part(
    val id: String,
    val name: String,
    val brand: String = "",
    val partNumber: String = "",
    val whereBought: String = "",
    /** Price per piece. */
    val price: Double? = null,
    val quantity: Int = 0,
    val vehicleIds: List<String> = emptyList(),
    /** Warn when the stock is at or below this number. */
    val lowStockAt: Int? = null,
    val notes: String = "",
)

@Serializable
data class Mod(
    val id: String,
    val vehicleId: String,
    val date: String,
    val odometer: Double? = null,
    val title: String,
    val description: String = "",
    val parts: List<PartUse> = emptyList(),
    /** Cost besides inventory parts. */
    val cost: Double? = null,
    val beforePhotos: List<String> = emptyList(),
    val afterPhotos: List<String> = emptyList(),
    val tuningNotes: String = "",
)

@Serializable
enum class RideType { CITY, HIGHWAY, UPHILL, IDLE, MIXED }

@Serializable
data class TempReading(
    val id: String,
    val vehicleId: String,
    val time: Long,
    val tempC: Double,
    val odometer: Double? = null,
    val ambientC: Double? = null,
    val rideType: RideType = RideType.CITY,
    /** The setup at the time (jetting, exhaust...), used to group readings. */
    val setup: String = "",
    val notes: String = "",
)

@Serializable
enum class DocType { INSURANCE, REGISTRATION, INSPECTION, OTHER }

@Serializable
data class VehicleDoc(
    val id: String,
    val vehicleId: String,
    val type: DocType = DocType.INSURANCE,
    val title: String = "",
    val expiry: String? = null,
    val cost: Double? = null,
    /** Warn this many days before it expires. */
    val warnDays: Int = 30,
    val photos: List<String> = emptyList(),
    val notes: String = "",
)

@Serializable
data class VehicleNote(
    val id: String,
    val vehicleId: String,
    val date: String,
    val text: String,
)

/** What the spark plug's insulator looks like after a run: the classic read of a 2-stroke's mixture. */
@Serializable
enum class PlugColour { WHITE, LIGHT_TAN, TAN, DARK_BROWN, BLACK_DRY, BLACK_WET }

/**
 * One carburettor setting tried on a date: jets, needle clip position, the weather it was tried in and how the
 * plug looked. Jet sizes are text as written on the jet ("85", "38", "2.60"). It stays in use until the next
 * entry for the same vehicle, and the temperature readings taken in that time are shown with it.
 */
@Serializable
data class JettingEntry(
    val id: String,
    val vehicleId: String,
    val date: String,
    val odometer: Double? = null,
    val mainJet: String = "",
    val idleJet: String = "",
    /** Needle clip position as the user counts it (for example "3", "middle", "2nd from top"). */
    val needleClip: String = "",
    val ambientC: Double? = null,
    /** Relative humidity in %. */
    val humidity: Int? = null,
    val weather: String = "",
    val plugColour: PlugColour? = null,
    val notes: String = "",
)

@Serializable
enum class TyrePosition { FRONT, REAR }

/** A tyre log entry: a new tyre fitted, or a check of pressure and tread on the tyre that's on. */
@Serializable
enum class TyreEvent { FITTED, CHECK }

@Serializable
data class TyreEntry(
    val id: String,
    val vehicleId: String,
    val position: TyrePosition = TyrePosition.FRONT,
    val event: TyreEvent = TyreEvent.CHECK,
    val date: String,
    val odometer: Double? = null,
    /** Only for a fitted tyre: what it is. */
    val brand: String = "",
    val model: String = "",
    val size: String = "",
    /** The DOT date code on the sidewall: week and year, "2423" is week 24 of 2023. */
    val dotCode: String = "",
    val cost: Double? = null,
    /** Pressure in bar and tread depth in mm, as measured. */
    val pressureBar: Double? = null,
    val treadMm: Double? = null,
    val notes: String = "",
)

/** One thing to check before a ride, in a vehicle's own pre-ride checklist. */
@Serializable
data class ChecklistItem(
    val id: String,
    val vehicleId: String,
    val text: String,
    val order: Int = 0,
)

/** A pre-ride check that was done: which items were on the list then and which of them were OK. */
@Serializable
data class PreRideCheck(
    val id: String,
    val vehicleId: String,
    val time: Long,
    /** The items as they were worded at the time, so the history still reads right after the list changes. */
    val items: List<String> = emptyList(),
    /** Indexes into [items] that were ticked OK. */
    val ok: List<Int> = emptyList(),
    val notes: String = "",
)

/** The whole store: one JSON file. */
@Serializable
data class AppData(
    val version: Int = 1,
    val vehicles: List<Vehicle> = emptyList(),
    val fuel: List<FuelEntry> = emptyList(),
    val odometer: List<OdometerReading> = emptyList(),
    val trips: List<Trip> = emptyList(),
    val serviceItems: List<ServiceItem> = emptyList(),
    val services: List<ServiceRecord> = emptyList(),
    val parts: List<Part> = emptyList(),
    val mods: List<Mod> = emptyList(),
    val temps: List<TempReading> = emptyList(),
    val docs: List<VehicleDoc> = emptyList(),
    val notes: List<VehicleNote> = emptyList(),
    val jetting: List<JettingEntry> = emptyList(),
    val tyres: List<TyreEntry> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val checks: List<PreRideCheck> = emptyList(),
) {
    /** Every photo file name referenced anywhere. */
    fun photoNames(): Set<String> = buildSet {
        vehicles.forEach { v -> v.photo?.let(::add) }
        services.forEach { addAll(it.photos) }
        mods.forEach { addAll(it.beforePhotos); addAll(it.afterPhotos) }
        docs.forEach { addAll(it.photos) }
    }

    /** These logs with what [older] has besides them (logs that were kept aside and open again). What is here wins. */
    fun with(older: AppData): AppData {
        fun <T> List<T>.and(more: List<T>, id: (T) -> String): List<T> {
            val have = mapTo(HashSet(), id)
            return this + more.filter { id(it) !in have }
        }
        return copy(
            vehicles = vehicles.and(older.vehicles) { it.id },
            fuel = fuel.and(older.fuel) { it.id },
            odometer = odometer.and(older.odometer) { it.id },
            trips = trips.and(older.trips) { it.id },
            serviceItems = serviceItems.and(older.serviceItems) { it.id },
            services = services.and(older.services) { it.id },
            parts = parts.and(older.parts) { it.id },
            mods = mods.and(older.mods) { it.id },
            temps = temps.and(older.temps) { it.id },
            docs = docs.and(older.docs) { it.id },
            notes = notes.and(older.notes) { it.id },
            jetting = jetting.and(older.jetting) { it.id },
            tyres = tyres.and(older.tyres) { it.id },
            checklist = checklist.and(older.checklist) { it.id },
            checks = checks.and(older.checks) { it.id },
        )
    }

    /** Removes a vehicle and everything that belongs only to it. Parts stay, minus the link. */
    fun withoutVehicle(id: String): AppData = copy(
        vehicles = vehicles.filterNot { it.id == id },
        fuel = fuel.filterNot { it.vehicleId == id },
        odometer = odometer.filterNot { it.vehicleId == id },
        trips = trips.filterNot { it.vehicleId == id },
        serviceItems = serviceItems.filterNot { it.vehicleId == id },
        services = services.filterNot { it.vehicleId == id },
        parts = parts.map { p -> if (id in p.vehicleIds) p.copy(vehicleIds = p.vehicleIds - id) else p },
        mods = mods.filterNot { it.vehicleId == id },
        temps = temps.filterNot { it.vehicleId == id },
        docs = docs.filterNot { it.vehicleId == id },
        notes = notes.filterNot { it.vehicleId == id },
        jetting = jetting.filterNot { it.vehicleId == id },
        tyres = tyres.filterNot { it.vehicleId == id },
        checklist = checklist.filterNot { it.vehicleId == id },
        checks = checks.filterNot { it.vehicleId == id },
    )
}

/** The editable 2-stroke scooter starting list. Every interval is blank: the user fills in their own. */
val SCOOTER_TEMPLATE: List<Pair<Int, Int?>> = listOf(
    com.vknxworks.ridectrl.R.string.tpl_spark_plug to null,
    com.vknxworks.ridectrl.R.string.tpl_drive_belt to null,
    com.vknxworks.ridectrl.R.string.tpl_variator to null,
    com.vknxworks.ridectrl.R.string.tpl_clutch to null,
    com.vknxworks.ridectrl.R.string.tpl_gear_oil to null,
    com.vknxworks.ridectrl.R.string.tpl_air_filter to null,
    com.vknxworks.ridectrl.R.string.tpl_fuel_filter to null,
    com.vknxworks.ridectrl.R.string.tpl_brakes_front to null,
    com.vknxworks.ridectrl.R.string.tpl_brakes_rear to null,
    com.vknxworks.ridectrl.R.string.tpl_brake_fluid to null,
    com.vknxworks.ridectrl.R.string.tpl_tyre_front to com.vknxworks.ridectrl.R.string.tpl_tyre_note,
    com.vknxworks.ridectrl.R.string.tpl_tyre_rear to com.vknxworks.ridectrl.R.string.tpl_tyre_note,
    com.vknxworks.ridectrl.R.string.tpl_carb to null,
    com.vknxworks.ridectrl.R.string.tpl_decoke to null,
    com.vknxworks.ridectrl.R.string.tpl_cables to null,
    com.vknxworks.ridectrl.R.string.tpl_battery to null,
)

/**
 * The editable 4-stroke scooter starting list (GY6-type engines: oil in the crankcase, screw-and-locknut valve
 * adjustment, a CVT like the 2-stroke). Every interval is blank: the user fills in their own.
 */
val FOUR_STROKE_TEMPLATE: List<Pair<Int, Int?>> = listOf(
    com.vknxworks.ridectrl.R.string.tpl_engine_oil to com.vknxworks.ridectrl.R.string.tpl_engine_oil_note,
    com.vknxworks.ridectrl.R.string.tpl_oil_strainer to null,
    com.vknxworks.ridectrl.R.string.tpl_valve_clearance to com.vknxworks.ridectrl.R.string.tpl_valve_clearance_note,
    com.vknxworks.ridectrl.R.string.tpl_spark_plug to null,
    com.vknxworks.ridectrl.R.string.tpl_drive_belt to null,
    com.vknxworks.ridectrl.R.string.tpl_variator to null,
    com.vknxworks.ridectrl.R.string.tpl_clutch to null,
    com.vknxworks.ridectrl.R.string.tpl_gear_oil to null,
    com.vknxworks.ridectrl.R.string.tpl_air_filter to null,
    com.vknxworks.ridectrl.R.string.tpl_fuel_filter to null,
    com.vknxworks.ridectrl.R.string.tpl_brakes_front to null,
    com.vknxworks.ridectrl.R.string.tpl_brakes_rear to null,
    com.vknxworks.ridectrl.R.string.tpl_brake_fluid to null,
    com.vknxworks.ridectrl.R.string.tpl_tyre_front to com.vknxworks.ridectrl.R.string.tpl_tyre_note,
    com.vknxworks.ridectrl.R.string.tpl_tyre_rear to com.vknxworks.ridectrl.R.string.tpl_tyre_note,
    com.vknxworks.ridectrl.R.string.tpl_carb to null,
    com.vknxworks.ridectrl.R.string.tpl_cables to null,
    com.vknxworks.ridectrl.R.string.tpl_battery to null,
)

/** The starting list that fits [engine]: the 4-stroke list for a 4-stroke, the 2-stroke list otherwise. */
fun starterListFor(engine: EngineType): List<Pair<Int, Int?>> =
    if (engine == EngineType.FOUR_STROKE) FOUR_STROKE_TEMPLATE else SCOOTER_TEMPLATE

/** Whether a new vehicle with [engine] is offered a starting list (2-stroke and 4-stroke; not electric). */
val EngineType.hasStarterList: Boolean get() = isTwoStroke || this == EngineType.FOUR_STROKE

/** The specs sheet's fields, in order. Values are the user's own; the label says what goes in it. */
val SPEC_KEYS: List<Pair<String, Int>> = listOf(
    "tyre_front" to com.vknxworks.ridectrl.R.string.spec_tyre_front,
    "tyre_rear" to com.vknxworks.ridectrl.R.string.spec_tyre_rear,
    "pressure_front" to com.vknxworks.ridectrl.R.string.spec_pressure_front,
    "pressure_rear" to com.vknxworks.ridectrl.R.string.spec_pressure_rear,
    "spark_plug" to com.vknxworks.ridectrl.R.string.spec_spark_plug,
    "plug_gap" to com.vknxworks.ridectrl.R.string.spec_plug_gap,
    "main_jet" to com.vknxworks.ridectrl.R.string.spec_main_jet,
    "pilot_jet" to com.vknxworks.ridectrl.R.string.spec_pilot_jet,
    "needle_clip" to com.vknxworks.ridectrl.R.string.spec_needle_clip,
    "rollers" to com.vknxworks.ridectrl.R.string.spec_rollers,
    "belt" to com.vknxworks.ridectrl.R.string.spec_belt,
    "bulbs" to com.vknxworks.ridectrl.R.string.spec_bulbs,
    "gear_oil" to com.vknxworks.ridectrl.R.string.spec_gear_oil,
    "two_stroke_oil" to com.vknxworks.ridectrl.R.string.spec_two_stroke_oil,
    "fuel_tank" to com.vknxworks.ridectrl.R.string.spec_fuel_tank,
    "brake_fluid" to com.vknxworks.ridectrl.R.string.spec_brake_fluid,
    "torques" to com.vknxworks.ridectrl.R.string.spec_torques,
    "other" to com.vknxworks.ridectrl.R.string.spec_other,
)
