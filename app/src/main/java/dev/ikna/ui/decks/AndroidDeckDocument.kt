package dev.ikna.ui.decks

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

internal suspend fun readPickedDeck(context: Context, uri: Uri): DeckFileRead {
    val resolver = context.contentResolver
    return readDeckFile(
        reportedSize = {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0 && cursor.moveToFirst() && !cursor.isNull(index)) cursor.getLong(index) else null
            }
        },
        displayName = {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            } ?: uri.lastPathSegment ?: "deck.txt"
        },
        open = { resolver.openInputStream(uri) }
    )
}
