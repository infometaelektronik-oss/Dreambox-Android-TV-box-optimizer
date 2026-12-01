package com.example.domain

import com.example.BuildConfig

enum class NavScreen(val index: Int, val title: String, val subtitle: String, val requiresRoot: Boolean = false) {
    STATUS(1, "Durum", "RAM, swap, disk, CPU ve sıcaklık izleme"),
    QUICK_OPT(2, "Hızlı optimizasyon", "Animasyon 0.5 ve hızlı önbellek temizliği"),
    FULL_OPT(3, "Tam optimizasyon", "Tüm ayarlar, gereksiz uygulamalar, temizlik ve dex"),
    ANIMATIONS(4, "Animasyonlar", "Pencere, geçiş ve animatör hızları"),
    BLOATWARE(5, "Gereksiz uygulamalar", "Güvenli listedeki etkin uygulamaları kapat"),
    APP_MANAGER(6, "Uygulama yöneticisi", "Kullanıcı ve sistem uygulamalarını yönet"),
    SYSTEM_SETTINGS(7, "Sistem ayarları", "Wi-Fi tarama, ekran koruyucu ve dondurucu"),
    CLEANING(8, "Temizlik", "Önbellek, log ve geçici dosyaları temizle"),
    DEX_FSTRIM(9, "Derleme (dex) ve fstrim", "Uygulama derleme ve depolama bakımı"),
    KERNEL_CPU(10, "Çekirdek ve CPU", "VM bellek, read-ahead ve CPU yöneticisi (root)", requiresRoot = true),
    ROLLBACK(11, "Geri alma", "Yapılan tüm değişiklikleri eski haline getir"),
    REBOOT(12, "Yeniden başlat", "Cihazı normal veya kurtarma modunda yeniden başlat")
}

data class BloatwareEntry(
    val packageName: String,
    val label: String,
    val description: String
)

data class SystemSettingSpec(
    val id: String,
    val table: String,
    val key: String,
    val optimizedValue: String,
    val offRestoreFallback: String,
    val title: String,
    val description: String
)

object SystemCatalog {

    val SAFE_BLOATWARE_LIST: List<BloatwareEntry> = listOf(
        BloatwareEntry("com.google.android.videos", "Google TV / Play Filmler", "Google film kiralama ve izleme uygulaması"),
        BloatwareEntry("com.google.android.music", "Google Play Müzik", "Kullanımdan kaldırılmış müzik servisi"),
        BloatwareEntry("com.google.android.youtube.tvmusic", "YouTube Music (TV)", "Dahili TV müzik kısayolu"),
        BloatwareEntry("com.google.android.play.games", "Google Play Oyunlar", "Oyun profili ve başarım servisi"),
        BloatwareEntry("com.google.android.feedback", "Google Geri Bildirim", "Sistem geri bildirim raporlayıcı"),
        BloatwareEntry("com.google.android.partnersetup", "Google Partner Kurulumu", "İlk kurulum iş ortağı yardımcısı"),
        BloatwareEntry("com.google.android.apps.tv.dreamx", "TV Ambient / DreamX", "Ekran koruyucu arka plan slaytları"),
        BloatwareEntry("com.google.android.tv.bugreportsender", "TV Hata Raporu Gönderici", "Arka plan hata raporu yükleyicisi"),
        BloatwareEntry("com.google.android.marvin.talkback", "Android Erişilebilirlik (TalkBack)", "Sesli ekran okuyucu (kullanılmıyorsa)"),
        BloatwareEntry("com.google.android.syncadapters.calendar", "Takvim Eşitleme", "TV kutusunda gereksiz takvim senkronizasyonu"),
        BloatwareEntry("com.google.android.syncadapters.contacts", "Kişiler Eşitleme", "TV kutusunda gereksiz kişi senkronizasyonu"),
        BloatwareEntry("com.android.dreams.basic", "Temel Ekran Koruyucu", "Sistem yerleşik ekran koruyucusu"),
        BloatwareEntry("com.android.dreams.phototable", "Fotoğraf Masası Ekran Koruyucu", "Fotoğraf kolajı ekran koruyucusu"),
        BloatwareEntry("com.android.printspooler", "Yazdırma Biriktiricisi", "TV kutusunda kullanılmayan yazıcı kuyruğu"),
        BloatwareEntry("com.android.bips", "Yerleşik Yazdırma Servisi", "Ağ yazıcı bulma servisi"),
        BloatwareEntry("com.android.bookmarkprovider", "Yer İmi Sağlayıcı", "Tarayıcı yer imi depolama sağlayıcısı"),
        BloatwareEntry("com.android.providers.partnerbookmarks", "İş Ortağı Yer İmleri", "Ön tanımlı tarayıcı yer imleri"),
        BloatwareEntry("com.android.egg", "Android Sürpriz Yumurta", "Sistem easter-egg modülü"),
        BloatwareEntry("com.android.traceur", "Sistem İzleme (Traceur)", "Geliştirici performans kayıt aracı"),
        BloatwareEntry("com.android.cellbroadcastreceiver", "Hücresel Yayın Alıcısı", "TV kutusunda olmayan hücresel modem yayını"),
        BloatwareEntry("com.android.cellbroadcastservice", "Hücresel Yayın Servisi", "Hücresel acil durum yayın servisi"),
        BloatwareEntry("com.android.stk", "SIM Araç Takımı", "SIM kart menüsü (TV kutusunda gereksiz)"),
        BloatwareEntry("com.android.emergency", "Acil Durum Bilgileri", "Telefon acil durum modülü"),
        BloatwareEntry("com.android.sharedstoragebackup", "Paylaşılan Depolama Yedekleme", "Eski USB/paylaşılan yedekleme yardımcısı"),
        BloatwareEntry("com.android.localtransport", "Yerel Yedekleme Taşıyıcısı", "Yerel yedekleme aktarım servisi"),
        BloatwareEntry("com.android.hotwordenrollment.okgoogle", "OK Google Ses Kaydı", "Sesli uyandırma kayıt servisi"),
        BloatwareEntry("com.android.hotwordenrollment.xgoogle", "XGoogle Ses Kaydı", "Alternatif sesli uyandırma modülü")
    )

    val HIDDEN_SYSTEM_SUBSTRINGS: List<String> = listOf(
        "bigdroid",
        "allwinner",
        "softwinner",
        "launcher",
        "systemui",
        "settings",
        "inputmethod",
        "keyboard",
        "provider",
        "gms",
        "gsf",
        "vending",
        "webview",
        "bluetooth",
        "wifi",
        "networkstack",
        "telephony",
        "telecom",
        "updater",
        "permissioncontroller",
        "packageinstaller",
        "remote",
        "hdmi",
        "cec",
        "tvrecommendations",
        "tvsettings",
        "com.android.shell",
        "com.android.phone",
        "com.android.location",
        "com.android.nfc",
        "com.android.keychain",
        "com.android.certinstaller",
        "com.android.documentsui",
        "com.android.externalstorage",
        "com.android.storagemanager",
        "com.google.android.ext"
    )

    fun isProtectedSystemPackage(packageName: String): Boolean {
        if (packageName == BuildConfig.APPLICATION_ID) return true
        val lower = packageName.lowercase()
        return HIDDEN_SYSTEM_SUBSTRINGS.any { lower.contains(it) }
    }

    val SYSTEM_SETTINGS_LIST: List<SystemSettingSpec> = listOf(
        SystemSettingSpec(
            id = "wifi_scan",
            table = "global",
            key = "wifi_scan_always_enabled",
            optimizedValue = "0",
            offRestoreFallback = "1",
            title = "Her Zaman Wi-Fi Taramasını Kapat",
            description = "Wi-Fi kapalıyken arka planda sürekli ağ taramasını durdurur."
        ),
        SystemSettingSpec(
            id = "ble_scan",
            table = "global",
            key = "ble_scan_always_enabled",
            optimizedValue = "0",
            offRestoreFallback = "1",
            title = "Her Zaman Bluetooth (BLE) Taramasını Kapat",
            description = "Arka planda sürekli düşük enerjili Bluetooth taramasını engeller."
        ),
        SystemSettingSpec(
            id = "net_rec",
            table = "global",
            key = "network_recommendations_enabled",
            optimizedValue = "0",
            offRestoreFallback = "1",
            title = "Ağ Önerilerini Kapat",
            description = "Açık ağ puanlama ve öneri servisini devre dışı bırakır."
        ),
        SystemSettingSpec(
            id = "wifi_notif",
            table = "global",
            key = "wifi_networks_available_notification_on",
            optimizedValue = "0",
            offRestoreFallback = "1",
            title = "Açık Wi-Fi Ağı Bildirimini Kapat",
            description = "Yeni ağ algılandığında bildirim göstermeyi durdurur."
        ),
        SystemSettingSpec(
            id = "screensaver_enabled",
            table = "secure",
            key = "screensaver_enabled",
            optimizedValue = "0",
            offRestoreFallback = "1",
            title = "Ekran Koruyucuyu Kapat",
            description = "Boşta bekleme ekran koruyucu servisini devre dışı bırakır."
        ),
        SystemSettingSpec(
            id = "screensaver_sleep",
            table = "secure",
            key = "screensaver_activate_on_sleep",
            optimizedValue = "0",
            offRestoreFallback = "1",
            title = "Uyku Modunda Ekran Koruyucuyu Kapat",
            description = "Cihaz uyku moduna geçerken ekran koruyucunun başlamasını önler."
        ),
        SystemSettingSpec(
            id = "cached_freezer",
            table = "global",
            key = "cached_apps_freezer",
            optimizedValue = "enabled",
            offRestoreFallback = "disabled",
            title = "Önbelleklenmiş Uygulama Dondurucu",
            description = "Arka planda bekleyen uygulamaların CPU tüketmesini dondurarak engeller."
        ),
        SystemSettingSpec(
            id = "am_constants",
            table = "global",
            key = "activity_manager_constants",
            optimizedValue = "max_cached_processes=16",
            offRestoreFallback = "null",
            title = "Önbellek Süreç Sınırı (max=16)",
            description = "2 GB RAM için arka planda tutulacak en fazla önbellek süreç sayısını 16 ile sınırlar."
        ),
        SystemSettingSpec(
            id = "verify_adb",
            table = "global",
            key = "verifier_verify_adb_installs",
            optimizedValue = "0",
            offRestoreFallback = "1",
            title = "ADB Kurulum Doğrulamasını Kapat",
            description = "ADB üzerinden APK kurulumlarını hızlandırır ve gereksiz tarama yükünü azaltır."
        )
    )

    val KERNEL_BALANCED_VM_PARAMS: List<Pair<String, String>> = listOf(
        "swappiness" to "80",
        "page-cluster" to "0",
        "vfs_cache_pressure" to "80",
        "dirty_ratio" to "15",
        "dirty_background_ratio" to "5"
    )
}
