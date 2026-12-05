# ODRE WATCH

Aplikasi Android Kotlin + Jetpack Compose sebagai aplikasi pendamping & alternatif untuk smartwatch **ITEL ISW-12** (`0C:D2:99:76:8D:EF`).

## Spesifikasi BLE GATT Terverifikasi
| Layanan | Service UUID | Characteristic TX / RX |
|---|---|---|
| Main Control & Notification | `f0020001-0451-4000-b000-000000000000` | RX `f0020002` (0x2902), TX `f0020003` (`WRITE_TYPE_NO_RESPONSE`) |
| System Sync | `f0030001-0451-4000-b000-000000000000` | RX/TX `f0030002`, TX `f0030003` |
| Health & Telemetry | `f0080001-0451-4000-b000-000000000000` | RX `f0080002` (0x2902), TX `f0080003` |
| Jieli OTA / Watch Face | `0000ae00-0000-1000-8000-00805f9b34fb` | TX `0000ae01` (`WRITE_TYPE_NO_RESPONSE`), RX `0000ae02` (0x2902) |
| Jieli System Control | `0000ae3a-0000-1000-8000-00805f9b34fb` | TX `0000ae3b`, RX `0000ae3c` |

## Fitur Utama
1. **BleManager & Foreground Service (`WatchBleService`)**: Auto-scan `"ITEL ISW-12"`, auto-reconnect, request MTU 512 bytes, dan `GattOperationQueue` untuk mengaktifkan CCCD `0x2902` secara berurutan pada `f0020002`, `f0080002`, dan `0xAE02`.
2. **Dashboard**: Status koneksi real-time, baterai jam, Sync Time otomatis, Find Watch, dan ringkasan kesehatan (Steps, Heart Rate, Sleep, Calories).
3. **Watch Face Store**: 10 preset bergaya Galaxy Watch & modern yang dirender vektor via Canvas Jetpack Compose + ekspor biner RGB565 ke `0xAE01` dengan ACK `0xAE02`.
4. **Custom Watch Face Creator**: Pilih gambar dari galeri HP, drag X-Y posisi jam/tanggal langsung di frame jam, ubah gaya digital/analog & warna aksen, lalu kirim ke jam.
5. **Notification Center (`OdreNotificationListenerService`)**: Meneruskan notifikasi WhatsApp, Panggilan Masuk, dan aplikasi pilihan ke `f0020003`.
6. **Device Settings & BLE Debug Console**: Pengaturan Alarm, Sedentary Reminder, Raise-to-Wake, dan Console log hex real-time + kirim perintah hex kustom.

## Build Otomatis APK di GitHub Actions
Workflow [.github/workflows/build-apk.yml](.github/workflows/build-apk.yml) otomatis menjalankan `./gradlew assembleDebug` pada setiap push ke branch `main` dan menyimpan artifact bernama **`ODRE-WATCH-Debug-APK`**.

## Push ke Repository GitHub Anda
```bash
git init -b main
git add .
git commit -m "Initial commit: ODRE WATCH"
git remote add origin <LINK_REPO_GITHUB_KAMU>
git push -u origin main
```
