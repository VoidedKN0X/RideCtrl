package com.vknxworks.ridectrl.ui.settings
import androidx.compose.runtime.saveable.rememberSaveable
import com.vknxworks.ridectrl.ui.components.NoAutofill

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.res.pluralStringResource
import com.vknxworks.ridectrl.backup.AutoBackup
import com.vknxworks.ridectrl.data.settings.AutoBackupEvery
import com.vknxworks.ridectrl.ui.components.GroupChoice
import com.vknxworks.ridectrl.ui.components.GroupSwitch
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.ridectrl.R
import com.vknxworks.ridectrl.container
import com.vknxworks.ridectrl.data.BackupException
import com.vknxworks.ridectrl.data.BackupFile
import com.vknxworks.ridectrl.data.ChosenFile
import com.vknxworks.ridectrl.data.CsvExport
import com.vknxworks.ridectrl.data.CsvImport
import com.vknxworks.ridectrl.data.ReadBackup
import com.vknxworks.ridectrl.ui.components.ConfirmDialog
import com.vknxworks.ridectrl.ui.components.CtrlAlertDialog
import com.vknxworks.ridectrl.ui.components.Group
import com.vknxworks.ridectrl.ui.components.GroupRow
import com.vknxworks.ridectrl.ui.components.ScreenTopBar
import com.vknxworks.ridectrl.ui.components.ctrlFieldColors
import com.vknxworks.ridectrl.ui.lock.AppLock
import com.vknxworks.ridectrl.ui.theme.CtrlColors
import com.vknxworks.ridectrl.ui.theme.CtrlShapes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date

private const val MIN_PASSWORD = 8

/**
 * Backup and export, all through Android's file picker: one file with every log and photo (optionally
 * encrypted with a password), restore from such a file, and CSV files for spreadsheets.
 */
@Composable
fun BackupScreen() {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val data by c.logs.data.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var askEncrypt by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf<CharArray?>(null) }
    // Android can end RideCtrl behind the file page. The password is gone then, on purpose; that there was one isn't.
    var encryptedAsked by rememberSaveable { mutableStateOf(false) }
    var restoreBytes by remember { mutableStateOf<ByteArray?>(null) }
    var askRestorePassword by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<ReadBackup?>(null) }
    var problem by remember { mutableStateOf<Int?>(null) }
    // A backup was saved without this many photos.
    var notWhole by remember { mutableStateOf<Int?>(null) }
    var csvLog by rememberSaveable { mutableStateOf(CsvExport.Log.FUEL) }

    fun toast(res: Int) = Toast.makeText(context, context.getString(res), Toast.LENGTH_SHORT).show()

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pw = password
        password = null
        if (uri == null) { pw?.fill('\u0000'); return@rememberLauncherForActivityResult }
        if (encryptedAsked && pw == null) {
            // Never an unencrypted file in place of an encrypted one. An older backup you picked stays; an empty new file goes.
            scope.launch(Dispatchers.IO) { ChosenFile.deleteIfEmpty(context.contentResolver, uri) }
            Toast.makeText(context, R.string.backup_password_gone, Toast.LENGTH_LONG).show()
            return@rememberLauncherForActivityResult
        }
        // Your settings are part of it.
        if (c.settings.safe.unreadable.value) {
            toast(R.string.settings_file_unreadable)
            scope.launch(Dispatchers.IO) { ChosenFile.deleteIfEmpty(context.contentResolver, uri) }
            pw?.fill('\u0000')
            return@rememberLauncherForActivityResult
        }
        busy = true
        scope.launch {
            val settings = c.settings.stored.first()
            val missing = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                        BackupFile.write(out, c.logs.data.value, settings, { name -> c.photos.read(name) }, pw)
                    } ?: error("no file")
                }.getOrNull().also { if (it == null) ChosenFile.deleteIfEmpty(context.contentResolver, uri) }
            }
            pw?.fill('\u0000')
            busy = false
            when (missing) {
                null -> toast(R.string.backup_save_failed)
                0 -> toast(R.string.backup_saved)
                else -> notWhole = missing
            }
        }
    }

    fun read(bytes: ByteArray, pw: CharArray?) {
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.Default) { runCatching { BackupFile.read(bytes, pw) } }
            pw?.fill('\u0000')
            busy = false
            result.onSuccess { pending = it; restoreBytes = null }.onFailure { e ->
                val reason = (e as? BackupException)?.reason
                if (reason == BackupException.Reason.NEEDS_PASSWORD) {
                    askRestorePassword = true
                } else {
                    restoreBytes = null
                    problem = when (reason) {
                        BackupException.Reason.WRONG_PASSWORD -> R.string.restore_wrong_password
                        BackupException.Reason.NEWER -> R.string.restore_newer
                        BackupException.Reason.DAMAGED -> R.string.restore_damaged
                        BackupException.Reason.TOO_BIG -> R.string.restore_too_big
                        else -> R.string.restore_not_backup
                    }
                }
            }
        }
    }

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { BackupFile.readAll(it) } }.getOrNull()
            }
            busy = false
            if (bytes == null) {
                problem = R.string.restore_not_backup
            } else {
                restoreBytes = bytes
                read(bytes, null)
            }
        }
    }

    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // The currency comes from them.
        if (c.settings.safe.unreadable.value) {
            toast(R.string.settings_file_unreadable)
            scope.launch(Dispatchers.IO) { ChosenFile.deleteIfEmpty(context.contentResolver, uri) }
            return@rememberLauncherForActivityResult
        }
        val log = csvLog
        scope.launch {
            val settings = c.settings.stored.first()
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = CsvExport.build(c.logs.data.value, log, settings.currency)
                    ChosenFile.write(context.contentResolver, uri) { it.write(text.toByteArray()) }
                }.isSuccess.also { ok -> if (!ok) ChosenFile.deleteIfEmpty(context.contentResolver, uri) }
            }
            toast(if (ok) R.string.csv_saved else R.string.backup_save_failed)
        }
    }

    // ---------------------------------------------------------------- import a fuel log
    var importing by remember { mutableStateOf<CsvImport.File?>(null) }
    val pickCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readNBytes(CsvImport.MAX_BYTES + 1) } ?: error("no file")
                    if (bytes.size > CsvImport.MAX_BYTES) error("too big")
                    CsvImport.read(String(bytes, Charsets.UTF_8), monthFirst = java.util.Locale.getDefault().country == "US")
                }.getOrNull()?.takeIf { it.rows.isNotEmpty() }
            }
            if (file == null) toast(R.string.csv_import_unknown) else importing = file
        }
    }

    // ---------------------------------------------------------------- automatic backups
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    var autoStatus by remember { mutableStateOf(AutoBackup.status(context)) }
    var autoHasPassword by remember { mutableStateOf(AutoBackup.hasPassword(context)) }
    var askAutoPassword by remember { mutableStateOf(false) }

    fun reschedule() {
        c.appScope.launch { runCatching { AutoBackup.schedule(context) } }
    }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val ok = runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }.isSuccess
        if (!ok) {
            toast(R.string.auto_backup_folder_failed)
            return@rememberLauncherForActivityResult
        }
        val old = settings.autoBackupFolder
        scope.launch {
            if (!c.settings.update { it.copy(autoBackupFolder = uri.toString(), autoBackup = if (it.autoBackup == AutoBackupEvery.OFF) AutoBackupEvery.WEEKLY else it.autoBackup) }) {
                // The folder from before stays the one, with its access.
                toast(R.string.settings_unreadable_failed)
                return@launch
            }
            // The old folder's access isn't needed any more.
            if (old != null && old != uri.toString()) {
                runCatching { context.contentResolver.releasePersistableUriPermission(android.net.Uri.parse(old), flags) }
            }
            reschedule()
            // Automatic backups start out password-protected: the first time a folder is chosen, the password is
            // asked for at once. Cancelling leaves them unencrypted, with the switch below to change that.
            if (old == null && !AutoBackup.hasPassword(context)) askAutoPassword = true
        }
    }

    fun backUpNow() {
        busy = true
        scope.launch {
            val problem = withContext(Dispatchers.IO) { AutoBackup.runIfDue(context, force = true) }
            busy = false
            autoStatus = AutoBackup.status(context)
            if (problem == null) toast(R.string.backup_saved)
        }
    }

    fun startBackup(encrypted: Boolean) {
        AppLock.expectReturn()
        encryptedAsked = encrypted
        val date = LocalDate.now().toString()
        save.launch(if (encrypted) "RideCtrl-$date.ridectrl" else "RideCtrl-$date.zip")
    }

    fun exportCsv(log: CsvExport.Log, name: String) {
        csvLog = log
        AppLock.expectReturn()
        csv.launch("RideCtrl-$name-${LocalDate.now()}.csv")
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(stringResource(R.string.backup_title)) {
            if (busy) CircularProgressIndicator(color = CtrlColors.AccentText, modifier = Modifier.padding(end = 8.dp))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            Group(stringResource(R.string.backup_group), footer = stringResource(R.string.backup_footer)) {
                // The password-protected backup comes first: the file holds frame numbers, plates and documents.
                GroupRow(
                    stringResource(R.string.backup_encrypted),
                    stringResource(R.string.backup_encrypted_sub),
                    Icons.Outlined.Lock,
                    showChevron = true,
                    onClick = { if (!busy) askEncrypt = true },
                )
                GroupRow(
                    stringResource(R.string.backup_to_file),
                    stringResource(R.string.backup_to_file_sub),
                    Icons.Outlined.Backup,
                    showChevron = true,
                    onClick = { if (!busy) startBackup(false) },
                )
                GroupRow(
                    stringResource(R.string.backup_restore),
                    stringResource(R.string.backup_restore_sub),
                    Icons.Outlined.Restore,
                    showChevron = true,
                    onClick = {
                        if (!busy) {
                            AppLock.expectReturn()
                            open.launch(arrayOf("*/*"))
                        }
                    },
                )
            }
            Group(stringResource(R.string.auto_backup_group), footer = autoFooter(autoStatus, settings.autoBackupFolder != null)) {
                GroupRow(
                    stringResource(R.string.auto_backup_folder),
                    settings.autoBackupFolder?.let { folderName(it) } ?: stringResource(R.string.auto_backup_folder_none),
                    Icons.Outlined.Folder,
                    showChevron = true,
                    onClick = {
                        AppLock.expectReturn()
                        pickFolder.launch(null)
                    },
                )
                if (settings.autoBackupFolder != null) {
                    GroupChoice(
                        stringResource(R.string.auto_backup_every),
                        AutoBackupEvery.entries.map { it to stringResource(it.label) },
                        settings.autoBackup,
                        icon = Icons.Outlined.Schedule,
                    ) { every ->
                        scope.launch {
                            c.settings.update { it.copy(autoBackup = every) }
                            reschedule()
                        }
                    }
                    GroupChoice(
                        stringResource(R.string.auto_backup_keep),
                        listOf(3, 5, 10, 20).map { it to pluralStringResource(R.plurals.auto_backup_keep_n, it, it) },
                        settings.autoBackupKeep,
                        icon = Icons.Outlined.Inventory2,
                        fallbackLabel = pluralStringResource(R.plurals.auto_backup_keep_n, settings.autoBackupKeep, settings.autoBackupKeep),
                    ) { n -> scope.launch { c.settings.update { it.copy(autoBackupKeep = n) } } }
                    GroupSwitch(
                        stringResource(R.string.auto_backup_encrypt),
                        stringResource(R.string.auto_backup_encrypt_sub),
                        checked = autoHasPassword,
                        icon = Icons.Outlined.Lock,
                    ) { on ->
                        if (on) {
                            askAutoPassword = true
                        } else {
                            AutoBackup.clearPassword(context)
                            autoHasPassword = false
                        }
                    }
                    GroupRow(
                        stringResource(R.string.auto_backup_now),
                        null,
                        Icons.Outlined.Backup,
                        showChevron = true,
                        onClick = { if (!busy) backUpNow() },
                    )
                }
            }
            Group(stringResource(R.string.csv_group), footer = stringResource(R.string.csv_footer)) {
                GroupRow(stringResource(R.string.csv_fuel), null, Icons.Outlined.LocalGasStation, showChevron = true, onClick = { exportCsv(CsvExport.Log.FUEL, "fuel") })
                GroupRow(stringResource(R.string.csv_services), null, Icons.Outlined.Build, showChevron = true, onClick = { exportCsv(CsvExport.Log.SERVICES, "services") })
                GroupRow(stringResource(R.string.csv_parts), null, Icons.Outlined.Inventory2, showChevron = true, onClick = { exportCsv(CsvExport.Log.PARTS, "parts") })
                GroupRow(stringResource(R.string.csv_temps), null, Icons.Outlined.Thermostat, showChevron = true, onClick = { exportCsv(CsvExport.Log.TEMPERATURES, "temperatures") })
            }
            Group(stringResource(R.string.csv_import_group), footer = stringResource(R.string.csv_import_footer)) {
                GroupRow(stringResource(R.string.csv_import), null, Icons.Outlined.FileUpload, showChevron = true, onClick = {
                    if (c.logs.data.value.vehicles.isEmpty()) {
                        toast(R.string.csv_import_no_vehicle)
                    } else {
                        AppLock.expectReturn()
                        pickCsv.launch(arrayOf("text/csv", "text/comma-separated-values", "text/tab-separated-values", "text/plain", "application/csv", "application/vnd.ms-excel"))
                    }
                })
            }
        }
    }

    importing?.let { file ->
        CsvImportDialog(file, onDismiss = { importing = null }) { add ->
            importing = null
            c.logs.update { d -> d.copy(fuel = d.fuel + add) }
            Toast.makeText(context, context.resources.getQuantityString(R.plurals.csv_import_done, add.size, add.size), Toast.LENGTH_LONG).show()
        }
    }

    if (askEncrypt) {
        PasswordDialog(
            title = stringResource(R.string.backup_password_title),
            body = stringResource(R.string.backup_password_body, MIN_PASSWORD),
            confirmTwice = true,
            onDismiss = { askEncrypt = false },
        ) { pw ->
            askEncrypt = false
            password = pw
            startBackup(true)
        }
    }

    if (askAutoPassword) {
        PasswordDialog(
            title = stringResource(R.string.auto_backup_password_title),
            body = stringResource(R.string.auto_backup_password_body, MIN_PASSWORD),
            confirmTwice = true,
            onDismiss = { askAutoPassword = false },
        ) { pw ->
            askAutoPassword = false
            scope.launch {
                val ok = withContext(Dispatchers.IO) { AutoBackup.setPassword(context, pw) }
                pw.fill('\u0000')
                autoHasPassword = ok
                if (!ok) toast(R.string.auto_backup_password_failed)
            }
        }
    }

    if (askRestorePassword) {
        PasswordDialog(
            title = stringResource(R.string.restore_password_title),
            body = stringResource(R.string.restore_password_body),
            confirmTwice = false,
            onDismiss = { askRestorePassword = false; restoreBytes = null },
        ) { pw ->
            askRestorePassword = false
            restoreBytes?.let { read(it, pw) }
        }
    }

    pending?.let { backup ->
        val m = backup.manifest
        val when_ = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(m.created))
        ConfirmDialog(
            title = stringResource(R.string.restore_confirm_title),
            body = stringResource(
                R.string.restore_confirm_body,
                when_,
                m.data.vehicles.size,
                m.data.fuel.size + m.data.services.size + m.data.mods.size + m.data.temps.size + m.data.odometer.size +
                    m.data.jetting.size + m.data.tyres.size + m.data.checks.size,
                backup.photos.size,
            ),
            confirm = stringResource(R.string.restore_confirm),
            onDismiss = { pending = null },
        ) {
            pending = null
            if (c.settings.safe.unreadable.value) {
                toast(R.string.settings_file_unreadable)
                return@ConfirmDialog
            }
            busy = true
            scope.launch {
                val restored = withContext(Dispatchers.IO) {
                    // Photos first, then the data that refers to them; old photos go afterwards. When a photo can't be saved, the logs stay as they are.
                    if (runCatching { backup.photos.forEach { (name, bytes) -> c.photos.write(name, bytes) } }.isFailure) return@withContext false
                    c.logs.replaceAll(m.data)
                    val keep = m.data.photoNames()
                    c.photos.deleteExcept(keep)
                    true
                }
                if (!restored) {
                    busy = false
                    toast(R.string.not_saved)
                    return@launch
                }
                val ok = c.settings.update(quiet = true) { m.applyTo(it) }
                busy = false
                toast(if (ok) R.string.restore_done else if (c.settings.safe.unreadable.value) R.string.settings_unreadable_failed else R.string.setting_not_saved)
            }
        }
    }

    notWhole?.let { n ->
        CtrlAlertDialog(
            onDismissRequest = { notWhole = null },
            title = { Text(stringResource(R.string.backup_not_whole_title)) },
            text = { Text(pluralStringResource(R.plurals.backup_not_whole, n, n), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { notWhole = null }) { Text(stringResource(R.string.lock_ok)) } },
        )
    }

    problem?.let { reason ->
        CtrlAlertDialog(
            onDismissRequest = { problem = null },
            title = { Text(stringResource(R.string.restore_failed_title)) },
            text = { Text(stringResource(reason), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { problem = null }) { Text(stringResource(R.string.lock_ok)) } },
        )
    }
}

/** Asks for a password (twice when setting one). The result is a char array the caller wipes after use. */
@Composable
private fun PasswordDialog(title: String, body: String, confirmTwice: Boolean, onDismiss: () -> Unit, onDone: (CharArray) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    val ok = if (confirmTwice) first.length >= MIN_PASSWORD && first == second else first.isNotEmpty()
    CtrlAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(body)
                PasswordField(stringResource(R.string.password), first) { first = it }
                if (confirmTwice) {
                    PasswordField(stringResource(R.string.password_again), second) { second = it }
                    if (second.isNotEmpty() && first != second) Text(stringResource(R.string.password_mismatch), color = CtrlColors.Error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val pw = first.toCharArray()
                first = ""
                second = ""
                onDone(pw)
            }, enabled = ok) { Text(stringResource(R.string.lock_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        guard = true,
    )
}

@Composable
private fun PasswordField(label: String, value: String, onChange: (String) -> Unit) {
    NoAutofill() // A backup's password isn't a login to save in a password manager.
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        shape = CtrlShapes.Field,
        colors = ctrlFieldColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The folder's own name from its document tree address ("primary:Backups/RideCtrl" shows as "Backups/RideCtrl"). */
private fun folderName(uri: String): String = runCatching {
    val id = android.provider.DocumentsContract.getTreeDocumentId(android.net.Uri.parse(uri))
    id.substringAfter(':').ifBlank { id }
}.getOrDefault(uri)

/** What the last automatic backup did, under the group. */
@Composable
private fun autoFooter(status: AutoBackup.Status, hasFolder: Boolean): String {
    val fmt = { t: Long -> DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(t)) }
    val parts = mutableListOf(stringResource(R.string.auto_backup_footer))
    if (hasFolder) {
        parts += status.lastOk?.let { stringResource(R.string.auto_backup_last, fmt(it)) } ?: stringResource(R.string.auto_backup_never)
        status.problem?.let { p ->
            parts += stringResource(
                when (p) {
                    AutoBackup.Problem.NO_FOLDER, AutoBackup.Problem.FOLDER_GONE -> R.string.auto_backup_problem_folder
                    AutoBackup.Problem.LOGS_UNREADABLE -> R.string.auto_backup_problem_logs
                    AutoBackup.Problem.NO_PASSWORD -> R.string.auto_backup_problem_password
                    AutoBackup.Problem.WRITE_FAILED -> R.string.auto_backup_problem_write
                    AutoBackup.Problem.PHOTOS_MISSING -> R.string.auto_backup_problem_photos
                },
            )
        }
    }
    return parts.joinToString("\n")
}
