package id.maudy.snack_app;

import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

import id.maudy.snack_app.R;


public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private FirebaseAuth mAuth;
    private DatabaseReference mUserRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNavigationView = findViewById(R.id.bottom_navigation);
        mAuth = FirebaseAuth.getInstance();
        
        String URL_DATABASE = "https://snack-app-d6ffc-default-rtdb.asia-southeast1.firebasedatabase.app/";
        if (mAuth.getCurrentUser() != null) {
            mUserRef = FirebaseDatabase.getInstance(URL_DATABASE).getReference("Users").child(mAuth.getCurrentUser().getUid());
            checkUserRole();
        } else {
            setupBottomNavigation(false);
        }

        // Menampilkan HomeFragment secara default saat aplikasi pertama kali dijalankan
        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }
    }

    private void checkUserRole() {
        mUserRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                boolean isAdmin = user != null && "admin".equals(user.role);
                setupBottomNavigation(isAdmin);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void setupBottomNavigation(boolean isAdmin) {
        if (isAdmin) {
            bottomNavigationView.getMenu().clear();
            bottomNavigationView.inflateMenu(R.menu.admin_bottom_nav_menu);
        }

        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment selectedFragment = null;
                int id = item.getItemId();

                if (id == R.id.nav_home) {
                    selectedFragment = new HomeFragment();
                } else if (id == R.id.nav_explore) {
                    selectedFragment = new ExploreFragment();
                } else if (id == R.id.nav_acc_penjual) {
                    selectedFragment = new AdminAccFragment(); // Create this
                } else if (id == R.id.nav_jual) {
                    selectedFragment = new JualFragment();
                } else if (id == R.id.nav_laporan) {
                    selectedFragment = new AdminLaporanFragment(); // Create this
                } else if (id == R.id.nav_chat) {
                    selectedFragment = new ChatFragment();
                } else if (id == R.id.nav_profil) {
                    selectedFragment = new ProfilFragment();
                }

                return loadFragment(selectedFragment);
            }
        });
    }

    /**
     * Method helper untuk mengganti fragment di dalam FrameLayout
     */
    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            FragmentManager fragmentManager = getSupportFragmentManager();
            FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
            // Mengganti konten container dengan fragment baru
            fragmentTransaction.replace(R.id.fragment_container, fragment);
            fragmentTransaction.commit();
            return true;
        }
        return false;
    }
}