import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.baselineprofile)
}

// local.properties'tan gizli değerleri oku (dosya depoya girmez)
val localProperties = Properties().apply {
  val localPropsFile = rootProject.file("local.properties")
  if (localPropsFile.exists()) {
    localPropsFile.inputStream().use { load(it) }
  }
}

android {
  namespace = "com.notdefterim.app"
  compileSdk = 36

  // Yayın imzası: yükleme anahtarı ve şifreleri local.properties'te. Tanımlı değilse release
  // derlemesi imzasız çıkar (Play'e yüklenemez ama derleme bozulmaz).
  val releaseStoreFile = localProperties.getProperty("RELEASE_STORE_FILE")
  signingConfigs {
    if (releaseStoreFile != null) {
      create("release") {
        storeFile = file(releaseStoreFile)
        storePassword = localProperties.getProperty("RELEASE_STORE_PASSWORD")
        keyAlias = localProperties.getProperty("RELEASE_KEY_ALIAS")
        keyPassword = localProperties.getProperty("RELEASE_KEY_PASSWORD")
      }
    }
  }

  defaultConfig {
    applicationId = "io.github.meteaydo.notdefterim"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = "1.0.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    resourceConfigurations += listOf("en", "tr")

    val driveWrapPassword: String = localProperties.getProperty(
      "DRIVE_BACKUP_WRAP_PASSWORD"
    ) ?: System.getenv("DRIVE_BACKUP_WRAP_PASSWORD") ?: "__MISSING_SECRET__"
    buildConfigField("String", "DRIVE_BACKUP_WRAP_PASSWORD", "\"$driveWrapPassword\"")
  }

  buildTypes {
    release {
      signingConfig = signingConfigs.findByName("release")
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro"
      )
    }
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  kotlinOptions {
    jvmTarget = "17"
  }

  testOptions {
    unitTests {
      // Robolectric'in gerçek kaynakları (string, tema, drawable) yükleyebilmesi için
      isIncludeAndroidResources = true
      all {
        it.maxHeapSize = "1g"
      }
    }
  }

  packaging {
    resources {
      // Google API istemcileri çakışan meta-data dosyaları içerebilir
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
      excludes += "META-INF/DEPENDENCIES"
      excludes += "META-INF/INDEX.LIST"
    }
  }
}

// Drive yedeğindeki anahtarı saran şifre tanımlanmadan yayın derlemesi yapılmasın.
// Bu şifre bir kez belirlenip hiç değiştirilmemeli; değişirse eski Drive yedekleri açılamaz.
val hasDriveWrapPassword = !(localProperties.getProperty("DRIVE_BACKUP_WRAP_PASSWORD")
  ?: System.getenv("DRIVE_BACKUP_WRAP_PASSWORD")).isNullOrBlank()
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
  doFirst {
    if (!hasDriveWrapPassword) {
      throw GradleException(
        "DRIVE_BACKUP_WRAP_PASSWORD is not set: add a permanent password to local.properties."
      )
    }
  }
}

dependencies {
  // Compose BOM — tek versiyon yönetimi
  val composeBom = platform(libs.compose.bom)
  implementation(composeBom)
  implementation(libs.compose.material3)
  implementation(libs.compose.ui)
  implementation(libs.compose.ui.tooling.preview)
  implementation(libs.compose.material.icons)
  debugImplementation(libs.compose.ui.tooling)

  // Activity + Navigation
  implementation(libs.activity.compose)
  implementation(libs.navigation.compose)
  implementation("androidx.appcompat:appcompat:1.6.1")

  // Room + SQLCipher (AES-256 veritabanı şifreleme)
  implementation(libs.room.runtime)
  implementation(libs.room.ktx)
  ksp(libs.room.compiler)
  implementation(libs.sqlcipher)

  // Hilt DI
  implementation(libs.hilt.android)
  ksp(libs.hilt.android.compiler)
  implementation(libs.hilt.navigation.compose)
  implementation(libs.hilt.work)
  ksp(libs.hilt.compiler)

  // Biyometrik kimlik doğrulama
  implementation(libs.biometric)

  // EncryptedSharedPreferences (passphrase saklama)
  implementation(libs.security.crypto)

  // WorkManager — periyodik yedekleme
  implementation(libs.work.runtime.ktx)

  // Lifecycle
  implementation(libs.lifecycle.runtime.compose)
  implementation(libs.lifecycle.viewmodel.compose)
  // ProcessLifecycleOwner — BroadcastReceiver içinde lifecycle-aware coroutine scope için
  implementation(libs.lifecycle.process)

  // Coroutines
  implementation(libs.coroutines.android)
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

  // Serialization (Drive yedek paketi için JSON)
  implementation(libs.kotlinx.serialization.json)

  // Google Sign-In & Drive REST API
  implementation(libs.play.services.auth)
  implementation(libs.google.api.client.android)
  implementation(libs.google.api.services.drive)
  implementation(libs.google.http.client.gson)

  // Ön derleme profilini sistemden bağımsız (kablo ile kurulumda da) yükler
  implementation(libs.profileinstaller)
  baselineProfile(project(":baselineprofile"))

  // Test
  testImplementation(libs.junit)
  androidTestImplementation(libs.junit.ext)

  // Ekran görüntüsü testleri: Robolectric + Roborazzi
  testImplementation(composeBom)
  testImplementation(libs.compose.ui.test.junit4)
  debugImplementation(libs.compose.ui.test.manifest)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
}

// Ön derleme profili (Baseline Profile): ilk açılışlarda kodun derlenmesini beklemeden akıcı çalışsın diye
// sık kullanılan kod yolları kurulumda önceden derlenir. Profil her derlemede değil, elle üretilir:
// ./gradlew :app:generateReleaseBaselineProfile (bağlı bir emülatör gerekir, bkz. AGENTS.md).
// Üretilen dosya src/release/generated/baselineProfiles altında depoya girer.
baselineProfile {
  automaticGenerationDuringBuild = false
}

// Profil üretimi için eklentinin kurduğu derlemeler (nonMinifiedRelease, benchmarkRelease) yayın imzasını
// devralır; yükleme anahtarı olmayan makinede imzasız kalıp emülatöre kurulamıyorlardı. Yalnız bunlar
// yerel test anahtarıyla imzalanır; Play'e giden release derlemesine dokunulmaz.
androidComponents {
  onVariants { variant ->
    if (variant.buildType == "nonMinifiedRelease" || variant.buildType == "benchmarkRelease") {
      (variant as? com.android.build.api.variant.ApplicationVariant)
        ?.signingConfig?.setConfig(android.signingConfigs.getByName("debug"))
    }
  }
}

// Referans görüntüler git'e eklenir; verifyRoborazziDebug bunlarla karşılaştırır.
roborazzi {
  outputDir.set(file("src/test/screenshots"))
}
