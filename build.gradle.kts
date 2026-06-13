plugins {
    alias(libs.plugins.android.application) apply false

    // Plugin untuk membaca konfigurasi app/google-services.json
    id("com.google.gms.google-services") version "4.4.4" apply false
}