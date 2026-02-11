package com.anirudh.offlinefirstsyncengine.sync




import android.util.Log
import com.anirudh.offlinefirstsyncengine.db.CommandDao
import com.anirudh.offlinefirstsyncengine.ds.Command
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow

/**
 * Manages the process of syncing local commands with a remote server.
 * It uses an exponential backoff strategy for retries to conserve battery and handle
 * network or server issues gracefully.
 *
 * @param commandDao The DAO for accessing the command Write-Ahead Log.
 */
class SyncManager(private val commandDao: CommandDao) {

    // A dedicated coroutine scope for background sync operations.
    // SupervisorJob ensures that if one sync attempt fails, it doesn't cancel the whole scope.
    private val syncScope = CoroutineScope(SupervisorJob())

    private var currentRetryAttempt = 0
    private val baseDelayMs = 1000L  // 1 second
    private val maxDelayMs = 60000L // 1 minute

    /**
     * Initiates the synchronization process. This can be called when the app starts,
     * when network connectivity is restored, or after a new command is logged.
     */
    fun triggerSync() {
        // Launch a new coroutine so we don't block the calling thread.
        // The check for active jobs prevents scheduling multiple syncs at the same time.
        if (syncScope.coroutineContext[Job]?.children?.any() == true) {
            Log.d("SyncManager", "Sync already in progress. Skipping trigger.")
            return
        }

        syncScope.launch {
            Log.d("SyncManager", "Triggering sync process...")
            performSync()
        }
    }

    private suspend fun performSync() {
        // 1. Fetch all unsynced commands from our local WAL.
        val unsyncedCommands = commandDao.getUnsyncedCommands()

        if (unsyncedCommands.isEmpty()) {
            Log.d("SyncManager", "No unsynced commands found. Sync complete.")
            resetBackoff()
            return
        }

        Log.d("SyncManager", "Found ${unsyncedCommands.size} commands to sync.")

        // 2. Attempt to send the commands to the server.
        val wasSuccessful = mockSyncApiCall(unsyncedCommands)

        if (wasSuccessful) {
            // 3a. If successful, mark the commands as synced in the database.
            Log.d("SyncManager", "Sync successful. Marking commands as synced.")
            val commandIds = unsyncedCommands.map { it.commandId }
            commandDao.markCommandsAsSynced(commandIds)
            resetBackoff()

            // Optional: Immediately check if more commands came in during the sync.
            // performSync()
        } else {
            // 3b. If failed, schedule a retry using exponential backoff.
            Log.w("SyncManager", "Sync failed. Scheduling retry attempt ${currentRetryAttempt + 1}.")
            currentRetryAttempt++
            val nextDelay = calculateNextDelay()
            Log.d("SyncManager", "Will retry in ${nextDelay / 1000} seconds.")
            delay(nextDelay)
            performSync() // Retry the sync process after the delay.
        }
    }

    /**
     * Calculates the delay for the next retry attempt.
     * Formula: min(baseDelay * (2 ^ attempts), maxDelay) + randomJitter
     */
    private fun calculateNextDelay(): Long {
        val exponentialDelay = baseDelayMs * (2.0.pow(currentRetryAttempt - 1)).toLong()
        val jitter = (0..500).random() // Add randomness to avoid thundering herd problem
        return (exponentialDelay + jitter).coerceAtMost(maxDelayMs)
    }

    private fun resetBackoff() {
        currentRetryAttempt = 0
    }

    /**
     * This is a MOCK function that simulates making a network request to a server.
     * In a real app, this would use Retrofit, Ktor, or another networking library.
     * It simulates failure to demonstrate the exponential backoff mechanism.
     *
     * @return `true` if the sync was "successful", `false` otherwise.
     */
    private suspend fun mockSyncApiCall(commands: List<Command>): Boolean {
        // Simulate network latency
        delay(1500)

        // Simulate a 50% chance of failure
        val isSuccess = Math.random() > 0.5
        if (isSuccess) {
            Log.i("SyncManagerAPI", "--> MOCK SUCCESS: Synced ${commands.size} commands.")
        } else {
            Log.e("SyncManagerAPI", "--> MOCK FAILURE: Server unreachable or bad request.")
        }
        return isSuccess
    }
}
