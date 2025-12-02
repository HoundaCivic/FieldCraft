package com.Houndacivic.fieldcraft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.Houndacivic.fieldcraft.ui.theme.FieldCraftTheme

class AccountActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FieldCraftTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AccountScreen(onBack = { finish() })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(onBack: () -> Unit) {
    val prefs = remember { FieldPrefs() }
    val dbh = remember { FieldCraftDbHelper(AppContext.get()) }

    val email = remember { prefs.getUsername() }
    var displayName by remember { mutableStateOf(prefs.getDisplayName()) }

    LaunchedEffect(email) {
        if (email.isNotBlank()) {
            displayName = dbh.displayNameFor(email)
        }
    }

    Scaffold(
        topBar = { BackTopBar(title = "Your Account", onBack = onBack) }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Profile", style = MaterialTheme.typography.titleLarge)

            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Email", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text(email.ifBlank { "(not signed in)" })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val dn = displayName.trim()
                            // Persist in DB if possible, and mirror to prefs
                            if (email.isNotBlank()) {
                                dbh.setDisplayName(email, dn)
                            }
                            prefs.setDisplayName(dn)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save") }
                }
            }

            Divider()

            Text("Session", style = MaterialTheme.typography.titleLarge)
            Button(
                onClick = {
                    prefs.signOut()
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) { Text("Sign out", color = MaterialTheme.colorScheme.onErrorContainer) }
        }
    }
}
