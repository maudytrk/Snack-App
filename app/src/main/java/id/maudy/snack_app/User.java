package id.maudy.snack_app;

public class User {
    public String uid;
    public String nama;
    public String nim;
    public String email;
    public String fotoBase64;
    public String role; // "admin" atau "user"
    public boolean isSellerConfirmed; // true jika sudah di-acc
    public boolean isRequestingSeller; // true jika sedang mengajukan jadi penjual

    // Constructor kosong untuk Firebase
    public User() {
    }

    public User(String uid, String nama, String nim, String email, String fotoBase64, String role, boolean isSellerConfirmed) {
        this.uid = uid;
        this.nama = nama;
        this.nim = nim;
        this.email = email;
        this.fotoBase64 = fotoBase64;
        this.role = role;
        this.isSellerConfirmed = isSellerConfirmed;
        this.isRequestingSeller = false; // Default false
    }
}