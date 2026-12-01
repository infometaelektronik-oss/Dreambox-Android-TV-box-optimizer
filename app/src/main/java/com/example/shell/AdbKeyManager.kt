package com.example.shell

import android.content.Context
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Security
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date

class AdbKeyManager(private val context: Context) {

    private val keyFile = File(context.filesDir, "adb_private.pk8")
    private val certFile = File(context.filesDir, "adb_cert.der")

    @Volatile
    private var cachedPrivateKey: PrivateKey? = null

    @Volatile
    private var cachedCertificate: Certificate? = null

    @Synchronized
    fun getOrCreateKeyAndCert(): Pair<PrivateKey, Certificate> {
        val existingKey = cachedPrivateKey
        val existingCert = cachedCertificate
        if (existingKey != null && existingCert != null) {
            return existingKey to existingCert
        }

        if (keyFile.exists() && certFile.exists()) {
            try {
                val keyBytes = keyFile.readBytes()
                val certBytes = certFile.readBytes()
                val kf = KeyFactory.getInstance("RSA")
                val priv = kf.generatePrivate(PKCS8EncodedKeySpec(keyBytes))
                val cf = CertificateFactory.getInstance("X.509")
                val cert = cf.generateCertificate(ByteArrayInputStream(certBytes))
                cachedPrivateKey = priv
                cachedCertificate = cert
                return priv to cert
            } catch (_: Throwable) {
                keyFile.delete()
                certFile.delete()
            }
        }

        ensureBcProvider()
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048, SecureRandom())
        val keyPair = kpg.generateKeyPair()

        val dn = X500Name("CN=TVBoxOptimizer,O=Android,C=TR")
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 3600_000L)
        val notAfter = Date(now + 10L * 365L * 24L * 3600L * 1000L)
        val serial = BigInteger.valueOf(now)

        val builder = JcaX509v3CertificateBuilder(
            dn,
            serial,
            notBefore,
            notAfter,
            dn,
            keyPair.public
        )
        val signer = JcaContentSignerBuilder("SHA256withRSA")
            .setProvider(BouncyCastleProvider.PROVIDER_NAME)
            .build(keyPair.private)
        val certHolder = builder.build(signer)
        val cert = JcaX509CertificateConverter()
            .setProvider(BouncyCastleProvider.PROVIDER_NAME)
            .getCertificate(certHolder)

        keyFile.writeBytes(keyPair.private.encoded)
        certFile.writeBytes(cert.encoded)

        cachedPrivateKey = keyPair.private
        cachedCertificate = cert
        return keyPair.private to cert
    }

    private fun ensureBcProvider() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(BouncyCastleProvider())
        }
    }
}
