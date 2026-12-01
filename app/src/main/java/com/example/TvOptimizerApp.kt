package com.example

import android.app.Application
import android.os.Build
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.conscrypt.Conscrypt
import java.security.Security

class TvOptimizerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        installSecurityProviders()
    }

    private fun installSecurityProviders() {
        val isAndroidRuntime = "Dalvik".equals(System.getProperty("java.vm.name"), ignoreCase = true)
        if (isAndroidRuntime) {
            try {
                if (Security.getProvider("Conscrypt") == null) {
                    Security.insertProviderAt(Conscrypt.newProvider(), 1)
                }
            } catch (_: Throwable) {
                // Fallback to platform TLS provider if Conscrypt unavailable
            }
        }
        try {
            Security.removeProvider("BC")
            Security.addProvider(BouncyCastleProvider())
        } catch (_: Throwable) {
            // Ignore if already configured
        }
    }

    companion object {
        val deviceSummary: String
            get() = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})"
    }
}
