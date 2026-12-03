package id.maudy.snack_app;

public class Transaksi {
    public String idTransaksi;
    public String idProduk;
    public String namaProduk;
    public String idPembeli;
    public String namaPembeli;
    public String idPenjual;
    public long hargaProduk;
    public long biayaAdmin;
    public long totalBayar;
    public String status; // status utama (lihat STATUS_* di bawah)
    public long timestamp;
    public int jumlah;
    public String ruangan;
    public String catatan;
    public String tanggal;

    // === Field Pembayaran ===
    public String buktiBayar;        // Base64 foto bukti transfer
    public String noResi;            // Nomor resi pengiriman (isi penjual)
    public String metodePembayaran;  // "Transfer Bank", "QRIS", dll
    public boolean stokSudahDikurangi; // Penanda apakah stok sudah dikurangi saat checkout

    // === Timestamps per step ===
    public long tsBuktDikirim;       // Waktu pembeli upload bukti
    public long tsPembayaranOK;      // Waktu admin konfirmasi bayar
    public long tsDibuat;            // Waktu penjual klik pesanan dibuat
    public long tsDikirim;           // Waktu penjual klik pesanan dikirim
    public long tsDiterima;          // Waktu pembeli konfirmasi terima
    public long tsSelesai;           // Waktu admin cairkan dana

    // === Konstanta Status ===
    public static final String STATUS_MENUNGGU_BAYAR    = "menunggu_pembayaran";
    public static final String STATUS_BUKTI_DIKIRIM     = "bukti_dikirim";
    public static final String STATUS_BAYAR_OK          = "pembayaran_dikonfirmasi";
    public static final String STATUS_DIBUAT            = "sedang_dibuat";
    public static final String STATUS_DIKIRIM           = "sedang_dikirim";
    public static final String STATUS_DITERIMA          = "barang_diterima";
    public static final String STATUS_SELESAI           = "selesai";
    public static final String STATUS_DIBATALKAN        = "dibatalkan";

    public Transaksi() {}

    public Transaksi(String idTransaksi, String idProduk, String namaProduk,
                     String idPembeli, String namaPembeli, String idPenjual,
                     long hargaProduk, long biayaAdmin, long totalBayar,
                     String status, long timestamp, int jumlah,
                     String ruangan, String catatan, String tanggal) {
        this.idTransaksi = idTransaksi;
        this.idProduk    = idProduk;
        this.namaProduk  = namaProduk;
        this.idPembeli   = idPembeli;
        this.namaPembeli = namaPembeli;
        this.idPenjual   = idPenjual;
        this.hargaProduk = hargaProduk;
        this.biayaAdmin  = biayaAdmin;
        this.totalBayar  = totalBayar;
        this.status      = status;
        this.timestamp   = timestamp;
        this.jumlah      = jumlah;
        this.ruangan     = ruangan;
        this.catatan     = catatan;
        this.tanggal     = tanggal;
    }

    /** Cek apakah transaksi dibatalkan/ditolak (format lama maupun baru) */
    public static boolean isDibatalkan(String status) {
        if (status == null) return false;
        String norm = status.trim().toLowerCase();
        return STATUS_DIBATALKAN.equals(norm)
                || "ditolak".equals(norm)
                || "batal".equals(norm);
    }

    /** Cek apakah transaksi masih menunggu pembayaran (format lama & baru) */
    public static boolean isMenungguBayar(String status) {
        if (status == null) return false;
        String norm = status.trim().toLowerCase().replace(" ", "_");
        return STATUS_MENUNGGU_BAYAR.equals(norm);
    }

    /** Cek apakah transaksi sudah selesai (format lama "Selesai" maupun baru "selesai") */
    public static boolean isSelesai(String status) {
        return status != null && STATUS_SELESAI.equalsIgnoreCase(status.trim());
    }

    /** Tahap progres pesanan (1..7, atau 0 jika dibatalkan) */
    public static int progresStep(String status) {
        if (status == null || isDibatalkan(status)) return 0;
        String norm = status.trim().toLowerCase().replace(" ", "_");
        switch (norm) {
            case STATUS_MENUNGGU_BAYAR: return 1;
            case STATUS_BUKTI_DIKIRIM:  return 2;
            case STATUS_BAYAR_OK:       return 3;
            case STATUS_DIBUAT:         return 4;
            case STATUS_DIKIRIM:        return 5;
            case STATUS_DITERIMA:       return 6;
            case STATUS_SELESAI:        return 7;
            default:                    return 1;
        }
    }

    /** Keterangan singkat progres untuk pembeli */
    public static String keteranganProgres(String status) {
        if (isDibatalkan(status)) return "Pesanan dibatalkan";
        switch (progresStep(status)) {
            case 1:  return "Tahap 1/7 • Silakan upload bukti pembayaran";
            case 2:  return "Tahap 2/7 • Menunggu konfirmasi pembayaran admin";
            case 3:  return "Tahap 3/7 • Pembayaran dikonfirmasi, menunggu penjual";
            case 4:  return "Tahap 4/7 • Pesanan sedang dibuat oleh penjual";
            case 5:  return "Tahap 5/7 • Pesanan sedang dikirim ke Anda";
            case 6:  return "Tahap 6/7 • Barang sudah diterima";
            case 7:  return "Tahap 7/7 • Transaksi selesai";
            default: return "Memproses pesanan";
        }
    }

    /** Label status yang ditampilkan ke user */
    public static String labelStatus(String status) {
        if (status == null) return "–";
        String norm = status.trim().toLowerCase().replace(" ", "_");
        switch (norm) {
            case STATUS_MENUNGGU_BAYAR: return "⏳ Menunggu Pembayaran";
            case STATUS_BUKTI_DIKIRIM:  return "📤 Bukti Dikirim";
            case STATUS_BAYAR_OK:       return "✅ Pembayaran Dikonfirmasi";
            case STATUS_DIBUAT:         return "🍳 Pesanan Dibuat";
            case STATUS_DIKIRIM:        return "🚚 Sedang Dikirim";
            case STATUS_DITERIMA:       return "📦 Barang Diterima";
            case STATUS_SELESAI:        return "🎉 Selesai";
            case STATUS_DIBATALKAN:     return "❌ Dibatalkan";
            default:                    return status;
        }
    }
}