# Email reset password

**Tanggal:** 8 Desember 2026
**Branch:** `feat/password-reset-email`

Bagian pertama dari fitur "Forgot password". Service ini hanya mengirim emailnya. Token, batas permintaan, dan penggantian password ada di auth-service (PR berikutnya).

## Yang berubah

- Endpoint baru `POST /internal/notifications/password-reset`, dijaga `X-Internal-Api-Key` seperti endpoint verifikasi.
- Isi request:

  ```json
  {
    "recipientEmail": "user@example.com",
    "recipientName": "Nama",
    "resetUrl": "https://careertrack.dev/reset-password#token=...",
    "expiresInMinutes": 30
  }
  ```

- Masa berlaku harus 5 sampai 120 menit. Link reset sengaja dibuat pendek umurnya, tidak seperti link verifikasi yang dihitung dalam jam.
- Email baru "Reset Password CareerTrack" dengan tampilan yang sama seperti email verifikasi, berisi:
  - tombol "Buat password baru" dan link cadangan;
  - masa berlaku, dan keterangan bahwa link hanya bisa dipakai sekali;
  - keterangan bahwa setelah password diganti, akun keluar dari semua perangkat;
  - kotak "Cara memastikan email ini asli";
  - kalimat "Bukan kamu? Abaikan saja, password-mu tidak berubah."

## Teknis

- Bagian yang sama untuk kedua email dipisah supaya tidak ditulis dua kali:
  - `EmailTemplate`: membaca HTML dari `templates/`, lalu mengisi `{{...}}` dengan nilai yang sudah di-escape, dalam satu kali proses.
  - `EmailLinks`: hanya menerima link `https`, atau `http` ke localhost untuk Mailpit. Link berisi `user@host` ditolak.
  - `SmtpMailer`: mengirim email dengan bagian HTML dan teks biasa.
- Error SMTP tidak pernah diteruskan atau dicatat di log, karena isinya bisa memuat link, dan berarti token. Pesan error diganti umum: "Email delivery failed".
- Response error juga umum (`INVALID_REQUEST`, `EMAIL_DELIVERY_FAILED`) dan tidak pernah memuat isi request.
- Email verifikasi tidak berubah, hanya kodenya memakai bagian yang dipisah tadi.

## Verifikasi

- `mvnw test`: 30 tes lulus (sebelumnya 19).
- Tes baru: isi email, escape nama, link tidak aman ditolak, batas menit, error SMTP tidak membocorkan token, dan kunci API wajib.

## Deploy

Aman di-deploy duluan. Belum ada yang memanggil endpoint ini sampai auth-service diperbarui.
