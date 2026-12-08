package com.arca.app.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

data class PickedFile(val uri: Uri, val name: String, val size: Long, val mime: String?)

fun resolvePicked(context: Context, uri: Uri): PickedFile {
    var name = "file"
    var size = 0L
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0) size = cursor.getLong(sizeIndex)
            }
        }
    }
    return PickedFile(uri, name, size, context.contentResolver.getType(uri))
}