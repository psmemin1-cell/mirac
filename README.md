# Miraç Vakit

Reklamsız, satın alımsız, hesapsız ve **internet izni olmayan** bir namaz vakti ve Kur'an-ı Kerim uygulaması.
Altta iki sekme var: **Namaz Vakti** ve **Kur'an-ı Kerim**; seçilen sekme bir sonraki açılışta hatırlanır.

- Vakitler cihazda hesaplanır ([adhan2](https://github.com/batoulapps/adhan-kotlin), Diyanet = `TURKEY` yöntemi).
- Uçak modunda tam çalışır; konum cihazdan çıkmaz (manifestte `INTERNET` yok).
- Sabah namazı İmsak (başlangıç) ve Güneş (bitiş) olarak ayrı gösterilir; Güneş için isteğe bağlı uyarı.
- İkindi varsayılanı Türkiye Diyanet takvimiyle aynı (asr-ı evvel); asr-ı sani (Hanefi) ayarlardan seçilebilir.
- Ana ekran: teal başlık, miladi/hicri tarih, büyük saat, VAKİT/SAAT tablosu (içinde bulunulan vakit vurgulu), saniyeli geri sayım.
- Durum çubuğunda son 59 dakikada kalan dakika rakam olarak görünür.
- Kilit ekranında ve bildirimde büyük geri sayım (süre en büyük öğe); Android 16+ cihazlarda isteğe bağlı Live Update (durum çubuğu çipi).
- Ana ekran widget'ı (4×2 tam, küçük boyutta yalnızca geri sayım); destekleyen cihazlarda kilit ekranına da eklenir.
- Tema: Sistem/Açık/Koyu ve 8 renk paleti.
- Ayarlar → Hakkında: sürüm, özellikler, gizlilik ve lisanslar.
- Kur'an-ı Kerim: 604 sayfalık Medine mushafı düzeninde okuyucu (sayfa sola çevrilir), sayfanın meal görünümü (Diyanet).
- Okuyucu görünümü (üst çubuktaki "Aa"): 7 sayfa teması (Uygulama, Beyaz, Krem, Sepya, Yeşil, Gece, Siyah),
  3 hat/yazı tipi (Amiri Quran, Scheherazade New, Noto Naskh Arabic), 18–44 arası yazı boyutu ve satır aralığı; değişiklik sayfada anında görünür.
- İşaret: sayfanın sağ üstündeki şerit (sayfa) veya ayet sonundaki numaraya dokunma (ayet); her hatim kendi renginde.
- Birden fazla hatim: ad, renk ve etiket (ör. "Ramazan"); ilerleme çubuğu, tamamlama ve yeniden başlatma.
- Okuma kaydı: okuyucu açıkken geçen etkin süre ve okunan sayfalar; tarihçede bugün / 7 gün / ay / toplam ve 14 günlük grafik.
- Türkçe birincil, İngilizce ikincil arayüz.

| | |
|---|---|
| Paket | `com.mirac.namazvakti` |
| minSdk / targetSdk | 26 / 37 (Android 17) |
| compileSdk | 37.2 (Compose 1.13 en az 37.1 istiyor) |
| Araçlar | AGP 9.5.3, Gradle 9.9.3, Kotlin 2.5.0, JDK 17+ |
| Release APK | ~2,5 MB (R8 + kaynak küçültme; Kur'an metni, meali ve yazı tipi dahil) |

## Derleme

```bash
# Android SDK: platforms;android-37.2 ve build-tools;36.0.0 kurulu olmalı
./gradlew lintDebug detekt          # statik kontroller
./gradlew testDebugUnitTest         # JUnit 5 + Robolectric birim testleri
./gradlew assembleDebug             # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease           # imza ayarlanmamışsa imzasız release APK
./gradlew :wear:assembleDebug       # Wear OS saat uygulaması: wear/build/outputs/apk/debug/wear-debug.apk
```

### Saat uygulaması (Wear OS / Galaxy Watch4 ve sonrası)

`wear/` modülü telefonla aynı `applicationId` ve imzayı kullanır (Wearable Data Layer bunu şart koşar).
Telefon her yeniden planlamada dünden başlayarak 8 günlük vakitleri `/prayer-times` veri öğesiyle
gönderir; saat hesap yapmaz, yalnızca gösterir: kutucuk (Tile; sıradaki vakit, canlı geri sayım,
günün altı vakti), saat yüzü komplikasyonu (kısa/uzun metin; son saatte geri sayıma geçer) ve
küçük bir liste ekranı. Vakit hatırlatmaları telefondan saate yansıtılır.

### Şeyh Hamdullah hattı (kişisel derleme)

Okuyucudaki dördüncü hat seçeneği "Şeyh Hamdullah" (Shaikh Hamdullah Mushaf, © Muhammet Abay)
özel lisanslıdır ve **repoya girmez**. Dosyayı `app/src/main/assets/fonts/hamdullah.ttf` olarak
koyup derleyen kişisel APK'da seçenek görünür; dosya yoksa seçenek gizlenir. Bu yazı tipi Türk mushaf
imlasını izlediği için metin gösterilirken ٱ → ا ve açık tenvinler (ٗ ٖ ٞ) → ً ٍ ٌ olarak yazılır.
Bu APK başkalarına dağıtılmamalıdır.

### Release imzası

Anahtar asla repoya girmez. Kök dizine `keystore.properties` (git-ignored) koyun:

```properties
storeFile=/mutlak/yol/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

ya da CI'da `NV_STOREFILE`, `NV_STOREPASSWORD`, `NV_KEYALIAS`, `NV_KEYPASSWORD` değişkenlerini tanımlayın.

## Gizlilik doğrulaması

```bash
aapt2 dump permissions app/build/outputs/apk/release/app-release-unsigned.apk
./gradlew app:dependencies --configuration releaseRuntimeClasspath | grep -iE 'firebase|analytics|crash|gms|ads'
```

Beklenen izinler: `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`,
`ACCESS_COARSE_LOCATION`, `VIBRATE`, `POST_PROMOTED_NOTIFICATIONS` (Android 16 Live Update, normal izin) (+ AndroidX'in uygulamaya özel
`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` imza izni). `ManifestTest` bunu her test koşusunda doğrular.
Tek `gms` bağımlılığı `play-services-wearable`'dır (yalnızca eşleşmiş saate vakit göndermek için; analiz/reklam yok).

## Belgeler

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — katmanlar, zamanlayıcı sözleşmesi, geri sayım tasarımı
- [docs/TESTING.md](docs/TESTING.md) — gerçek cihazda elle yürütülecek testler ve sonuç tablosu

## Veri ve lisanslar

- Şehir listesi `app/src/main/assets/cities.json`, `tools/build_cities.py` ile üretilir:
  il/ilçe adları [memleketim-tr-cities](https://www.npmjs.com/package/memleketim-tr-cities) (MIT),
  koordinat ve saat dilimleri [GeoNames](https://www.geonames.org/) (CC BY 4.0, `geonamescache` paketi üzerinden).
  GeoNames'te bulunmayan ~50 ilçe için yaklaşık koordinatlar betikte elle tanımlıdır; 17 ilçe il merkezine düşer (betik çıktısında listelenir).
- Vakit hesabı: adhan-kotlin (MIT).
- Kur'an verisi `app/src/main/assets/quran/` (ar.txt, tr.txt, meta.txt), `tools/build_quran.py` ile npm paketlerinden üretilir:
  metin [QuranEnc](https://quranenc.com) ve Diyanet meali (Tanzil.net `tr.diyanet`) [quran-json](https://www.npmjs.com/package/quran-json) (CC BY-SA 4.0) üzerinden;
  sayfa, cüz, hizb çeyreği (rub') sınırları ve secde ayetleri [quran-meta](https://www.npmjs.com/package/quran-meta) (MIT).
  Secde ayetleri Diyanet mushafındaki gibi Hanefî mezhebine göre 14'tür (Hac 77 dahil edilmez).
  Tanzil meal metinlerini ticari olmayan kullanım ve kaynak gösterme şartıyla dağıtır; uygulama ücretsizdir ve kaynak Hakkında ekranında yazılıdır.
- Kur'an yazı tipleri `res/font/`: [Amiri Quran](https://github.com/aliftype/amiri),
  [Scheherazade New](https://software.sil.org/scheherazade/) ve [Noto Naskh Arabic](https://github.com/notofonts/arabic) (hepsi SIL OFL 1.1).
  Son ikisi `@fontsource` npm paketlerinin Arapça alt kümesinden (woff → ttf, fontTools) alınmıştır.
