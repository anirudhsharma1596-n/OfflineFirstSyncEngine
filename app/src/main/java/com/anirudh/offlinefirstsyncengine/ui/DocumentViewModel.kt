package com.anirudh.offlinefirstsyncengine.ui


import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anirudh.offlinefirstsyncengine.db.AppDatabase
import com.anirudh.offlinefirstsyncengine.ds.CRDTManager
import com.anirudh.offlinefirstsyncengine.ds.Command
import com.anirudh.offlinefirstsyncengine.ds.CommandType
import com.anirudh.offlinefirstsyncengine.sync.SyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DocumentViewModel(application: Application) : AndroidViewModel(application) {

    // A unique ID for this client/device. In a real app, this would be tied to a user account.
    private val siteId = CRDTManager.generateSiteId()
    private val docId = "shared_document_1" // Hardcoded for this example

    // --- Core Components ---
    private val database = AppDatabase.getDatabase(application)
    private val commandDao = database.commandDao()
    private val crdtManager = CRDTManager(siteId)
    private val syncManager = SyncManager(commandDao)

    // --- UI State ---
    // Private mutable state flow that the ViewModel can update
    private val _documentText = MutableStateFlow("")
    // Public immutable state flow that the UI can observe
    val documentText: StateFlow<String> = _documentText.asStateFlow()

    init {
        // Load the document from the local database when the ViewModel is created.
        loadInitialDocument()
        // Start the sync process.
        syncManager.triggerSync()
    }

    /**
     * Reconstructs the document's state by processing all its commands from the database.
     */
    private fun loadInitialDocument() {
        viewModelScope.launch {
            val commands = commandDao.getCommandsForDocument(docId)
            commands.forEach { command ->
                crdtManager.processCommand(command)
            }
            _documentText.value = crdtManager.getText()
        }
    }

    /**
     * Handles text insertion from the UI.
     * @param index The position in the string where the character is inserted.
     * @param char The character being inserted.
     */
    fun onInsert(index: Int, char: Char) {
        viewModelScope.launch {
            // 1. Find the positions of the characters before and after the insertion point.
            val (pos1, pos2) = crdtManager.getPositionsForIndex(index)

            // 2. Generate a new unique CharInfo using the CRDT logic.
            val newCharInfo = crdtManager.generatePositionBetween(pos1, pos2, char)

            // 3. Create an INSERT command.
            val command = Command(
                docId = docId,
                type = CommandType.INSERT,
                charInfo = newCharInfo
            )

            // 4. Persist the command to the local Write-Ahead Log.
            commandDao.insertCommand(command)

            // 5. Apply the command to the local CRDT state.
            crdtManager.processCommand(command)

            // 6. Update the UI state.
            _documentText.value = crdtManager.getText()

            // 7. Trigger the sync manager to send the new command to the server.
            syncManager.triggerSync()
        }
    }

    /**
     * Handles character deletion from the UI.
     * Note: This is a simplified deletion. A full implementation would need
     * to handle multi-character selection and deletion.
     * @param index The position in the string of the character to be deleted.
     */
    fun onDelete(index: Int) {
        // Prevent deletion if the text is empty or the index is out of bounds.
        if (crdtManager.getText().isEmpty() || index < 0) {
            return
        }

        viewModelScope.launch {
            // 1. Find the CharInfo of the character that needs to be deleted.
            // We get the character *at* the index, so we need the CRDT info for that item.
            // The documentState has boundary markers, so index + 1 maps to the visible text index.
            val charToDelete = crdtManager.getCharInfoAtIndex(index)

            if (charToDelete != null) {
                // 2. Create a DELETE command.
                val command = Command(
                    docId = docId,
                    type = CommandType.DELETE,
                    charInfo = charToDelete // Use the CharInfo of the character being deleted
                )

                // 3. Persist the command to the local Write-Ahead Log.
                commandDao.insertCommand(command)

                // 4. Apply the command to the local CRDT state.
                crdtManager.processCommand(command)

                // 5. Update the UI state.
                _documentText.value = crdtManager.getText()

                // 6. Trigger the sync manager to send the new command to the server.
                syncManager.triggerSync()
            }
        }
    }
}
