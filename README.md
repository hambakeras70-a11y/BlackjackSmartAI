# Blackjack Smart AI

Aplikasi Android Kotlin + Jetpack Compose untuk memasukkan kartu Blackjack secara manual dan melihat rekomendasi strategi dasar.

## Membuka proyek
1. Ekstrak ZIP.
2. Buka folder `BlackjackSmartAI` di Android Studio.
3. Gunakan JDK 17 dan Android SDK 35.
4. Sinkronkan Gradle, lalu jalankan konfigurasi `app` pada perangkat/emulator.

## Input
- Kartu pemain: pisahkan kartu dengan koma, misalnya `A, 7` atau `10, 6`.
- Kartu dealer: masukkan satu kartu terbuka, misalnya `9` atau `A`.
- Nilai 10, J, Q, K dianggap bernilai 10; A dihitung 11 atau 1 sesuai kebutuhan.

## Catatan strategi
Versi awal memakai pendekatan basic strategy umum untuk permainan multi-deck. Aturan spesifik meja (dealer hit/stand soft 17, double after split, surrender, jumlah deck) dapat mengubah keputusan. Rekomendasi tidak menjamin kemenangan dan bukan sistem prediksi kartu.

## Smart Bet Advisor (risiko sedang)
- Unit dasar yang disarankan: sekitar 1% dari modal.
- Batas taruhan per ronde: 2% dari modal.
- Batas rugi sesi: 5% dari modal; ketika tercapai, rekomendasi berhenti.
- Advisor tidak menaikkan taruhan karena streak menang/kalah. Kartu yang dimasukkan untuk satu ronde tidak cukup untuk membuktikan keunggulan matematis. Untuk penilaian edge yang lebih akurat dibutuhkan pencatatan komposisi kartu yang sudah keluar, jumlah dek, dan aturan meja.
