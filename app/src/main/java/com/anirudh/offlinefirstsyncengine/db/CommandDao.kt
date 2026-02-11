package com.anirudh.offlinefirstsyncengine.db



import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.anirudh.offlinefirstsyncengine.ds.Command

@Dao
interface CommandDao {

    /**
     * Inserts a new command into our Write-Ahead Log.
     * This is the primary "write" operation.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommand(command: Command)

    /**
     * Fetches all commands that have not yet been successfully synced to the server.
     * The SyncManager will use this to know what work it needs to do.
     */
    @Query("SELECT * FROM commands WHERE isSynced = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedCommands(): List<Command>

    /**
     * Marks a list of commands as synced.
     * Called by the SyncManager after a successful API call to the backend.
     * @param commandIds The list of command IDs that were successfully synced.
     */
    @Query("UPDATE commands SET isSynced = 1 WHERE commandId IN (:commandIds)")
    suspend fun markCommandsAsSynced(commandIds: List<String>)

    /**
     * Fetches all commands for a specific document to rebuild its state.
     */
    @Query("SELECT * FROM commands WHERE docId = :docId ORDER BY timestamp ASC")
    suspend fun getCommandsForDocument(docId: String): List<Command>
}
