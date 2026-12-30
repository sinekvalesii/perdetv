# Perde TV

Ağır tarayıcıların takıldığı Android televizyonlar için hafif, reklamsız tarayıcı ve video uygulaması. Samsung ve LG için tarayıcıda açılan Perde TV Web sürümü de bu depodadır.

**İndir:** [sinekvalesii.github.io/selcukyus/perde](https://sinekvalesii.github.io/selcukyus/perde/)

Kaynak kodu, uygulamanın ne yaptığını herkes kendisi görebilsin diye açıktır.

## Gizlilik: Perde TV nereye bağlanır?

Perde TV'de hesap, reklam, analitik ya da kullanım takibi yoktur. Uygulamanın kendisi yalnızca şu adreslere bağlanır:

| Ne için | Adres | Giden bilgi |
|---|---|---|
| Güncelleme kontrolü (en fazla 6 saatte bir) | `sinekvalesii.github.io/selcukyus/perde/version.json` | Yalnızca standart istek (IP, `Perde/<sürüm>`) |
| Radyo listesi | `*.api.radio-browser.info` | Seçilen radyo grubu |
| Canlı TV listesi | Kullanıcının kendi girdiği M3U / Xtream adresi | Kullanıcının verdiği adres |

Bunların dışında yalnızca kullanıcının açtığı siteler açılır. Bir siteye yazılan metin, şifreler dahil, Perde TV'nin ekran klavyesinden o sayfadaki kutuya aktarılır; kaydedilmez, yapımcıya ya da başka bir yere gönderilmez. Telefon kumandasıyla yazılan metin telefondan TV'ye yerel ağ üzerinden şifrelenmeden (HTTP) gider; güvenmediğin bir Wi-Fi ağında şifreyi kumandayla gir. Sesli komutta konuşmayı TV'nin ya da telefonun kendi ses tanıma hizmeti yazıya çevirir.

- `app/assets/page.js` ve `app/assets/yt.js` sayfalara eklenir: reklam öğelerini gizler, videoyu bulur, YouTube kalitesini ayarlar. Bu betikler dışarıya istek atmaz; yalnızca uygulamayla konuşur.
- Reklam engelleme listesi [StevenBlack/hosts](https://github.com/StevenBlack/hosts) (MIT) kaynaklıdır ve cihazda çalışır.
- Telefon kumandası yalnızca yerel Wi-Fi ağında, TV'nin ürettiği rastgele bir anahtarla çalışır; internete çıkmaz.
- Ekran yansıtma (iPhone) yalnızca o ekran açıkken ve yerel Wi-Fi ağında çalışır; görüntü TV'den dışarı gönderilmez ve kaydedilmez. Ekran açıkken aynı ağdaki herkes bağlanabilir. Bağımsız bir uygulamadır, Apple ile ilgisi yoktur. Alıcı kodu [java-airplay](https://github.com/serezhka/java-airplay) (MIT) temellidir.
- Xtream şifresi TV'de saklanır, ekranda gizlenir ve yalnızca kullanıcının girdiği Xtream sunucusuna gönderilir.

## Sürüm notları

**2.4**

- Perde TV, onu uygulama listesinde göstermeyen televizyonlarda listeye eklenebiliyor: Ayarlar › Televizyon ayarları › TV listesinde göster.
- Televizyon ayarları ekranı yeniden düzenlendi.

**2.3**

- iPhone ekranını televizyona kablosuz yansıtma.
- Site kutuları logosuz, sade görünüme döndü.

**2.2**

- Fare tekerleği ve taşan satırlar için oklar.
- Televizyondaki uygulamaları ana ekrana kutu olarak ekleme.
- İmleç hızı ayarı ve normal YouTube sayfası seçeneği.
- TRT kanalları doğrudan oynatıcıda açılıyor.

**2.1**

- Ana ekranda arama çubuğu.
- Daha sade üst menü: radyo, oyunlar ve uygulamalar Diğer'de toplandı.

## Klasörler

- `kisayol/`: Perde TV'yi göstermeyen TV listelerine kutu ekleyen küçük uygulama; derlenmiş hâli `app/assets/kisayol.apk`
- `app/`: Android uygulaması (Java, Android 5.0+). Ekran yansıtma için küçük açık kaynak kütüphaneler: `app/libs/`, lisanslar `app/assets/lisanslar.txt`
- `web/`: Samsung, LG ve diğer akıllı TV'ler için Perde TV Web (tek HTML, ES5)
- `shim/`: Arayüzü bilgisayarda çizip test etmek için masaüstü taklit katmanı
- `tools/`: Derleme ve test betikleri

## Derleme

Android SDK araçları (aapt, zipalign, apksigner; D8 kendiliğinden indirilir) ve JDK gerekir.

```sh
export PERDE_KS=~/perde.jks PERDE_KS_PASS='kendi-sifren'
bash tools/build.sh      # Perde.apk üretir
bash tools/preview.sh    # Arayüz testleri ve ekran görüntüleri (out/)
```

Resmi sürümler yapımcının anahtarıyla imzalanır; kendi derlediğin APK farklı imzalı olur ve resmi sürümün üzerine kurulmaz.

## Yapımcı

selcukyus · [sinekvalesii.github.io/selcukyus](https://sinekvalesii.github.io/selcukyus/)
