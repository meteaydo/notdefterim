# NotDefterim — proje kuralları

Şifreli not ve parola uygulaması (Android). Kotlin + Jetpack Compose, Room + SQLCipher,
Hilt, WorkManager, Google Drive yedeği. Play Store paket adı `io.github.meteaydo.notdefterim`
(kod paketi `com.notdefterim.app` — bu ikisi bilerek farklı, birini ötekine eşitleme).

## Klasörler
- `app/src/main/java/com/notdefterim/app/`
  - `core/security/` anahtar, PIN, biyometrik giriş; `core/di/` Hilt modülleri
  - `data/local/` Room veritabanı, DAO'lar, `AppPreferences` / `ThemePreferences`
  - `data/repository/` not, parola, kategori, yerel ve Drive yedeği
  - `domain/` modeller, depo arayüzleri, use case'ler
  - `ui/` ekranlar (her ekran kendi ViewModel'iyle), `ui/components/` ortak parçalar
  - `service/` hatırlatıcılar, yüzen not/parola kartı
- `app/src/test/` JVM testleri (Robolectric) ve ekran görüntüsü testleri (Roborazzi);
  referans görüntüler `app/src/test/screenshots/` altında ve depoya girer.
- `docs/` GitHub Pages: tanıtım sayfası ve gizlilik politikası.
- `play-store/` mağaza metni (`listing.md`), simge, tanıtım görseli, ekran görüntüleri.

## Derleme ve test
- `gradlew` depoda çalıştırılabilir işaretli değil; komutlar `sh ./gradlew …` ile çalışır.
- Birim testleri: `sh ./gradlew testDebugUnitTest`
- Ekran görüntüsü doğrulama: `sh ./gradlew verifyRoborazziDebug`
  (arayüz bilerek değiştiyse `sh ./gradlew recordRoborazziDebug` ile yeniden kaydet ve
  yeni PNG'leri de commit'e ekle)
- Yayın derlemesi: `sh ./gradlew bundleRelease` — `local.properties` içinde imza bilgileri ve
  `DRIVE_BACKUP_WRAP_PASSWORD` yoksa ya imzasız çıkar ya da bilerek hata verir.
- `local.properties` depoya girmez (SDK yolu, imza anahtarı, Drive şifresi orada).
- Ekran görüntüsü testleri başka bir bilgisayarda yeniden kaydedilince değişmeyen ekranların
  PNG'leri de küçük çizim farklarıyla değişir; yalnız gerçekten değişen ekranın PNG'sini commit'le.

## Ön derleme profili (Baseline Profile)
- `baselineprofile/` modülü uygulamayı emülatörde gezip sık kullanılan kodu çıkarır; sonuç
  `app/src/release/generated/baselineProfiles/` altında depoya girer ve yayın derlemesine eklenir.
- Ekranlarda büyük değişiklikten sonra yeniden üret: `sh ./gradlew :app:generateReleaseBaselineProfile`
  - Bağlı bir emülatör gerekir (Android 13+). Uygulama girişte cihaz kilidini sorduğu için
    emülatörde ekran kilidi PIN'i olmalı (`adb shell locksettings set-pin 1111`); başka PIN için
    `-Pandroid.testInstrumentationRunnerArguments.devicePin=<pin>`.
  - Bitince uygulama emülatörden kaldırılır (emülatördeki deneme verileri gider).
  - Gezinti metinleri İngilizce ve Türkçe arar; arayüz metni değişirse `BaselineProfileGenerator.kt`
    içindeki desenleri de güncelle.
- Takılma ölçümünü emülatörü `-gpu host` ile başlatarak yap: varsayılan yazılım çizimi
  (SwiftShader) her şeyi takılıyor gösterir. Test (debug) sürümü de yayın sürümünden belirgin
  yavaştır; akıcılığı yayın derlemesiyle değerlendir.

## Değiştirirken dikkat
- **Metinler iki dilde.** Arayüz metni koda yazılmaz; `res/values/strings.xml` (İngilizce,
  varsayılan) ve `res/values-tr/strings.xml` (Türkçe) dosyalarına aynı adla eklenir.
  İki dosyadaki satır sayısı eşit kalmalı.
- **Veritabanı:** şema değişince `NoteDatabase` sürümünü artır ve bir `MIGRATION_x_y`
  ekleyip `addMigrations` listesine koy. Yıkıcı geçiş yalnız debug'da açık; release'de
  eksik migration uygulamayı çökertir (bilerek: veri sessizce silinmesin).
- **Şifreleme anahtarı:** `DatabaseKeyMigration` 1.0.0'daki sıfır anahtarlı veritabanlarını
  taşır; kaldırma. Anahtar dizileri Room'a kopyalanarak verilir (`passphrase.copyOf()`),
  aslı silinir — bu sırayı bozma.
- **Yedek biçimleri geriye uyumlu kalmalı.** Yerel yedek (`LocalBackupManager`, sürüm
  numaralı başlık) eski sürümleri okumaya devam etmeli; biçim değişirse sürümü artır, eski
  okuma yolunu sil**me**. `DRIVE_BACKUP_WRAP_PASSWORD` bir kez belirlendi, hiç
  değiştirilmez; değişirse eski Drive yedekleri açılmaz.
- **Yeni ayar** eklenirse `AppPreferences.backupSettings()` ve `restoreSettings()` içine da ekle
  ve `SettingsBackupTest`'i güncelle (yerel yedek ayarları da taşır).
- Ham PIN hiçbir yerde saklanmaz, yalnız PBKDF2 özeti tutulur.
- Örnek verilerde gerçek görünümlü kimlik bilgisi kullanılmaz (Play Store / KVKK).
- Sürüm numarası `app/build.gradle.kts` içindeki `versionCode` / `versionName`; Play'e her
  yüklemede `versionCode` artmalı.
- Roborazzi 1.60'ta sabit: 1.61+ Kotlin 2.3 ister, proje Kotlin 2.1'de.

## Bilinçli kararlar (sormadan değiştirme)
Kodda "kullanıcı kararı" yorumu olan yerler bilinçlidir. Şu an bilinenler:
- Drive yedeği ayrı bir şifreyle değil, Google hesabıyla korunur.
- Notlarım'da iki yöne kaydırma da Parolalarım'ı açar.
- Parola satırında kaydırma hareketi yok; kaydırma yalnız sayfa geçişi için.
- Parola değiştirme hatırlatması tamamen kaldırıldı; geri getirme.
- Notlarda varsayılan sıralama "Son kullanılan".
- Not ekranında Kaydet düğmesi yok: yazmayı bırakınca 1 sn sonra kendiliğinden kaydedilir.
  Etiket satırının sağında disket simgesi ve "Kaydediliyor… / Kaydedildi" yazısı hep durur
  (kaydederken gri); her kayıttan sonra disketin üzerinde yeşil bir tik belirip kaybolur.
  Bulut simgesi bilerek kullanılmadı, buluta kaydediyormuş gibi yanıltıyor.

## Commit
- Mesajlar Türkçe, tek satır, kullanıcının göreceği sonucu anlatır
  (ör. "Arama kutusu biraz daha alçak (56 dp yerine 50 dp)").
