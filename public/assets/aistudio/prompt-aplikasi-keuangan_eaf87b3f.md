# PROMPT UNTUK GOOGLE AI STUDIO: Aplikasi Pencatat Keuangan Harian & Bulanan

Salin SEMUA isi di bawah garis ini ke Google AI Studio (Build mode).

---

## 1. PERAN & TUJUAN

Kamu adalah senior mobile/frontend engineer dan UI/UX designer. Buatkan aplikasi **"Duitku"** (boleh diganti nama), yaitu aplikasi pencatat **pemasukan dan pengeluaran uang** secara **harian dan bulanan**, dengan tampilan **mobile-first** yang modern, bersih, dan nyaman dipakai satu tangan.

Hasil akhirnya harus **lengkap, berjalan tanpa error, siap di-download, dan bisa di-install ke HP sebagai PWA** (Progressive Web App). Jangan beri placeholder, TODO, atau fitur setengah jadi. Semua fitur di bawah harus benar-benar berfungsi.

## 2. TECH STACK

- React + TypeScript + Vite
- Tailwind CSS (konfigurasikan warna kustom di `tailwind.config`)
- Recharts untuk grafik
- Lucide React untuk ikon
- date-fns untuk manipulasi tanggal (locale Indonesia `id`)
- Penyimpanan data: **localStorage** (offline-first), dibungkus dalam custom hook `useTransactions` agar mudah diganti ke database nanti
- PWA: sertakan `manifest.webmanifest`, service worker (vite-plugin-pwa), ikon 192x192 dan 512x512 (buat ikon SVG sederhana bertema dompet/koin), `theme_color` sesuai palet, `display: standalone`, `orientation: portrait`
- Bahasa antarmuka: **Bahasa Indonesia**
- Mata uang: **Rupiah (IDR)**, format `Rp 1.250.000` memakai `Intl.NumberFormat('id-ID')`

## 3. PALET WARNA (WAJIB DIIKUTI PERSIS)

Daftarkan sebagai CSS variables dan Tailwind tokens.

**Tema Terang (default)**

| Token | Hex | Fungsi |
|---|---|---|
| `primary` | `#073358` | Header, tombol utama, teks judul |
| `primary-dark` | `#001F3E` | Status bar, state tekan (active/pressed) |
| `income` | `#0DA574` | Semua hal terkait PEMASUKAN (angka, ikon, grafik) |
| `expense` | `#F23456` | Semua hal terkait PENGELUARAN (angka, ikon, grafik) |
| `accent` | `#FFD716` | Aksen: tombol tambah (FAB), highlight, peringatan budget |
| `bg` | `#F6F7FB` | Background halaman |
| `surface` | `#FFFFFF` | Kartu |
| `text` | `#001F3E` | Teks utama |
| `text-muted` | `#6B7A90` | Teks sekunder |
| `border` | `#E5E9F0` | Garis pemisah |

**Tema Gelap**

| Token | Hex |
|---|---|
| `bg` | `#001F3E` |
| `surface` | `#073358` |
| `text` | `#F6F7FB` |
| `text-muted` | `#9FB0C7` |
| `border` | `#12456F` |

`income`, `expense`, dan `accent` tetap sama di kedua tema.

**Aturan warna:**
- Hijau HANYA untuk pemasukan, merah HANYA untuk pengeluaran. Jangan dipakai untuk fungsi lain.
- Kuning `#FFD716` hanya untuk satu elemen aksen utama per layar. Teks di atas kuning harus memakai `#001F3E`.
- Rasio kontras teks minimal WCAG AA.
- Sediakan toggle tema Terang / Gelap / Ikuti Sistem di Pengaturan, simpan pilihannya.

## 4. TIPOGRAFI & GAYA VISUAL

- Font: **Plus Jakarta Sans** (Google Fonts), fallback `system-ui`. Angka uang memakai `font-variant-numeric: tabular-nums` dan bobot 700.
- Sudut membulat besar: kartu `rounded-2xl`, tombol `rounded-xl`, FAB bulat penuh.
- Bayangan lembut (soft shadow), jarak lega (padding kartu 16 sampai 20px).
- Animasi halus (150 sampai 250ms): transisi halaman, munculnya modal (slide-up bottom sheet), hover/press pada tombol, hitungan angka saldo (count-up ringan).
- Area sentuh minimal 44x44px. Hormati `safe-area-inset` (notch/gesture bar).
- Lebar maksimum konten 480px dan di tengah layar jika dibuka di desktop (tampil seperti bingkai HP).

## 5. STRUKTUR LAYAR & NAVIGASI

Bottom navigation dengan 4 tab + tombol FAB di tengah:

1. **Beranda**
2. **Transaksi**
3. **(FAB kuning "+")** membuka bottom sheet tambah transaksi
4. **Statistik**
5. **Pengaturan**

### 5.1 Beranda
- Header gradasi `primary` ke `primary-dark` berisi: sapaan singkat, pemilih bulan (panah kiri/kanan, contoh "November 2026"), dan **Total Saldo** besar (pemasukan minus pengeluaran bulan terpilih, atau saldo kumulatif; sediakan toggle kecil).
- Dua kartu ringkasan berdampingan: **Pemasukan bulan ini** (hijau, ikon panah naik) dan **Pengeluaran bulan ini** (merah, ikon panah turun).
- Kartu **Ringkasan Hari Ini**: total masuk, total keluar, selisih.
- Kartu **Budget Bulanan**: progress bar pengeluaran vs budget. Hijau jika di bawah 70%, kuning 70 sampai 99%, merah jika melewati 100%. Jika budget belum diatur, tampilkan ajakan mengatur.
- **Grafik mini 7 hari terakhir** (bar chart masuk vs keluar).
- **Transaksi terbaru** (5 item) dengan tautan "Lihat semua".

### 5.2 Transaksi
- Tab filter: **Harian | Bulanan | Semua**.
- Mode Harian: kalender strip horizontal (geser antar hari) dan daftar transaksi hari itu dengan total di atas.
- Mode Bulanan: tampilan kalender bulan; setiap tanggal menampilkan titik hijau/merah jika ada transaksi dan boleh ditekan untuk membuka detail hari itu. Di bawahnya, daftar transaksi dikelompokkan per tanggal (header grup menampilkan total hari tersebut).
- Pencarian (judul/catatan) dan filter: jenis (semua/masuk/keluar), kategori, rentang tanggal.
- Setiap item: ikon kategori berwarna, judul, kategori, catatan singkat, nominal (hijau `+` atau merah `-`), jam.
- Geser kiri untuk **Hapus** (dengan konfirmasi dan opsi Undo lewat toast), tekan untuk **Edit**.
- Empty state yang ramah (ilustrasi SVG sederhana dan teks ajakan).

### 5.3 Tambah / Edit Transaksi (bottom sheet)
- Segmented control **Pengeluaran | Pemasukan** (aktif: merah atau hijau).
- Input nominal besar dengan format Rupiah otomatis saat mengetik, keypad numerik di HP (`inputMode="numeric"`).
- Pilih kategori (grid ikon). Default:
  - Pengeluaran: Makan & Minum, Transportasi, Belanja, Tagihan & Utilitas, Kesehatan, Hiburan, Pendidikan, Rumah, Pulsa & Internet, Lainnya
  - Pemasukan: Gaji, Bonus, Usaha, Investasi, Hadiah, Lainnya
- Pilih tanggal dan jam (default: sekarang).
- Judul/keterangan dan catatan opsional.
- Validasi: nominal wajib lebih dari 0, kategori wajib dipilih. Tampilkan pesan error inline.
- Tombol Simpan berwarna sesuai jenis transaksi. Setelah simpan: toast sukses dan sheet tertutup.
- Opsi **Transaksi Berulang** (tidak berulang, harian, mingguan, bulanan) yang otomatis membuat entri saat tanggalnya tiba ketika aplikasi dibuka.

### 5.4 Statistik
- Pemilih periode: **Minggu ini | Bulan ini | Tahun ini | Kustom**.
- **Donut chart** pengeluaran per kategori dengan legenda, persentase, dan nominal (ketuk irisan untuk melihat detail).
- **Bar chart** pemasukan vs pengeluaran per hari (bulan ini) atau per bulan (tahun ini).
- **Line chart** tren saldo.
- Kartu insight otomatis, misalnya: "Pengeluaran terbesar: Makan & Minum (38%)", "Rata-rata pengeluaran harian: Rp ...", "Hari paling boros: ...", "Dibanding bulan lalu: naik/turun X%".
- Tombol **Ekspor** laporan bulan terpilih ke CSV.

### 5.5 Pengaturan
- Tema (Terang/Gelap/Sistem).
- Budget bulanan (input nominal) dan pengingat saat melewati 80%.
- Kelola kategori: tambah, ubah nama, pilih ikon dan warna, hapus (kategori yang sudah dipakai tidak boleh hilang datanya, tandai sebagai "Lainnya").
- **Backup & Restore**: ekspor semua data ke file JSON dan impor dari JSON.
- **Ekspor CSV**.
- **Hapus semua data** (dengan konfirmasi dua langkah).
- Opsional **PIN 4 digit** untuk mengunci aplikasi (simpan hash, bukan teks asli).
- Tentang aplikasi dan versi.

## 6. MODEL DATA

```ts
type TxType = 'income' | 'expense';

interface Transaction {
  id: string;            // uuid
  type: TxType;
  amount: number;        // integer rupiah
  categoryId: string;
  title: string;
  note?: string;
  date: string;          // ISO string
  recurring?: 'none' | 'daily' | 'weekly' | 'monthly';
  createdAt: string;
  updatedAt: string;
}

interface Category {
  id: string;
  name: string;
  type: TxType;
  icon: string;          // nama ikon lucide
  color: string;         // hex
  isDefault: boolean;
}

interface Settings {
  theme: 'light' | 'dark' | 'system';
  monthlyBudget: number;
  pinHash?: string;
  currency: 'IDR';
}
```

Gunakan satu key localStorage ber-versi (contoh `duitku:v1`) dan sediakan fungsi migrasi sederhana.

## 7. KUALITAS & ATURAN TEKNIS

- Kode rapi dan modular: `components/`, `pages/`, `hooks/`, `lib/` (format, tanggal, csv), `types/`.
- Semua perhitungan total memakai `useMemo` agar ringan.
- Aksesibilitas: label ARIA pada tombol ikon, fokus terlihat, urutan tab logis.
- Responsif: tampil sempurna di lebar 360px sampai 430px, dan tetap rapi di tablet/desktop.
- Tangani kasus tepi: data kosong, nominal sangat besar, bulan tanpa transaksi, tanggal berbeda zona waktu (gunakan waktu lokal), localStorage penuh atau tidak tersedia (tampilkan peringatan).
- Tidak ada error di console dan tidak ada library yang tidak terpakai.
- Isi **data contoh (seed)** opsional lewat tombol "Muat data contoh" di Pengaturan agar tampilan grafik bisa langsung dicoba.
- Sertakan `README.md` berisi cara menjalankan (`npm install`, `npm run dev`, `npm run build`), cara meng-install PWA di Android/iOS, dan cara men-deploy gratis (Vercel/Netlify).

## 8. OPSIONAL (JIKA MEMUNGKINKAN, JANGAN MENGORBANKAN KESTABILAN)

- Siapkan konfigurasi **Capacitor** (`capacitor.config.ts` dan petunjuk di README) agar proyek bisa dibuild menjadi **APK Android** (`npx cap add android`, `npx cap sync`, buka di Android Studio).
- Gestur geser antar bulan di Beranda.
- Haptic feedback ringan (`navigator.vibrate`) saat simpan.

## 9. FORMAT KELUARAN

1. Tampilkan struktur folder proyek.
2. Berikan **seluruh kode lengkap** tiap file (bukan potongan).
3. Pastikan proyek langsung berjalan setelah `npm install && npm run dev`.
4. Di akhir, ringkas fitur yang sudah selesai dan cara menguji tiap fitur.

---

*Catatan untuk pengguna: setelah AI Studio selesai membangun, gunakan tombol Download/Export ke ZIP atau GitHub, lalu jalankan `npm install` dan `npm run build`. Deploy ke Vercel atau Netlify, buka tautannya di Chrome Android, lalu pilih "Tambahkan ke layar utama" untuk meng-install sebagai aplikasi.*
