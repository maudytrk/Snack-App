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
    public String status; // "Menunggu Pembayaran", "Diproses", "Selesai", "Dibatalkan"
    public long timestamp;
    public int jumlah;
    public String ruangan;
    public String catatan;
    public String tanggal;

    public Transaksi() {
    }

    public Transaksi(String idTransaksi, String idProduk, String namaProduk, String idPembeli, String namaPembeli, String idPenjual, long hargaProduk, long biayaAdmin, long totalBayar, String status, long timestamp, int jumlah, String ruangan, String catatan, String tanggal) {
        this.idTransaksi = idTransaksi;
        this.idProduk = idProduk;
        this.namaProduk = namaProduk;
        this.idPembeli = idPembeli;
        this.namaPembeli = namaPembeli;
        this.idPenjual = idPenjual;
        this.hargaProduk = hargaProduk;
        this.biayaAdmin = biayaAdmin;
        this.totalBayar = totalBayar;
        this.status = status;
        this.timestamp = timestamp;
        this.jumlah = jumlah;
        this.ruangan = ruangan;
        this.catatan = catatan;
        this.tanggal = tanggal;
    }
}