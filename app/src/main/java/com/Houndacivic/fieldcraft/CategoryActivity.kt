package com.Houndacivic.fieldcraft

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.Houndacivic.fieldcraft.ui.theme.FieldCraftTheme
import com.Houndacivic.fieldcraft.ui.theme.BackTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CategoryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val category = intent.getStringExtra(EXTRA_CATEGORY) ?: "Category"

        setContent {
            FieldCraftTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CategoryScreen(
                        title = category,
                        onBack = { finish() }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_CATEGORY = "extra_category"

        fun launch(ctx: Context, category: String) {
            ctx.startActivity(
                Intent(ctx, CategoryActivity::class.java).apply {
                    putExtra(EXTRA_CATEGORY, category)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
    title: String,
    onBack: () -> Unit
) {
    val dbh = remember { FieldCraftDbHelper(AppContext.get()) }
    val prefs = remember { FieldPrefs() }
    val username = prefs.getUsername()
    val displayName = prefs.getDisplayName().ifBlank { username }
    val isAdmin = prefs.isAdmin()

    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf(listOf<Article>()) }

    // Add/Edit dialog state
    var dialogOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Article?>(null) }
    var tTitle by remember { mutableStateOf("") }
    var tSummary by remember { mutableStateOf("") }
    var tTags by remember { mutableStateOf(title) } // default tag to category

    LaunchedEffect(title) { refresh(dbh, title) { items = it } }

    fun doRefresh() = scope.launch { refresh(dbh, title) { items = it } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BackTopBar(
                title = title,
                onBack = onBack,
                actions = {
                    IconButton(onClick = {
                        editing = null
                        tTitle = ""
                        tSummary = ""
                        tTags = title
                        dialogOpen = true
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = "Add article")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                tTitle = ""
                tSummary = ""
                tTags = title
                dialogOpen = true
            }) { Icon(Icons.Filled.Add, contentDescription = "Add") }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Resources for $title",
                style = MaterialTheme.typography.titleMedium
            )
            Divider()

            items.forEach { a ->
                val canModify =
                    isAdmin || a.author.equals(displayName, true) || a.author.equals(username, true)

                ElevatedCard(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(a.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(a.summary, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "by ${a.author.ifBlank { "unknown" }}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (canModify) {
                                OutlinedButton(onClick = {
                                    editing = a
                                    tTitle = a.title
                                    tSummary = a.summary
                                    tTags = if (a.tags.isBlank()) title else a.tags
                                    dialogOpen = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = null)
                                    Spacer(Modifier.width(6.dp)); Text("Edit")
                                }
                                TextButton(onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) { dbh.deleteArticle(a.id) }
                                        doRefresh()
                                    }
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = null)
                                    Spacer(Modifier.width(6.dp)); Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- Add/Edit dialog ----
    if (dialogOpen) {
        AlertDialog(
            onDismissRequest = { dialogOpen = false },
            title = {
                Text(if (editing == null) "Add Article" else "Edit Article")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tTitle,
                        onValueChange = { tTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tSummary,
                        onValueChange = { tSummary = it },
                        label = { Text("Summary") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tTags,
                        onValueChange = { tTags = it },
                        label = { Text("Tags (include \"$title\" to keep it here)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            if (editing == null) {
                                dbh.insertArticle(tTitle, tSummary, tTags, author = displayName)
                            } else {
                                val canEdit =
                                    isAdmin || editing!!.author.equals(displayName, true)
                                            || editing!!.author.equals(username, true)
                                if (canEdit) {
                                    dbh.updateArticle(
                                        editing!!.copy(
                                            title = tTitle,
                                            summary = tSummary,
                                            tags = tTags
                                        )
                                    )
                                }
                            }
                        }
                        doRefresh()
                    }
                    dialogOpen = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { dialogOpen = false }) { Text("Cancel") }
            }
        )
    }
}

/* -------- helpers -------- */

private suspend fun refresh(
    dbh: FieldCraftDbHelper,
    title: String,
    set: (List<Article>) -> Unit
) {
    val data = withContext(Dispatchers.IO) {
        dbh.searchArticles(title)
            .filter { it.tags.contains(title, ignoreCase = true) || it.title.contains(title, true) }
    }
    set(data)
}
