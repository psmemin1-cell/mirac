# Mimari

Tek `:app` modülü, elle kurulan tek `AppContainer` (Hilt yok).

```
com.mirac.namazvakti/
  App, AppContainer, MainActivity
  data/      Settings, SettingsRepository (DataStore), CityRepository (assets/cities.json), LocationRepository
  domain/    Prayer, CalculationConfig, PrayerTimesCalculator, PrayerDay, PrayerSchedule/NextPrayer, HijriDate
  schedule/  PrayerScheduler, AlarmIds, AlarmReceiver, BootReceiver, RefreshWorker
  notify/    NotificationChannels, ReminderNotifier, OngoingCountdown, CountdownIconFactory
  ui/        home/, settings/ (Settings + Reliability + About), location/ (LocationSetup + CityPicker), theme/, common/
```

## Kurallar

1. **`PrayerTimesCalculator` saf fonksiyondur**: (koordinat, yerel tarih, zaman dilimi, yöntem, ikindi hesabı,
   yüksek enlem, düzeltmeler) → `PrayerDay`. Android sınıfı kullanmaz; JVM testiyle doğrulanır.
2. **Önbellek yok**: vakitler her istendiğinde yeniden hesaplanır (mikrosaniyeler).
3. **48 saat kuralı**: saklanan tek mutlak zaman `countdownHiddenUntil`'dir ve en fazla bir sonraki İmsak'a
   (≤ ~30 saat) kadar ileridedir. Alarmlar yalnızca her (vakit, tür) için bir sonraki oluşuma kurulur.
4. **Tek giriş noktası**: `AlarmManager` yalnızca `PrayerScheduler` → `PlatformAlarmSink` içinde çağrılır.

## Zamanlayıcı sözleşmesi

`PrayerScheduler.rescheduleAll()` idempotenttir (Mutex ile sıralı):

1. `AlarmIds.allCodes` içindeki her PendingIntent iptal edilir. `requestCode = prayerOrdinal * 10 + type`
   (0 ön hatırlatma, 1 vakit, 2 geri sayım), yenileme alarmı `99`.
2. Her namaz için *bir sonraki* vakit ve ön hatırlatma anı (bugün/yarın/öbür gün, ilk gelecek olan) kurulur.
   Aynı `requestCode` iki güne birden kullanılmadığı için çakışma olmaz; zinciri her alarmın kendisi yeniden kurar.
3. Bir sonraki yerel 00:01 için yenileme alarmı.
4. Geri sayım (aşağıda) bir sonraki uyanma anını döndürür.

| Tetikleyici | Nereden |
|---|---|
| Uygulama açılışı | `MainActivity.onStart` |
| Herhangi bir alarm / "Bugün gizle" | `AlarmReceiver` |
| Yeniden başlatma, güncelleme, saat/dilim değişimi, exact alarm izni değişimi | `BootReceiver` |
| Ayar veya konum değişti | `App` içindeki `settings.drop(1).collect { rescheduleAll() }` |
| Ekran açıldı | `App` içinde çalışma anında kaydedilen `SCREEN_ON` alıcısı |
| Günlük | 00:01 exact alarm **ve** `RefreshWorker` (günlük `PeriodicWorkRequest`) |

Konum ayarlarla aynı DataStore'da tutulduğundan "konum değişti" de aynı akıştan geçer.
Tam zamanlı alarm izni yoksa `setAndAllowWhileIdle` (gevşek) kullanılır ve ana ekranda uyarı + güvenilirlik ekranında kırmızı satır görünür.

Geç teslim edilen alarm (cihaz kapalıydı, Doze erteledi) 15 dakikadan fazla gecikmişse bildirim gösterilmez; yine de zincir yeniden kurulur.

## Durum çubuğu geri sayımı

- Foreground service yok. `ongoing_countdown` kanalında (IMPORTANCE_LOW) `setOngoing/ setSilent/ setShowWhen(false)/ setLocalOnly` bildirim.
- Bildirim gövdesi `setUsesChronometer(true) + setChronometerCountDown(true) + setWhen(vakit)`: gölgedeki saniyeli geri sayımı sistem çizer.
- Kalan süre `ceil(dakika)`. **≤ 59** ise `CountdownIconFactory` rakamı 24 dp ARGB_8888 bitmap'e beyaz çizer (sistem alfa kanalından boyar),
  `LruCache(60)`'da tutar ve bir sonraki dakika sınırına (saniye = 0) tek bir exact alarm kurulur → zincir.
- 60+ dakikada ikon sabit hilal; tek alarm, zinciri başlatacak olan `vakit − 59 dk` anıdır.
- `SCREEN_ON` (manifestten alınamaz) gelince anında yenilenir; Doze'un ertelediği tik telafi edilir.
  Not: bu alıcı yalnızca süreç canlıyken çalışır.
- "Bugün gizle" → `countdownHiddenUntil = bir sonraki İmsak`; o an için bir uyanma alarmı kurulur.

## Bildirim kanalları

`reminder_<fajr|dhuhr|asr|maghrib|isha>` ve `adhan_<...>` (IMPORTANCE_HIGH), `ongoing_countdown` (LOW).
Kanallar asla silinmez; davranış değişikliği gerekirse `_v2` ekli yeni kanal açılır.

## Kararlar ve sapmalar

- **İkindi varsayılanı Hanefi (asr-ı sani, `AsrSchool.HANAFI`)** — ürün sahibinin kararı (v1.1.0).
  Diyanet'in yayımladığı "İkindi" asr-ı evvel'dir (`AsrSchool.STANDARD`, ayarlardan seçilebilir); Hanefi
  ikindi bundan ~30–45 dk sonradır. Bu yüzden resmi takvim karşılaştırması (`OfficialCalendarTest`) ikindiyi
  asr-ı evvel ile kıyaslar.
- **Sabah namazı bloğu**: ana ekranda İmsak (vakit başlar) ve Güneş (vakit çıkar) tek kart içinde, başlıkta
  "Sabah namazı 06:32 – 08:03" aralığıyla ayrı satırlar olarak gösterilir. Güneş için ayrı, varsayılan olarak
  kapalı ön hatırlatma / doğuş bildirimi vardır (`reminder_sunrise`, `adhan_sunrise` kanalları).
- **Hakkında** ekranı (Ayarlar → Hakkında): sürüm (kurulu paketten okunur), özellikler, geçerli hesaplama,
  gizlilik, kaynaklar/lisanslar, cihaz bilgisi.
- **Manuel şehirde gösterim o şehrin saat diliminde**, otomatik konumda cihaz diliminde.
- **Hicri tarih** `java.time.chrono.HijrahDate` (Ümmü'l-Kurâ); Diyanet takvimi ay başlarında bir gün farklı olabilir.
- **WorkManager** `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE` izinlerini ve `SystemForegroundService`'i
  manifest birleştirmede ekler; `tools:node="remove"` ile çıkarıldı (ağ kısıtı ve foreground worker kullanılmıyor, API 26+ JobScheduler yolu wakelock istemez).
- **Robolectric deposu**: Maven Central büyük Robolectric jar'larında IP başına 429 veriyor; `org.robolectric` grubu Google'ın Central aynasından çekilir.
