# Al-Adhkar mimarisi

- [shared](../shared) Kotlin Multiplatform modülü katalog ve Protobuf veri modellerini, paket doğrulama ve indirme akışını, bölüm ve dua indekslerini, okuma kurallarını ve kullanıcı tercihlerini içerir. JVM çıktısı Android tarafından kullanılır. Xcode, Apple hedefi için statik AlAdhkar framework’ünü derler.
- [androidApp](../androidApp) Android uygulaması, Jetpack Compose ve Material 3 Expressive ile ana sayfayı, kütüphaneyi, okuyucuyu ve ayarları sunar. Android uygulama kimliği `com.aladhkar.android` ve indirilen içeriğin yerel dizini korunur.
- [iosApp](../iosApp) aynı Kotlin çekirdeğini doğrudan SwiftUI ekranlarına bağlar. Sistem navigasyonu ve iOS 26 Liquid Glass bileşenleri kullanılır. Eski iOS sürümlerindeki kontroller sistem materyalleriyle gösterilir. iOS uygulama kimliği `com.aladhkar.ios` ve yerel veri dizini korunur.

Gömülü Arapça ana nüsha ve envanter [ortak katalog dizininde](../shared/catalog/files/catalog), yazı tipleri [assets/font](../assets/font) altında bulunur. Her iki uygulama bu dosyaları kendi paketine alır. `x:y:z` referansları Arapça ana nüshadaki sıra ve sabit kimliklerden türetilir. Çeviri paketleri aynı kimlikleri kullanır.

İki uygulama çeviri envanterini ve paketlerini varsayılan olarak `aladhkar-content` deposunun `main` dalından indirir. Android’de `aladhkarContentBaseUrl` Gradle özelliği, iOS’ta `AlAdhkarContentBaseURL` Info.plist anahtarı dağıtım adresini değiştirebilir. Ortak çekirdek paket sürümünü, boyutu, SHA-256 değerini, GZIP ve Protobuf içeriğini denetler. Seçilen çeviri çevrimdışı açılamazsa uygulama gömülü Arapça içeriği kullanır.

Okuma geçmişi, yer işaretleri, notlar ve koleksiyonlar atomik olarak kaydedilir. Sayaçlar bölüm oturumunun belleğinde tutulur. Arama karşılaştırma için metni normalleştirir ve sonuçta kaynak metni gösterir. Yapılandırılmış Kur’an referansları Android’de Al-Kitab’a, iOS’ta Quran.com’a gider.

## Derleme sınırları

Android için `./gradlew :androidApp:assembleDebug :shared:jvmTest` çalıştırılır. iOS için `iosApp/project.yml` üzerinden Xcode projesi üretilir. Xcode derleme adımı `-PaladhkarPlatform=ios` ile Android modülünü dışarıda bırakır ve Android SDK gerektirmez. Yerel derleme komutları [katkı rehberinde](../CONTRIBUTING.md) yer alır.
