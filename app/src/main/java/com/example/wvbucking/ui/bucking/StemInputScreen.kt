package com.example.wvbucking.ui.bucking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.wvbucking.viewmodel.BuckingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StemInputScreen(
    viewModel: BuckingViewModel,
    onManageProducts: () -> Unit,
    onShowResults: () -> Unit
) {
    val stemLength by viewModel.stemLength.collectAsState()
    val buttDiameter by viewModel.buttDiameter.collectAsState()
    val taperRate by viewModel.taperRate.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("WV Bucking Optimizer") },
                actions = {
                    IconButton(onClick = onManageProducts) {
                        Icon(Icons.Default.Settings, contentDescription = "Manage Products")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    viewModel.calculate()
                    onShowResults()
                },
                icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                text = { Text("Optimize") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                "Enter Stem Geometry",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = stemLength,
                onValueChange = { viewModel.onLengthChange(it) },
                label = { Text("Stem Length (cm)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = { Text("Total height of the tree stem to be cut") }
            )

            OutlinedTextField(
                value = buttDiameter,
                onValueChange = { viewModel.onButtDiameterChange(it) },
                label = { Text("Butt Diameter (cm)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = { Text("Diameter at the thickest end") }
            )

            OutlinedTextField(
                value = taperRate,
                onValueChange = { viewModel.onTaperRateChange(it) },
                label = { Text("Taper Rate (cm/m)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = { Text("Average diameter decrease per meter") }
            )

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}
