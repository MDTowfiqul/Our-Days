package app.ourdays.ui

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ourdays.app.R
import app.ourdays.cloud.CloudBackupScheduler
import app.ourdays.cloud.CloudBackupStore
import app.ourdays.cloud.CloudConfig
import app.ourdays.cloud.CloudProvider
import app.ourdays.cloud.DriveBackends
import app.ourdays.cloud.DriveConsentNeeded
import app.ourdays.cloud.TelegramBackup
import app.ourdays.cloud.restoreCloudBackup
import app.ourdays.cloud.runCloudBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private sealed interface RemoteItem {
    val label: String
    val date: Long
    val size: Long
    data class Telegram(val stamp: String, override val date: Long, val parts: Int = 1, override val size: Long = 0) : RemoteItem {
        override val label: String = "Backup $stamp"
    }
    data class Drive(val id: String, val name: String, override val date: Long, override val size: Long = 0) : RemoteItem {
        override val label: String = name
    }
}

/** Menschenlesbare Größe, z. B. "340 KB" oder "1,2 MB". */
private fun formatBackupSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.0f KB".format(java.util.Locale.US, bytes / 1024.0)
    bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(java.util.Locale.US, bytes / (1024.0 * 1024.0))
    else -> "%.2f GB".format(java.util.Locale.US, bytes / (1024.0 * 1024.0 * 1024.0))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudBackupScreen(
    onRestored: (() -> Unit)? = null,
    restoreOnly: Boolean = false,
    onRestoreBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var config by remember { mutableStateOf(CloudBackupStore.load(context)) }
    var confirmPassword by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var remote by remember { mutableStateOf<List<RemoteItem>?>(null) }
    // Zähler, der die Cloud-Liste neu lädt: nach Anmelden, Backup und Restore,
    // damit auch Sicherungen von vor einer Neuinstallation erscheinen.
    var remoteRefresh by remember { mutableStateOf(0) }
    // True, wenn Drive die Liste wegen fehlender Berechtigung verweigert hat:
    // dann heißt leer noch nicht "keine Backups", sondern "erst verbinden".
    var driveNeedsConnect by remember { mutableStateOf(false) }
    // Eigene Wiederherstellen-Ansicht statt der Liste mitten in den Einstellungen.
    var showRestore by remember { mutableStateOf(false) }
    // Fehler beim Laden der Liste — statt still "keine Backups" zu behaupten.
    var listError by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<RemoteItem.Drive?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<RemoteItem.Drive?>(null) }
    var restoreTarget by remember { mutableStateOf<RemoteItem?>(null) }
    var restorePassword by remember { mutableStateOf("") }
    var showHelp by remember { mutableStateOf(false) }
    val driveBackend = remember { DriveBackends.create(context) }

    fun persist(next: CloudConfig) {
        config = next
        CloudBackupStore.save(context, next)
        CloudBackupScheduler.schedule(context, next)
    }

    var consentRetry by remember { mutableStateOf<(() -> Unit)?>(null) }
    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val retry = consentRetry
        consentRetry = null
        if (result.resultCode == Activity.RESULT_OK) retry?.invoke()
    }

    fun runBusy(key: String, block: suspend () -> String?) {
        scope.launch {
            busy = key
            notice = null
            try {
                val msg = withContext(Dispatchers.IO) { block() }
                if (msg != null) notice = msg
            } catch (e: DriveConsentNeeded) {
                val intent = e.consentIntent
                if (intent != null) {
                    consentRetry = { runBusy(key, block) }
                    consentLauncher.launch(intent)
                } else {
                    notice = e.message?.take(300) ?: e.toString().take(300)
                }
            } catch (e: Exception) {
                notice = e.message?.take(300) ?: e.toString().take(300)
            } finally {
                busy = null
            }
        }
    }

    // Ferne Sicherungen laden, sobald Anbieter und Zugangsdaten stehen.
    // Das lokale Verzeichnis ist die Hauptquelle (hängt nicht von Telegram-Updates ab),
    // die Cloud-Liste ergänzt Sicherungen von anderen Geräten.
    LaunchedEffect(config.provider, config.botToken, config.chatId, config.driveAccount, remoteRefresh) {
        remote = null
        driveNeedsConnect = false
        listError = null
        val local = CloudBackupStore.ledger(context)
            .filter { it.provider == config.provider }
            .map {
                when (it.provider) {
                    CloudProvider.TELEGRAM -> {
                        val parts = Regex("""\((\d+) parts?\)""").find(it.label)
                            ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
                        RemoteItem.Telegram(it.id, it.date, parts, it.size)
                    }
                    CloudProvider.DRIVE -> RemoteItem.Drive(it.id, it.label, it.date, it.size)
                    CloudProvider.NONE -> null
                }
            }.filterNotNull()
        val cloud = if (config.provider == CloudProvider.TELEGRAM && config.botToken.isNotBlank()) {
            runCatching {
                withContext(Dispatchers.IO) {
                    TelegramBackup.listBackups(config.botToken).map {
                        RemoteItem.Telegram(it.stamp, it.date, it.parts.size, it.size)
                    }
                }
            }.onFailure { listError = it.message?.take(200) }
                .onSuccess { listError = null }
                .getOrNull().orEmpty()
        } else if (config.provider == CloudProvider.DRIVE && config.driveAccount.isNotBlank() && driveBackend != null) {
            runCatching {
                withContext(Dispatchers.IO) {
                    driveBackend.listBackups(config.driveAccount).map {
                        RemoteItem.Drive(it.id, it.name, it.modified, it.size)
                    }
                }
            }.onFailure {
                if (it is DriveConsentNeeded) driveNeedsConnect = true
                else listError = it.message?.take(200)
            }
                .onSuccess { driveNeedsConnect = false; listError = null }
                .getOrNull().orEmpty()
        } else emptyList()
        // Die Cloud-Version gewinnt: Sie hat die aktuelle Größe und den aktuellen
        // Namen (auch nach Umbenennen). Das lokale Verzeichnis ergänzt nur Lücken.
        fun keyOf(item: RemoteItem) = when (item) {
            is RemoteItem.Telegram -> "t:${item.stamp}"
            is RemoteItem.Drive -> "d:${item.id}"
        }
        val cloudKeys = cloud.mapTo(mutableSetOf()) { keyOf(it) }
        val merged = cloud + local.filter { keyOf(it) !in cloudKeys }
        remote = merged.sortedByDescending { it.date }
    }

    // Beim Öffnen der Wiederherstellen-Ansicht neu laden, damit die Liste frisch ist.
    LaunchedEffect(showRestore) {
        if (showRestore) remoteRefresh++
    }

    val accountPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.let { name ->
                persist(config.copy(driveAccount = name))
            }
        }
    }

    // Anbieter-Bereich (Auswahl + Anmeldung): auf der Einstellungs- und der
    // Wiederherstellen-Ansicht derselbe, damit man auch frisch installiert
    // erst Anbieter wählen und verbinden kann, bevor die Liste lädt.
    val providerSection: @Composable () -> Unit = {
        // Anbieter wählen
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = config.provider == CloudProvider.NONE,
                onClick = { persist(config.copy(provider = CloudProvider.NONE)) },
                label = { Text(stringResource(R.string.cloud_off)) },
            )
            FilterChip(
                selected = config.provider == CloudProvider.TELEGRAM,
                onClick = { persist(config.copy(provider = CloudProvider.TELEGRAM)) },
                label = { Text(stringResource(R.string.cloud_telegram)) },
            )
            if (driveBackend != null) {
                FilterChip(
                    selected = config.provider == CloudProvider.DRIVE,
                    onClick = { persist(config.copy(provider = CloudProvider.DRIVE)) },
                    label = { Text(stringResource(R.string.cloud_drive)) },
                )
            }
        }

        when (config.provider) {
            CloudProvider.TELEGRAM -> {
                OutlinedTextField(
                    value = config.botToken,
                    onValueChange = { persist(config.copy(botToken = it.trim())) },
                    label = { Text(stringResource(R.string.cloud_bot_token)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = config.chatId,
                    onValueChange = { persist(config.copy(chatId = it.trim())) },
                    label = { Text(stringResource(R.string.cloud_chat_id)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showHelp = true },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.cloud_howto)) }
                    OutlinedButton(
                        onClick = {
                            runBusy("test") {
                                TelegramBackup.sendTestMessage(config.botToken, config.chatId)
                                context.getString(R.string.cloud_test_ok)
                            }
                        },
                        enabled = busy == null && config.botToken.isNotBlank() && config.chatId.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (busy == "test") CircularProgressIndicator(Modifier.padding(4.dp))
                        else Text(stringResource(R.string.cloud_test))
                    }
                }
            }
            CloudProvider.DRIVE -> {
                if (driveBackend == null) {
                    Text(
                        stringResource(R.string.cloud_drive_unavailable),
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (config.driveAccount.isBlank()) {
                    Button(onClick = {
                        accountPicker.launch(
                            AccountManager.newChooseAccountIntent(
                                null, null, arrayOf("com.google"), false, null, null, null, null,
                            ),
                        )
                    }) { Text(stringResource(R.string.cloud_pick_account)) }
                } else {
                    ListItem(
                        headlineContent = { Text(config.driveAccount) },
                        supportingContent = { Text(stringResource(R.string.cloud_restore_same_account)) },
                        leadingContent = { Icon(Icons.Rounded.Cloud, null) },
                        trailingContent = {
                            TextButton(onClick = { persist(config.copy(driveAccount = "")) }) {
                                Text(stringResource(R.string.cloud_sign_out))
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                    // Eigene Anmeldung: fragt nur die Drive-Berechtigung ab und lädt
                    // die vorhandenen Sicherungen — ohne eine neue Sicherung zu erstellen.
                    Button(
                        onClick = {
                            runBusy("connect") {
                                withContext(Dispatchers.IO) {
                                    driveBackend?.listBackups(config.driveAccount)
                                }
                                remoteRefresh++
                                context.getString(R.string.cloud_drive_connected)
                            }
                        },
                        enabled = busy == null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (busy == "connect") CircularProgressIndicator(Modifier.padding(4.dp))
                        else Text(stringResource(R.string.cloud_drive_connect))
                    }
                }
            }
            CloudProvider.NONE -> Unit
        }
    }

    // Eigene Wiederherstellen-Ansicht statt der Liste mitten in den Einstellungen.
    val inRestore = restoreOnly || showRestore
    // In der Wiederherstellen-Ansicht: Anbieter-Bereich nur zeigen, solange man
    // noch wählen oder verbinden muss — sonst steht nur die Liste im Weg.
    val needsConnect = config.provider == CloudProvider.NONE ||
        (config.provider == CloudProvider.DRIVE && (config.driveAccount.isBlank() || driveNeedsConnect)) ||
        (config.provider == CloudProvider.TELEGRAM && (config.botToken.isBlank() || config.chatId.isBlank()))

    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!inRestore) {
            Text(stringResource(R.string.cloud_intro), style = MaterialTheme.typography.bodyMedium)

            providerSection()

            if (config.provider != CloudProvider.NONE) {
                OutlinedTextField(
                    value = config.password,
                    onValueChange = { persist(config.copy(password = it)) },
                    label = { Text(stringResource(R.string.cloud_password)) },
                    supportingText = { Text(stringResource(R.string.cloud_password_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                if (config.password.isNotBlank()) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text(stringResource(R.string.cloud_password_confirm)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = confirmPassword.isNotEmpty() && confirmPassword != config.password,
                    )
                }

                // Häufigkeit
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.cloud_frequency), modifier = Modifier.weight(1f))
                    FilterChip(
                        selected = config.frequencyDays == 1,
                        onClick = { persist(config.copy(frequencyDays = 1)) },
                        label = { Text(stringResource(R.string.cloud_daily)) },
                    )
                    FilterChip(
                        selected = config.frequencyDays == 7,
                        onClick = { persist(config.copy(frequencyDays = 7)) },
                        label = { Text(stringResource(R.string.cloud_weekly)) },
                    )
                }
                ListItem(
                    headlineContent = { Text(stringResource(R.string.cloud_wifi_only)) },
                    supportingContent = { Text(stringResource(R.string.cloud_wifi_only_summary)) },
                    trailingContent = {
                        Switch(
                            checked = config.wifiOnly,
                            onCheckedChange = { persist(config.copy(wifiOnly = it)) },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { persist(config.copy(wifiOnly = !config.wifiOnly)) },
                )

                // Status
                val lastText = if (config.lastBackup > 0) {
                    DateTimeFormatter.ofPattern("d.M.yyyy HH:mm")
                        .format(Instant.ofEpochMilli(config.lastBackup).atZone(ZoneId.systemDefault()))
                } else stringResource(R.string.cloud_never)
                Text(
                    stringResource(R.string.cloud_last_backup, lastText),
                    style = MaterialTheme.typography.bodySmall,
                )
                config.lastError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                notice?.let {
                    Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        runBusy("now") {
                            try {
                                withContext(Dispatchers.IO) {
                                    runCloudBackup(context, CloudBackupStore.load(context))
                                }
                                CloudBackupStore.recordResult(context, true)
                            } catch (e: DriveConsentNeeded) {
                                throw e
                            } catch (e: Exception) {
                                CloudBackupStore.recordResult(context, false, e.message?.take(200))
                                throw e
                            }
                            config = CloudBackupStore.load(context)
                            remoteRefresh++
                            context.getString(R.string.cloud_backup_ok)
                        }
                    },
                    enabled = busy == null && config.password.isNotBlank() &&
                        (confirmPassword.isEmpty() || confirmPassword == config.password),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (busy == "now") CircularProgressIndicator(Modifier.padding(4.dp))
                    else {
                        Icon(Icons.Rounded.CloudUpload, null, Modifier.padding(end = 8.dp))
                        Text(stringResource(R.string.cloud_backup_now))
                    }
                }

            // Wiederherstellen: eigene Ansicht — die Liste steht nicht mehr
            // mitten in den Einstellungen.
            OutlinedButton(
                onClick = { showRestore = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Restore, null, Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.backup_restore_onboarding))
            }
            val available = remote
            if (available != null && available.isNotEmpty()) {
                Text(
                    context.getString(R.string.cloud_restore_count, available.size),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { if (restoreOnly) onRestoreBack?.invoke() else showRestore = false }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Text(
                    stringResource(R.string.cloud_restore_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            if (restoreOnly) {
                Text(
                    stringResource(R.string.cloud_restore_online_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
                )
            }

            if (needsConnect) providerSection()
            notice?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }

            // Wiederherstellen: eigener Bereich mit allen Cloud-Sicherungen,
            // neueste zuerst — auch von vor einer Neuinstallation.
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.cloud_restore), style = MaterialTheme.typography.titleSmall)
                TextButton(
                    onClick = { remoteRefresh++ },
                    enabled = busy == null,
                ) { Text(stringResource(R.string.cloud_restore_refresh)) }
            }
            when (val r = remote) {
                null -> Text(stringResource(R.string.cloud_restore_loading), style = MaterialTheme.typography.bodySmall)
                else -> if (r.isEmpty()) {
                    when {
                        config.provider == CloudProvider.DRIVE && config.driveAccount.isNotBlank() && driveNeedsConnect ->
                            Text(stringResource(R.string.cloud_drive_not_connected), style = MaterialTheme.typography.bodySmall)
                        listError != null ->
                            Text(listError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        else -> Text(stringResource(R.string.cloud_restore_empty), style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    // Nach Tag gruppiert, neueste zuerst; in einem Tag nach Uhrzeit.
                    val byDay = r.groupBy {
                        Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault()).toLocalDate()
                    }.toSortedMap(compareByDescending { it })
                    byDay.forEach { (day, items) ->
                        Text(
                            DateTimeFormatter.ofPattern("d.M.yyyy").format(day),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        items.forEach { item ->
                            val time = DateTimeFormatter.ofPattern("HH:mm")
                                .format(Instant.ofEpochMilli(item.date).atZone(ZoneId.systemDefault()))
                            val partInfo = (item as? RemoteItem.Telegram)
                                ?.takeIf { it.parts > 1 }
                                ?.let { " • " + context.getString(R.string.cloud_restore_parts, it.parts) }
                                .orEmpty()
                            val sizeInfo = if (item.size > 0) " • " + formatBackupSize(item.size) else ""
                            ListItem(
                                headlineContent = { Text(time) },
                                supportingContent = { Text("${item.label}$partInfo$sizeInfo") },
                                leadingContent = { Icon(Icons.Rounded.Restore, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (item is RemoteItem.Drive) {
                                            IconButton(
                                                onClick = { renameTarget = item; renameText = item.label },
                                                enabled = busy == null,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = stringResource(R.string.cloud_restore_rename),
                                                )
                                            }
                                            IconButton(
                                                onClick = { deleteTarget = item },
                                                enabled = busy == null,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    contentDescription = stringResource(R.string.cloud_restore_delete),
                                                )
                                            }
                                        }
                                        TextButton(
                                            onClick = {
                                                restoreTarget = item
                                                restorePassword = ""
                                            },
                                            enabled = busy == null,
                                        ) { Text(stringResource(R.string.cloud_restore_confirm)) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("OK") } },
            title = { Text(stringResource(R.string.cloud_howto)) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(stringResource(R.string.cloud_guide_intro), style = MaterialTheme.typography.bodyMedium)
                    TelegramBackupGuideStep(1, stringResource(R.string.cloud_guide_step1_title), stringResource(R.string.cloud_guide_step1_text))
                    TelegramBackupGuideStep(2, stringResource(R.string.cloud_guide_step2_title), stringResource(R.string.cloud_guide_step2_text))
                    TelegramBackupGuideStep(3, stringResource(R.string.cloud_guide_step3_title), stringResource(R.string.cloud_guide_step3_text))
                    TelegramBackupGuideStep(4, stringResource(R.string.cloud_guide_step4_title), stringResource(R.string.cloud_guide_step4_text))
                    TelegramBackupGuideStep(5, stringResource(R.string.cloud_guide_step5_title), stringResource(R.string.cloud_guide_step5_text))
                    TelegramBackupGuideStep(6, stringResource(R.string.cloud_guide_step6_title), stringResource(R.string.cloud_guide_step6_text))
                    Text(stringResource(R.string.cloud_guide_tip), style = MaterialTheme.typography.bodyMedium)
                }
            },
        )
    }

    restoreTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val t = target
                        restoreTarget = null
                        runBusy("restore") {
                            withContext(Dispatchers.IO) {
                                restoreCloudBackup(
                                    context,
                                    CloudBackupStore.load(context),
                                    when (t) {
                                        is RemoteItem.Telegram -> t.stamp
                                        is RemoteItem.Drive -> t.id
                                    },
                                    restorePassword,
                                )
                            }
                            remoteRefresh++
                            onRestored?.invoke()
                            context.getString(R.string.cloud_restore_ok)
                        }
                    },
                    enabled = restorePassword.isNotBlank() && busy == null,
                ) { Text(stringResource(R.string.cloud_restore_confirm)) }
            },
            dismissButton = { TextButton(onClick = { restoreTarget = null }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.cloud_restore_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.cloud_restore_warning))
                    OutlinedTextField(
                        value = restorePassword,
                        onValueChange = { restorePassword = it },
                        label = { Text(stringResource(R.string.cloud_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                    )
                    if (busy == "restore") CircularProgressIndicator()
                }
            },
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val t = target
                        val name = renameText.trim()
                        renameTarget = null
                        runBusy("rename") {
                            withContext(Dispatchers.IO) {
                                driveBackend?.rename(config.driveAccount, t.id, name)
                                    ?: throw java.io.IOException("drive not available in this build")
                            }
                            CloudBackupStore.renameRecord(context, CloudProvider.DRIVE, t.id, name)
                            remoteRefresh++
                            context.getString(R.string.cloud_restore_renamed)
                        }
                    },
                    enabled = renameText.isNotBlank() && busy == null,
                ) { Text(stringResource(R.string.cloud_restore_rename)) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.cloud_restore_rename_title)) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text(stringResource(R.string.cloud_restore_new_name)) },
                    singleLine = true,
                )
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val t = target
                        deleteTarget = null
                        runBusy("delete") {
                            withContext(Dispatchers.IO) {
                                driveBackend?.delete(config.driveAccount, t.id)
                                    ?: throw java.io.IOException("drive not available in this build")
                            }
                            CloudBackupStore.removeRecord(context, CloudProvider.DRIVE, t.id)
                            remoteRefresh++
                            context.getString(R.string.cloud_restore_deleted)
                        }
                    },
                    enabled = busy == null,
                ) { Text(stringResource(R.string.cloud_restore_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.cloud_restore_delete_title)) },
            text = { Text(stringResource(R.string.cloud_restore_delete_warning)) },
        )
    }
}

/** One numbered step of the Telegram backup guide — same look as the sync guide (GuideScreen). */
@Composable
private fun TelegramBackupGuideStep(number: Int, title: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(28.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                number.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Kurze Zusammenfassung für die Einstellungs-Übersicht. */
@Composable
fun cloudBackupSummary(): String {
    val context = LocalContext.current
    val config = remember { CloudBackupStore.load(context) }
    val driveOk = remember { DriveBackends.create(context) != null }
    return when (config.provider) {
        CloudProvider.NONE -> stringResource(R.string.cloud_off)
        CloudProvider.TELEGRAM -> stringResource(R.string.cloud_telegram)
        CloudProvider.DRIVE -> if (driveOk) stringResource(R.string.cloud_drive)
        else stringResource(R.string.cloud_drive_unavailable)
    }
}
