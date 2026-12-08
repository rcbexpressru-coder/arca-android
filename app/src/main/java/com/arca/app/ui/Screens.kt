package com.arca.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeScreen(vm: AppViewModel, onOpenCategories: () -> Unit, onOpenAccounts: () -> Unit) {
    val recent by vm.recent.collectAsStateWithLifecycle()
    val totals by vm.totals.collectAsStateWithLifecycle()
    val used = totals.sumOf { it.bytes }
    val connected = vm.manager.connected.size

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(16.dp)) {
                Text("Arca", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${humanSize(used)} indexed \u00B7 $connected source(s) connected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = onOpenAccounts, label = { Text("Connect a cloud") })
                    AssistChip(onClick = onOpenCategories, label = { Text("Categories") })
                }
            }
            Text(
                "Recent",
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleMedium
            )
        }
        items(recent) { f ->
            FileRow(file = f, onClick = {}, onStar = { vm.star(f.id, !f.isStarred) })
        }
        if (recent.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                    Text("Nothing indexed yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun BrowserScreen(vm: AppViewModel) {
    var text by remember { mutableStateOf("") }
    val root by vm.root.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val list = if (text.isBlank()) root else results

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; vm.setQuery(it) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("Search all sources") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("No files here", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(list) { f ->
                    FileRow(file = f, onClick = {}, onStar = { vm.star(f.id, !f.isStarred) })
                }
            }
        }
    }
}

@Composable
fun CategoriesScreen(vm: AppViewModel) {
    val totals by vm.totals.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
        items(totals) { t ->
            ListItem(
                headlineContent = {
                    Text(t.category.lowercase().replaceFirstChar { it.uppercase() })
                },
                supportingContent = { Text("${t.cnt} files \u00B7 ${humanSize(t.bytes)}") },
                leadingContent = { ColorDot(categoryColor(t.category)) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        }
    }
}

@Composable
fun TransfersScreen(vm: AppViewModel) {
    val transfers by vm.transfers.collectAsStateWithLifecycle()
    if (transfers.isEmpty()) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text("No transfers yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(transfers) { t ->
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(t.name, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { if (t.bytesTotal > 0) t.bytesDone.toFloat() / t.bytesTotal else 0f },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        }
    }
}

@Composable
fun AccountsScreen(vm: AppViewModel) {
    val providers = vm.manager.all
    LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
        items(providers) { p ->
            ListItem(
                headlineContent = { Text(p.displayName) },
                supportingContent = {
                    Text(if (p.isConnected()) "Connected" else "Not connected yet")
                },
                leadingContent = { ProviderBadge(p.id.name) },
                trailingContent = {
                    TextButton(onClick = { }, enabled = !p.isConnected()) {
                        Text(if (p.isConnected()) "Active" else "Connect")
                    }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel, onAccounts: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
        item {
            ListItem(
                headlineContent = { Text("Connected clouds") },
                supportingContent = { Text("Manage Telegram, Dropbox, Drive, MEGA") },
                modifier = Modifier.clickable(onClick = onAccounts)
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Rebuild index") },
                supportingContent = { Text("Re-scan every connected source") },
                modifier = Modifier.clickable { vm.refresh() }
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Vault") },
                supportingContent = { Text("Phone-side encryption, coming next") }
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("About") },
                supportingContent = { Text("Arca 0.1.0 \u00B7 no backend server") }
            )
        }
    }
}
