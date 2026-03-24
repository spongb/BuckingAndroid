package com.example.wvbucking.logic

import com.example.wvbucking.model.Product
import com.example.wvbucking.model.Stem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuckingOptimizerTest {

    private val optimizer = BuckingOptimizer()

    @Test
    fun testEmptyInputs() {
        val stem = Stem(length = 10.0, buttDiameter = 30.0, topDiameter = 20.0)
        val result = optimizer.optimize(stem, emptyList())
        assertTrue(result.segments.isEmpty())
        assertEquals(0.0, result.totalValue, 0.001)

        val result2 = optimizer.optimize(Stem(0.0, 30.0, 20.0), listOf(Product(name = "P1", length = 2.0, minDiameter = 10.0, price = 10.0)))
        assertTrue(result2.segments.isEmpty())
    }

    @Test
    fun testSimpleBucking() {
        val stem = Stem(length = 5.0, buttDiameter = 30.0, topDiameter = 30.0) // No taper
        val product = Product(name = "Log", length = 2.0, minDiameter = 10.0, price = 10.0)
        
        val result = optimizer.optimize(stem, listOf(product))
        
        // Should cut 2 logs of 2.0m each, total 4.0m. 1.0m waste.
        assertEquals(2, result.segments.size)
        assertEquals(20.0, result.totalValue, 0.001)
        
        // Logs are packed towards the butt (0.0m)
        assertEquals(0.0, result.segments[0].startPosition, 0.001)
        assertEquals(2.0, result.segments[0].endPosition, 0.001)
        assertEquals(2.0, result.segments[1].startPosition, 0.001)
        assertEquals(4.0, result.segments[1].endPosition, 0.001)
    }

    @Test
    fun testTaperConstraint() {
        // Stem tapers from 30cm to 10cm over 10m.
        // Taper is (30-10)/10 = 2cm/m.
        val stem = Stem(length = 10.0, buttDiameter = 30.0, topDiameter = 10.0)
        
        // Product requires 25cm min diameter.
        // At 0m: 30cm
        // At 2.5m: 30 - 2*2.5 = 25cm
        // So we can only cut one 2.0m log starting at 0m and ending at 2.0m (where diameter is 26cm).
        val product = Product(name = "HighQuality", length = 2.0, minDiameter = 25.0, price = 50.0)
        
        val result = optimizer.optimize(stem, listOf(product))
        
        assertEquals(1, result.segments.size)
        assertEquals(50.0, result.totalValue, 0.001)
        assertEquals(0.0, result.segments[0].startPosition, 0.001)
        assertEquals(2.0, result.segments[0].endPosition, 0.001)
    }

    @Test
    fun testMultipleProductsOptimization() {
        val stem = Stem(length = 10.0, buttDiameter = 40.0, topDiameter = 20.0)
        
        val p1 = Product(name = "Small", length = 2.0, minDiameter = 15.0, price = 10.0) // 5 per meter
        val p2 = Product(name = "Large", length = 4.0, minDiameter = 25.0, price = 30.0) // 7.5 per meter
        
        // Taper: (40-20)/10 = 2cm/m
        // p2 requires 25cm. Max distance for p2 end is: 40 - 2*d = 25 => 2*d = 15 => d = 7.5m
        // We can fit one p2 (0-4m) and another p2 (4-8m)? No, 8m > 7.5m.
        // So we can fit one p2 (0-4m) and then maybe some p1s.
        // If we take p2 (0-4m), remaining is 4-10m.
        // At 6m, diameter is 40 - 2*6 = 28cm (ok for p1)
        // At 8m, diameter is 40 - 2*8 = 24cm (ok for p1)
        // At 10m, diameter is 20cm (ok for p1)
        // So we can have p2(0-4) + p1(4-6) + p1(6-8) + p1(8-10) = 30 + 10 + 10 + 10 = 60
        // Or p1(0-2) + p1(2-4) + p1(4-6) + p1(6-8) + p1(8-10) = 50
        
        val result = optimizer.optimize(stem, listOf(p1, p2))
        
        assertEquals(60.0, result.totalValue, 0.001)
        assertEquals(4, result.segments.size)
        // Backtracking might give p2 as the first or last depending on implementation, 
        // but with my current logic (backtracking from the end), they are reversed.
        assertEquals("Large", result.segments[0].product.name)
    }
}
