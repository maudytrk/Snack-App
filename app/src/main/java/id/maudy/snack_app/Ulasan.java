package id.maudy.snack_app;

public class Ulasan {
    private String idUlasan;
    private String idPembeli;
    private String namaPembeli;
    private float rating;       // 1.0 - 5.0
    private String komentar;
    private long timestamp;

    public Ulasan() {} // wajib untuk Firebase

    public Ulasan(String idUlasan, String idPembeli, String namaPembeli, float rating, String komentar, long timestamp) {
        this.idUlasan = idUlasan;
        this.idPembeli = idPembeli;
        this.namaPembeli = namaPembeli;
        this.rating = rating;
        this.komentar = komentar;
        this.timestamp = timestamp;
    }

    // Getter & Setter untuk semua field
    public String getIdUlasan() { return idUlasan; }
    public void setIdUlasan(String idUlasan) { this.idUlasan = idUlasan; }

    public String getIdPembeli() { return idPembeli; }
    public void setIdPembeli(String idPembeli) { this.idPembeli = idPembeli; }

    public String getNamaPembeli() { return namaPembeli; }
    public void setNamaPembeli(String namaPembeli) { this.namaPembeli = namaPembeli; }

    public float getRating() { return rating; }
    public void setRating(float rating) { this.rating = rating; }

    public String getKomentar() { return komentar; }
    public void setKomentar(String komentar) { this.komentar = komentar; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
