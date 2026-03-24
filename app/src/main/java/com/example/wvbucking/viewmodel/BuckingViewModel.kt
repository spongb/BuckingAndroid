package com.example.wvbucking.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.wvbucking.logic.BuckingOptimizer
import com.example.wvbucking.model.BuckingResult
import com.example.wvbucking.model.Stem
import com.example.wvbucking.repository.ProductRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.PI

class BuckingViewModel(private val repository: ProductRepository) : ViewModel() {

    private val optimizer = BuckingOptimizer()

    private val _stemLength = MutableStateFlow("1200") // Default 12m in cm
    val stemLength = _stemLength.asStateFlow()

    private val _buttDiameter = MutableStateFlow("40") // Default 40cm
    val buttDiameter = _buttDiameter.asStateFlow()

    private val _taperRate = MutableStateFlow("1.5") // Default 1.5 cm/m
    val taperRate = _taperRate.asStateFlow()

    private val _buckingResult = MutableStateFlow<BuckingResult?>(null)
    val buckingResult = _buckingResult.asStateFlow()

    private val _stemVolume = MutableStateFlow(0.0)
    val stemVolume = _stemVolume.asStateFlow()

    val products = repository.allProducts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onLengthChange(value: String) { _stemLength.value = value }
    fun onButtDiameterChange(value: String) { _buttDiameter.value = value }
    fun onTaperRateChange(value: String) { _taperRate.value = value }

    fun calculate() {
        val lengthCm = _stemLength.value.toDoubleOrNull() ?: return
        val buttDiam = _buttDiameter.value.toDoubleOrNull() ?: return
        val taper = _taperRate.value.toDoubleOrNull() ?: return

        val lengthM = lengthCm / 100.0
        val topDiam = buttDiam - (taper * lengthM)
        
        val stem = Stem(length = lengthM, buttDiameter = buttDiam, topDiameter = topDiam)
        
        // Calculate total stem volume using Smalian's formula
        val rButtM = buttDiam / 200.0
        val rTopM = topDiam / 200.0
        _stemVolume.value = lengthM * (PI * rButtM * rButtM + PI * rTopM * rTopM) / 2.0

        val currentProducts = products.value

        viewModelScope.launch {
            _buckingResult.value = optimizer.optimize(stem, currentProducts)
        }
    }
}

class BuckingViewModelFactory(private val repository: ProductRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BuckingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BuckingViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
