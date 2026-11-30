package app.ourdays.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.tdlibandroid.ktx.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.drinkless.tdlib.TdApi
import java.io.File

/**
 * Our Chat: a small Telegram client on TDLib (Telegram's official client
 * library), via the prebuilt `io.github.tdlib-android:core:0.1.3` AAR
 * (TDLib 1.8.71, libtdjni.so for all 4 ABIs) and its `:ktx` coroutines
 * wrapper. The wrapper owns setTdlibParameters; this class owns the auth
 * state machine, the added-connections allowlist, and 1:1 text chat.
 *
 * Privacy rule: ONLY connections the user added here are ever shown or
 * messaged. Everything else on the Telegram account stays hidden — incoming
 * updates for other chats are ignored, and history is only ever loaded for
 * an added connection's chat.
 *
 * Chat only: no calls in this round. TDLib exposes createCall/acceptCall,
 * but working calls need the native VoIP stack in the shipped .so (unverified
 * for this prebuilt AAR), audio permissions, and a call UI — see ChatScreen.
 *
 * The TDLib session (login) is stored by TDLib itself under filesDir/tdlib,
 * so the user stays logged in across app restarts. The allowlist lives in
 * the app's existing "love" DataStore, next to the premium flag.
 */
class TelegramClient(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tdClient: TdClient? = null
    private var expectClose = false

    /**
     * API credentials, resolved at startup: the values the user typed into
     * the in-app setup screen (DataStore) win; the compile-time constants
     * in [TelegramConfig] are only fallback placeholders. Never a real
     * value in code.
     */
    private val repository = LoveRepository(context)
    private var resolvedApiId: Int = TelegramConfig.API_ID
    private var resolvedApiHash: String = TelegramConfig.API_HASH

    private val _authState = MutableStateFlow<TelegramAuthState>(
        if (TelegramConfig.isConfigured()) TelegramAuthState.Starting else TelegramAuthState.NotConfigured,
    )

    /** Current login state; the UI renders login, list, or chat from this */
    val authState: StateFlow<TelegramAuthState> = _authState.asStateFlow()

    private val _contacts = MutableStateFlow<List<TelegramContact>>(emptyList())

    /** Added connections only, from the local allowlist */
    val contacts: StateFlow<List<TelegramContact>> = _contacts.asStateFlow()

    private val _incoming = MutableSharedFlow<TelegramMessage>(extraBufferCapacity = 64)

    /** New text messages in allowed chats, as they arrive */
    val incomingMessages: SharedFlow<TelegramMessage> = _incoming.asSharedFlow()

    /** chatId -> userId for allowed chats, so incoming updates can be filtered */
    private val allowedChatIds = mutableMapOf<Long, Long>()

    init {
        scope.launch {
            context.dataStore.data.map { decodeAllowedContacts(it[ALLOWED_CONTACTS_KEY]) }
                .collect { list ->
                    _contacts.value = list
                    allowedChatIds.clear()
                    list.forEach { if (it.chatId != 0L) allowedChatIds[it.chatId] = it.userId }
                }
        }
        scope.launch {
            resolveCredentials()
            if (isConfigured) ensureStarted()
        }
    }

    /** True once real API credentials are stored on the device (or compiled in) */
    val isConfigured: Boolean
        get() = TelegramConfig.isConfigured(resolvedApiId, resolvedApiHash)

    /** Reads the stored API ID + hash (if the user saved them) into memory */
    private suspend fun resolveCredentials() {
        val stored = runCatching { repository.telegramApiCredentials.first() }.getOrNull()
        if (stored != null) {
            resolvedApiId = stored.first
            resolvedApiHash = stored.second
        }
    }

    /**
     * Saves API credentials the user typed in the setup screen, then starts
     * TDLib with them. Returns false when the values do not look like a real
     * API ID / hash (the screen shows its own error in that case).
     */
    suspend fun saveApiCredentials(apiId: Int, apiHash: String): Boolean {
        if (!TelegramConfig.isConfigured(apiId, apiHash)) return false
        repository.saveTelegramApiCredentials(apiId, apiHash)
        resolvedApiId = apiId
        resolvedApiHash = apiHash
        ensureStarted()
        return true
    }

    /** Starts TDLib (once) and begins collecting authorization updates */
    fun ensureStarted() {
        scope.launch {
            resolveCredentials()
            if (!isConfigured) {
                _authState.value = TelegramAuthState.NotConfigured
                return@launch
            }
            if (tdClient != null) return@launch
            try {
                try {
                    System.loadLibrary("tdjni")
                } catch (e: UnsatisfiedLinkError) {
                    _authState.value = TelegramAuthState.Error(
                        "Telegram engine could not be loaded on this phone (${e.message}).",
                    )
                    return@launch
                }
                val tdlibDir = File(context.filesDir, "tdlib").apply { mkdirs() }
                val client = TdClient(
                    filesDir = tdlibDir.absolutePath,
                    apiId = resolvedApiId,
                    apiHash = resolvedApiHash,
                )
                tdClient = client
                client.init()
                _authState.value = TelegramAuthState.Starting
                client.updates.collect { update -> onUpdate(update) }
            } catch (e: Exception) {
                if (tdClient == null) {
                    _authState.value = TelegramAuthState.Error(e.message ?: "Telegram could not start.")
                }
            }
        }
    }

    /** Stops the TDLib client (session stays saved in its own database) */
    fun close() {
        scope.launch {
            expectClose = true
            runCatching { tdClient?.close() }
            tdClient = null
        }
    }

    /** Sends the phone number; TDLib then sends the login code */
    suspend fun submitPhoneNumber(phone: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = TelegramConfig.normalizePhoneNumber(phone)
            require(TelegramConfig.isValidPhoneNumber(normalized)) { "Enter a phone number with country code, e.g. +8801XXXXXXXXX." }
            send(TdApi.SetAuthenticationPhoneNumber(normalized, null))
            Unit
        }
    }

    /**
     * Sends the code Telegram sent. A wrong code fails with
     * PHONE_CODE_INVALID — the UI turns that into a friendly message.
     */
    suspend fun submitCode(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = code.trim()
            require(trimmed.isNotEmpty()) { "Enter the code Telegram sent you." }
            send(TdApi.CheckAuthenticationCode(trimmed))
            Unit
        }
    }

    /** Sends the two-step verification (2FA) password, if the account has one */
    suspend fun submitPassword(password: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(password.isNotEmpty()) { "Enter your two-step verification password." }
            send(TdApi.CheckAuthenticationPassword(password))
            Unit
        }
    }

    /**
     * Starts QR-code login: TDLib then emits
     * AuthorizationStateWaitOtherDeviceConfirmation with the login link
     * (there is no authorizationStateWaitQrCode in TDLib 1.8 — that name
     * only exists in Telegram Web clients; the app-side state is still
     * called WaitQrCode). Works from WaitPhoneNumber, and from WaitCode /
     * WaitPassword when no other auth request is pending, so it is offered
     * on both screens. Scanning the code on another logged-in device
     * finishes login — TDLib moves to Ready (or WaitPassword for 2FA) by
     * itself. No code is needed, so this is the way out when Telegram
     * fails to deliver a code at all.
     */
    suspend fun requestQrCodeLogin(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            send(TdApi.RequestQrCodeAuthentication(longArrayOf()))
            Unit
        }
    }

    /**
     * Asks Telegram to send the login code again, using the next delivery
     * method TDLib reported (see [TelegramAuthState.WaitCode.nextDelivery]).
     * Only works in WaitCode, when a next method exists and Telegram's
     * timeout has passed — otherwise TDLib answers with an error, which
     * the UI shows honestly (including flood-wait). There is no separate
     * TDLib call to ask for a phone call: when the next method is a call,
     * this resend IS the "call me" request, and the code screen labels
     * the button that way.
     */
    suspend fun resendCode(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            send(TdApi.ResendAuthenticationCode())
            Unit
        }
    }

    /**
     * Leaves the QR-code screen and tries to return to phone-number login.
     * TDLib 1.8 has no "cancel QR login" call, so the only way back is to
     * restart the client: this closes it (local session data is kept —
     * this is a close, not a logout) and starts it again. Whether TDLib
     * then reports WaitPhoneNumber or resumes the QR state is not
     * documented — confirm on the phone test.
     */
    fun restartLogin() {
        scope.launch {
            expectClose = true
            runCatching { tdClient?.close() }
            tdClient = null
            _authState.value = TelegramAuthState.Starting
            ensureStarted()
        }
    }

    /** Logs out of Telegram on this phone and restarts the client for a fresh login */
    suspend fun logOut(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            expectClose = true
            runCatching { send(TdApi.LogOut()) }
            runCatching { tdClient?.close() }
            tdClient = null
            _authState.value = TelegramAuthState.Starting
            ensureStarted()
        }
    }

    /**
     * Resolves an @username to a user. Returns null when there is no such
     * public chat, or it is not a private (1:1) chat.
     */
    suspend fun resolveContactByUsername(username: String): TelegramContact? =
        withContext(Dispatchers.IO) {
            val normalized = TelegramConfig.normalizeUsername(username)
            if (!TelegramConfig.isValidUsername(normalized)) return@withContext null
            runCatching {
                val chat = send(TdApi.SearchPublicChat(normalized)) as? TdApi.Chat ?: return@runCatching null
                val userId = (chat.type as? TdApi.ChatTypePrivate)?.userId ?: return@runCatching null
                val user = send(TdApi.GetUser(userId)) as? TdApi.User ?: return@runCatching null
                contactFromUser(user)
            }.getOrNull()
        }

    /**
     * Resolves a phone number to a user by importing it as a Telegram
     * contact (that is how Telegram works: a phone number can only be
     * messaged once it is a contact). Returns null when the number is not
     * on Telegram. [displayName] is the name the contact gets in Telegram.
     */
    suspend fun resolveContactByPhone(phone: String, displayName: String): TelegramContact? =
        withContext(Dispatchers.IO) {
            val normalized = TelegramConfig.normalizePhoneNumber(phone)
            if (!TelegramConfig.isValidPhoneNumber(normalized)) return@withContext null
            runCatching {
                val contact = TdApi.ImportedContact(
                    normalized,
                    displayName.trim().ifBlank { normalized },
                    "",
                    null,
                )
                val result = send(TdApi.ImportContacts(arrayOf(contact))) as? TdApi.ImportedContacts
                    ?: return@runCatching null
                val userId = result.userIds.firstOrNull() ?: return@runCatching null
                if (userId == 0L) return@runCatching null // number is not on Telegram
                val user = send(TdApi.GetUser(userId)) as? TdApi.User ?: return@runCatching null
                contactFromUser(user)
            }.getOrNull()
        }

    /** Adds a resolved user to the local allowlist (shown in the chat list) */
    suspend fun addContact(contact: TelegramContact) {
        val current = context.dataStore.data.first()[ALLOWED_CONTACTS_KEY]
        val updated = (decodeAllowedContacts(current) + contact).distinctBy { it.userId }
        context.dataStore.edit { it[ALLOWED_CONTACTS_KEY] = encodeAllowedContacts(updated) }
    }

    /** Removes a connection from the allowlist (chat history on Telegram is untouched) */
    suspend fun removeContact(userId: Long) {
        val current = context.dataStore.data.first()[ALLOWED_CONTACTS_KEY]
        val updated = decodeAllowedContacts(current).filterNot { it.userId == userId }
        context.dataStore.edit { it[ALLOWED_CONTACTS_KEY] = encodeAllowedContacts(updated) }
    }

    /**
     * Opens (creates if needed) the 1:1 chat with an added connection and
     * remembers its chatId, so incoming messages can be matched to it.
     */
    suspend fun openChat(userId: Long): Long? = withContext(Dispatchers.IO) {
        runCatching {
            val chat = send(TdApi.CreatePrivateChat(userId, false)) as? TdApi.Chat
                ?: return@runCatching null
            val current = context.dataStore.data.first()[ALLOWED_CONTACTS_KEY]
            val updated = decodeAllowedContacts(current).map {
                if (it.userId == userId) it.copy(chatId = chat.id) else it
            }
            context.dataStore.edit { it[ALLOWED_CONTACTS_KEY] = encodeAllowedContacts(updated) }
            allowedChatIds[chat.id] = userId
            chat.id
        }.getOrNull()
    }

    /** Newest-first history becomes oldest-first for the message list */
    suspend fun loadHistory(chatId: Long, limit: Int = 50): List<TelegramMessage> =
        withContext(Dispatchers.IO) {
            runCatching {
                val result = send(TdApi.GetChatHistory(chatId, 0L, 0, limit, false)) as? TdApi.Messages
                    ?: return@runCatching emptyList<TelegramMessage>()
                result.messages.mapNotNull { it.toModel() }.reversed()
            }.getOrDefault(emptyList())
        }

    /** Sends a text message; returns the sent message, or null on failure */
    suspend fun sendText(chatId: Long, text: String): TelegramMessage? = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withContext null
        runCatching {
            val content = TdApi.InputMessageText(
                TdApi.FormattedText(trimmed, emptyArray()),
                null,
                false,
            )
            val options = TdApi.MessageSendOptions(
                null, false, false, false, false, 0L, false, null, 0L, 0, false,
            )
            val result = send(TdApi.SendMessage(chatId, null, null, options, null, content))
            (result as? TdApi.Message)?.toModel()
        }.getOrNull()
    }

    // ---- TDLib plumbing ----

    private suspend fun onUpdate(update: TdApi.Update) {
        when (update) {
            is TdApi.UpdateAuthorizationState -> onAuthorizationState(update.authorizationState)
            is TdApi.UpdateNewMessage -> {
                val message = update.message.toModel() ?: return
                if (!isAllowedChat(message.chatId)) return
                _incoming.emit(message)
            }
        }
    }

    private suspend fun onAuthorizationState(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                // The ktx wrapper sends the parameters in init(); nothing to do.
                _authState.value = TelegramAuthState.Starting
            }
            // No WaitEncryptionKey branch: TDLib 1.8 (bundled in
            // tdlib-android 0.1.3) removed that authorization state and
            // CheckDatabaseEncryptionKey — the local database needs no key
            // step, so login goes straight to WaitPhoneNumber.
            is TdApi.AuthorizationStateWaitPhoneNumber ->
                _authState.value = TelegramAuthState.WaitPhoneNumber
            is TdApi.AuthorizationStateWaitCode -> {
                val info = state.codeInfo
                _authState.value = TelegramAuthState.WaitCode(
                    phoneNumber = info.phoneNumber,
                    delivery = info.type.toDelivery(),
                    nextDelivery = info.nextType?.toDelivery(),
                    resendTimeoutSeconds = info.timeout,
                )
            }
            is TdApi.AuthorizationStateWaitOtherDeviceConfirmation ->
                // QR login: TDLib 1.8 has no WaitQrCode state — this is it.
                // The link is re-issued frequently; every update replaces
                // the app-side WaitQrCode, so the QR screen re-renders and
                // a stale code is never shown.
                _authState.value = TelegramAuthState.WaitQrCode(state.link)
            is TdApi.AuthorizationStateWaitPassword ->
                _authState.value = TelegramAuthState.WaitPassword(state.passwordHint)
            is TdApi.AuthorizationStateReady ->
                _authState.value = TelegramAuthState.Ready
            is TdApi.AuthorizationStateLoggingOut,
            is TdApi.AuthorizationStateClosing,
            is TdApi.AuthorizationStateClosed -> {
                if (expectClose) {
                    expectClose = false
                    _authState.value = TelegramAuthState.WaitPhoneNumber
                } else {
                    _authState.value = TelegramAuthState.Error("Telegram connection closed.")
                }
            }
            else -> Unit // WaitRegistration, etc.: not used here
        }
    }

    /** Maps TDLib's AuthenticationCodeType to [TelegramCodeDelivery] */
    private fun TdApi.AuthenticationCodeType.toDelivery(): TelegramCodeDelivery = when (this) {
        is TdApi.AuthenticationCodeTypeTelegramMessage -> TelegramCodeDelivery.TelegramMessage
        is TdApi.AuthenticationCodeTypeSms -> TelegramCodeDelivery.Sms
        is TdApi.AuthenticationCodeTypeCall -> TelegramCodeDelivery.Call
        is TdApi.AuthenticationCodeTypeFlashCall -> TelegramCodeDelivery.FlashCall
        is TdApi.AuthenticationCodeTypeMissedCall -> TelegramCodeDelivery.MissedCall
        else -> TelegramCodeDelivery.Other // e.g. Fragment, Firebase: shown generically
    }

    /** True when the chat belongs to an added connection (resolves unknown chats once) */
    private suspend fun isAllowedChat(chatId: Long): Boolean {
        if (allowedChatIds.containsKey(chatId)) return true
        val allowedUserIds = _contacts.value.map { it.userId }.toSet()
        if (allowedUserIds.isEmpty()) return false
        val chat = runCatching { send(TdApi.GetChat(chatId)) as? TdApi.Chat }.getOrNull()
            ?: return false
        val userId = (chat.type as? TdApi.ChatTypePrivate)?.userId ?: return false
        if (userId !in allowedUserIds) return false
        allowedChatIds[chatId] = userId
        return true
    }

    /**
     * Sends one TDLib request. The ktx wrapper throws on errors; an
     * [TdApi.Error] result is also turned into an exception, so callers can
     * use plain runCatching. TDLib error code 406 must never be shown to the
     * user, so it becomes a generic message.
     */
    private suspend fun send(function: TdApi.Function<out TdApi.Object>): TdApi.Object {
        val client = tdClient ?: throw IllegalStateException("Telegram client is not started.")
        val result: TdApi.Object = try {
            client.send(function)
        } catch (e: Exception) {
            throw Exception(e.message ?: "Telegram request failed.", e)
        }
        val error = result as? TdApi.Error
        if (error != null) {
            val message = if (error.code == 406) {
                "Something went wrong. Please try again."
            } else {
                error.message
            }
            throw Exception(message)
        }
        return result
    }

    private fun contactFromUser(user: TdApi.User): TelegramContact {
        val name = listOf(user.firstName, user.lastName)
            .filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { user.phoneNumber }
            .ifBlank { "Telegram user" }
        val username = user.usernames?.activeUsernames?.firstOrNull()?.takeIf { it.isNotBlank() }
        val existing = _contacts.value.firstOrNull { it.userId == user.id }
        return TelegramContact(
            userId = user.id,
            displayName = existing?.displayName ?: name,
            username = username,
            chatId = existing?.chatId ?: 0L,
        )
    }

    private fun TdApi.Message.toModel(): TelegramMessage? {
        val text = (content as? TdApi.MessageText)?.text?.text ?: return null
        return TelegramMessage(
            id = id,
            chatId = chatId,
            text = text,
            isOutgoing = isOutgoing,
            dateSeconds = date,
        )
    }

    companion object {
        private val ALLOWED_CONTACTS_KEY = stringPreferencesKey("telegram_allowed_contacts")
    }
}

/** Login progress, as driven by TDLib's updateAuthorizationState */
sealed interface TelegramAuthState {
    /** No API credentials yet — show the setup message */
    data object NotConfigured : TelegramAuthState

    /** TDLib is starting up */
    data object Starting : TelegramAuthState

    /** Needs the phone number */
    data object WaitPhoneNumber : TelegramAuthState

    /** Needs the code Telegram sent to [phoneNumber]; [delivery] says how it was sent */
    data class WaitCode(
        val phoneNumber: String,
        val delivery: TelegramCodeDelivery = TelegramCodeDelivery.Other,
        val nextDelivery: TelegramCodeDelivery? = null,
        val resendTimeoutSeconds: Int = 0,
    ) : TelegramAuthState

    /**
     * Waiting for the user to scan the QR code on another logged-in
     * device. [link] is the tg://login link TDLib issued; it changes
     * often, and each new link replaces this state, so the QR screen
     * always renders the latest one. Mapped from TDLib's
     * AuthorizationStateWaitOtherDeviceConfirmation — TDLib 1.8 has no
     * state literally named WaitQrCode.
     */
    data class WaitQrCode(val link: String) : TelegramAuthState

    /** Needs the two-step verification password; [hint] may be empty */
    data class WaitPassword(val hint: String) : TelegramAuthState

    /** Logged in — show the chat list */
    data object Ready : TelegramAuthState

    /** Something failed; [message] is safe to show */
    data class Error(val message: String) : TelegramAuthState
}

/** How Telegram delivered (or will next deliver) a login code, from TDLib's AuthenticationCodeType */
enum class TelegramCodeDelivery {
    /** A private Telegram message on another logged-in device */
    TelegramMessage,

    /** An SMS to the phone number */
    Sms,

    /** A phone call the user answers to hear the code */
    Call,

    /** An immediately cancelled call; the calling number itself is the code */
    FlashCall,

    /** An immediately cancelled call; the last digits of the calling number are the code */
    MissedCall,

    /** Any other method TDLib reports (e.g. Fragment, Firebase), or unknown */
    Other,
}

/** One added connection: a Telegram user, shown only because the user added them */
data class TelegramContact(
    val userId: Long,
    val displayName: String,
    val username: String? = null,
    val chatId: Long = 0L,
)

/** One text message in a 1:1 chat (other content types are skipped) */
data class TelegramMessage(
    val id: Long,
    val chatId: Long,
    val text: String,
    val isOutgoing: Boolean,
    val dateSeconds: Int,
)

// ---- Allowlist codec (pure, unit-tested) ----

/**
 * One line per connection, tab-separated: userId, chatId, display name,
 * username. Display names are sanitized so tabs/newlines can't break a line;
 * malformed lines are skipped on decode.
 */
fun encodeAllowedContacts(contacts: List<TelegramContact>): String =
    contacts.distinctBy { it.userId }.joinToString("\n") { contact ->
        listOf(
            contact.userId.toString(),
            contact.chatId.toString(),
            contact.displayName.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim(),
            contact.username ?: "",
        ).joinToString("\t")
    }

fun decodeAllowedContacts(raw: String?): List<TelegramContact> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.lineSequence().mapNotNull { line ->
        val parts = line.split("\t")
        if (parts.size < 3) return@mapNotNull null
        val userId = parts[0].toLongOrNull() ?: return@mapNotNull null
        if (userId == 0L) return@mapNotNull null
        val chatId = parts[1].toLongOrNull() ?: 0L
        val displayName = parts[2].trim().ifBlank { return@mapNotNull null }
        val username = parts.getOrNull(3)?.trim()?.takeIf { it.isNotBlank() }
        TelegramContact(userId = userId, displayName = displayName, username = username, chatId = chatId)
    }.distinctBy { it.userId }.toList()
}
