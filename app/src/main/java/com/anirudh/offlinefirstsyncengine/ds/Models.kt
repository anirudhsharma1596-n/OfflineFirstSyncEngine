
package com.anirudh.offlinefirstsyncengine.ds

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Represents a single document, like a page in Notion.
 */
@Entity(tableName = "documents")
data class Document(
    @PrimaryKey val docId: String = UUID.randomUUID().toString(),
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Defines the type of action a command represents.
 */
enum class CommandType {
    INSERT,
    DELETE
}

/**
 * Represents a single, atomic action performed by a user.
 * This is the core of our Write-Ahead Log (WAL). Every user action is a command.
 *
 * @param commandId A unique ID for this specific command.
 * @param docId The document this command applies to.
 * @param type The type of command (INSERT or DELETE).
 * @param charInfo The character and its CRDT position being modified.
 * @param isSynced A flag to track if this command has been sent to the server.
 */
@Entity(tableName = "commands")
data class Command(
    @PrimaryKey val commandId: String = UUID.randomUUID().toString(),
    val docId: String,
    val type: CommandType,
    @Embedded val charInfo: CharInfo, // Room can store nested objects with @Embedded
    var isSynced: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * The core of our CRDT implementation (LSEQ). It represents a single character
 * and its unique, immutable position in the document sequence.
 *
 * @param position A list of integers representing the fractional index of the character.
 *             For example, a character at index 1.5 would be [1, 5].
 *             A character between 1 and 1.5 (e.g., 1.25) would be [1, 2, 5].
 * @param value The actual character (e.g., 'H', 'e', 'l', 'l', 'o').
 * @param siteId A unique identifier for the device/user that created this character.
 *               This is crucial for ensuring the total uniqueness of the position.
 */
data class CharInfo(
    val position: List<Int>,
    val value: Char,
    val siteId: String
)
