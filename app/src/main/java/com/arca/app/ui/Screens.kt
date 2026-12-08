package com.arca.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arca.app.core.provider.ProviderId

@Composable
fun HomeScreen(vm: AppViewModel, onOpenCategories: () -> Unit, onOpenAccounts: () -> Unit) {
    val recent by vm.recent.collectAsStateWithLifecycle()
    val totals by vm.totals.collectAsStateWithLifecycle()
    val used = totals.sumOf { it.bytes }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(20.dp)) {
                Text("Arca", style = MaterialTheme.typography.headlineSmall)
                Text("Your files. Every cloud. One vault.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Text("${humanSize(used)} indexed · ${vm.manager.connected.size} source(s)",
                    style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onOpenAccounts, { Text("Connect cloud") }, leadingIcon = { Icon(Icons.Filled.Cloud, null) })
                    AssistChip(onOpenCategories, { Text("Categories") })
                }
            }
            Text("Recent", Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.titleMedium)
        }
        items(recent, key = { it.id }) { file ->
            FileRow(file, {}, { vm.star(file.id, !file.isStarred) })
        }
        if (recent.isEmpty()) item { EmptyState("Nothing indexed yet", "Connect a cloud or upload your first file.") }
    }
}

@Composable
fun BrowserScreen(vm: AppViewModel, initialSharedUri: Uri? = null) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<PickedFile?>(initialSharedUri?.let { resolvePicked(context, it) }) }
    val root by vm.root.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val list = if (query.isBlank()) root else results
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            picked = resolvePicked(context, uri)
        }
    }

    Scaffold(floatingActionButton = {
        FloatingActionButton(onClick = { picker.launch(arrayOf("*/*")) }) {
            Icon(Icons.Filled.Add, "Upload a file")
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                query, { query = it; vm.setQuery(it) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Search all sources") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            if (list.isEmpty()) EmptyState("No files here", "Upload a file with the + button.")
            else LazyColumn(Modifier.weight(1f)) {
                items(list, key = { it.id }) { file ->
                    FileRow(file, {}, { vm.star(file.id, !file.isStarred) })
                }
            }
        }
    }

    picked?.let { file ->
        val targets = vm.connectedUploadTargets()
        AlertDialog(
            onDismissRequest = { picked = null },
            title = { Text("Upload ${file.name}") },
            text = {
                Column {
                    Text("Choose a destination", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    targets.forEach { provider ->
                        ListItem(
                            headlineContent = { Text(provider.label) },
                            leadingContent = { ProviderBadge(provider.name) },
                            modifier = Modifier.clickable { vm.upload(file, provider); picked = null }
                        )
                    }
                }
            },
            confirmButton = {}, dismissButton = { TextButton({ picked = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CategoriesScreen(vm: AppViewModel) {
    val totals by vm.totals.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenTitle("Categories", "All connected sources") }
        items(totals) { total ->
            ListItem(
                headlineContent = { Text(total.category.lowercase().replaceFirstChar(Char::uppercase)) },
                supportingContent = { Text("${total.cnt} files · ${humanSize(total.bytes)}") },
                leadingContent = { ColorDot(categoryColor(total.category)) }
            )
            HorizontalDivider()
        }
    }
}

@Composable
fun TransfersScreen(vm: AppViewModel) {
    val transfers by vm.transfers.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Transfers", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(vm::clearFinishedTransfers) { Text("Clear finished") }
        }
        if (transfers.isEmpty()) EmptyState("No transfers", "Uploads and downloads will appear here.")
        else LazyColumn {
            items(transfers, key = { it.id }) { t ->
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row { Text(t.name, Modifier.weight(1f)); ProviderBadge(t.providerId) }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (t.bytesTotal > 0) (t.bytesDone.toFloat() / t.bytesTotal).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(t.error ?: t.state, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun AccountsScreen(vm: AppViewModel) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenTitle("Cloud accounts", "Connect providers behind one file manager") }
        items(vm.manager.all, key = { it.id }) { provider ->
            ListItem(
                headlineContent = { Text(provider.displayName) },
                supportingContent = { Text(if (provider.isConnected()) "Connected" else providerStatus(provider.id)) },
                leadingContent = { ProviderBadge(provider.id.name) },
                trailingContent = {
                    if (provider.isConnected()) Text("Active", color = MaterialTheme.colorScheme.primary)
                    else TextButton(onClick = {}) { Text("Set up") }
                }
            )
            HorizontalDivider()
        }
        item {
            Text(
                "The app architecture is ready for every provider. Dropbox, Drive, Telegram and MEGA need their developer credentials and native SDKs before their buttons can authenticate.",
                Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun VaultScreen(vm: AppViewModel) {
    var passphrase by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val files by vm.vaultFiles.collectAsStateWithLifecycle()

    if (!unlocked) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Icon(Icons.Filled.Lock, null, Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text(if (vm.vaultCipher.isInitialised()) "Unlock Vault" else "Create your Vault",
                style = MaterialTheme.typography.headlineSmall)
            Text("Files are encrypted on your phone before upload. Losing the passphrase means losing access.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                passphrase, { passphrase = it; error = null }, label = { Text("Passphrase") },
                visualTransformation = PasswordVisualTransformation(), isError = error != null,
                supportingText = { error?.let { Text(it) } }, modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                val chars = passphrase.toCharArray()
                if (!vm.vaultCipher.isInitialised()) runCatching { vm.vaultCipher.initialise(chars) }
                    .onFailure { error = it.message }
                val unlockChars = passphrase.toCharArray()
                unlocked = vm.vaultCipher.unlock(unlockChars) != null
                if (!unlocked) error = "Wrong passphrase"
                passphrase = ""
            }, Modifier.fillMaxWidth()) { Text(if (vm.vaultCipher.isInitialised()) "Unlock" else "Create Vault") }
        }
    } else {
        LazyColumn { item { ScreenTitle("Vault", "Phone-side AES-256-GCM encryption") }
            items(files, key = { it.id }) { file -> FileRow(file, {}, {}) }
            if (files.isEmpty()) item { EmptyState("Vault is empty", "Encrypted uploads will appear here.") }
        }
    }
}

@Composable
fun StarredScreen(vm: AppViewModel) {
    val files by vm.starred.collectAsStateWithLifecycle()
    LazyColumn { item { ScreenTitle("Starred", "Files you marked for quick access") }
        items(files, key = { it.id }) { f -> FileRow(f, {}, { vm.star(f.id, false) }) }
        if (files.isEmpty()) item { EmptyState("No starred files", "Tap the star beside a file to keep it here.") }
    }
}

@Composable
fun TrashScreen(vm: AppViewModel) {
    val files by vm.trash.collectAsStateWithLifecycle()
    LazyColumn { item { ScreenTitle("Trash", "Items are permanently deleted after 30 days") }
        items(files, key = { it.id }) { f ->
            ListItem(headlineContent = { Text(f.name) }, supportingContent = { Text(f.providerId) },
                trailingContent = { TextButton({ vm.restore(f.id) }) { Text("Restore") } })
            HorizontalDivider()
        }
        if (files.isEmpty()) item { EmptyState("Trash is empty", "Deleted files stay recoverable for 30 days.") }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel, onAccounts: () -> Unit, onVault: () -> Unit,
                   onStarred: () -> Unit, onTrash: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenTitle("Settings", "Arca 0.2.0") }
        item { SettingsRow(Icons.Filled.Cloud, "Cloud accounts", "Manage every provider", onAccounts) }
        item { SettingsRow(Icons.Filled.Lock, "Vault", "Encrypted private files", onVault) }
        item { SettingsRow(Icons.Filled.Star, "Starred", "Quick access", onStarred) }
        item { SettingsRow(Icons.Filled.Delete, "Trash", "30-day recovery", onTrash) }
        item { SettingsRow(Icons.Filled.Refresh, "Rebuild index", "Scan connected sources", vm::refresh) }
        item {
            ListItem(headlineContent = { Text("Privacy") }, supportingContent = {
                Text("No analytics, ads or Arca backend server. Provider credentials remain on this device.")
            })
        }
    }
}

@Composable private fun SettingsRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String,
                                    subtitle: String, action: () -> Unit) {
    ListItem(headlineContent = { Text(title) }, supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, null) }, modifier = Modifier.clickable(onClick = action))
    HorizontalDivider()
}

@Composable private fun ScreenTitle(title: String, subtitle: String) {
    Column(Modifier.padding(20.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun EmptyState(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun providerStatus(id: ProviderId) = when (id) {
    ProviderId.LOCAL -> "Ready"
    ProviderId.TELEGRAM -> "Needs TDLib and Telegram API credentials"
    ProviderId.DROPBOX -> "Needs a Dropbox app key"
    ProviderId.GDRIVE -> "Needs Google OAuth configuration"
    ProviderId.MEGA -> "Needs the MEGA Android SDK"
}
