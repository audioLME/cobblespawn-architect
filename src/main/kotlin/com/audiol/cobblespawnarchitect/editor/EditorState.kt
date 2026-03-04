package com.audiol.cobblespawnarchitect.editor

import java.util.concurrent.ConcurrentHashMap

object EditorState {

    /** Currently selected species ID (ex: "0037_vulpix") */
    var selectedSpeciesId: String? = null

    /** Currently selected spawn index inside species file */
    var selectedSpawnIndex: Int? = null

    /** All loaded species spawn files (cached in memory) */
    val loadedFiles: MutableMap<String, SpeciesSpawnFile> = ConcurrentHashMap()

    /** Active editing draft (when user clicks Edit) */
    var activeDraft: SpawnEntryDraft? = null

    /** Whether current session has unsaved changes */
    var unsavedChanges: Boolean = false

    fun clearSelection() {
        selectedSpeciesId = null
        selectedSpawnIndex = null
        activeDraft = null
    }

    fun markDirty() {
        unsavedChanges = true
    }

    fun clearDirty() {
        unsavedChanges = false
    }
}