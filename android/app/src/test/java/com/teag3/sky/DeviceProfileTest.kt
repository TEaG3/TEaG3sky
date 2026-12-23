package com.teag3.sky

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceProfileTest {
    @Test fun classifiesEntryLevelDevicesAsLowAndDisablesLocalLlm() {
        val profile = DeviceProfile.from(
            DeviceSignals(3_072, 1_024, 128, 4, false, false, 0)
        )
        assertEquals(DeviceTier.LOW, profile.tier)
        assertFalse(profile.canOfferLocalLlm)
    }

    @Test fun classifiesTypicalMidrangeDevicesWithoutLargeLocalModel() {
        val profile = DeviceProfile.from(
            DeviceSignals(6_144, 3_000, 256, 8, false, false, 1)
        )
        assertEquals(DeviceTier.MEDIUM, profile.tier)
        assertFalse(profile.canOfferLocalLlm)
    }

    @Test fun offersOptionalLocalModelOnlyWithStrongHardwareAndFreeMemory() {
        val profile = DeviceProfile.from(
            DeviceSignals(12_288, 4_000, 512, 8, false, false, 1)
        )
        assertEquals(DeviceTier.HIGH, profile.tier)
        assertTrue(profile.canOfferLocalLlm)
    }

    @Test fun powerSaveOrThermalPressurePreventsHighTierClassification() {
        val powerSave = DeviceProfile.from(
            DeviceSignals(12_288, 4_000, 512, 8, false, true, 0)
        )
        val thermal = DeviceProfile.from(
            DeviceSignals(12_288, 4_000, 512, 8, false, false, 3)
        )
        assertEquals(DeviceTier.MEDIUM, powerSave.tier)
        assertEquals(DeviceTier.MEDIUM, thermal.tier)
        assertFalse(powerSave.canOfferLocalLlm)
        assertFalse(thermal.canOfferLocalLlm)
    }

    @Test fun strongDeviceStillAvoidsLocalModelWhenFreeMemoryIsLow() {
        val profile = DeviceProfile.from(
            DeviceSignals(12_288, 1_800, 512, 8, false, false, 0)
        )
        assertEquals(DeviceTier.HIGH, profile.tier)
        assertFalse(profile.canOfferLocalLlm)
    }
}
