package com.arca.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.arca.app.core.db.FileEntity
import com.arca.app.core.provider.FileCategory
import com.arca.app.core.provider.ProviderId
import com.arca.app.ui.theme.*

fun categoryColor(cat: String): Color = when (runCatching { FileCategory.valueOf(cat) }.getOrDefault(FileCategory.OTHER)) {
    FileCategory.DOCUMENT -> TypeDocs
    FileCategory.IMAGE, FileCategory.VIDEO -> TypeMedia
    FileCategory.ARCHIVE, FileCategory.APK -> TypeArchive
    FileCategory.AUDIO -> TypeAudio
    FileCategory.OTHER -> Ink2
}

fun categoryIcon(cat: String, folder: Boolean): ImageVector = when {
    folder -> Icons.Filled.Folder
    else -> when (runCatching { FileCategory.valueOf(cat) }.getOrDefault(FileCategory.OTHER)) {
        FileCategory.DOCUMENT -> Icons.Filled.Description
        FileCategory.IMAGE -> Icons.Filled.Image
        FileCategory.VIDEO -> Icons.Filled.Movie
        FileCategory.AUDIO -> Icons.Filled.MusicNote
        FileCategory.ARCHIVE -> Icons.Filled.FolderZip
        FileCategory.APK -> Icons.Filled.Android
        FileCategory.OTHER -> Icons.Filled.InsertDriveFile
    }
}

fun humanSize(bytes: Long): String {
    if (bytes <= 0L) return "\u2014"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var idx = 0
    while (value >= 1024 && idx < units.lastIndex) { value /= 1024; idx++ }
    return if (value >= 100 || idx == 0) "%.0f %s".format(value, units[idx])
    else "%.1f %s".format(value, units[idx])
}

@Composable
fun ProviderBadge(providerId: String) {
    val (glyph, tint) = when (runCatching { ProviderId.valueOf(providerId) }.getOrDefault(ProviderId.LOCAL)) {
        ProviderId.TELEGRAM -> "TG" to Color(0xFF2AA7E0)
        ProviderId.GDRIVE -> "GD" to Color(0xFF1FAE5B)
        ProviderId.DROPBOX -> "DB" to Color(0xFF0061FF)
        ProviderId.MEGA -> "MG" to Color(0xFFD9272E)
        ProviderId.LOCAL -> "LO" to Ink2
    }
    Text(glyph, color = tint, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall)
}

@Composable
fun FileRow(file: FileEntity, onClick: () -> Unit, onStar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(categoryColor(file.category).copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIcon(file.category, file.isFolder),
                contentDescription = null,
                tint = categoryColor(file.category),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderBadge(file.providerId)
                if (!file.isFolder) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = humanSize(file.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        IconButton(onClick = onStar) {
            Icon(
                imageVector = if (file.isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = if (file.isStarred) "Unstar" else "Star",
                tint = if (file.isStarred) Accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
}

@Composable
fun ColorDot(color: Color) {
    Canvas(Modifier.size(12.dp)) { drawCircle(color) }
}
