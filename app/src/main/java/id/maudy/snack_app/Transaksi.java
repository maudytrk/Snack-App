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

    // === Timestamps per step ===
    public long tsBuktDikirim;       // Waktu pembeli upload bukti
    public long tsPembayaranOK;      // Waktu admin konfirmasi bayar
    public long tsDikirim;           // Waktu penjual input resi
    public long tsDiterima;          // Waktu pembeli konfirmasi terima
    public long tsSelesai;           // Waktu admin cairkan dana

    // === Konstanta Status ===
    public static final String STATUS_MENUNGGU_BAYAR    = "menunggu_pembayaran";
    public static final String STATUS_BUKTI_DIKIRIM     = "bukti_dikirim";
    public static final String STATUS_BAYAR_OK          = "pembayaran_dikonfirmasi";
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

    /** Label status yang ditampilkan ke user */
    public static String labelStatus(String status) {
        if (status == null) return "–";
        String norm = status.trim().toLowerCase().replace(" ", "_");
        switch (norm) {
            case STATUS_MENUNGGU_BAYAR: return "⏳ Menunggu Pembayaran";
            case STATUS_BUKTI_DIKIRIM:  return "📤 Bukti Dikirim";
            case STATUS_BAYAR_OK:       return "✅ Pembayaran Dikonfirmasi";
            case STATUS_DIKIRIM:        return "🚚 Sedang Dikirim";
            case STATUS_DITERIMA:       return "📦 Barang Diterima";
            case STATUS_SELESAI:        return "🎉 Selesai";
            case STATUS_DIBATALKAN:     return "❌ Dibatalkan";
            default:                    return status;
        }
    }
}