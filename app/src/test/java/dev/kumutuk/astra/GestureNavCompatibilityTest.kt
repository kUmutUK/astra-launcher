package dev.kumutuk.astra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureNavCompatibilityTest {
    @Test
    fun xiaomiDeviceDisablesGestureContractByDefault() {
        assertFalse(
            gestureNavContractEnabledByDefault(
                manufacturer = "Xiaomi",
                brand = "Redmi",
                display = "V14.0.8.0",
            ),
        )
    }

    @Test
    fun colorOsBuildDisablesGestureContractByDefault() {
        assertFalse(
            gestureNavContractEnabledByDefault(
                manufacturer = "unknown",
                brand = "unknown",
                display = "ColorOS 13",
            ),
        )
    }

    @Test
    fun aospLikeBuildKeepsGestureContractAvailableByDefault() {
        assertTrue(
            gestureNavContractEnabledByDefault(
                manufacturer = "Google",
                brand = "Pixel",
                display = "AP2A.240605.024",
            ),
        )
    }
}
