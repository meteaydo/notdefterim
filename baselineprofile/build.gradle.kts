// Ön derleme profilini (Baseline Profile) üreten test modülü. Uygulamayı bağlı bir emülatörde açıp
// sık kullanılan ekranlarda gezer; hangi kodun önceden derleneceği buradan çıkar.
plugins {
  alias(libs.plugins.android.test)
  alias(libs.plugins.kotlin.android)
  alias(libs.plugins.baselineprofile)
}

android {
  namespace = "com.notdefterim.baselineprofile"
  compileSdk = 36

  defaultConfig {
    // Kök yetkisi olmadan profil toplamak Android 13 (API 33) ve üstünde mümkün
    minSdk = 28
    targetSdk = 36
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  targetProjectPath = ":app"

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  kotlinOptions {
    jvmTarget = "17"
  }
}

baselineProfile {
  // Yönetilen sanal cihaz değil, o an bağlı emülatör/telefon kullanılır
  useConnectedDevices = true
}

dependencies {
  implementation(libs.junit.ext)
  implementation(libs.uiautomator)
  implementation(libs.benchmark.macro.junit4)
}
