package com.example.wvbucking.ui.product

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.wvbucking.model.Product
import com.example.wvbucking.ui.theme.WVBuckingTheme
import com.example.wvbucking.viewmodel.ProductViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: Long?,
    viewModel: ProductViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var length by remember { mutableStateOf("") }
    var minDiameter by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(productId) {
        if (productId != null && productId != 0L) {
            isLoading = true
            val product = viewModel.getProductById(productId)
            if (product != null) {
                name = product.name
                length = product.length.toString()
                minDiameter = product.minDiameter.toString()
                price = product.price.toString()
            }
            isLoading = false
        }
    }

    ProductDetailContent(
        isEdit = productId != null && productId != 0L,
        name = name,
        onNameChange = { name = it },
        length = length,
        onLengthChange = { length = it },
        minDiameter = minDiameter,
        onMinDiameterChange = { minDiameter = it },
        price = price,
        onPriceChange = { price = it },
        isLoading = isLoading,
        onBack = onBack,
        onDelete = {
            scope.launch {
                productId?.let {
                    viewModel.deleteProduct(Product(id = it, name = name, length = length.toDoubleOrNull() ?: 0.0, minDiameter = minDiameter.toDoubleOrNull() ?: 0.0, price = price.toDoubleOrNull() ?: 0.0))
                }
                onBack()
            }
        },
        onSave = {
            val pName = name
            val pLength = length.toDoubleOrNull()
            val pMinDiam = minDiameter.toDoubleOrNull()
            val pPrice = price.toDoubleOrNull()

            if (pName.isNotBlank() && pLength != null && pMinDiam != null && pPrice != null) {
                val product = Product(
                    id = productId ?: 0L,
                    name = pName,
                    length = pLength,
                    minDiameter = pMinDiam,
                    price = pPrice
                )
                if (productId == null || productId == 0L) {
                    viewModel.insertProduct(product)
                } else {
                    viewModel.updateProduct(product)
                }
                onBack()
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailContent(
    isEdit: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    length: String,
    onLengthChange: (String) -> Unit,
    minDiameter: String,
    onMinDiameterChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    isLoading: Boolean,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (!isEdit) "Add Product" else "Edit Product") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isEdit) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onSave,
                icon = { Icon(Icons.Default.Save, contentDescription = null) },
                text = { Text("Save Product") }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("Product Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = length,
                    onValueChange = onLengthChange,
                    label = { Text("Length (m)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )

                OutlinedTextField(
                    value = minDiameter,
                    onValueChange = onMinDiameterChange,
                    label = { Text("Min Diameter (cm)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )

                OutlinedTextField(
                    value = price,
                    onValueChange = onPriceChange,
                    label = { Text("Price ($)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Preview(showBackground = true, device = "spec:width=411dp,height=891dp")
@Composable
fun ProductDetailPreview() {
    WVBuckingTheme {
        ProductDetailContent(
            isEdit = true,
            name = "Grade A Log",
            onNameChange = {},
            length = "4.0",
            onLengthChange = {},
            minDiameter = "30.0",
            onMinDiameterChange = {},
            price = "50.0",
            onPriceChange = {},
            isLoading = false,
            onBack = {},
            onDelete = {},
            onSave = {}
        )
    }
}
