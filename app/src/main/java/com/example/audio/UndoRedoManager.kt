package com.example.audio

import com.example.data.local.ClipEntity
import com.example.data.local.TrackEntity

data class DawSnapshot(
    val tracks: List<TrackEntity>,
    val clips: List<ClipEntity>,
    val label: String,
)

class UndoRedoManager(private val maxHistory: Int = 25) {
    private val undoStack = ArrayDeque<DawSnapshot>()
    private val redoStack = ArrayDeque<DawSnapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun push(snapshot: DawSnapshot) {
        if (undoStack.size >= maxHistory) undoStack.removeFirst()
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    fun undo(current: DawSnapshot): DawSnapshot? {
        if (undoStack.isEmpty()) return null
        val previous = undoStack.removeLast()
        redoStack.addLast(current)
        return previous
    }

    fun redo(current: DawSnapshot): DawSnapshot? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        return next
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
