# VYORA — Android Native Video Editor

**Tagline:** *Create Beyond Limits.*  
**Package:** `com.vyora.editor`  
**Platform:** Android Native (Kotlin + Jetpack Compose + Media3)  
**Minimum Android:** API 26 (Android 8.0 Oreo) | **Target SDK:** API 35  

VYORA adalah aplikasi video editor Android modern dengan identitas desain minimalis original yang menggabungkan kemudahan editing harian (Quick Edit & JJ Studio) dengan kontrol motion editing presisi (multi-layer timeline, velocity curve editor, keyframe interpolation, modular effect stack, dan preset `.vyorapreset`).

---

## Identitas Visual Original

VYORA menggunakan palet monokrom gelap yang tenang dengan satu warna aksen aktif (`#A99ACB`) tanpa warna neon atau UI gaming:

| Token | Hex | Penggunaan |
|---|---|---|
| Background | `#111111` | Latar utama workspace & canvas |
| Surface | `#191919` | Panel kontrol, kartu project, header |
| Elevated Surface | `#222222` | Klip timeline, chip, dialog |
| Primary Text | `#F4F4F4` | Judul dan label utama |
| Secondary Text | `#999999` | Metadata dan teks bantu |
| Accent | `#A99ACB` | Elemen aktif, playhead, beat marker, CTA |
| Divider | `#303030` | Garis pemisah tipis |

---

## Struktur Folder Proyek

```text
VYORA/
├── .github/workflows/android-ci.yml        # GitHub Actions (Validation, Test, Debug & Release APK)
├── gradle/
│   ├── libs.versions.toml                  # Version catalog (AGP 8.7.3, Kotlin 2.0.21, Media3 1.4.1)
│   └── wrapper/gradle-wrapper.properties
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── README.md
├── FEATURE_IMPLEMENTATION_REPORT.md
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/                        # Vector launcher icon, themes, file_paths, strings
        │   └── java/com/vyora/editor/
        │       ├── VyoraApplication.kt
        │       ├── MainActivity.kt
        │       ├── data/
        │       │   ├── db/VyoraDatabase.kt
        │       │   └── model/
        │       │       ├── ProjectModels.kt
        │       │       └── CreativeModels.kt
        │       ├── engine/
        │       │   ├── animation/          # KeyframeEngine, VelocityCurveEngine
        │       │   ├── audio/              # AudioAnalysisEngine (PCM beat/waveform), VyoraAudioProcessor
        │       │   ├── billing/            # EntitlementManager (Google Play Billing v7)
        │       │   ├── effects/            # EffectsEngine, VyoraRgbMatrixEffect, VyoraMotionMatrixEffect, VyoraOverlayEffect, FilterStudioCatalog
        │       │   ├── export/             # ExportEngine (Media3 Transformer + MediaStore Gallery)
        │       │   ├── jj/                 # JJStudioEngine
        │       │   ├── media/              # MediaImportManager, MediaPlaybackEngine (ExoPlayer)
        │       │   ├── preset/             # PresetManager (.vyorapreset JSON import/export)
        │       │   ├── project/            # ProjectManager (autosave, recovery, thumbnail)
        │       │   └── timeline/           # TimelineEngine (undo/redo, multi-layer, split/trim/group)
        │       └── ui/
        │           ├── components/VyoraComponents.kt
        │           ├── editor/EditorWorkspaceScreen.kt
        │           ├── export/ExportScreen.kt
        │           ├── home/HomeScreen.kt
        │           ├── jjstudio/JJStudioScreen.kt
        │           ├── presets/PresetLabScreen.kt
        │           ├── pro/VyoraProAndSettingsScreens.kt
        │           ├── studios/StudioPanels.kt
        │           ├── theme/VyoraTheme.kt
        │           └── viewmodel/VyoraViewModel.kt
        └── test/java/com/vyora/editor/
            └── VyoraEngineUnitTest.kt
```

---

## Panduan Build

### 1. Build Otomatis via GitHub Actions (Direkomendasikan untuk Mobile / Termux)
1. Ekstrak `VYORA_Android_Project.zip` dan push seluruh isi folder ke repository GitHub Anda.
2. Buka tab **Actions** di GitHub — workflow **VYORA Android CI/CD** akan otomatis berjalan (atau klik **Run workflow**).
3. Workflow akan menjalankan:
   - Validasi Gradle & unit test (`gradle testDebugUnitTest`)
   - Build Debug APK (`gradle assembleDebug`)
   - Build Release APK (`gradle assembleRelease`)
   - Ringkasan build report & upload artifact `vyora-debug-apk` dan `vyora-release-apk`.

### 2. Build Lokal via Android Studio / CLI
- **Persyaratan:** JDK 17, Android SDK API 35, Gradle 8.9.
- Jalankan perintah berikut di root folder proyek:
```bash
gradle testDebugUnitTest
gradle assembleDebug
gradle assembleRelease
```

---

## Konfigurasi VYORA Pro (Google Play Billing)

VYORA menggunakan Google Play Billing Library `7.1.1` tanpa pembayaran palsu. Untuk mengaktifkan langganan nyata di produksi:
1. Unggah aplikasi ke Google Play Console (Internal Testing / Production).
2. Buat dua Subscription Product ID:
   - `vyora_pro_monthly`
   - `vyora_pro_yearly`
3. Ganti `signingConfig` release di `app/build.gradle.kts` dengan keystore rilis Anda.
