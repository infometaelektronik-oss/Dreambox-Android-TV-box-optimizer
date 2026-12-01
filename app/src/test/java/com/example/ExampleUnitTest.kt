package com.example

import com.example.domain.SystemCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun protectedSystemPackagesAreFiltered() {
        assertTrue(SystemCatalog.isProtectedSystemPackage(BuildConfig.APPLICATION_ID))
        assertTrue(SystemCatalog.isProtectedSystemPackage("com.bigdroid.launcher"))
        assertTrue(SystemCatalog.isProtectedSystemPackage("com.allwinner.tvin"))
        assertTrue(SystemCatalog.isProtectedSystemPackage("com.google.android.gms"))
        assertTrue(SystemCatalog.isProtectedSystemPackage("com.android.vending"))
        assertTrue(SystemCatalog.isProtectedSystemPackage("com.android.tvrecommendations"))
        assertFalse(SystemCatalog.isProtectedSystemPackage("com.netflix.ninja"))
        assertFalse(SystemCatalog.isProtectedSystemPackage("com.google.android.videos"))
    }

    @Test
    fun catalogsMatchSpecificationCounts() {
        assertEquals(27, SystemCatalog.SAFE_BLOATWARE_LIST.size)
        assertEquals(9, SystemCatalog.SYSTEM_SETTINGS_LIST.size)
        assertEquals(5, SystemCatalog.KERNEL_BALANCED_VM_PARAMS.size)
    }
}
