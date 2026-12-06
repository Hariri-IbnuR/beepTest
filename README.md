# Bleep Test

Aplikasi Android (Kotlin) untuk melakukan bleep/beep test (shuttle run 20m) dengan estimasi hasil dan penyimpanan data lokal.

## Tech Stack
- Kotlin, Android Views + ViewBinding
- Min SDK 27, Target/Compile SDK 37
- Gradle Kotlin DSL, Version Catalog (`gradle/libs.versions.toml`)

## Struktur Proyek

```text
beepTest/
├── build.gradle.kts                 # Konfigurasi Gradle root
├── settings.gradle.kts              # Nama project & modul
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/
│   ├── libs.versions.toml           # Version catalog (AGP, AndroidX, Material, dll.)
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
└── app/
    ├── build.gradle.kts             # Konfigurasi modul app (namespace, SDK, deps)
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/lat/pam/beeptest/
        │   │   ├── MainActivity.kt      # Layar utama / mulai tes
        │   │   ├── TestActivity.kt      # Layar pelaksanaan tes
        │   │   ├── ProfileActivity.kt   # Layar data diri pengguna
        │   │   ├── BeepTestEngine.kt    # Logika level/shuttle/timing bleep test
        │   │   └── Prefs.kt             # Penyimpanan lokal (SharedPreferences)
        │   └── res/
        │       ├── layout/
        │       │   ├── activity_main.xml
        │       │   ├── activity_test.xml
        │       │   └── activity_profile.xml
        │       ├── drawable/             # Icon & background shape XML
        │       ├── menu/
        │       │   └── bottom_nav.xml
        │       ├── mipmap-*/             # Launcher icons
        │       ├── values/               # colors.xml, strings.xml, themes.xml
        │       ├── values-night/         # Tema mode gelap
        │       └── xml/                  # backup/data extraction rules
        ├── test/java/lat/pam/beeptest/
        │   └── ExampleUnitTest.kt
        └── androidTest/java/lat/pam/beeptest/
            └── ExampleInstrumentedTest.kt
```

## Komponen Utama
- `MainActivity.kt` — entry point; menampilkan status terakhir dan navigasi ke tes/profil.
- `TestActivity.kt` — menjalankan sesi bleep test dan menampilkan progres (stage/shuttle/detik).
- `BeepTestEngine.kt` — perhitungan ritme/level shuttle.
- `ProfileActivity.kt` — input data diri (nama, tanggal lahir, jenis kelamin).
- `Prefs.kt` — baca/tulis data profil dan hasil tes secara lokal.
