# Test

## Otomatik (CI'da her push'ta)

`./gradlew testDebugUnitTest` — JUnit 5 (saf JVM) + Robolectric (JUnit 4, vintage motor üzerinden).

| Test | Kapsadığı kabul kriteri |
|---|---|
| `PrayerTimesCalculatorTest` | 3 şehir × 4 tarih regresyon kilidi; 365 gün sıralama; Berlin DST (29 Mart / 25 Ekim) kaymıyor; ±dk düzeltme; Hanefi/standart; tüm yöntemler |
| `OfficialCalendarTest` | Diyanet resmi takvimine ±3 dk — **`diyanet_reference.csv` elle doldurulunca çalışır**, her sapmayı yazdırır |
| `PrayerScheduleTest` | Yatsı sonrası ertesi İmsak; gece yarısı geçişi; dakika yuvarlama; ön hatırlatma ufku; hicri tarih |
| `PrayerSchedulerTest` | Deterministik requestCode; idempotentlik; 48 sa ufku; ön hatırlatma 0 → kurulmaz; bağımsız aç/kapa; düzeltme alarma yansır; 59 dk → rakam + dakika sınırına zincir; 61 dk → rakam yok; geri sayım kapalı → bildirim ve tik yok; "Bugün gizle" |
| `CountdownIconFactoryTest` | 24 dp ARGB_8888; tek hane > çift hane boyutu, ikisi de kutuya sığıyor; opak beyaz; önbellek |
| `CityRepositoryTest` | 81 il; Türkçe karakter/büyük-küçük harf duyarsız arama; en yakın yer |
| `SettingsRepositoryTest` | Varsayılanlar ve kalıcılık |
| `ManifestTest` | İzin seti tam olarak izin verilen beş izin (INTERNET yok) |
| `MainActivitySmokeTest` | Gerçek `App` + `MainActivity` ilk açılışta ve konum seçiliyken çökmeden açılıyor |

### Resmi takvim karşılaştırması (elle veri girişi gerekli)

Derleme ortamının interneti yok ve değerler tahmin edilmemeli. `namazvakitleri.diyanet.gov.tr` üzerinden
aşağıdaki 12 satırı `app/src/test/resources/diyanet_reference.csv` dosyasına girin ve testi çalıştırın.
Aşağıdaki çıktı Diyanet yöntemi ve **asr-ı evvel** ikindiyle (resmi takvimin İkindi sütunu) üretildi.
Uygulamanın varsayılanı da asr-ı evveldir; ekrandaki değerler bu tabloyla aynıdır.

| Şehir | Tarih | İmsak | Güneş | Öğle | İkindi | Akşam | Yatsı | Diyanet (doldurun) | Sapma |
|---|---|---|---|---|---|---|---|---|---|
| İstanbul | 2026-01-15 | 06:50 | 08:20 | 13:18 | 15:46 | 18:07 | 19:32 | | |
| İstanbul | 2026-03-29 | 05:19 | 06:46 | 13:14 | 16:46 | 19:33 | 20:54 | | |
| İstanbul | 2026-06-21 | 03:24 | 05:25 | 13:11 | 17:11 | 20:47 | 22:38 | | |
| İstanbul | 2026-10-25 | 05:54 | 07:20 | 12:53 | 15:47 | 18:16 | 19:36 | | |
| Erzurum | 2026-01-15 | 05:59 | 07:28 | 12:29 | 14:59 | 17:21 | 18:44 | | |
| Erzurum | 2026-03-29 | 04:32 | 05:57 | 12:25 | 15:57 | 18:43 | 20:03 | | |
| Erzurum | 2026-06-21 | 02:43 | 04:39 | 12:22 | 16:19 | 19:54 | 21:41 | | |
| Erzurum | 2026-10-25 | 05:05 | 06:29 | 12:04 | 15:00 | 17:29 | 18:47 | | |
| Berlin | 2026-01-15 | 06:06 | 08:03 | 12:21 | 14:08 | 16:29 | 18:19 | | |
| Berlin | 2026-03-29 | 05:12 | 06:41 | 13:16 | 16:45 | 19:42 | 21:11 | | |
| Berlin | 2026-06-21 | 03:42 | 04:36 | 13:13 | 17:37 | 21:40 | 22:35 | | |
| Berlin | 2026-10-25 | 04:55 | 06:43 | 11:55 | 14:22 | 16:57 | 18:38 | | |

Berlin yazın (enlem 52,5°) yüksek enlem kuralı devreye girer ("otomatik" → gecenin yedide biri). Diyanet'in
Avrupa takvimleri farklı bir yaklaşım kullanıyorsa İmsak/Yatsı'da büyük sapma beklenir; bu durumda kural
seçeneği veya düzeltme ile eşleştirilir ve sapma burada raporlanır.

## Gerçek cihazda elle (emülatörde güvenilir değil)

Hazırlık: `adb install app/build/outputs/apk/debug/app-debug.apk`. Mümkünse bir Pixel ve bir Xiaomi/Samsung.

### Kurulum ve konum
1. İlk açılış: "Konumumu kullan" ve "Şehir seç" eşit ağırlıkta görünüyor mu?
2. "Şehir seç" → "kadıköy" yaz → seç. Hiç izin diyaloğu çıkmamalı. Uygulamayı baştan sona kullan.
3. Uygulama verisini sil. "Konumumu kullan" → izni **reddet** → doğrudan şehir seçiciye düşmeli. Konum ekranından tekrar "Konumumu kullan" → izin **tekrar sorulmamalı**.
4. Uçak modunu aç, uygulamayı kapatıp aç: her şey çalışmalı.

### Ana ekran
5. Kalan süre: 1 saatin altında "47 dakika", üstünde "3 sa 12 dk". Dakika sınırında (saniye 00) değişiyor mu?
6. Gece 23:58'de uygulamayı açık bırak; 00:00'da tarih/hicri tarih ve liste yeni güne geçmeli.
7. Sabah namazı kartı: başlıkta "Sabah namazı İmsak – Güneş" aralığı, altında İmsak "Vakit başlar" ve Güneş "Vakit çıkar" satırları var mı? İmsak ile Güneş arasında üstte "Güneş doğuşuna (sabah namazı bitişi)" yazmalı.
8. Ayarlar > Hakkında: sürüm 1.4.0 (5), özellik listesi ve geçerli hesaplama (asr-ı evvel) görünüyor mu?
9. Zil ikonuna dokun → Ayarlar > Hatırlatıcılar'da o namazın iki anahtarı da kapanmalı.

### Bildirimler
8. Sistem saatini otomatikten çıkar; bir vakte 16 dk kalacak şekilde ayarla. 1 dk sonra ön hatırlatma, vakitte vakit bildirimi gelmeli.
9. Bir namazın ön hatırlatmasını 30 dk yap, vakit bildirimini kapat → yalnızca ön hatırlatma gelmeli. Ön hatırlatmayı 0 yap → hiç gelmemeli.
10. Ayarlar > Bildirim sesi → sistem kanal sayfası açılmalı; vakit bazında ses değiştir ve doğrula.
11. Ayarı değiştir (ör. Öğle +5 dk), uygulamayı **kapatmadan** arka plana al: alarm yeni saatte gelmeli.
12. Bildirim iznini reddet: uygulama çökmemeli; Güvenilirlik kontrolünde satır kırmızı olmalı.

### Yeniden başlatma, güncelleme, saat
13. Bir vakte 10 dk kala telefonu yeniden başlat, **uygulamayı açma** → bildirim gelmeli.
14. `adb install -r` ile aynı APK'yı yeniden yükle → alarmlar kaybolmamalı (`adb shell dumpsys alarm | grep namazvakti`).
15. Saat dilimini Berlin'e çevir → ana ekran ve alarmlar (otomatik konumda) yeni dilime göre güncellenmeli.

### Durum çubuğu
16. Vakte 61 dk kala: bildirim var, ikon hilal, rakam yok. 59 dk kala: "59" görünmeli, her dakika azalmalı.
17. Ekranı 5 dk kapat, aç: rakam anında doğru değere gelmeli.
18. Açık ve koyu temada (ve açık/koyu duvar kâğıdında) rakam okunabilir mi? 9 ve 10 değerleri aynı kutuda düzgün mü?
19. "Bugün gizle" → bildirim kaybolmalı, ertesi İmsak'ta geri gelmeli.
20. Ayarlardan geri sayımı kapat: bildirim hemen kaybolmalı; `adb shell dumpsys alarm | grep -c namazvakti` sayısı düşmeli (tik alarmı yok).

### Pil (kabul kriteri: günlük ek tüketim < %1)
21. Şarjı tam doldur, `adb shell dumpsys batterystats --reset`.
22. 24 saat normal kullanım, geri sayım **açık**. Sonra
    `adb shell dumpsys batterystats --charged com.mirac.namazvakti > bs_on.txt`.
23. Aynısını geri sayım **kapalı** tekrarla (`bs_off.txt`). Uygulamanın "Estimated power use" (mAh) farkını kapasiteye böl.
24. Beklenti: geri sayım günde en fazla 5 × 59 ≈ 295 kısa uyanma üretir (her biri ~10 ms CPU); sonucu buraya yazın.

| Cihaz | Android | Geri sayım açık mAh | Kapalı mAh | Fark % | Not |
|---|---|---|---|---|---|
| | | | | | |

### Agresif pil yönetimi (Xiaomi / Huawei / Samsung)
25. Güvenilirlik kontrolündeki her kırmızı satırın "Düzelt" butonu doğru sistem sayfasını açıyor mu?
26. Pil optimizasyonu açıkken bir gece bekle; sabah bildirimleri geldi mi? Muaf tutunca tekrar et.

### 1.3.0 elle kontrol

1. Ana ekrana uzun bas > Widget'lar > Miraç Vakit: 4×2 widget sıradaki vakti vurgulu, geri sayım saniyeli işliyor mu?
   Widget'ı 2×1'e küçült: yalnızca geri sayım kalıyor mu? Vakit girince vurgu ve hedef kendiliğinden değişiyor mu?
2. Kilit ekranı: geri sayım bildirimi görünüyor mu? Android 16+: durum çubuğunda geri sayım çipi var mı?
3. Ayarlar > Tema: Sistem/Açık/Koyu ve 8 palet; seçim uygulamaya, widget'a ve bildirime hemen yansıyor mu?

### 1.4.0 elle kontrol (Kur'an-ı Kerim)

1. Alttaki "Namaz Vakti" / "Kur'an-ı Kerim" sekmeleri seçilen ekranı açıyor mu? Uygulamayı kapatıp açınca son sekme geliyor mu?
   Namaz Vakti sekmesinde geri sayım kutusu alt çubuğun altında kalmadan görünüyor mu?
2. Yeni hatim: ad, etiket ve renk seç. Kartta renk şeridi, etiket ve %0 ilerleme var mı? İkinci bir hatim ekle.
3. Oku > sayfayı sağa sürükle: bir sonraki sayfa (sola doğru) geliyor mu? Sure listesinden ve sayfa numarasıyla atlama çalışıyor mu?
4. Sağ üstteki şeride dokun: "… işareti konuldu" ve şerit hatmin renginde mi? Uzun bas: hatim listesi açılıyor mu?
5. Ayet sonundaki numaraya dokun: ayetin meali ve hatim listesi geliyor mu? Seçince ayet sonunda renkli şerit çıkıyor mu?
6. "Meal" düğmesi: sayfa ayet ayet Arapça + Türkçe görünüyor mu? Meal görünümü seçilen sayfa temasının renklerini kullanıyor mu?
7. Okuyucuda 1–2 dk kal, birkaç sayfa çevir, geri çık: Tarihçede süre ve sayfa sayısı doğru mu? Altta canlı sayaç işliyor mu?
8. Okurken ekran kendiliğinden kapanmıyor mu? Ana ekrana çıkıp 1 dk içinde dönünce kayıt tek oturum olarak birleşiyor mu?
9. Hatim menüsü: Düzenle / Tamamlandı / Yeniden başlat / Sil. Silinen hatmin kayıtları tarihçede "Serbest okuma" olarak kalıyor mu?
10. Koyu tema ve farklı paletlerde okuyucu okunaklı mı? Uçak modunda her şey çalışıyor mu?

### 1.6.0 elle kontrol (geri sayım bildirimi)

1. Kilit ekranında bildirimde en büyük öğe kalan süre mi (saniyeler akıyor mu), yanında vakit adı ve "saat · şehir" var mı? Büyük ilerleme çubuğu artık yok mu?
2. Bildirimi genişletince: 48 sp süre, sağda hedef saat ve şehir, ince ilerleme çizgisi, altı vakit (sıradaki vurgulu) görünüyor mu? Başlık satırında ikinci, küçük bir sayaç çıkmıyor mu?
3. Açık/koyu sistem temasında ve farklı paletlerde renkler okunaklı mı?
4. Android 16+: Ayarlar → Geri sayım → "Bildirim görünümü: Canlı güncelleme" seçilince durum çubuğunda sayaç çipi çıkıyor mu, "Büyük sayaç"a dönünce özel görünüm geri geliyor mu? Android 15 ve altında bu seçenek gizli mi?
5. "Bugün gizle" hâlâ çalışıyor mu?

### 1.5.0 elle kontrol (okuyucu görünümü)

1. Okuyucuda üst çubuktaki "Aa" düğmesi "Görünüm" panelini açıyor mu?
2. 7 sayfa temasının her biri: arka plan, yazı, ayet numaraları, sure başlığı ve sayfa şeridi okunaklı mı? "Uygulama" teması uygulamanın açık/koyu ayarını izliyor mu?
3. Üç hat (Amiri Quran, Scheherazade New, Noto Naskh Arabic): harekeler, uzatma ve ayet sonu işaretleri (۝ ve Arapça rakamlar) doğru çiziliyor mu?
4. A− / A+: 18–44 arasında 2'şer değişiyor, sınırlarda düğme pasifleşiyor mu? Satır aralığı Sık/Normal/Geniş uygulanıyor mu?
5. Seçimler panel açıkken sayfaya anında yansıyor ve uygulama kapatılıp açılınca korunuyor mu?

### 1.6.1 elle kontrol (geri sayım yalnızca son saatte)
- Sıradaki vakte 1 saatten fazla varken bildirim büyük harflerle vaktin saatini gösterir ("Öğle vakti · 12:38"), sayaç yoktur.
- Kalan süre 59 dakikaya düşünce sayaç başlar; durum çubuğu simgesindeki dakika ile aynı anda.
- Vakit girince sayaç eksiye geçmez: bildirim sıradaki vakte geçer. Uyandırma gecikirse bildirim vakitten ~1,5 dk sonra kendiliğinden kalkar, ileri doğru saymaz.

### 1.7.0 elle kontrol (Şeyh Hamdullah hattı ve Galaxy Watch)
1. Okuyucu → Aa → Hat: "Şeyh Hamdullah" seçeneği görünüyor mu (yalnızca yazı tipiyle derlenen APK'da)? Seçince metin bu hatla, ayet sonları süslü dairede Arapça rakamla çiziliyor mu; boş kutu (tofu) çıkıyor mu?
2. Telefon ve saatte aynı imzalı APK'lar kurulu iken saatte uygulama açılınca şehir ve günün vakitleri geliyor mu (sıradaki vurgulu)?
3. Saatte kutucuk ekle → "Sıradaki vakit": vakit adı, büyük saat, "1 sa 20 dk" canlı geri sayım ve altı vakit görünüyor mu; vakit girince vurgu sıradakine geçiyor mu?
4. Saat yüzünü düzenle → komplikasyon → Namaz Vakti "Sıradaki vakit": 1 saatten fazla varken "12:38 / Öğle", son saatte geri sayım gösteriyor mu?
5. Vakit hatırlatması (telefon bildirimi) saate de düşüyor mu? Geri sayım bildirimi saate yansımamalı.
6. Telefonda şehir değiştirilince saatteki kutucuk ve komplikasyon birkaç saniye içinde güncelleniyor mu?

### 1.8.0 elle kontrol (sayfa düzeni, hizb ve secde)
1. Okuyucu → Aa → "Sayfa düzeni" açıkken (varsayılan) her mushaf sayfası kaydırmadan ekranı dolduruyor mu? Uzun sayfalarda yazı küçülüp kısa sayfalarda (1–2) büyüyor mu?
2. Sayfanın boş yerine dokununca üst/alt çubuklar ve sistem çubukları gizlenip tam ekran oluyor mu; tekrar dokununca geri geliyor mu? Ayet numarasına dokunmak hâlâ ayet panelini açıyor mu?
3. Sayfa başında "1. cüz · 1. hizb ¼" etiketi doğru mu? Çeyrek başlayan sayfada etiket renkli ve ۞ işaretli mi, ayetin başında ۞ var mı (ör. sayfa 5, Bakara 26)?
4. 14 secde ayetinde (ör. A'râf 206, sayfa 176) ayet numarasından sonra ۩, sayfa başında "۩ Secde" çipi, ayet panelinde secde notu çıkıyor mu? Hac 77 secde olarak işaretlenmemeli.
5. "Sayfa düzeni" kapalıyken eski kaydırmalı görünüm ve A−/A+ boyutu çalışıyor mu? Meal görünümünde ayet kartlarında hizb/secde etiketleri var mı?
