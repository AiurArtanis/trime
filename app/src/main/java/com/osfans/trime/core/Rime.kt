/*
 * SPDX-FileCopyrightText: 2015 - 2025 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.core

import com.osfans.trime.BuildConfig
import com.osfans.trime.core.data.DataManager
import com.osfans.trime.core.data.UserDataManager
import com.osfans.trime.data.opencc.OpenCCDictManager
import com.osfans.trime.data.prefs.AppPrefs
import com.osfans.trime.ime.core.InlinePreeditMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import timber.log.Timber
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.minutes

/**
 * Rime JNI and instance methods
 *
 * @see [librime](https://github.com/rime/librime)
 */
class Rime :
    RimeApi,
    RimeLifecycleOwner {
    private val lifecycleRegistry = RimeLifecycleRegistry()
    override val lifecycle get() = lifecycleRegistry

    override val messageFlow = messageFlow_.asSharedFlow()

    override val isReady: Boolean
        get() = lifecycle.currentState == RimeLifecycle.State.READY

    override var schemaCached = RimeSchema(".default")
        private set

    override var statusCached = StatusProto()
        private set

    override var compositionCached = CompositionProto()
        private set

    override var hasMenu: Boolean = false
        private set

    override var paging: Boolean = false
        private set

    private val sharedInputState by AppPrefs.defaultInstance().general.sharedInputState

    /**
     * Client app the IME last asked for, null for the shared state. Kept across
     * a maintenance round so the session can be restored once Rime is usable.
     */
    private var requestedPkgName: String? = null

    /** Client app of the session active in the native pool, null when shared or none. */
    @Volatile
    private var activePkgName: String? = null

    /** ASCII mode to put back when the forced one is released. */
    private var asciiBeforeForce: Boolean? = null

    /** `app_options` of the deployed `default` config, loaded on first use. */
    private var appOptions: Map<String, Map<String, Boolean>>? = null

    private val dispatcher =
        RimeDispatcher(
            object : RimeDispatcher.RimeController {
                override fun nativeStartup() {
                    startRime(false)
                    lifecycleRegistry.emitEvent(RimeLifecycle.Event.ON_READY)
                }

                override fun nativeFinalize() {
                    exitRime()
                    onSessionsDropped()
                }
            },
        )

    private val lock = Mutex()
    private val maintenanceGate = MaintenanceGate()
    private val optionsCached = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    private val inlinePreeditMode by AppPrefs.defaultInstance().general.inlinePreeditMode
    private val showAsciiSwitchTips by AppPrefs.defaultInstance().general.asciiSwitchTips

    private var asciiSwitchTipsJob: Job? = null
    private var isNullInputType = true
    private var lastAsciiTipsText = ""
    private var pagingMode = false

    init {
        if (lifecycle.currentState != RimeLifecycle.State.STOPPED) {
            throw IllegalStateException("Rime has already been created!")
        }
    }

    private suspend inline fun <T> withRimeContext(crossinline block: suspend () -> T): T = maintenanceGate.run {
        withContext(dispatcher) { block() }
    }

    override suspend fun isEmpty(): Boolean = withRimeContext {
        getCurrentRimeSchema() == ".default" // 無方案
    }

    override suspend fun deploy() = deployConfiguration(true, {}, {}, {})

    override suspend fun replaceConfiguration(install: () -> Unit, rollback: () -> Unit, prepare: () -> Unit) = deployConfiguration(false, install, rollback, prepare)

    private suspend fun deployConfiguration(sync: Boolean, install: () -> Unit, rollback: () -> Unit, prepare: () -> Unit) = lock.withLock {
        maintenanceGate.run {
            check(!com.osfans.trime.TrimeApplication.getInstance().isDirectBootMode) { "Unlock the device before changing configuration" }
            val finished = CompletableDeferred<Boolean>()
            val handler: (RimeMessage<*>) -> Unit = { message ->
                if (message is RimeMessage.DeployMessage) {
                    when (message.data) {
                        RimeMessage.DeployMessage.State.Success -> finished.complete(true)
                        RimeMessage.DeployMessage.State.Failure -> finished.complete(false)
                        else -> Unit
                    }
                }
            }
            try {
                MaintenanceDiagnostics.record("deploy.prepare")
                withContext(dispatcher) { stopForMaintenance() }
                if (sync) check(UserDataManager.sync()) { "User data sync failed" }
                withContext(Dispatchers.IO) {
                    prepare()
                    install()
                }
                registerRimeMessageHandler(handler)
                withContext(dispatcher) { startRime(true) }
                check(withTimeout(5.minutes) { finished.await() }) { "Rime deploy failed" }
                withContext(dispatcher) { resumeEditorSession() }
                MaintenanceDiagnostics.record("deploy.completed")
            } catch (e: Exception) {
                MaintenanceDiagnostics.record("deploy.recovery", e.javaClass.simpleName)
                withContext(kotlinx.coroutines.NonCancellable) {
                    withContext(dispatcher) { stopForMaintenance() }
                    try {
                        withContext(Dispatchers.IO) { rollback() }
                    } catch (recovery: Exception) {
                        e.addSuppressed(recovery)
                    } finally {
                        try {
                            withContext(dispatcher) { restartAfterMaintenance() }
                        } catch (restart: Exception) {
                            e.addSuppressed(restart)
                        }
                    }
                }
                throw e
            } finally {
                unregisterRimeMessageHandler(handler)
            }
        }
    }

    override suspend fun updateConfig() = withRimeContext {
        stopForMaintenance()
        restartAfterMaintenance()
    }

    // Never mirror a live native user database. Keep the upstream two-way sync engine.
    private suspend fun syncStopped(): Boolean {
        withContext(dispatcher) { stopForMaintenance() }
        return try {
            UserDataManager.sync()
        } finally {
            withContext(kotlinx.coroutines.NonCancellable + dispatcher) { restartAfterMaintenance() }
        }
    }

    override suspend fun syncUserData(): Boolean = lock.withLock {
        maintenanceGate.run {
            if (!syncStopped()) return@run false
            val finished = CompletableDeferred<Boolean>()
            val handler: (RimeMessage<*>) -> Unit = { message ->
                if (message is RimeMessage.DeployMessage) {
                    when (message.data) {
                        RimeMessage.DeployMessage.State.Success -> finished.complete(true)
                        RimeMessage.DeployMessage.State.Failure -> finished.complete(false)
                        else -> Unit
                    }
                }
            }
            registerRimeMessageHandler(handler)
            try {
                val started = withContext(dispatcher) { syncRimeUserData().also { onSessionsDropped() } }
                started && withTimeout(5.minutes) { finished.await() } && syncStopped()
            } finally {
                unregisterRimeMessageHandler(handler)
                withContext(kotlinx.coroutines.NonCancellable + dispatcher) { restoreRequestedSession() }
            }
        }
    }

    override suspend fun processKey(
        value: Int,
        modifiers: UInt,
        isVirtual: Boolean,
    ): Boolean = withRimeContext {
        processKeyInner(value, modifiers.toInt(), isVirtual)
    }

    override suspend fun processKey(
        value: KeyValue,
        modifiers: KeyModifiers,
        isVirtual: Boolean,
    ): Boolean = withRimeContext {
        processKeyInner(value.value, modifiers.toInt(), isVirtual)
    }

    override suspend fun simulateKeySequence(sequence: String): Boolean = withRimeContext {
        Timber.d("simulateKeySequence: $sequence")
        if (simulateRimeKeySequence(sequence)) {
            val commit = getRimeCommit()
            val input = getRimeRawInput()
            if (!commit.text.isNullOrEmpty() || input.isNotEmpty()) {
                emitResponse(commit)
                true
            } else {
                emitResponse(CommitProto(sequence))
                false
            }
        } else {
            false
        }.also { Timber.d("simulateKeySequence ${if (it) "success" else "failed"}") }
    }

    override suspend fun selectCandidate(idx: Int, global: Boolean): Boolean = withRimeContext {
        selectRimeCandidate(idx, global).also { emitResponse() }
    }

    override suspend fun deleteCandidate(idx: Int, global: Boolean, text: String): Boolean = withRimeContext {
        deleteRimeCandidate(idx, global, text.toByteArray()).also { emitResponse() }
    }

    override suspend fun changeCandidatePage(backward: Boolean): Boolean = withRimeContext {
        changeRimeCandidatePage(backward).also { emitResponse() }
    }

    override suspend fun moveCursorPos(position: Int) = withRimeContext {
        setRimeCaretPos(position)
        emitResponse()
    }

    override suspend fun availableSchemata(): Array<SchemaItem> = withRimeContext { getAvailableRimeSchemaList() }

    override suspend fun enabledSchemata(): Array<SchemaItem> = withRimeContext { getSelectedRimeSchemaList() }

    override suspend fun setEnabledSchemata(schemaIds: Array<String>) = withRimeContext { selectRimeSchemas(schemaIds) }

    override suspend fun selectedSchemata(): Array<SchemaItem> = withRimeContext { getRimeSchemaList() }

    override suspend fun selectedSchemaId(): String = withRimeContext { getCurrentRimeSchema() }

    override suspend fun selectSchema(schemaId: String) = withRimeContext { selectRimeSchema(schemaId) }

    override suspend fun currentSchema(): RimeSchema = withRimeContext {
        RimeSchema(getCurrentRimeSchema())
    }

    override suspend fun commitComposition(): Boolean = withRimeContext { commitRimeComposition().also { if (it) emitResponse() } }

    override suspend fun clearComposition() = withRimeContext {
        clearRimeComposition()
        emitResponse()
    }

    override suspend fun getRawInput(): String = withRimeContext {
        getRimeRawInput()
    }

    override suspend fun setRuntimeOption(
        option: String,
        value: Boolean,
    ): Unit = withRimeContext {
        setRimeOption(option, value)
    }

    override suspend fun getRuntimeOption(option: String): Boolean {
        val cached = optionsCached[option] ?: if (option == "ascii_mode") statusCached.isAsciiMode else false
        if (!isReady) return cached
        return maintenanceGate.tryRun(cached) {
            withContext(dispatcher) { getRimeOption(option).also { optionsCached[option] = it } }
        }
    }

    override suspend fun toggleRuntimeOption(option: String) = withRimeContext {
        val target = !getRimeOption(option)
        setRimeOption(option, target)
        optionsCached[option] = target
        emitResponse()
    }

    override suspend fun activateSession(pkgName: String?) = withRimeContext {
        activateSessionInternal(pkgName)
    }

    override fun isSessionPending(pkgName: String?): Boolean = activePkgName != targetSessionOf(pkgName)

    override suspend fun forceAsciiMode() = withRimeContext {
        if (asciiBeforeForce == null) asciiBeforeForce = getRimeOption(ASCII_MODE)
        if (!getRimeOption(ASCII_MODE)) setRimeOption(ASCII_MODE, true)
    }

    override suspend fun restoreAsciiMode(): Boolean = withRimeContext { restoreAsciiModeInternal() }

    override suspend fun setNullInputType(value: Boolean) = withRimeContext {
        isNullInputType = value
    }

    override suspend fun getCandidates(
        startIndex: Int,
        limit: Int,
    ): Array<CandidateProto> = withRimeContext {
        getRimeCandidates(startIndex, limit)
    }

    override suspend fun setCandidatePagingMode(enabled: Boolean) = withRimeContext {
        pagingMode = enabled
        emitResponse()
    }

    // client app sessions

    /** Only per-app mode tells apps apart; otherwise every app shares a session. */
    private fun targetSessionOf(pkgName: String?): String? = if (sharedInputState.isPerApp()) pkgName else null

    private fun activateSessionInternal(pkgName: String?) {
        requestedPkgName = pkgName
        val target = targetSessionOf(pkgName)
        if (activePkgName == target) return

        // The mode was forced for an editor of the session being left; undo it
        // there, before that session stops being the active one.
        restoreAsciiModeInternal()

        val label = target ?: "shared state"
        val result = activateRimeSession(target)
        if (result < 0) {
            // The previous session stays active, so the next focus tries again.
            Timber.w("Failed to activate session for $label")
            return
        }
        optionsCached.clear()
        activePkgName = target
        if (result == SESSION_CREATED && target != null) {
            // A new session starts from what librime restored (user.yaml), so
            // the app's static overrides are all that is left to apply.
            setRimeProperty("client_app", target)
            appOptionsOf(target).forEach { (name, value) -> setRimeOption(name, value) }
        }
        val action = if (result == SESSION_CREATED) "created" else "reused"
        Timber.d("Session for $label $action, pool=${rimeSessionCount()}")
        // Refresh the cached status the UI reads, and keep the mode-switch tip
        // from firing for something the user did not do.
        asciiSwitchTipsJob?.cancel()
        lastAsciiTipsText = asciiTipsText(getRimeStatus())
        emitResponse()
    }

    /**
     * Reads all of `app_options` once, when the first session needs it. A
     * deployed config is only rewritten while no session is alive, so it can be
     * kept until the sessions are dropped; a live session also pins librime's
     * own copy of the config anyway.
     */
    private fun appOptionsOf(pkgName: String): Map<String, Boolean> {
        val all = appOptions ?: loadAppOptions().also { appOptions = it }
        return all[pkgName].orEmpty()
    }

    private fun loadAppOptions(): Map<String, Map<String, Boolean>> = RimeConfig.openConfig("default").use { config ->
        config.getMap("app_options") { appPath ->
            config.getMap(appPath) { optionPath -> getBool(optionPath) }
        }
    }

    private fun restoreAsciiModeInternal(): Boolean {
        val restore = asciiBeforeForce ?: return false
        asciiBeforeForce = null
        if (getRimeOption(ASCII_MODE) != restore) setRimeOption(ASCII_MODE, restore)
        return true
    }

    private fun stopForMaintenance() {
        exitRime()
        onSessionsDropped()
    }

    private fun restartAfterMaintenance() {
        startRime(false)
        resumeEditorSession()
    }

    private fun resumeEditorSession() {
        // Activation publishes the per-app state. A shared session is created lazily.
        if (targetSessionOf(requestedPkgName) == null) emitResponse() else restoreRequestedSession()
    }

    private fun onSessionsDropped() {
        optionsCached.clear()
        activePkgName = null
        // The sessions are gone, so there is nothing left to restore into; the
        // deployed configuration may have changed with them.
        asciiBeforeForce = null
        appOptions = null
    }

    private fun restoreRequestedSession() = activateSessionInternal(requestedPkgName)

    private fun startRime(fullCheck: Boolean) {
        DataManager.sync()
        UserDataManager.ensureDefaultCustomConfig()
        val sharedDataDir = DataManager.sharedDataDir.absolutePath
        val userDataDir = UserDataManager.userDataDir.absolutePath
        Timber.d(
            """
            Starting rime with:
            sharedDataDir: $sharedDataDir
            userDataDir: $userDataDir
            fullCheck: $fullCheck
            """.trimIndent(),
        )
        startupRime(
            sharedDataDir,
            userDataDir,
            BuildConfig.BUILD_VERSION_NAME,
            com.osfans.trime.TrimeApplication.getInstance().directBootAwareContext.filesDir.resolve("forgotten-candidates").absolutePath,
            fullCheck,
        )
    }

    private fun processKeyInner(value: Int, modifiers: Int, isVirtual: Boolean): Boolean {
        lastAsciiTipsText = asciiTipsText(getRimeStatus())
        val handled = processRimeKey(value, modifiers)
        emitResponse()
        if (!handled) {
            handleRimeMessage(
                10, // RimeMessage.MessageType.Key,
                arrayOf(value, modifiers, isVirtual),
            )
        }
        return handled
    }

    private fun asciiTipsText(status: StatusProto): String = when {
        status.isAsciiMode -> "En"

        status.schemaName.isNotEmpty() && !status.schemaName.startsWith('.') ->
            status.schemaName.take(2)

        else -> ""
    }

    private fun emitResponse(commit: CommitProto? = null) {
        val response = getRimeResponse(pagingMode)
        handleRimeMessage(4, arrayOf(commit ?: response.commit))
        handlePreedit(response.composition)
        if (response.composition.length <= 0 && lastAsciiTipsText != asciiTipsText(response.status)) {
            showAsciiSwitchTips(response.status)
        }
        when (val candidates = response.candidates) {
            is Candidates.Paged -> handleRimeMessage(7, arrayOf(candidates))
            is Candidates.Bulk -> handleRimeMessage(9, arrayOf(candidates))
        }
        handleRimeMessage(8, arrayOf(response.status))
    }

    private fun handlePreedit(composition: CompositionProto) {
        val mode = if (isNullInputType) {
            InlinePreeditMode.DISABLE
        } else {
            inlinePreeditMode
        }
        val inlinePreedit = when (mode) {
            InlinePreeditMode.DISABLE -> ""
            InlinePreeditMode.COMPOSING_TEXT -> composition.preedit ?: ""
            InlinePreeditMode.COMMIT_TEXT_PREVIEW -> composition.commitTextPreview ?: ""
        }
        val composition = if (mode == InlinePreeditMode.COMPOSING_TEXT) {
            CompositionProto()
        } else {
            composition
        }
        handleRimeMessage(5, arrayOf(inlinePreedit))
        handleRimeMessage(6, arrayOf(composition))
    }

    private fun handleRimeMessage(it: RimeMessage<*>) {
        when (it) {
            is RimeMessage.SchemaMessage -> {
                statusCached = getRimeStatus()
                schemaCached = RimeSchema(it.data.id)
            }

            is RimeMessage.OptionMessage -> {
                // Option change won't trigger response update
                val status = getRimeStatus()
                statusCached = status
                updateSchemaCached(status)
                if (it.data.option == "ascii_mode") {
                    showAsciiSwitchTips(status)
                }
            }

            is RimeMessage.DeployMessage -> {
                if (it.data == RimeMessage.DeployMessage.State.Start) {
                    OpenCCDictManager.buildOpenCCDict()
                }
            }

            is RimeMessage.CompositionMessage -> {
                val composition = it.data
                compositionCached = composition
            }

            is RimeMessage.PagedCandidatesMessage -> {
                val paged = it.data
                paging = paged.hasPrevPage
                hasMenu = paged.candidates.isNotEmpty()
            }

            is RimeMessage.BulkCandidatesMessage -> {
                hasMenu = it.data.candidates.isNotEmpty()
            }

            is RimeMessage.StatusMessage -> {
                statusCached = it.data
                updateSchemaCached(it.data)
            }

            else -> {}
        }
    }

    private fun updateSchemaCached(status: StatusProto) {
        val (schemaId, schemaName) = status
        // Engine response update won't send SchemaMessage, but usually update RimeStatus
        if (schemaId != schemaCached.schemaId) {
            schemaCached = RimeSchema(schemaId)
            // notify downstream consumers that schema has changed
            messageFlow_.tryEmit(
                RimeMessage.SchemaMessage(
                    SchemaItem(schemaId, schemaName),
                ),
            )
        }
    }

    private fun showAsciiSwitchTips(status: StatusProto) {
        if (!showAsciiSwitchTips) return
        val tipsText = asciiTipsText(status)
        if (tipsText.isEmpty()) return

        lastAsciiTipsText = tipsText

        val tips = CompositionProto(tipsText)
        messageFlow_.tryEmit(RimeMessage.CompositionMessage(tips))
        compositionCached = tips
        asciiSwitchTipsJob?.cancel()
        asciiSwitchTipsJob = lifecycleScope.launch {
            delay(1000L)
            // composition must be read on the rime thread, never on Default
            val composition = runCatching { withRimeContext { getRimeContext().composition } }
                .getOrNull() ?: return@launch
            handleRimeMessage(6, arrayOf(composition))
        }
    }

    /**
     * Start the native Rime dispatcher when storage is ready and the lifecycle is stopped.
     *
     * @return true when startup was accepted; false when storage is unavailable or the
     * lifecycle was not stopped.
     */
    fun startup(): Boolean {
        if (!UserDataManager.isStorageAvailable()) {
            Timber.w(
                "Skip starting rime: storage not available! (${UserDataManager.storageStateDescription()})",
            )
            return false
        }
        if (lifecycle.currentState != RimeLifecycle.State.STOPPED) {
            Timber.w("Skip starting rime: not at stopped state!")
            return false
        }
        registerRimeMessageHandler(::handleRimeMessage)
        lifecycleRegistry.emitEvent(RimeLifecycle.Event.ON_START)
        dispatcher.start()
        return true
    }

    fun finalize() {
        if (lifecycle.currentState != RimeLifecycle.State.READY) {
            Timber.w("Skip stopping rime: not at ready state!")
            return
        }
        lifecycleRegistry.emitEvent(RimeLifecycle.Event.ON_STOP)
        Timber.i("Rime finalize()")
        dispatcher.stop().let {
            if (it.isNotEmpty()) {
                Timber.w("${it.size} job(s) didn't get a chance to run!")
            }
        }
        lifecycleRegistry.emitEvent(RimeLifecycle.Event.ON_STOPPED)
        unregisterRimeMessageHandler(::handleRimeMessage)
    }

    companion object {
        /** `SessionPool::kActivateCreated` */
        private const val SESSION_CREATED = 2

        private const val ASCII_MODE = "ascii_mode"

        private val messageFlow_ =
            MutableSharedFlow<RimeMessage<*>>(
                extraBufferCapacity = 15,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )

        private val rimeMessageHandlers = CopyOnWriteArrayList<(RimeMessage<*>) -> Unit>()

        // Maintenance notifications must survive input bursts and a late subscriber.
        internal val deploymentEvents = kotlinx.coroutines.channels.Channel<RimeMessage.DeployMessage>(
            kotlinx.coroutines.channels.Channel.UNLIMITED,
        )

        init {
            System.loadLibrary("rime_jni")
        }

        // init
        @JvmStatic
        external fun startupRime(
            sharedDir: String,
            userDir: String,
            versionName: String,
            forgottenPath: String,
            fullCheck: Boolean,
        )

        @JvmStatic
        external fun exitRime()

        @JvmStatic
        external fun deployRimeSchemaFile(schemaFile: String): Boolean

        @JvmStatic
        external fun deployRimeConfigFile(
            fileName: String,
            versionKey: String,
        ): Boolean

        @JvmStatic
        external fun syncRimeUserData(): Boolean

        // session pool
        @JvmStatic
        external fun activateRimeSession(packageName: String?): Int

        @JvmStatic
        external fun rimeSessionCount(): Int

        // input
        @JvmStatic
        external fun processRimeKey(
            keycode: Int,
            mask: Int,
        ): Boolean

        @JvmStatic
        external fun commitRimeComposition(): Boolean

        @JvmStatic
        external fun clearRimeComposition()

        // output
        @JvmStatic
        external fun getRimeCommit(): CommitProto

        @JvmStatic
        external fun getRimeContext(): ContextProto

        @JvmStatic
        external fun getRimeStatus(): StatusProto

        // runtime options
        @JvmStatic
        external fun setRimeOption(
            option: String,
            value: Boolean,
        )

        @JvmStatic
        external fun getRimeOption(option: String): Boolean

        @JvmStatic
        external fun setRimeProperty(
            name: String,
            value: String,
        )

        @JvmStatic
        external fun getRimeSchemaList(): Array<SchemaItem>

        @JvmStatic
        external fun getCurrentRimeSchema(): String

        @JvmStatic
        external fun selectRimeSchema(schemaId: String): Boolean

        // testing
        @JvmStatic
        external fun simulateRimeKeySequence(keySequence: String): Boolean

        @JvmStatic
        external fun getRimeRawInput(): String

        @JvmStatic
        external fun getRimeCaretPos(): Int

        @JvmStatic
        external fun setRimeCaretPos(caretPos: Int)

        @JvmStatic
        external fun selectRimeCandidate(index: Int, global: Boolean): Boolean

        @JvmStatic
        external fun deleteRimeCandidate(index: Int, global: Boolean, expected: ByteArray): Boolean

        @JvmStatic
        external fun changeRimeCandidatePage(backward: Boolean): Boolean

        @JvmStatic
        external fun getAvailableRimeSchemaList(): Array<SchemaItem>

        @JvmStatic
        external fun getSelectedRimeSchemaList(): Array<SchemaItem>

        @JvmStatic
        external fun selectRimeSchemas(schemaIds: Array<String>): Boolean

        @JvmStatic
        external fun getRimeCandidates(
            startIndex: Int,
            limit: Int,
        ): Array<CandidateProto>

        @JvmStatic
        external fun getRimeResponse(pagingMode: Boolean): RimeResponse

        @JvmStatic
        fun handleRimeMessage(
            type: Int,
            params: Array<Any>,
        ) {
            val message = RimeMessage.nativeCreate(type, params)
            if (message is RimeMessage.DeployMessage) {
                MaintenanceDiagnostics.record("native.${message.data.name}")
                deploymentEvents.trySend(message)
            }
            rimeMessageHandlers.forEach { it.invoke(message) }
            messageFlow_.tryEmit(message)
        }

        private fun registerRimeMessageHandler(handler: (RimeMessage<*>) -> Unit) {
            if (rimeMessageHandlers.contains(handler)) return
            rimeMessageHandlers.add(handler)
        }

        private fun unregisterRimeMessageHandler(handler: (RimeMessage<*>) -> Unit) {
            rimeMessageHandlers.remove(handler)
        }
    }
}
