package com.memento.di

import android.content.Context
import androidx.room.Room
import com.memento.core.dispatchers.DefaultDispatcherProvider
import com.memento.core.dispatchers.DispatcherProvider
import com.memento.core.time.Clock
import com.memento.core.time.SystemClock
import com.memento.data.db.MementoDatabase
import com.memento.data.db.ScreenshotDao
import com.memento.data.repository.DefaultScreenshotQueueRepository
import com.memento.data.repository.DefaultStatsRepository
import com.memento.data.repository.ScreenshotQueueRepository
import com.memento.data.repository.StatsRepository
import com.memento.data.settings.DefaultSettingsRepository
import com.memento.data.settings.SettingsRepository
import com.memento.domain.detection.BurstSession
import com.memento.domain.detection.BurstSessionManager
import com.memento.domain.detection.ScreenshotClassifier
import com.memento.domain.detection.ScreenshotDetectionSink
import com.memento.domain.detection.SeenDetectionCache
import com.memento.domain.timer.ExpirationCoordinator
import com.memento.domain.timer.TimerPolicy
import com.memento.platform.notifications.AndroidNotificationDispatcher
import com.memento.platform.notifications.NotificationDispatcher
import com.memento.platform.permissions.AndroidPermissionChecker
import com.memento.platform.permissions.PermissionChecker
import com.memento.platform.scheduler.AndroidTimerScheduler
import com.memento.platform.scheduler.TimerScheduler
import com.memento.platform.storage.AndroidFileOperations
import com.memento.platform.storage.AndroidMediaScannerBridge
import com.memento.platform.storage.FileOperations
import com.memento.platform.storage.MediaScannerBridge
import com.memento.platform.storage.MediaStoreScreenshotDataSource
import com.memento.platform.storage.SilentFileDeleter
import com.memento.service.ScreenshotDetectionCoordinator
import com.memento.ui.overlay.AndroidHapticPerformer
import com.memento.ui.overlay.CompositeOverlayController
import com.memento.ui.overlay.FloatingPillOverlayController
import com.memento.ui.overlay.HapticPerformer
import com.memento.ui.overlay.OverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

open class AppContainer(
    context: Context,
    open val clock: Clock = SystemClock(),
    open val dispatchers: DispatcherProvider = DefaultDispatcherProvider(),
) {
    val appContext: Context = context.applicationContext

    private val applicationScope = CoroutineScope(SupervisorJob() + dispatchers.default)

    open val database: MementoDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            MementoDatabase::class.java,
            "memento_database",
        ).fallbackToDestructiveMigration().build()
    }

    open val screenshotDao: ScreenshotDao by lazy {
        database.screenshotDao()
    }

    open val settingsRepository: SettingsRepository by lazy {
        DefaultSettingsRepository(appContext)
    }

    open val fileOperations: FileOperations by lazy {
        AndroidFileOperations(appContext)
    }

    open val mediaScannerBridge: MediaScannerBridge by lazy {
        AndroidMediaScannerBridge(appContext)
    }

    open val permissionChecker: PermissionChecker by lazy {
        AndroidPermissionChecker(appContext)
    }

    open val silentFileDeleter: SilentFileDeleter by lazy {
        SilentFileDeleter(appContext, fileOperations, mediaScannerBridge, permissionChecker)
    }

    open val timerScheduler: TimerScheduler by lazy {
        AndroidTimerScheduler(appContext)
    }

    open val notificationDispatcher: NotificationDispatcher by lazy {
        AndroidNotificationDispatcher(appContext)
    }

    open val timerPolicy: TimerPolicy by lazy {
        TimerPolicy()
    }

    open val expirationCoordinator: ExpirationCoordinator by lazy {
        ExpirationCoordinator(
            screenshotDao = screenshotDao,
            settingsRepository = settingsRepository,
            silentFileDeleter = silentFileDeleter,
            notificationDispatcher = notificationDispatcher,
            permissionChecker = permissionChecker,
            timerScheduler = timerScheduler,
            clock = clock,
        )
    }

    open val screenshotQueueRepository: ScreenshotQueueRepository by lazy {
        DefaultScreenshotQueueRepository(
            screenshotDao = screenshotDao,
            settingsRepository = settingsRepository,
            timerPolicy = timerPolicy,
            expirationCoordinator = expirationCoordinator,
            silentFileDeleter = silentFileDeleter,
            fileOps = fileOperations,
            mediaScanner = mediaScannerBridge,
            clock = clock,
        )
    }

    open val statsRepository: StatsRepository by lazy {
        DefaultStatsRepository(screenshotDao)
    }

    open val hapticPerformer: HapticPerformer by lazy {
        AndroidHapticPerformer(appContext)
    }

    open val overlayController: OverlayController by lazy {
        CompositeOverlayController(appContext, hapticPerformer, settingsRepository)
    }

    open val screenshotClassifier: ScreenshotClassifier by lazy {
        ScreenshotClassifier()
    }

    open val seenDetectionCache: SeenDetectionCache by lazy {
        SeenDetectionCache()
    }

    open val mediaStoreScreenshotDataSource: MediaStoreScreenshotDataSource by lazy {
        MediaStoreScreenshotDataSource(appContext)
    }

    open val screenshotDetectionCoordinator: ScreenshotDetectionCoordinator by lazy {
        lateinit var coordinatorRef: ScreenshotDetectionCoordinator
        val coordinator = ScreenshotDetectionCoordinator(
            dataSource = mediaStoreScreenshotDataSource,
            classifier = screenshotClassifier,
            seenCache = seenDetectionCache,
            burstManager = BurstSessionManager(
                burstWindowMs = 5_000L,
                sink = object : ScreenshotDetectionSink {
                    override suspend fun onBurstUpdated(session: BurstSession) {
                        coordinatorRef.onBurstUpdated(session)
                    }

                    override suspend fun onSessionClosed() {
                        coordinatorRef.onSessionClosed()
                    }
                },
                scope = applicationScope,
            ),
            screenshotDao = screenshotDao,
            queueRepository = screenshotQueueRepository,
            settingsRepository = settingsRepository,
            permissionChecker = permissionChecker,
            overlayController = overlayController,
            clock = clock,
            scope = applicationScope,
        )
        coordinatorRef = coordinator
        coordinator
    }
}
