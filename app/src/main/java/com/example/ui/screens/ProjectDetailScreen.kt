package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.viewmodel.LuminaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(navController: NavController, viewModel: LuminaViewModel) {
    val project by viewModel.currentProject.collectAsState()
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Analyzer", "Patcher", "Console")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(project?.name ?: "Loading...") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = selectedTabIndex) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTabIndex) {
                0 -> AnalyzerTab(viewModel)
                1 -> PatcherTab(viewModel)
                2 -> ConsoleTab(viewModel)
            }
        }
    }
}

@Composable
fun AnalyzerTab(viewModel: LuminaViewModel) {
    val classes by viewModel.classes.collectAsState()
    
    val dumpPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? -> uri?.let { viewModel.parseDumpFile(it) } }
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Button(
            onClick = { dumpPicker.launch(arrayOf("text/*", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.FileOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Load dump.cs File")
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (classes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No classes loaded. Please load a dump.cs file.")
            }
        } else {
            Text("Parsed Classes (${classes.size}):", style = MaterialTheme.typography.titleMedium)
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(classes) { cls ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(cls.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                            Text("Namespace: ${cls.namespace}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PatcherTab(viewModel: LuminaViewModel) {
    var offsetInput by remember { mutableStateOf("") }
    var payloadInput by remember { mutableStateOf("") }

    val binaryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? -> 
            if(uri != null && offsetInput.isNotEmpty() && payloadInput.isNotEmpty()) {
                viewModel.patchBinaryFile(uri, offsetInput, payloadInput)
            }
        }
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Binary Patcher (libil2cpp.so)", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = offsetInput,
            onValueChange = { offsetInput = it },
            label = { Text("Offset (Hex, e.g. 0x1A2B3C)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = payloadInput,
            onValueChange = { payloadInput = it },
            label = { Text("Hex Payload (e.g. 40 09 2A 1E)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { binaryPicker.launch(arrayOf("application/octet-stream")) },
            modifier = Modifier.fillMaxWidth(),
            enabled = offsetInput.isNotBlank() && payloadInput.isNotBlank()
        ) {
            Text("Select .so binary and Patch!")
        }
    }
}

@Composable
fun ConsoleTab(viewModel: LuminaViewModel) {
    val progress by viewModel.parseProgress.collectAsState()
    
    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Column {
            Text("Execution Log:", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = progress, 
                    modifier = Modifier.padding(8.dp),
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }
    }
}
