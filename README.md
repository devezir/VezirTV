# Vezir TV

![Vezir TV Banner](vezirtv_banner.png)

**Vezir TV**, Android TV, tablet ve telefonlar için geliştirilmiş, sıfır harici bağımlılıklı (saf Android SDK), ultra hafif (**~256 KB AAB**) ve **10 dilli** açık kaynaklı bir M3U / JSON medya oynatıcıdır.

* **Paket Adı:** `com.vezir.tv`
* **Sürüm:** `v1.0.0` (`versionCode: 1`)
* **Hedef SDK:** `Android 15 (targetSdk 35)` / `minSdk 21`
* **Gizlilik Politikası:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md)
* **Dil Desteği (10 Dil):** İngilizce, Türkçe, İspanyolca, Çince (Basitleştirilmiş), Hintçe, Arapça (RTL), Portekizce (BR), Fransızca, Rusça, Almanca

> **Önemli Not:** Vezir TV herhangi bir TV kanalı, yayın akışı veya medya içeriği barındırmaz. Kullanıcılar yalnızca kendi yasal M3U / JSON çalma listelerini ekleyerek oynatabilir.

---

## Özellikler

* **Ultra Hafif Yerel Mimari:** Hiçbir üçüncü taraf kütüphane, reklam SDK'sı veya izleyici içermez.
* **Android TV & Mobil Hibrit Arayüz:** Tam D-Pad / kumanda desteği ve dokunmatik ekran kaydırma jestleri.
* **Tam Çoklu Dil (i18n):** 10 dilde 321 anahtar; Google Play `.aab` dil bölme (language splits) ile her cihaza yalnızca kendi dili iner.
* **Yayın Kalitesi Seçimi:** Otomatik, 1080p, 720p, 480p, 360p ve **Sadece Ses (Radyo)** modu.
* **24 Saatlik EPG (Yayın Akışı) Desteği:** OSD mini yayın akışı ve sağ çekmecede program rehberi.
* **Gelişmiş Kanal Yönetimi:** Arama, kategori filtreleme, favoriler, canlı sıralama/taşıma, A-Z / kategori sıralama ve aktif/pasif gizleme.
* **Veri ve Kota Koruması:** Canlı hız göstergesi, günlük/aylık veri sayacı, kotalı ağ uyarısı ve limit belirleme.
* **Kişiselleştirme:** 8 kademeli arayüz ölçeği (%60–%200 + Otomatik), OSD süresi, uyku zamanlayıcısı, arka planda ses, PiP ve en/boy oranı (Tam Ekran / 16:9).
* **Yedekleme & Geri Yükleme:** Dosyadan veya URL'den M3U / JSON içe aktarma ve ayarları dışa aktarma.

---

## Örnek Çalma Listesi Şablonları

Kendi çalma listenizi hazırlarken formatı görmek için [`examples/`](examples/) klasörüne bakabilirsiniz:
* [`examples/ornek_liste.json`](examples/ornek_liste.json)
* [`examples/ornek_liste.m3u8`](examples/ornek_liste.m3u8)

---

## Derleme (Gradle / Android Studio Gerektirmez)

Proje doğrudan Android SDK (`aapt2`, `android-35.jar`), `javac`, `D8`, `bundletool` ve `jarsigner` ile derlenir:

```bash
python build.py
```

Bu komut:
* **`VezirTV.aab`** — Google Play Store'a yüklenecek imzalı Android App Bundle üretir.
* **`VezirTV.apk`** — Hızlı yerel test APK'sı üretir.
