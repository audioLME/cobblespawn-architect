package com.audiol.cobblespawnarchitect.editor

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

class SpawnFileSession(
    private val filePath: Path,
    val originalJson: JsonObject
) {

    var workingJson: JsonObject = originalJson.deepCopy()
        private set

    private val backupPath: Path
        get() = filePath.resolveSibling(filePath.fileName.toString() + ".old")

    // ─────────────────────────────
    // Dirty Check
    // ─────────────────────────────

    /**
     * Returns true if workingJson differs from what's on disk.
     * Used to decide whether to show the "unsaved changes" confirmation.
     */
    fun hasUnsavedChanges(): Boolean {
        return workingJson.toString() != originalJson.toString()
    }

    // ─────────────────────────────
    // Save & Back Logic
    // ─────────────────────────────

    fun saveWithBackup() {
        // Rename current json → .old (overwrite if exists)
        Files.move(
            filePath,
            backupPath,
            StandardCopyOption.REPLACE_EXISTING
        )

        // Write workingJson → new json file
        Files.writeString(
            filePath,
            workingJson.toString(),
            StandardCharsets.UTF_8
        )
    }

    // ─────────────────────────────
    // Reset (Reload from disk)
    // ─────────────────────────────

    fun reloadFromDisk() {
        val jsonText = Files.readString(filePath, StandardCharsets.UTF_8)
        val freshJson = JsonParser.parseString(jsonText).asJsonObject
        workingJson = freshJson.deepCopy()
    }

    // ─────────────────────────────
    // Restore Backup (into working copy only — no disk writes)
    // ─────────────────────────────

    /**
     * Loads the backup file's content into workingJson as a working copy.
     * Does NOT touch disk — the actual file swap only happens on saveWithBackup().
     * This means Discard will correctly throw away the restore too.
     */
    fun loadBackupIntoWorking() {
        if (!Files.exists(backupPath)) return
        val jsonText = Files.readString(backupPath, StandardCharsets.UTF_8)
        workingJson = JsonParser.parseString(jsonText).asJsonObject.deepCopy()
    }

    fun hasBackup(): Boolean {
        return Files.exists(backupPath)
    }
}