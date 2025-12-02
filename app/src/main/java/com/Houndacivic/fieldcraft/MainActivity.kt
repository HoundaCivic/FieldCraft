package com.Houndacivic.fieldcraft

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.Houndacivic.fieldcraft.ui.theme.FieldCraftTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FieldCraftTheme {

                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                val context = LocalContext.current

                // TEMPORARY ADMIN FLAG — always true until we check your real files
                val isAdmin = true

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = true,
                    drawerContent = {
                        ModalDrawerSheet {
                            DrawerContent(
                                isAdmin = isAdmin,
                                onNavigate = { key ->
                                    scope.launch { drawerState.close() }

                                    when (key) {

                                        "categories" ->
                                            context.startActivity(
                                                Intent(context, CategoryActivity::class.java)
                                            )

                                        "search" ->
                                            context.startActivity(
                                                Intent(context, SearchScreen::class.java)
                                            )

                                        "contribute" ->
                                            context.startActivity(
                                                Intent(context, ContributeActivity::class.java)
                                            )

                                        "account" ->
                                            context.startActivity(
                                                Intent(context, AccountActivity::class.java)
                                            )

                                        "settings" ->
                                            context.startActivity(
                                                Intent(context, SettingsActivity::class.java)
                                            )

                                        "admin" ->
                                            context.startActivity(
                                                Intent(context, AdminPanelScreen::class.java)
                                            )
                                    }
                                }
                            )
                        }
                    }
                ) {

                    Scaffold(
                        topBar = {
                            SmallTopAppBar(
                                title = { Text("FieldCraft") },
                                navigationIcon = {
                                    IconButton(onClick = {
                                        scope.launch { drawerState.open() }
                                    }) {
                                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                                    }
                                }
                            )
                        }
                    ) { padding ->
                        HomeScreen(
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerContent(
    isAdmin: Boolean,
    onNavigate: (String) -> Unit
) {
    Column(modifier = Modifier.padding(12.dp)) {

        NavigationDrawerItem(
            label = { Text("Home") },
            selected = false,
            onClick = { }
        )

        NavigationDrawerItem(
            label = { Text("Categories") },
            selected = false,
            onClick = { onNavigate("categories") }
        )

        NavigationDrawerItem(
            label = { Text("Search") },
            selected = false,
            onClick = { onNavigate("search") }
        )

        NavigationDrawerItem(
            label = { Text("Contribute Article") },
            selected = false,
            onClick = { onNavigate("contribute") }
        )

        NavigationDrawerItem(
            label = { Text("Account") },
            selected = false,
            onClick = { onNavigate("account") }
        )

        NavigationDrawerItem(
            label = { Text("Settings") },
            selected = false,
            onClick = { onNavigate("settings") }
        )

        if (isAdmin) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Admin Tools",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 14.dp, bottom = 4.dp)
            )

            NavigationDrawerItem(
                label = { Text("Admin Panel") },
                selected = false,
                onClick = { onNavigate("admin") }
            )
        }
    }
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {

        Text(
            text = "Welcome to FieldCraft",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(20.dp))

        FeaturedArticleCard(
            title = "Maintaining Your AEG",
            body = "Keep your replica performing at its best with these quick weekly maintenance steps...",
            onClick = { }
        )

        Spacer(modifier = Modifier.height(25.dp))

        Text("Quick Categories", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(10.dp))

        CategoryChipRow(
            categories = listOf("Safety", "Gear", "Maintenance", "FAQ", "Tactics"),
            onSelect = { }
        )

        Spacer(modifier = Modifier.height(30.dp))

        Text("Recently Added", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(12.dp))

        RecentArticleList()
    }
}

@Composable
fun FeaturedArticleCard(title: String, body: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(body, maxLines = 3)
        }
    }
}

@Composable
fun CategoryChipRow(categories: List<String>, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        categories.forEach { cat ->
            AssistChip(
                label = { Text(cat) },
                onClick = { onSelect(cat) }
            )
        }
    }
}

@Composable
fun RecentArticleList() {

    ArticleListItem(
        title = "Basic Airsoft Safety Rules",
        body = "A beginner-friendly guide to eye pro, safe zones, and field etiquette."
    )

    Spacer(modifier = Modifier.height(12.dp))

    ArticleListItem(
        title = "Beginner Loadouts Under $200",
        body = "Affordable gear setups that still perform well on the field."
    )
}

@Composable
fun ArticleListItem(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(body, maxLines = 2)
        }
    }
}
