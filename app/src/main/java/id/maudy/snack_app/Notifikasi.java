package id.maudy.snack_app;

public class Notifikasi {
    private String id;
    private String judul;
    private String isi;
    private long timestamp;
    private boolean sudahDibaca;
    private String tipe; // "chat", "pesanan", "ulasan"
    private String dataId; // roomId / transaksiId / produkId

    public Notifikasi() {}

    public Notifikasi(String id, String judul, String isi, long timestamp, String tipe, String dataId) {
        this.id          = id;
        this.judul       = judul;
        this.isi         = isi;
        this.timestamp   = timestamp;
        this.sudahDibaca = false;
        this.tipe        = tipe;
        this.dataId      = dataId;
    }

    public String getId()           { return id; }
    public String getJudul()        { return judul; }
    public String getIsi()          { return isi; }
    public long getTimestamp()      { return timestamp; }
    public boolean isSudahDibaca()  { return sudahDibaca; }
    public String getTipe()         { return tipe; }
    public String getDataId()       { return dataId; }

    public void setId(String id)                   { this.id = id; }
    public void setJudul(String judul)             { this.judul = judul; }
    public void setIsi(String isi)                 { this.isi = isi; }
    public void setTimestamp(long timestamp)        { this.timestamp = timestamp; }
    public void setSudahDibaca(boolean sudahDibaca){ this.sudahDibaca = sudahDibaca; }
    public void setTipe(String tipe)               { this.tipe = tipe; }
    public void setDataId(String dataId)           { this.dataId = dataId; }
}
