# Al-Adhkar mimarisi

Android uygulama kimliği `com.aladhkar.android`. Workspace'teki `Al-Adhkar` Run/Debug yapılandırması `aladhkar.app` modülünü açar. Android proje derlemesi için Windows'ta `gradlew.bat :app:assembleDebug :shared:testAndroidHostTest` kullanılabilir.

## Al-Kitab ve Al-Hikma referansları

- Al-Kitab'ın Material 3 alt navigasyonu ve kitap, kütüphane, ayarlar ve arama vektörleri Compose Multiplatform'a taşındı. `peacedesign` Android View, AppCompat ve Android kaynaklarına bağlı olduğu için KMP hedeflerine bağımlılık olarak eklenmedi. [Al-Kitab](https://github.com/furkancemalcaliskan/alkitab)
- Al-Kitab ve Al-Hikma'daki uygulama teması ve okuyucu teması ayrımı korundu. Okuyucu gövdesinin renkleri ayrı, üst çubuk ve dipnot pencereleri uygulama temasında. Ayarlarda iki tema listesi, gerçek bir dua önizlemesi, Arapça ve tercüme metin boyutları ve Arapça yazı tipi seçimi var. [Al-Kitab](https://github.com/furkancemalcaliskan/alkitab) · [Al-Hikma](https://github.com/furkancemalcaliskan/alhikma)
- Al-Hikma `.pb.gz` dosyasını indirip GZIP ve JVM Protobuf ile açıyor, ardından Room işlemi içinde içeriği ve sürümü güncelliyor. Al-Adhkar aynı dağıtım düzenini `kotlinx.serialization` Protobuf ve Okio ile ortak kodda uyguluyor. Hisnü’l-Müslim boyutundaki katalog için bellekte bölüm ve dua indeksleri yeterli. Kullanıcı ayarları, okuma geçmişi, notlu yer işaretleri ve koleksiyonlar atomik yazılan küçük bir dosyada duruyor. [Al-Hikma içerik deposu](https://github.com/furkancemalcaliskan/alhikma-content)

Google Sans arayüz, Uthmani Nesih Arapça okuyucu ve Lora tercüme yazı tipleri Al-Hikma ile aynı font dosyalarından derleniyor. Varsayılan font dizini workspace’teki Al-Hikma kaynağı. Başka bir checkout'ta aynı fontları `aladhkarReferenceFontsDir` ile göstermek mümkün. Okuyucu paletleri, alt navigasyon, bölüm kartları, kütüphane panelleri ve ayar alt ekranları Compose Multiplatform içinde çalışıyor.

## Platform sınırları

`shared/commonMain` katalog modellerini, paket denetimini, okuma ve güncelleme akışını, aramayı, tercihleri ve Compose ekranlarını içerir. Android ağ, GZIP, yerel dizin, bölge ayarı ve Al-Kitab intenti sağlar. iOS giriş noktası aynı ekranı SwiftUI kabuğunda açar ve GZIP için sistem zlib kitaplığını kullanır. Apple hedefleri macOS üzerinde yapılandırılır. [Android KMP Gradle eklentisi](https://developer.android.com/kotlin/multiplatform/plugin) · [Kotlin ve Xcode entegrasyonu](https://kotlinlang.org/docs/multiplatform/multiplatform-direct-integration.html)

Derleme, çevrimdışı okumak için `ar.pb.gz` Arapça ana nüshasını ve çeviri seçeneklerini gösteren envanteri gömer. AAPT'nin sıkıştırılmış dosyaları dönüştürmemesi için gömülü varlık adları `.bin` ile biter. `x:y:z` referansları Arapça ana nüshadaki bölüm ve dua sırasından üretilir. Çeviriler aynı sabit bölüm ve dua kimlikleriyle eşleşir.

Android ve iOS çevirileri varsayılan olarak `aladhkar-content` deposunun `main` dalından indirir. Android’de `aladhkarContentBaseUrl` Gradle özelliği ve iOS’ta `AlAdhkarContentBaseURL` Info.plist değeriyle farklı bir dağıtım adresi seçilebilir. İstemci indirilen çevirinin sürümünü, boyutunu, SHA-256 değerini, GZIP içeriğini ve Protobuf alanlarını doğrular. Kurulu çevirileri uygulamanın yerel dizininde saklar ve çevrimdışı açılışta buradan yükler.

Yer işareti, koleksiyon ve sayaç anahtarları dil kodu yerine Arapça ana nüshanın sabit dua kimliklerini kullanır. Sayaç yalnızca nüshada açık tekrar kanıtı bulunan kayıtlarda açılır. Sayaçlar açık bölümün belleğinde tutulur ve okuyucu kapanınca veya bölüm değişince sıfırlanır. Arama, hareke ve yazı karşılaştırmalarını arama anahtarında yapar ve yayımlanmış metni gösterir.

## Kaynak bağlantıları

Kur'an referansı, kaynak metin açık sûre ve ayet numarası veriyorsa yapılandırılır. Android'de Al-Kitab'ın `com.alkitab.android.action.SHOW_POPUP` çağrısına `chapterNo` ve `verses` gönderilir. Al-Hikma'nın mevcut manifestinde harici hadis açma sözleşmesi bulunmadığı için hadis kaynak metni korunur. Doğrulanmış hadisin sabit kimliği için şemada alan ayrılmıştır. [Al-Kitab](https://github.com/furkancemalcaliskan/alkitab) · [Al-Hikma](https://github.com/furkancemalcaliskan/alhikma)

## Kabul durumu

Workspace derleme görevi `assembleAlAdhkarDebug` ve beş Android host testi başarılı. iOS Xcode projesi `iosApp/project.yml` üzerinden üretilir. macOS, Xcode ve XcodeGen gereken Apple derlemesi Windows'ta doğrulanamadı. Emulator kabulü proje sahibine ait.
