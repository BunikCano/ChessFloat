# ChessFloat v0.1

Ücretsiz çevrimdışı Android pozisyon analiz prototipi.

- FEN pozisyonunu tahtada gösterir.
- Stockfish 17.1'i GitHub Actions üzerinde ARM64 ve 32-bit ARM Android için derler.
- UCI ile derinlik 12 analiz yapar ve en iyi hamleyi okla gösterir.
- Tek iş parçacığı ve 64 MB hash kullanır.

## APK oluşturma
1. Bu ZIP'i aç ve içeriğini GitHub'da yeni bir depoya yükle.
2. Depo ana dalının `main` olduğundan emin ol.
3. `Actions` sekmesinden **Build ChessFloat APK** iş akışını çalıştır.
4. Başarılı çalışmanın altındaki `ChessFloat-debug-apk` artifact'ini indir.
5. İnen ZIP içindeki `app-debug.apk` dosyasını Android cihazına kur.

İlk derleme ve APK indirme için internet gerekir. Motor kurulduktan sonra analiz çevrimdışıdır.

## Gereksinimler
- Android 11 veya üstü
- ARM64-v8a veya armeabi-v7a uyumlu işlemci

## Sınırlar
Bu ilk prototip FEN girerek bağımsız pozisyon analizi içindir. Henüz taş sürükleme, PGN/hamle listesi, yüzen baloncuk ve oyun sonrası analiz ekranı yoktur. Gerçek cihazda test edilmeden kararlı olduğu iddia edilmez.

Stockfish GPL-3.0 lisanslıdır. Kaynak: https://github.com/official-stockfish/Stockfish
