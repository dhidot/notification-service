# Tampilan baru email verifikasi

**Tanggal:** 2 Desember 2026
**Branch:** `feat/branded-verification-email`

## Yang berubah

- Nama pengirim sekarang `CareerTrack`, bukan hanya alamat email.
- Ada logo CT, tombol, masa berlaku, alasan email dikirim, dan link cadangan.
- Ada kotak "Cara memastikan email ini asli".
- Versi teks biasa ikut diperbarui.

## Teknis

- HTML pindah ke `templates/verification-email.html`, jadi lebih mudah diubah.
- Memakai tabel dan inline style, karena banyak aplikasi email tidak mendukung CSS modern.
- Logo dibuat dari HTML, bukan gambar. Gambar sering diblokir aplikasi email.
- Domain di email diambil dari link verifikasi, dan alamat pengirim dari `MAIL_FROM`. Tidak ada yang ditulis permanen.
- Semua nilai di-escape dan diganti dalam satu kali proses. Nama pengguna berisi HTML atau `{{url}}` tetap tampil sebagai teks.

## Verifikasi

- `mvnw clean verify`: 19 test lulus.
- Tampilan dicek di Chrome, lebar 680 px dan 360 px. Belum dicek di Gmail atau Outlook.
