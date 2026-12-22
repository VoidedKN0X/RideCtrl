package com.vknxworks.ridectrl.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vknxworks.ridectrl.R
import com.vknxworks.ridectrl.container
import com.vknxworks.ridectrl.data.CsvImport
import com.vknxworks.ridectrl.data.FuelEntry
import com.vknxworks.ridectrl.data.isElectric
import com.vknxworks.ridectrl.data.settings.DistanceUnit
import com.vknxworks.ridectrl.data.settings.VolumeUnit
import com.vknxworks.ridectrl.ui.components.ChoiceInput
import com.vknxworks.ridectrl.ui.components.CtrlAlertDialog
import com.vknxworks.ridectrl.ui.components.rememberFmt
import com.vknxworks.ridectrl.ui.theme.CtrlColors

/** Shows what a CSV file would add (how many fills, from when to when, what is skipped) and asks what the file leaves open. */
@Composable
fun CsvImportDialog(file: CsvImport.File, onDismiss: () -> Unit, onAdd: (List<FuelEntry>) -> Unit) {
    val data = LocalContext.current.container.logs.data.value
    val fmt = rememberFmt()
    val byName = CsvImport.byName(file)
    var options by remember(file) {
        val named = data.vehicles.firstOrNull { v -> file.vehicles.any { it.equals(v.name.trim(), ignoreCase = true) } }
        mutableStateOf(
            CsvImport.Options(
                vehicleId = (named ?: data.vehicles.minByOrNull { it.created })?.id.orEmpty(),
                miles = file.miles ?: (fmt.settings.distance == DistanceUnit.MI),
                volume = file.volume ?: when (fmt.settings.volume) {
                    VolumeUnit.LITRE -> CsvImport.Volume.LITRE
                    VolumeUnit.US_GALLON -> CsvImport.Volume.US_GALLON
                    VolumeUnit.UK_GALLON -> CsvImport.Volume.UK_GALLON
                },
                priceIsTotal = CsvImport.looksLikeTotal(file),
            ),
        )
    }
    val plan = remember(file, options) { CsvImport.plan(file, data, options) }
    val electric = data.vehicles.firstOrNull { it.id == options.vehicleId }?.isElectric == true
    CtrlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.csv_import_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (plan.add.isEmpty()) {
                    Text(stringResource(R.string.csv_import_none))
                } else {
                    Text(pluralStringResource(R.plurals.csv_import_count, plan.add.size, plan.add.size), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.csv_import_dates, fmt.date(plan.add.minOf { it.date }), fmt.date(plan.add.maxOf { it.date })))
                }
                val skipped = listOfNotNull(
                    plan.already.takeIf { it > 0 }?.let { stringResource(R.string.csv_import_already, it) },
                    file.unreadable.takeIf { it > 0 }?.let { stringResource(R.string.csv_import_unreadable, it) },
                    plan.otherVehicle.takeIf { it > 0 }?.let { stringResource(R.string.csv_import_other, it) },
                )
                if (skipped.isNotEmpty()) Text(skipped.joinToString("\n"), style = MaterialTheme.typography.bodySmall, color = CtrlColors.Muted)
                if (byName) {
                    Text(stringResource(R.string.csv_import_by_name), style = MaterialTheme.typography.bodySmall, color = CtrlColors.Muted)
                } else if (data.vehicles.size > 1) {
                    ChoiceInput(stringResource(R.string.csv_import_vehicle), data.vehicles.map { it.id to it.name }, options.vehicleId) { options = options.copy(vehicleId = it) }
                }
                // Only what the column names don't say.
                if (file.miles == null && file.rows.any { it.odometer != null }) {
                    ChoiceInput(stringResource(R.string.vehicle_odometer), listOf(false to stringResource(R.string.unit_km_long), true to stringResource(R.string.unit_mi_long)), options.miles) { options = options.copy(miles = it) }
                }
                if (file.volume == null && !electric && file.rows.any { !it.electric }) {
                    ChoiceInput(
                        stringResource(R.string.unit_volume),
                        listOf(
                            CsvImport.Volume.LITRE to stringResource(R.string.unit_l_long),
                            CsvImport.Volume.US_GALLON to stringResource(R.string.unit_usgal_long),
                            CsvImport.Volume.UK_GALLON to stringResource(R.string.unit_ukgal_long),
                        ),
                        options.volume,
                    ) { options = options.copy(volume = it) }
                }
                if (file.plainPrice) {
                    ChoiceInput(
                        stringResource(R.string.csv_import_price),
                        listOf(false to stringResource(R.string.csv_import_price_unit), true to stringResource(R.string.csv_import_price_total)),
                        options.priceIsTotal,
                    ) { options = options.copy(priceIsTotal = it) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(plan.add) }, enabled = plan.add.isNotEmpty()) { Text(stringResource(R.string.csv_import_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
