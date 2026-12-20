package com.example.data

/**
 * Local LexBoard undo/redo edit buffer independent from target app Ctrl+Z support.
 */
class UndoRedoManager(private val maxHistory: Int = 40) {

  data class EditOp(
    val inserted: String,
    val deleted: String,
  )

  private val undoStack = ArrayDeque<EditOp>()
  private val redoStack = ArrayDeque<EditOp>()

  val canUndo: Boolean get() = undoStack.isNotEmpty()
  val canRedo: Boolean get() = redoStack.isNotEmpty()

  fun recordInsert(text: String) {
    if (text.isEmpty()) return
    redoStack.clear()
    val last = undoStack.lastOrNull()
    if (last != null && last.deleted.isEmpty() && text.length == 1 && !text[0].isWhitespace() && last.inserted.length < 24) {
      undoStack.removeLast()
      undoStack.addLast(last.copy(inserted = last.inserted + text))
    } else {
      undoStack.addLast(EditOp(inserted = text, deleted = ""))
    }
    trim()
  }

  fun recordDelete(deletedText: String) {
    if (deletedText.isEmpty()) return
    redoStack.clear()
    undoStack.addLast(EditOp(inserted = "", deleted = deletedText))
    trim()
  }

  fun popUndo(): EditOp? {
    val op = undoStack.removeLastOrNull() ?: return null
    redoStack.addLast(op)
    return op
  }

  fun popRedo(): EditOp? {
    val op = redoStack.removeLastOrNull() ?: return null
    undoStack.addLast(op)
    return op
  }

  fun clear() {
    undoStack.clear()
    redoStack.clear()
  }

  private fun trim() {
    while (undoStack.size > maxHistory) {
      undoStack.removeFirstOrNull()
    }
  }
}
