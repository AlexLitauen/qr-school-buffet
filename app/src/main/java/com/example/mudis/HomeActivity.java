package com.example.mudis;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * The main activity for the application, serving as the container for various fragments
 * and handling navigation drawer functionality.
 */
public class HomeActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout; // Drawer layout for the navigation drawer
    private NavigationView navigationView; // Navigation view for the navigation drawer
    private ActionBarDrawerToggle toggle; // Toggle for the navigation drawer
    private boolean isLoggedIn; // Flag to track login status
    private FirebaseUser currentUser; // Current logged-in user
    private Boolean isWorker = false;




    /**
     * Called when the activity is first created.
     * Initializes the splash screen, sets the content view, checks login status,
     * sets up the navigation drawer and view, updates the navigation menu based on login status,
     * sets up the action bar toggle, loads the initial fragment, and initializes contact support icons.
     *
     * @param savedInstanceState If the activity is being re-initialized after
     *                           previously being shut down then this Bundle contains the data it most
     *                           recently supplied in {@link #onSaveInstanceState}.  <b>Note: Otherwise it is null.</b>
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            String uid = currentUser.getUid(); // Use UID to reference the user document

            // Fetch the user document using the UID as the document ID
            DocumentReference userRef = db.collection("users").document(uid);

            userRef.get().addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                @Override
                public void onSuccess(DocumentSnapshot documentSnapshot) {
                    if (documentSnapshot.exists()) {
                        isWorker = documentSnapshot.getBoolean("worker");
                    }
                    setupDrawer(); // Call setupDrawer after isWorker is determined
                }
            });
        } else {
            setupDrawer(); // Call setupDrawer if no user is logged in
        }
    }

    /**
     * Sets up the navigation drawer, including retrieving user login status,
     * updating menu items based on login state, setting up the drawer toggle,
     * handling initial fragment loading based on intent extras,
     * setting up the navigation item click listener, and populating
     * the bottom section with user information and contact support icons.
     */
    private void setupDrawer() {
        // Check if user is already logged in
        SharedPreferences sharedPreferences = getSharedPreferences("user_prefs", MODE_PRIVATE);
        isLoggedIn = sharedPreferences.getBoolean("isLoggedIn", false);

        drawerLayout = findViewById(R.id.drawer_layout);

        // Get the NavigationView
        navigationView = findViewById(R.id.nav_view);
        Menu navMenu = navigationView.getMenu();

        // Access menu items
        MenuItem homeItem = navMenu.findItem(R.id.nav_home);
        MenuItem qrItem = navMenu.findItem(R.id.nav_qr);
        MenuItem scannedItem = navMenu.findItem(R.id.nav_scanned);
        MenuItem dishesMenuItem = navMenu.findItem(R.id.nav_menu);
        MenuItem complaintsItem = navMenu.findItem(R.id.nav_complaints);
        MenuItem profileItem = navMenu.findItem(R.id.nav_user);
        MenuItem cartItem = navMenu.findItem(R.id.nav_cart);
        MenuItem ordersItem = navMenu.findItem(R.id.nav_orders);
        MenuItem loginLogoutItem = navMenu.findItem(R.id.nav_logout);
        MenuItem complaintItem = navMenu.findItem(R.id.nav_complaint);

        // Check login/worker status and update menu
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            // User not logged in
            homeItem.setVisible(true);
            qrItem.setVisible(true);
            scannedItem.setVisible(true);
            dishesMenuItem.setVisible(true);
            complaintsItem.setVisible(false);
            profileItem.setVisible(false);
            cartItem.setVisible(false);
            ordersItem.setVisible(false);
            complaintItem.setVisible(true);
            loginLogoutItem.setIcon(R.drawable.ic_login);
            loginLogoutItem.setTitle("Log In");
        } else {
            // User logged in, check if he is a worker
            if (Boolean.TRUE.equals(isWorker)) {
                homeItem.setVisible(false);
                qrItem.setVisible(false);
                scannedItem.setVisible(false);
                dishesMenuItem.setVisible(true);
                complaintsItem.setVisible(true);
                profileItem.setVisible(false);
                cartItem.setVisible(false);
                ordersItem.setVisible(true);
                complaintItem.setVisible(false);
            } else {
                homeItem.setVisible(true);
                qrItem.setVisible(true);
                scannedItem.setVisible(true);
                dishesMenuItem.setVisible(true);
                complaintsItem.setVisible(false);
                profileItem.setVisible(true);
                cartItem.setVisible(true);
                ordersItem.setVisible(false);
                complaintItem.setVisible(true);
            }
            loginLogoutItem.setIcon(R.drawable.ic_logout);
            loginLogoutItem.setTitle("Log Out");
        }

        // Set up the navigation drawer
        toggle = new ActionBarDrawerToggle(HomeActivity.this, drawerLayout, R.string.open, R.string.close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        // Handle if activity was reopened after sign-up or login to display the Profile Fragment
        boolean openProfile = getIntent().getBooleanExtra("openProfile", false);
        boolean openDish = getIntent().getBooleanExtra("openDishPage", false);
        if (openProfile && currentUser != null && !isWorker) {
            loadFragment(new UserProfileFragment(), "My profile");
            navigationView.getMenu().findItem(R.id.nav_user).setChecked(true);
        } else if (openDish) {
            navigateToScannedDish();
            navigationView.getMenu().findItem(R.id.nav_scanned).setChecked(true);
        } else if (isWorker) {
            loadFragment(new WorkerMenuFragment(), "Dishes menu");
            navigationView.getMenu().findItem(R.id.nav_menu).setChecked(true);
        } else {
            loadFragment(new HomeFragment(), "Home");
            navigationView.getMenu().findItem(R.id.nav_home).setChecked(true);
        }

        // Handle menu item clicks
        navigationView.setNavigationItemSelectedListener(this);

        View bottomSection = navigationView.findViewById(R.id.bottom_section);

        // User location TextView
        TextView tvUserInfo = bottomSection.findViewById(R.id.user_info);
        if (currentUser != null) {
            tvUserInfo.setText("Current Session:\nUser " + currentUser.getEmail());
        } else {
            tvUserInfo.setText("Not Logged In");
        }

        // Contact Support Icons
        ImageView whatsappIcon = bottomSection.findViewById(R.id.whatsapp_icon);
        ImageView telegramIcon = bottomSection.findViewById(R.id.telegram_icon);

        whatsappIcon.setOnClickListener(v -> {
            // Redirect to WhatsApp
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse("https://wa.me/+972532468010"));
            startActivity(intent);
        });

        telegramIcon.setOnClickListener(v -> {
            // Redirect to Telegram
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse("https://t.me/qfestngp"));
            startActivity(intent);
        });
    }



    /**
     * Navigates the user to the last scanned dish's page if a dish ID is stored in SharedPreferences,
     * otherwise opens the QR code scanner.
     */
    private void navigateToScannedDish() {
        SharedPreferences preferences = getSharedPreferences("AppPreferences", MODE_PRIVATE);
        String dishId = preferences.getString("lastScannedId", null);

        // If has scanned dish, redirect to its page
        if (dishId != null) {
            loadFragment(new DishPageFragment(), "Scanned dish");
        }
        // If not, open scanner
        else {
            loadFragment(new CustomCaptureFragment(), "QR Scanner");
        }
    }

    /**
     * Loads a new fragment into the designated container and updates the toolbar title.
     * This method uses custom animations for fragment transitions and adds the transaction
     * to the back stack for back navigation.
     *
     * @param fragment The fragment to be loaded.
     * @param title    The title to be set in the toolbar.
     */
    private void loadFragment(Fragment fragment, String title) {
        // Replace the fragment
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();

        // Add custom animations
        transaction.setCustomAnimations(
                R.anim.enter_from_right,  // Enter animation for the new fragment
                R.anim.exit_to_left,      // Exit animation for the current fragment
                R.anim.enter_from_left,   // Enter animation for the current fragment when returning
                R.anim.exit_to_right      // Exit animation for the new fragment when returning
        );

        transaction.replace(R.id.fragment_container, fragment);
        transaction.addToBackStack(null);  // Add to back stack for back navigation
        transaction.commit();

        // Set the toolbar title to the fragment's title
        getSupportActionBar().setTitle(title);
    }

    /**
     * This method is called when an item in the options menu is selected.
     * It handles the selection of the navigation drawer toggle button.
     *
     * @param item The menu item that was selected.
     * @return boolean Return true if the item was handled, false otherwise.
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (toggle.onOptionsItemSelected(item)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Handles the selection of an item in the navigation drawer.
     * This method is called when a navigation item is clicked.
     * It manages fragment transitions, updates UI based on login status,
     * and handles specific actions like scanning, viewing profile, filing complaints, and logging out.
     *
     * @param item The selected {@link MenuItem} from the navigation drawer.
     * @return {@code true} to indicate that the item selection was handled.
     */
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {

        SharedPreferences sharedPref = getSharedPreferences("UserPreferences", Context.MODE_PRIVATE);
        isLoggedIn = sharedPref.getBoolean("isLoggedIn", false) && FirebaseAuth.getInstance().getCurrentUser() != null;

        // Highlight the selected item
        if(item.getItemId() != R.id.nav_logout) {
            for (int i = 0; i < navigationView.getMenu().size(); i++) {
                // Uncheck all items
                MenuItem menuItem = navigationView.getMenu().getItem(i);
                menuItem.setChecked(false);
                View view = navigationView.findViewById(menuItem.getItemId());
                if (view != null) view.setBackgroundColor(getResources().getColor(R.color.pastel));
            }

            item.setChecked(true); // Check new item
            View view = navigationView.findViewById(item.getItemId());
            view.setBackgroundColor(getResources().getColor(R.color.red));
        }

        // Handle navigation item clicks
        if(item.getItemId() == R.id.nav_home){
            loadFragment(new HomeFragment(), "Home");
        }
        else if (item.getItemId() == R.id.nav_qr) {
            loadFragment(new CustomCaptureFragment(), "QR Scanner");
        }
        else if (item.getItemId() == R.id.nav_scanned) {
            navigateToScannedDish();
        }
        else if (item.getItemId() == R.id.nav_user) {
            if (isLoggedIn) {
                // Load Profile Fragment
                loadFragment(new UserProfileFragment(), "My Profile");
            } else {
                // User not logged in -> Redirect to SignUpActivity
                Intent loginIntent = new Intent(HomeActivity.this, SignUpActivity.class);
                loginIntent.putExtra("returnToProfile", true);
                startActivity(loginIntent);
                finish();
            }
        }
        else if (item.getItemId() == R.id.nav_complaint) {
            loadFragment(new ComplaintFragment(), "File complaint");
        }
        else if (item.getItemId() == R.id.nav_logout) {
            if(isLoggedIn) {

                // Show dialog to avoid accidental log out

                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle("Do you want to log out?");

                builder.setPositiveButton("Yes", (dialog, which) -> {
                    logout();
                });

                builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

                AlertDialog dialog = builder.create();
                dialog.show();

                // Change button colors
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.red));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(this, R.color.red));
            }
            else {
                // User not logged in -> Redirect to SignUpActivity
                Intent loginIntent = new Intent(HomeActivity.this, SignUpActivity.class);
                loginIntent.putExtra("returnToProfile", true);
                startActivity(loginIntent);
                finish();
            }
        }
        else if(item.getItemId() == R.id.nav_menu){
            if(isWorker)
                loadFragment(new WorkerMenuFragment(), "Dishes menu");
            else
                loadFragment(new StudentMenuFragment(), "Dishes menu");
        }
        else if(item.getItemId() == R.id.nav_cart) {
            loadFragment(new CartFragment(), "My cart");
        }
        else if(item.getItemId() == R.id.nav_orders) {
            loadFragment(new OrdersFragment(), "Students orders");
        }
        else if(item.getItemId() == R.id.nav_complaints){
            loadFragment(new ComplaintsFragment(), "Complaints");
        }

        // Close the navigation drawer after selecting an item
        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    /**
     * Performs the logout action.
     * This method informs the user via a Toast message, signs out the user from Firebase,
     * clears the login state from SharedPreferences, and finally recreates the activity
     * to update the UI based on the new login status.
     */
    private void logout() {
        // Inform the user with toast
        Toast.makeText(this, "Logged out!", Toast.LENGTH_SHORT).show();

        // Log out from Firebase
        FirebaseAuth.getInstance().signOut();

        // Clear login state from SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences("UserPreferences", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean("isLoggedIn", false);
        editor.apply();

        // Update menu
        recreate();
    }

    /**
     * Handles the back button press.
     * If the current fragment is the HomeFragment, it shows an exit confirmation dialog.
     * Otherwise, it delegates the back press handling to the superclass.
     */
    @Override
    public void onBackPressed() {
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);

        if (currentFragment instanceof HomeFragment) {
            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("Exit App")
                    .setMessage("Are you sure you want to exit?")
                    .setPositiveButton("Yes", (dialogInterface, which) -> finishAffinity())
                    .setNegativeButton("No", null)
                    .show();

            // Change button colors AFTER dialog is shown
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.red));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(this, R.color.red));
        } else {
            super.onBackPressed();
        }
    }
}