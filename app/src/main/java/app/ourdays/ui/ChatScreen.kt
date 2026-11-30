package app.ourdays.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.ourdays.data.TelegramAuthState
import app.ourdays.data.TelegramClient
import app.ourdays.data.TelegramCodeDelivery
import app.ourdays.data.TelegramConfig
import app.ourdays.data.TelegramContact
import app.ourdays.data.TelegramMessage
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ourdays.app.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Our Chat: the Telegram client screen. Login first (phone number, then
 * the code Telegram sends — or QR-code login with Telegram on another
 * device, which needs no code at all — then the two-step password if the
 * account has one), then an empty chat list — only connections the user
 * adds are shown.
 *
 * Text chat only, no calls in this round: TDLib exposes createCall /
 * acceptCall, but working voice/video calls need the native VoIP stack
 * inside the shipped .so (unverified for the prebuilt AAR used here),
 * RECORD_AUDIO permission, and a call UI with audio routing. No call button
 * is shown anywhere, so nothing promises what is not built.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OurChatScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember(context) { OurChatState(context.applicationContext, scope) }
    DisposableEffect(state) { onDispose { state.close() } }

    val authState by state.client.authState.collectAsState()
    val authBusy by state.authBusy.collectAsState()
    val showAdd by state.showAddDialog.collectAsState()
    val contacts by state.client.contacts.collectAsState()
    val selectedChatId by state.selectedChatId.collectAsState()
    val selectedContact = contacts.firstOrNull { it.chatId == selectedChatId }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(selectedContact?.displayName ?: stringResource(R.string.chat_title)) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedChatId != null) state.backToList() else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    if (authState is TelegramAuthState.Ready && selectedChatId == null) {
                        IconButton(onClick = { state.showAddDialog.value = true }) {
                            Icon(Icons.Filled.PersonAdd, stringResource(R.string.chat_add))
                        }
                        IconButton(onClick = { showLogoutConfirm = true }) {
                            Icon(Icons.Filled.Logout, stringResource(R.string.chat_logout))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val auth = authState) {
                is TelegramAuthState.NotConfigured -> NotConfiguredScreen(state)
                is TelegramAuthState.Starting -> CenteredProgress(R.string.chat_connecting)
                is TelegramAuthState.WaitPhoneNumber ->
                    LoginPhoneScreen(state, authBusy)
                is TelegramAuthState.WaitCode ->
                    LoginCodeScreen(state, auth, authBusy)
                is TelegramAuthState.WaitQrCode ->
                    LoginQrScreen(state, auth.link, authBusy)
                is TelegramAuthState.WaitPassword ->
                    LoginPasswordScreen(state, auth.hint, authBusy)
                is TelegramAuthState.Ready -> {
                    val chatId = selectedChatId
                    if (chatId != null && selectedContact != null) {
                        ConversationScreen(state, chatId)
                    } else {
                        ChatListScreen(state, contacts)
                    }
                }
                is TelegramAuthState.Error -> ErrorScreen(auth.message) { state.start() }
            }
        }
    }

    if (showAdd) AddContactDialog(state)
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(stringResource(R.string.chat_logout)) },
            text = { Text(stringResource(R.string.chat_logout_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirm = false
                    state.logOut()
                }) { Text(stringResource(R.string.chat_logout)) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

/**
 * Small chat button for the game, focus, and watch screens. Opens
 * [OurChatScreen]; the navigation wiring itself is done by the caller.
 */
@Composable
fun ChatFab(onClick: () -> Unit) {
    SmallFloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Icon(Icons.Filled.Chat, contentDescription = stringResource(R.string.chat_title))
    }
}

// ---- Login / setup ----

/**
 * In-app Telegram API setup — the fix for getting stuck at my.telegram.org.
 *
 * The old screen only had a button that opened the site in the external
 * browser, where the user was stranded with no way back. This screen keeps
 * everything in the app: numbered steps for where the two values come from,
 * paste fields, and Save. The link to my.telegram.org is OPTIONAL (clearly
 * labelled: open it yourself, then come back here and paste) — the user is
 * never forced to leave the app, and nothing here closes when they do.
 * No Custom Tab dependency exists in this app, so the link opens in the
 * system browser only when the user taps it, with the "come back and paste"
 * note right underneath.
 */
@Composable
private fun NotConfiguredScreen(state: OurChatState) {
    val uriHandler = LocalUriHandler.current
    var apiId by remember { mutableStateOf("") }
    var apiHash by remember { mutableStateOf("") }
    val busy by state.setupBusy.collectAsState()
    val saved by state.setupSaved.collectAsState()
    val invalid by state.setupInvalid.collectAsState()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Icon(
            Icons.Filled.Chat,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.chat_setup_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.chat_setup_intro),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.chat_setup_step1), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.chat_setup_step2), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.chat_setup_step3), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.chat_setup_step4), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        Button(onClick = { uriHandler.openUri("https://my.telegram.org") }) {
            Text(stringResource(R.string.chat_setup_open_site))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.chat_setup_open_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = apiId,
            onValueChange = { apiId = it.filter { c -> c.isDigit() } },
            label = { Text(stringResource(R.string.chat_setup_api_id)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = apiHash,
            onValueChange = { apiHash = it.trim() },
            label = { Text(stringResource(R.string.chat_setup_api_hash)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (invalid) {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.chat_setup_invalid),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (saved) {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.chat_setup_saved),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { state.saveApiCredentials(apiId, apiHash) },
            enabled = !busy && apiId.isNotBlank() && apiHash.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(stringResource(R.string.chat_setup_save))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CenteredProgress(textRes: Int) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(stringResource(textRes), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LoginPhoneScreen(state: OurChatState, busy: Boolean) {
    var phone by remember { mutableStateOf("") }
    val error by state.authError.collectAsState()
    LoginColumn(
        title = stringResource(R.string.chat_phone_title),
        hint = stringResource(R.string.chat_phone_hint),
        error = error?.let { raw ->
            if (raw.contains("PHONE_NUMBER_INVALID")) stringResource(R.string.chat_wrong_number)
            else if (raw.contains("PHONE_NUMBER_UNOCCUPIED")) stringResource(R.string.chat_unregistered)
            else raw
        },
    ) {
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text(stringResource(R.string.chat_phone_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { state.submitPhone(phone) },
            enabled = !busy && phone.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.chat_continue)) }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { state.requestQrCodeLogin() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.chat_qr_button)) }
    }
}

@Composable
private fun LoginCodeScreen(state: OurChatState, auth: TelegramAuthState.WaitCode, busy: Boolean) {
    var code by remember { mutableStateOf("") }
    val error by state.authError.collectAsState()
    val noticeRes by state.codeNotice.collectAsState()
    LoginColumn(
        title = stringResource(R.string.chat_code_title),
        hint = stringResource(R.string.chat_code_hint, auth.phoneNumber),
        error = error?.let { raw ->
            if (raw.contains("PHONE_CODE_INVALID")) stringResource(R.string.chat_code_wrong)
            else raw
        },
    ) {
        // How Telegram sent this code — the user was waiting for a
        // message while Telegram may have called instead.
        Text(
            stringResource(codeSentRes(auth.delivery)),
            style = MaterialTheme.typography.bodyMedium,
        )
        val nextRes = auth.nextDelivery?.let(::codeNextRes)
        if (nextRes != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(nextRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.filter { c -> c.isDigit() } },
            label = { Text(stringResource(R.string.chat_code_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { state.submitCode(code) },
            enabled = !busy && code.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.chat_verify)) }
        Spacer(Modifier.height(8.dp))
        if (auth.nextDelivery != null) {
            // TDLib has no separate "call me" call: resending uses the
            // next delivery method, so when that method is a call the
            // button says so.
            val isCall = auth.nextDelivery == TelegramCodeDelivery.Call ||
                auth.nextDelivery == TelegramCodeDelivery.FlashCall ||
                auth.nextDelivery == TelegramCodeDelivery.MissedCall
            TextButton(
                onClick = { state.resendCode() },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(
                        if (isCall) R.string.chat_code_call_me else R.string.chat_code_resend,
                    ),
                )
            }
        } else {
            Text(
                stringResource(R.string.chat_code_no_resend),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { state.requestQrCodeLogin() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.chat_qr_from_code)) }
        if (noticeRes != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(noticeRes!!),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** String resource saying how this code was sent, from TDLib's codeInfo.type */
private fun codeSentRes(delivery: TelegramCodeDelivery): Int = when (delivery) {
    TelegramCodeDelivery.TelegramMessage -> R.string.chat_code_sent_app
    TelegramCodeDelivery.Sms -> R.string.chat_code_sent_sms
    TelegramCodeDelivery.Call -> R.string.chat_code_sent_call
    TelegramCodeDelivery.FlashCall -> R.string.chat_code_sent_flash_call
    TelegramCodeDelivery.MissedCall -> R.string.chat_code_sent_missed_call
    TelegramCodeDelivery.Other -> R.string.chat_code_sent_other
}

/** String resource saying how the next code would be sent, or null when unknown */
private fun codeNextRes(delivery: TelegramCodeDelivery): Int? = when (delivery) {
    TelegramCodeDelivery.TelegramMessage -> R.string.chat_code_next_app
    TelegramCodeDelivery.Sms -> R.string.chat_code_next_sms
    TelegramCodeDelivery.Call -> R.string.chat_code_next_call
    TelegramCodeDelivery.FlashCall -> R.string.chat_code_next_flash_call
    TelegramCodeDelivery.MissedCall -> R.string.chat_code_next_missed_call
    TelegramCodeDelivery.Other -> null
}

/**
 * QR-code login. Shown only while the auth state is WaitQrCode, so the
 * code on screen is always the latest link TDLib issued — when TDLib
 * re-issues the link the state is replaced, this screen recomposes with
 * the new link, and the old QR disappears with the old state. When the
 * user scans, TDLib moves to Ready (or WaitPassword) by itself and this
 * screen unmounts; a stale QR can never linger after login.
 *
 * QrCode lives in SyncScreen.kt (same package, internal) and renders the
 * tg://login link with the existing ZXing renderer — no new dependency.
 */
@Composable
private fun LoginQrScreen(state: OurChatState, link: String, busy: Boolean) {
    val error by state.authError.collectAsState()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.chat_qr_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.chat_qr_intro),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        QrCode(
            link,
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.chat_qr_step1), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.chat_qr_step2), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.chat_qr_step3), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.chat_qr_waiting), style = MaterialTheme.typography.bodyMedium)
        }
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(16.dp))
        TextButton(
            onClick = { state.backToPhoneLogin() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.chat_qr_use_phone)) }
    }
}

@Composable
private fun LoginPasswordScreen(state: OurChatState, hint: String, busy: Boolean) {
    var password by remember { mutableStateOf("") }
    val error by state.authError.collectAsState()
    LoginColumn(
        title = stringResource(R.string.chat_password_title),
        hint = if (hint.isNotBlank()) {
            stringResource(R.string.chat_password_hint_with_hint, hint)
        } else {
            stringResource(R.string.chat_password_hint)
        },
        error = error?.let { raw ->
            if (raw.contains("PASSWORD_HASH_INVALID")) stringResource(R.string.chat_password_wrong)
            else raw
        },
    ) {
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.chat_password_label)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { state.submitPassword(password) },
            enabled = !busy && password.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.chat_unlock)) }
    }
}

@Composable
private fun LoginColumn(
    title: String,
    hint: String,
    error: String?,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Top) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        content()
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text(stringResource(R.string.chat_retry)) }
    }
}

// ---- Chat list ----

@Composable
private fun ChatListScreen(state: OurChatState, contacts: List<TelegramContact>) {
    if (contacts.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                stringResource(R.string.chat_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.chat_empty_text),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = { state.showAddDialog.value = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.chat_add))
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            items(contacts, key = { it.userId }) { contact ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(contact.displayName, fontWeight = FontWeight.Bold)
                        if (contact.username != null) {
                            Text(
                                "@${contact.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(onClick = { state.openChat(contact) }) {
                        Text(stringResource(R.string.chat_open))
                    }
                    IconButton(onClick = { state.removeContact(contact.userId) }) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.chat_remove))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddContactDialog(state: OurChatState) {
    var query by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    val errorRes by state.addErrorRes.collectAsState()
    val busy by state.addBusy.collectAsState()
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents ?: return@rememberLauncherForActivityResult
        val username = TelegramConfig.extractUsernameFromQr(contents)
        query = when {
            username != null -> username
            TelegramConfig.looksLikePhoneNumber(contents) ->
                TelegramConfig.normalizePhoneNumber(contents)
            else -> contents
        }
    }
    // Hoisted out of the onClick lambda below: stringResource is @Composable
    // and cannot be called from a click handler.
    val scanPrompt = stringResource(R.string.chat_scan_prompt)
    AlertDialog(
        onDismissRequest = { state.showAddDialog.value = false },
        title = { Text(stringResource(R.string.chat_add_title)) },
        text = {
            Column {
                Text(stringResource(R.string.chat_add_hint), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.chat_add_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(stringResource(R.string.chat_add_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorRes != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(errorRes!!),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        scanner.launch(
                            ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                .setPrompt(scanPrompt)
                                .setBeepEnabled(false)
                                .setOrientationLocked(false),
                        )
                    },
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                    Text(stringResource(R.string.chat_scan_qr))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && query.isNotBlank(),
                onClick = { state.addConnection(query, displayName) },
            ) { Text(stringResource(R.string.chat_add_button)) }
        },
        dismissButton = {
            TextButton(onClick = { state.showAddDialog.value = false }) {
                Icon(Icons.Filled.Close, contentDescription = null)
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

// ---- Conversation ----

@Composable
private fun ConversationScreen(state: OurChatState, chatId: Long) {
    val messages by state.messages.collectAsState()
    val loading by state.historyLoading.collectAsState()
    val sendError by state.sendError.collectAsState()
    var draft by remember(chatId) { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (messages.isEmpty()) {
            Text(
                stringResource(R.string.chat_no_messages),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                textAlign = TextAlign.Center,
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            reverseLayout = true,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages.asReversed(), key = { it.id }) { message ->
                MessageBubble(message)
            }
        }
        if (sendError != null) {
            Text(
                sendError!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(stringResource(R.string.chat_message_hint)) },
                maxLines = 4,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    val text = draft
                    draft = ""
                    state.sendMessage(chatId, text)
                },
                enabled = draft.isNotBlank(),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.chat_send))
            }
        }
    }
}

@Composable
private fun MessageBubble(message: TelegramMessage) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isOutgoing) Arrangement.End else Arrangement.Start,
    ) {
        Column(Modifier.widthIn(max = 280.dp).padding(4.dp)) {
            Box(
                Modifier.background(
                    color = if (message.isOutgoing) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(16.dp),
                ),
            ) {
                Text(
                    message.text,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = if (message.isOutgoing) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            Text(
                formatMessageTime(message.dateSeconds),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(
                    if (message.isOutgoing) Alignment.End else Alignment.Start,
                ).padding(horizontal = 4.dp),
            )
        }
    }
}

private val messageTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm")

private fun formatMessageTime(dateSeconds: Int): String = try {
    Instant.ofEpochSecond(dateSeconds.toLong())
        .atZone(ZoneId.systemDefault())
        .format(messageTimeFormatter)
} catch (e: Exception) {
    ""
}

// ---- Screen state ----

/** Holds the chat screen's UI state; the navigation wiring stays with the caller. */
private class OurChatState(private val context: Context, private val scope: CoroutineScope) {
    val client = TelegramClient(context)

    private val _selectedChatId = MutableStateFlow<Long?>(null)
    val selectedChatId: StateFlow<Long?> = _selectedChatId.asStateFlow()

    private val _messages = MutableStateFlow<List<TelegramMessage>>(emptyList())
    val messages: StateFlow<List<TelegramMessage>> = _messages.asStateFlow()

    private val _historyLoading = MutableStateFlow(false)
    val historyLoading: StateFlow<Boolean> = _historyLoading.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _codeNotice = MutableStateFlow<Int?>(null)

    /** String resource confirming a resend, shown on the code screen */
    val codeNotice: StateFlow<Int?> = _codeNotice.asStateFlow()

    private val _sendError = MutableStateFlow<String?>(null)
    val sendError: StateFlow<String?> = _sendError.asStateFlow()

    val showAddDialog = MutableStateFlow(false)

    private val _addBusy = MutableStateFlow(false)
    val addBusy: StateFlow<Boolean> = _addBusy.asStateFlow()

    private val _addErrorRes = MutableStateFlow<Int?>(null)
    val addErrorRes: StateFlow<Int?> = _addErrorRes.asStateFlow()

    init {
        scope.launch {
            client.incomingMessages.collect { message ->
                if (message.chatId == _selectedChatId.value) {
                    _messages.value = (_messages.value + message).distinctBy { it.id }
                }
            }
        }
    }

    private val _setupBusy = MutableStateFlow(false)
    val setupBusy: StateFlow<Boolean> = _setupBusy.asStateFlow()

    private val _setupSaved = MutableStateFlow(false)
    val setupSaved: StateFlow<Boolean> = _setupSaved.asStateFlow()

    private val _setupInvalid = MutableStateFlow(false)
    val setupInvalid: StateFlow<Boolean> = _setupInvalid.asStateFlow()

    fun start() = client.ensureStarted()

    /** Validates the typed API ID + hash and saves them on the device */
    fun saveApiCredentials(apiIdText: String, apiHashText: String) {
        scope.launch {
            _setupBusy.value = true
            _setupInvalid.value = false
            _setupSaved.value = false
            val apiId = TelegramConfig.parseApiId(apiIdText)
            val apiHash = apiHashText.trim()
            if (apiId == null || !TelegramConfig.isValidApiHash(apiHash)) {
                _setupInvalid.value = true
                _setupBusy.value = false
                return@launch
            }
            val ok = client.saveApiCredentials(apiId, apiHash)
            _setupBusy.value = false
            _setupSaved.value = ok
            if (!ok) _setupInvalid.value = true
        }
    }

    fun close() = client.close()

    fun submitPhone(phone: String) {
        scope.launch {
            _authBusy.value = true
            _authError.value = null
            _codeNotice.value = null
            val result = client.submitPhoneNumber(phone)
            _authBusy.value = false
            result.onFailure { _authError.value = it.message }
        }
    }

    fun submitCode(code: String) {
        scope.launch {
            _authBusy.value = true
            _authError.value = null
            _codeNotice.value = null
            val result = client.submitCode(code)
            _authBusy.value = false
            result.onFailure { _authError.value = it.message }
        }
    }

    /** Starts QR-code login from the phone or code screen */
    fun requestQrCodeLogin() {
        scope.launch {
            _authBusy.value = true
            _authError.value = null
            _codeNotice.value = null
            val result = client.requestQrCodeLogin()
            _authBusy.value = false
            result.onFailure { _authError.value = floodWaitMessage(it.message) ?: it.message }
        }
    }

    /** Asks Telegram to send the login code again (via the next delivery method) */
    fun resendCode() {
        scope.launch {
            _authBusy.value = true
            _authError.value = null
            _codeNotice.value = null
            val result = client.resendCode()
            _authBusy.value = false
            result
                .onSuccess { _codeNotice.value = R.string.chat_code_resent }
                .onFailure { _authError.value = floodWaitMessage(it.message) ?: it.message }
        }
    }

    /** Leaves the QR screen and tries to return to phone-number login (client restart; see TelegramClient.restartLogin) */
    fun backToPhoneLogin() {
        _authError.value = null
        _codeNotice.value = null
        client.restartLogin()
    }

    /**
     * Turns a TDLib FLOOD_WAIT_<seconds> error into a plain message with
     * the wait time, or null when the error is not a flood-wait.
     */
    private fun floodWaitMessage(raw: String?): String? {
        val seconds = raw?.let {
            Regex("FLOOD_WAIT_(\\d+)").find(it)?.groupValues?.getOrNull(1)?.toLongOrNull()
        } ?: return null
        return when {
            seconds >= 3600 -> context.getString(R.string.chat_code_flood_wait_hours, seconds / 3600)
            seconds >= 60 -> context.getString(R.string.chat_code_flood_wait_minutes, seconds / 60)
            else -> context.getString(R.string.chat_code_flood_wait)
        }
    }

    fun submitPassword(password: String) {
        scope.launch {
            _authBusy.value = true
            _authError.value = null
            val result = client.submitPassword(password)
            _authBusy.value = false
            result.onFailure { _authError.value = it.message }
        }
    }

    fun logOut() {
        scope.launch {
            _selectedChatId.value = null
            _messages.value = emptyList()
            client.logOut()
        }
    }

    fun openChat(contact: TelegramContact) {
        scope.launch {
            _historyLoading.value = true
            val chatId = client.openChat(contact.userId)
            if (chatId != null) {
                _selectedChatId.value = chatId
                _messages.value = client.loadHistory(chatId)
            }
            _historyLoading.value = false
        }
    }

    fun backToList() {
        _selectedChatId.value = null
        _messages.value = emptyList()
    }

    fun removeContact(userId: Long) {
        scope.launch {
            if (_selectedChatId.value != null &&
                client.contacts.value.firstOrNull { it.userId == userId }?.chatId == _selectedChatId.value
            ) {
                backToList()
            }
            client.removeContact(userId)
        }
    }

    fun addConnection(query: String, displayName: String) {
        scope.launch {
            _addBusy.value = true
            _addErrorRes.value = null
            val trimmed = query.trim()
            val contact = if (TelegramConfig.looksLikePhoneNumber(trimmed)) {
                client.resolveContactByPhone(trimmed, displayName)
            } else {
                client.resolveContactByUsername(trimmed)
            }
            _addBusy.value = false
            if (contact == null) {
                _addErrorRes.value = if (TelegramConfig.looksLikePhoneNumber(trimmed)) {
                    R.string.chat_add_not_telegram
                } else {
                    R.string.chat_add_not_found
                }
            } else {
                client.addContact(contact)
                showAddDialog.value = false
            }
        }
    }

    fun sendMessage(chatId: Long, text: String) {
        scope.launch {
            _sendError.value = null
            val sent = client.sendText(chatId, text)
            if (sent == null) {
                _sendError.value = context.getString(R.string.chat_send_failed)
            } else {
                _messages.value = (_messages.value + sent).distinctBy { it.id }
            }
        }
    }
}
