package dev.ikna

import kotlinx.coroutines.cancelAndJoin
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.dev.DATA_PROFILE_FILE
import dev.ikna.data.dev.DEVELOPER_SETTINGS_FILE
import dev.ikna.data.dev.DataProfileStore
import dev.ikna.data.dev.DeveloperAccess
import dev.ikna.data.dev.DeveloperSandboxSeeder
import dev.ikna.data.dev.DeveloperScenario
import dev.ikna.data.dev.IknaDataProfile
import dev.ikna.data.dev.databaseFileName
import dev.ikna.data.db.wipeAllData
import dev.ikna.domain.governor.loadGovernorConfig

import android.content.Context
import dev.ikna.data.anki.AnkiImportManager
import dev.ikna.data.anki.AnkiImporter
import dev.ikna.audio.Speaker
import dev.ikna.audio.VoiceInstaller
import dev.ikna.audio.VoiceModelStore
import dev.ikna.data.export.JsonExporter
import dev.ikna.data.pack.PackLoader
import dev.ikna.data.prefs.SettingsStore
import dev.ikna.data.prefs.SETTINGS_DATASTORE_FILE
import dev.ikna.data.repo.ComponentRepository
import dev.ikna.data.repo.DeckRepository
import dev.ikna.data.repo.LearningRepository
import dev.ikna.data.repo.RestoreRepository
import dev.ikna.data.repo.SchedulerMigration
import dev.ikna.data.repo.SchedulerMigrationState
import dev.ikna.domain.fsrs.FsrsParams
import dev.ikna.domain.fsrs.Scheduler
import dev.ikna.domain.governor.ChunkSelector
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.work.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import dev.ikna.data.prefs.suppressedOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

/**
 * Manual dependency container.
 *
 * No Hilt on purpose: with a dozen dependencies a KSP graph costs a minute of CI
 * time per build and buys nothing. This is the whole DI system.
 */
class AppContainer(
    context: Context,
    val dataProfile: IknaDataProfile = DataProfileStore(
        File(context.applicationContext.filesDir, DATA_PROFILE_FILE)
    ).current()
) {

    private val appContext = context.applicationContext
    val profileStore = DataProfileStore(File(appContext.filesDir, DATA_PROFILE_FILE))
    val isDeveloperMode: Boolean get() = dataProfile == IknaDataProfile.DEVELOPER

    val config: GovernorConfig = loadGovernorConfig(context)

    private val legacyDatabaseFile = appContext.getDatabasePath(databaseFileName(dataProfile))
    private val profileDatabaseDirectory = File(appContext.filesDir, "sync-profiles").also {
        check(it.isDirectory || it.mkdirs()) { "Profile database directory unavailable" }
    }
    val syncProfileSlots = dev.ikna.sync.ProfileSlotStore(profileDatabaseDirectory, legacyDatabaseFile)
    private val selectedSyncProfile = if (isDeveloperMode) null else syncProfileSlots.selection()
    private val activeDatabaseFile = selectedSyncProfile?.active ?: legacyDatabaseFile
    val profileRestartGate = dev.ikna.sync.ProfileRestartGate()
    private val db = openIknaDatabase(context, activeDatabaseFile.absolutePath)

    val settings = SettingsStore(
        context,
        if (isDeveloperMode) DEVELOPER_SETTINGS_FILE else SETTINGS_DATASTORE_FILE
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val optimizer = dev.ikna.data.repo.LocalOptimizer(settings,
        FsrsParams(desiredRetention = config.desiredRetention), scope,
        loadHistory = {
            val cutoff = db.historyBoundaryDao().current()?.afterLocalId ?: 0L
            db.reviewDao().optimizerHistoryAfter(cutoff, dev.ikna.domain.fsrs.FsrsOptimizer.MAX_ANSWERS, System.currentTimeMillis())
        })

    val packLoader = PackLoader(context, db.chunkDao())

    suspend fun importCatalogDeck(
        packId: String, title: String, lang: String, text: String, expectedTargets: Int
    ) = dev.ikna.data.catalog.importCatalogDeck(db, packLoader, packId, title, lang, text, expectedTargets)

    private val componentRepository = ComponentRepository(
        componentDao = db.componentDao(),
        chunkDao = db.chunkDao(),
        reviewDao = db.reviewDao(),
        db = db
    )

    // The day start hour is passed in so that intervals land on study days
    // rather than on the clock time an answer happened to be given -- see
    // Scheduler.dueAt.
    private val scheduler = Scheduler(
        FsrsParams(desiredRetention = config.desiredRetention),
        dayStartHour = config.dayStartHour,
        paramsProvider = optimizer::parameters
    )

    val learningRepository = LearningRepository(
        db = db,
        cardDao = db.cardDao(),
        chunkDao = db.chunkDao(),
        reviewDao = db.reviewDao(),
        statsDao = db.statsDao(),
        governorDao = db.governorDao(),
        planDao = db.planDao(),
        browseDao = db.browseDao(),
        components = componentRepository,
        scheduler = scheduler,
        selector = ChunkSelector(),
        baseConfig = config,
        catalogueStartSeed = {
            if (isDeveloperMode) null else settings.catalogueStartSeed(activeDatabaseFile.name)
        }
    )

    val studyStatsRepository = dev.ikna.data.repo.StudyStatsRepository(db, config.dayStartHour)

    val deckRepository = DeckRepository(
        database = db,
        packLoader = packLoader
    )

    val restoreRepository = RestoreRepository(
        db = db,
        cardDao = db.cardDao(),
        reviewDao = db.reviewDao(),
        statsDao = db.statsDao(),
        planDao = db.planDao(),
        components = componentRepository,
        scheduler = scheduler,
        config = config,
        beforeExternalRestore = {
            if (!isDeveloperMode) {
                dev.ikna.data.export.LocalSafetySnapshot.capture(appContext.filesDir, db.reviewDao(), "restore")
            }
            deviceSync.beforeExternalRestore()
        },
        afterExternalRestore = { generation -> deviceSync.afterExternalRestore(generation) }
    )

    val sessionChanges = dev.ikna.domain.session.CommittedSessionChanges()

    val activeDatabaseSizeKb: Long
        get() = runCatching { activeDatabaseFile.length() / 1024L }.getOrDefault(-1L)

    val safetySnapshotCount: Int
        get() = dev.ikna.data.export.LocalSafetySnapshot.count(appContext.filesDir)

    suspend fun totalReviewCount(): Int = db.reviewDao().total()

    val deviceSync: dev.ikna.sync.DeviceSyncController by lazy {
        dev.ikna.sync.DeviceSyncController(
            File(appContext.filesDir, "device-sync"), restoreRepository,
            onMerged = { sessionChanges.notifyCommitted() }, available = !isDeveloperMode,
            currentDatabaseSlot = syncProfileSlots.slotId(activeDatabaseFile),
            canRecoverProfile = selectedSyncProfile?.recovery != null,
            currentSlotOperationId = selectedSyncProfile?.operationId,
            currentSlotOperationDigest = selectedSyncProfile?.operationDigest,
            directLanSocketFactory = { target, port, timeoutMs ->
                openAndroidDirectLanSocket(appContext, target, port, timeoutMs)
            })
    }

    private val profileAdoption by lazy {
        dev.ikna.sync.ProfileAdoptionService(
            slots = syncProfileSlots,
            liveRepository = restoreRepository,
            openNewDatabase = { openIknaDatabase(appContext, it.absolutePath) },
            createRestoreRepository = { dev.ikna.sync.profileRestoreRepository(it, config) },
            withLiveWriteGuard = { block -> learningRepository.withJournalWriteLock(block) },
            quiesceAndCloseLive = {
                profileRestartGate.awaitUiQuiescence()
                scope.coroutineContext[kotlinx.coroutines.Job]?.cancelAndJoin()
                db.close()
            },
            prepareActivation = { candidate, opId, digest ->
                deviceSync.prepareProfileActivation(syncProfileSlots.slotId(candidate), opId, digest)
            },
            prepareRecovery = { recoveryOperation ->
                val recovered = checkNotNull(syncProfileSlots.selection().recovery)
                deviceSync.prepareProfileRecovery(syncProfileSlots.slotId(recovered), recoveryOperation)
            }
        )
    }

    init {
        deviceSync.adoptionPreflight = {
            // Establish the dedicated database-only transfer directory durably before consent.
            java.nio.channels.FileChannel.open(appContext.filesDir.toPath(), java.nio.file.StandardOpenOption.READ).use { it.force(true) }
        }
        deviceSync.isRestartRequired = { profileRestartGate.required.value }
        deviceSync.recoveryHandler = {
            try { profileAdoption.recover(java.util.UUID.randomUUID().toString()) }
            finally { profileRestartGate.finish() }
        }
        deviceSync.adoptionHandler = { request ->
            try {
                profileAdoption.adopt(request.incoming, request.preview.localRevision, request.proposal.operationId,
                    dev.ikna.sync.ProfileConsentProtocol.tupleDigest(request.proposal), request.afterLocalId, request.boundaryToken, request.journalAuthorization)
            } finally { profileRestartGate.finish() }
        }
        learningRepository.syncHistoryBoundary = { deviceSync.undoBoundary() }
        if (!isDeveloperMode) learningRepository.historyBoundaryToken = { deviceSync.boundaryToken() }
        learningRepository.ensureHistoryWritable = { deviceSync.ensureHistoryWritable() }
        restoreRepository.journalMergeGuard = { block -> learningRepository.withJournalWriteLock(block) }
        restoreRepository.historyBoundary = { deviceSync.historyBoundary() }
        componentRepository.historyBoundary = { deviceSync.historyBoundary() }
    }

    suspend fun resetProgress() {
        if (!isDeveloperMode) {
            dev.ikna.data.export.LocalSafetySnapshot.capture(appContext.filesDir, db.reviewDao(), "reset")
        }
        val mutation = deviceSync.beforeHistoryChange()
        val boundary = learningRepository.resetProgressWithBoundary()
        deviceSync.afterProgressReset(boundary, mutation)
        sessionChanges.notifyCommitted()
    }

    val developerTools: dev.ikna.data.dev.DeveloperTools? by lazy {
        if (isDeveloperMode) dev.ikna.data.dev.DeveloperTools(
            profile = dataProfile,
            learning = learningRepository,
            settings = settings,
            db = db,
            onSandboxMutated = { sessionChanges.notifyCommitted() }
        ) else null
    }

    val developerSandbox: DeveloperSandboxSeeder? = if (isDeveloperMode) {
        DeveloperSandboxSeeder(
            db = db,
            settings = settings,
            components = componentRepository,
            config = config
        )
    } else null

    private val scenarioRequests = dev.ikna.data.dev.PendingDeveloperScenarioStore(
        File(appContext.filesDir, dev.ikna.data.dev.DEVELOPER_SCENARIO_REQUEST_FILE)
    )
    fun requestDeveloperScenario(scenario: DeveloperScenario) {
        check(isDeveloperMode)
        scenarioRequests.set(scenario)
    }
    fun cancelDeveloperScenarioRequest() = scenarioRequests.clear()

    fun requestDataProfile(profile: IknaDataProfile) {
        profileStore.set(profile)
    }

    /** One app-lifetime, transactional bridge from Anki packages. */
    val ankiImport = AnkiImportManager(
        AnkiImporter(
            context = appContext,
            db = db,
            chunkDao = db.chunkDao(),
            packs = packLoader,
            restore = restoreRepository
        )
    )

    private val schedulerMigrator = SchedulerMigration(
        db = db,
        cardDao = db.cardDao(),
        reviewDao = db.reviewDao(),
        planDao = db.planDao(),
        settings = settings,
        scheduler = scheduler,
        config = config
    )

    val components: ComponentRepository get() = componentRepository

    /**
     * Full wipe, as if the app had just been installed.
     *
     * Each database is cleared transactionally; several retained databases are
     * processed sequentially and failure may leave a partial overall wipe.
     * Keep it off the main thread.
     * The caller is expected to clear settings and restart the process too:
     * singletons and in-memory session state outlive the tables otherwise.
     */
    suspend fun wipeDatabase() {
        if (!isDeveloperMode) {
            dev.ikna.data.export.LocalSafetySnapshot.capture(appContext.filesDir, db.reviewDao(), "wipe")
        }
        val mutation = deviceSync.beforeHistoryChange()
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancelAndJoin()
        learningRepository.withJournalWriteLock {
            if (isDeveloperMode) db.wipeAllData()
            else dev.ikna.sync.ProfileRetainedDataWiper(
                syncProfileSlots, activeDatabaseFile, db,
                openDatabase = { openIknaDatabase(appContext, it.absolutePath) }
            ).wipeAllProfiles()
        }
        deviceSync.afterProgressReset(0, mutation)
    }

    val jsonExporter = JsonExporter(context, db.reviewDao(), synthetic = isDeveloperMode)

    /**
     * Speech, through whatever engine the phone has. Held here because starting
     * one takes seconds and a per-screen instance would pay that price again on
     * every navigation.
     */
    val speaker = Speaker(context)

    /** The models on disk. One instance, shared by the screen and the installer. */
    val voiceModels = VoiceModelStore(context)

    /**
     * Adding a model, held here rather than by the screen that started it.
     *
     * Unpacking a Kokoro release takes minutes, and until this existed those
     * minutes belonged to the voice screen's composition: a back press
     * cancelled the copy, deleted what had been written, and reported
     * nothing.
     */
    val voiceInstaller = VoiceInstaller(voiceModels)

    private val _schedulerMigration = MutableStateFlow<SchedulerMigrationState>(
        SchedulerMigrationState.Running
    )
    val schedulerMigration: StateFlow<SchedulerMigrationState> =
        _schedulerMigration.asStateFlow()
    private var schedulerMigrationJob: Job? = null

    init {
        // No repository is allowed to expose a card until its state belongs to
        // FSRS-6. The activity draws a small launch gate while this runs, and
        // workers await the same state; there is one migration and no race
        // between a cold-start screen and the nightly plan.
        startSchedulerMigration()

        // The load switch, readable on demand instead of waited for. The mirror
        // below still exists, because a switch flipped while a session is open
        // should reach the next plan without anyone asking; this is what makes a
        // plan built before any screen is alive -- the nightly worker, a cold
        // start -- use the user's own norm rather than the file default.
        // The learner's own corrections, read straight from storage for the same
        // reason the load switch is: a plan can be built in a process where no
        // screen has collected anything yet.
        learningRepository.suppressedChunks = {
            suppressedOf(settings.flow.first().suppressed).toSet()
        }
        learningRepository.onSuppress = { chunkId -> settings.suppressChunk(chunkId) }
        learningRepository.settleBrowseCreditPoints = { day, completed, exposures ->
            settings.settleBrowseCredits(day, completed, exposures).availablePoints
        }
        learningRepository.clearBrowseCredits = { settings.clearBrowseCredits() }
        learningRepository.developerAccess = {
            DeveloperAccess.forProfile(dataProfile, settings.current().developerApplyProductLimits)
        }

        learningRepository.derivedGradingEnabled = { dev.ikna.domain.optimizer.AutomaticLearningPolicy.DERIVED_WHEN_READY }
        learningRepository.loadSettings = {
            val stored = settings.flow.first()
            LearningRepository.LoadSetting(
                auto = stored.autoLoad,
                manual = stored.manualLoad
            )
        }

        // Settings mirror into the repository, so a switch takes effect on the
        // next plan without any screen having to wire anything up. Breaks are
        // deliberately absent from here: the algorithm infers them from the
        // review log, and there is nothing for the user to switch on.
        scope.launch {
            var lastReminder: Triple<Boolean, Int, Int>? = null
            settings.flow.collect { s ->
                learningRepository.autoLoad = s.autoLoad
                if (!s.autoLoad) learningRepository.dailyTargetOverride = s.manualLoad

                // The reminder is scheduled here rather than from the settings
                // screen, so it exists after a reinstall or a reboot even if the
                // user never opens settings. Rescheduling only on an actual
                // change keeps the daily delay from being reset on every emit.
                val reminder = Triple(s.reminderEnabled, s.reminderHour, s.reminderMinute)
                if (reminder != lastReminder) {
                    lastReminder = reminder
                    WorkScheduler.scheduleReminder(
                        appContext,
                        enabled = !isDeveloperMode && s.reminderEnabled,
                        hour = s.reminderHour,
                        minute = s.reminderMinute
                    )
                }
            }
        }
    }

    /** Retry is offered only after failure; an active migration is never doubled. */
    @Synchronized
    fun startSchedulerMigration() {
        if (schedulerMigrationJob?.isActive == true) return
        _schedulerMigration.value = SchedulerMigrationState.Running
        schedulerMigrationJob = scope.launch(Dispatchers.IO) {
            _schedulerMigration.value = runCatching {
                if (isDeveloperMode) {
                    val requested = scenarioRequests.current()
                    if (requested != null) {
                        requireNotNull(developerSandbox).seed(requested)
                        scenarioRequests.clear()
                    } else {
                        val current = settings.flow.first()
                        val currentScenario = DeveloperScenario.fromId(current.developerScenario)
                        if (!current.onboardingDone && !currentScenario.startsWithOnboarding) {
                            developerSandbox?.seed(DeveloperScenario.MATURE_HISTORY)
                        }
                    }
                }
                if (!isDeveloperMode) deviceSync.initializeProfileSlot()
                optimizer.initialize()
                schedulerMigrator.runIfNeeded().also {
                    optimizer.startAutomatic(db.reviewDao().observeOptimizerChanges())
                }
            }
                .fold(
                    onSuccess = { SchedulerMigrationState.Ready(it.migratedCards) },
                    onFailure = {
                        SchedulerMigrationState.Failed(
                            it.message ?: it::class.java.simpleName
                        )
                    }
                )
        }
    }

    /** Background work uses the same gate as the UI. */
    suspend fun awaitSchedulerReady() {
        when (val state = schedulerMigration.first {
            it is SchedulerMigrationState.Ready || it is SchedulerMigrationState.Failed
        }) {
            is SchedulerMigrationState.Ready -> Unit
            is SchedulerMigrationState.Failed -> error(state.reason)
            SchedulerMigrationState.Running -> error("unreachable")
        }
    }
}

/**
 * Binds local RFC1918 LAN sync sockets directly to the active physical Wi-Fi or Ethernet network
 * (excluding TRANSPORT_VPN) so full-tunnel Android VPNs do not hijack local device-to-device sync.
 * Returns null if unavailable so the transport transparently falls back to default routing.
 */
@Suppress("DEPRECATION")
private fun openAndroidDirectLanSocket(
    context: Context,
    target: java.net.InetAddress,
    port: Int,
    timeoutMs: Int
): java.net.Socket? {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        ?: return null
    val networks = runCatching { cm.allNetworks }.getOrNull().orEmpty()
    val physicalLanNetworks = networks.filter { network ->
        val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull() ?: return@filter false
        val isLan = caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
        val isVpn = caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)
        isLan && !isVpn
    }
    for (network in physicalLanNetworks) {
        val socket = runCatching { network.socketFactory.createSocket() }.getOrNull() ?: continue
        try {
            socket.connect(java.net.InetSocketAddress(target, port), timeoutMs)
            return socket
        } catch (_: Exception) {
            runCatching { socket.close() }
        }
    }
    return null
}
