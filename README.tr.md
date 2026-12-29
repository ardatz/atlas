# Atlas

*English: [README.md](README.md)*

Atlas, Minecraft'ın arayüzünü dünyanın kendisinden yeniden kurar. Menüler birer yerdir: her ekranın arkasında kendi ışığı
olan küçük bir blok dünyası durur ve bir şey seçtiğinde kamera oraya gider. Düğmeler duvardan çıkan taş levhalardır,
paneller blok blok birleşir, elinde tuttuğun şeyi gerçekten bir el tutar.

Minecraft 26.3 için, yalnızca istemcide çalışan bir Fabric modudur. Sunucuya hiçbir şey göndermez, oyunun kurallarını
değiştirmez.

![Ana menü](docs/screenshots/title.jpg)

## Neler var

- **Menüler**: ana menü, dünyalar, sunucular, bütün ayar sayfaları, paketler, diller, tuşlar ve dünya oluşturma; gecesi
  gündüzü olan tek bir dünyanın içinde.
- **Oyun ekranı**: ayrı ayrı duran eşya yuvaları, akan sıvı ya da tek tek kalp ve but olarak can ve açlık, yiyeceğin
  çevresinde gizli açlık, kendi metalinin renginde göğüslüklerle zırh, ufuk pusulası, boss çubuğu, etkiler, sohbet, yan
  tablo ve oyuncu listesi.
- **Ekran düzeni**: oyun ekranındaki her parçayı istediğin yere sürükle. Parçalar kenarlara ve birbirine hizalanır, başka
  pencere boyutlarında yerini korur, tek tek ya da topluca sıfırlanır. **H** tuşuyla ya da Atlas ayarlarından açılır.
- **Eller**: ana elinde bir şey varken oyunun kendi kolu yerinde kalır ve onu tutar. Kalkan iç yüzündeki tutamaktan
  tutulur. Fener, biraz yukarı kaldırılmış elin tuttuğu zincirden sarkar; yürürken, dönerken, zıplarken ve
  vururken sallanır. Boş el oyundakinin aynısıdır.
- **Sandıklar ve kitaplar**: her sandık, bakır sandık, fıçı ve shulker kutusu kendi malzemesiyle açılır. Kitaplar açılır,
  sayfaları çevrilir ve kapanır.
- **F5**: kamera bir anda geçmek yerine yeni yerine uçar ve blokların içinden geçmez. Arkadan bakış sağ
  omuzdan, sol omuzdan ya da oyundaki gibi tam arkadan olur; nişangâhı gerçekten vuracağın yeri gösterir.
- **Yükleme**: açılışta, dünyaya girerken ve çıkarken uzun işler parçalara bölünür, görüntü akmaya devam eder; dünya
  ancak düzgün akmaya başlayınca gösterilir.
- **Araçlar**: sandıkları ve kendi çantanı sıralama (**Z** ya da düğme), sandıkta arama ve boşaltma, fare kısayolları, yakınlaştırma (**C**), kayıtlı yerler
  (**N**) ve yatağını, geçidini, öldüğün yeri hatırlayan pusula (**B** hedefi kilitler).

Hepsi *Seçenekler, Atlas* altından kapatılabilir. Menüler dahil animasyonların dört düzeyi vardır: Kapalı,
Azaltılmış, Orta ve Tam. *Orijinal Minecraft* bütün arayüzü oyunun kendisine döndürür.

![Ekran düzeni](docs/screenshots/layout_editor.jpg)

## Kurulum

Fabric Loader 0.20 ya da üstü, Fabric API ve Java 25 gerekir. `atlas-<sürüm>.jar` dosyasını `mods` klasörüne koy.
Atlas, **Atlas Lite** (`atlasmenu`) ile birlikte çalışmaz: ikisinden birini kaldır.

Yeni bir sürüm yayımlanırsa Atlas indirmeden önce sorar.

## Derleme

```
JAVA_HOME=/jdk-25/yolu ./gradlew build
```

Jar `build/libs` klasöründedir.

## Lisans

GPL-3.0-only. Kendi görselleri kodla çizilir; gerisi oyundan ya da kaynak paketlerinden gelir.
