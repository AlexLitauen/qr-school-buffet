package com.example.mudis;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Objects;

/**
 * A simple {@link Fragment} subclass representing the home screen of the application.
 * It displays user statistics (if logged in) and the dish of the day. It also provides
 * access to the QR scanner.
 */
public class HomeFragment extends Fragment {

    private CardView cardUserStats; // Card view for user statistics
    private CardView cardDishOfTheDay; // Card view for the dish of the day
    private View btScan; // Button to open the QR scanner
    private FirebaseAuth auth; // Firebase authentication instance
    private FirebaseUser currentUser; // Current user
    private TextView tvScannedDishes; // TextView to display the number of scanned dishes
    //private TextView tvLikesCount; // TextView to display the number of likes
    private TextView tvComplaintCount; // TextView to display the number of complaints
    private FirebaseFirestore db; // Firebase Firestore instance

    public HomeFragment() {
        // Required empty public constructor
    }

    /**
     * Called when the fragment is first created.
     *
     * @param savedInstanceState If the fragment is being re-created from a previous saved state, this is the state.
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

    }

    /**
     * Called to have the fragment instantiate its user interface view.
     * This is the place where you inflate your layout and initialize your views.
     *
     * @param inflater           The LayoutInflater object that can be used to inflate
     *                           any views in the fragment,
     * @param container          If non-null, this is the parent view that the fragment's
     *                           UI should be attached to. The fragment should not add the view itself,
     *                           but this can be used to generate the LayoutParams of the view.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     *                           from a previous saved state as given here.
     * @return Return the View for the fragment's UI, or null.
     */
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the fragment's layout
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    /**
     * Called immediately after {@link #onCreateView(LayoutInflater, ViewGroup, Bundle)}
     * has returned, but before any saved state has been restored in to the view.
     * This gives subclasses a chance to initialize themselves once
     * they know their view hierarchy has been completely created.  The application
     * can't build state on top of the fragment's view until this method has
     * been called.
     *
     * @param view The View returned by {@link #onCreateView(LayoutInflater, ViewGroup, Bundle)}.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     * from a previous saved state as given here.
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
    }

    /**
     * Initializes the views and sets up event listeners.
     * This method finds the necessary UI elements by their IDs,
     * sets up the click listener for the scan button to navigate to the QR scanner fragment,
     * initializes Firebase Authentication and Firestore instances,
     * checks if a user is currently logged in and adjusts the visibility of UI elements accordingly,
     * loads user statistics if the user is logged in,
     * and loads the dish of the day information.
     *
     * @param view The root view of the fragment.
     */
    private void initViews(View view){
        // Initialize views
        cardUserStats = view.findViewById(R.id.cardUserStats);
        cardDishOfTheDay = view.findViewById(R.id.cardDishOfTheDay);
        btScan = view.findViewById(R.id.btScan);
        tvScannedDishes = view.findViewById(R.id.tvScannedDishes);
        //tvLikesCount = view.findViewById(R.id.tvLikesCount);
        tvComplaintCount = view.findViewById(R.id.tvComplaintCount);

        // Handle Scan Button
        btScan.setOnClickListener(v -> {
            loadFragment(new CustomCaptureFragment(), "QR Scanner");
        });

        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();
        db = FirebaseFirestore.getInstance();

        // Check if logged in
        if (currentUser == null) {
            cardUserStats.setVisibility(View.GONE);
            //cardNotifications.setVisibility(View.VISIBLE);
        } else {
            /*cardUserStats.setVisibility(View.VISIBLE);
            cardNotifications.setVisibility(View.GONE);*/
            TextView tvNotifications = view.findViewById(R.id.tvNotifications);
            tvNotifications.setText("Make sure to set your allergies correctly in the profile page!");

            loadUserStatistics();
        }

        // Load Dish of the Day
        loadDishOfTheDay();
    }


    /**
     * Loads a new fragment into the fragment container with custom animations and updates the toolbar title.
     *
     * @param fragment The fragment to load.
     * @param title    The title to set for the toolbar.
     */
    private void loadFragment(Fragment fragment, String title){
        // Open QR scanner
        FragmentTransaction transaction = getParentFragmentManager().beginTransaction();

        // Add custom animations
        transaction.setCustomAnimations(
                R.anim.enter_from_right,  // Enter animation for the new fragment
                R.anim.exit_to_left,      // Exit animation for the current fragment
                R.anim.enter_from_left,   // Enter animation for the current fragment when returning
                R.anim.exit_to_right      // Exit animation for the new fragment when returning
        );

        transaction.replace(R.id.fragment_container, fragment);
        transaction.addToBackStack(null);

        transaction.commitAllowingStateLoss();
        // Set the toolbar title to the fragment's title
        Objects.requireNonNull(((AppCompatActivity) requireActivity()).getSupportActionBar()).setTitle(title);
    }


    /**
     * Loads and displays the dish of the day.
     * Retrieves the dish ID from the Firebase Realtime Database and then fetches
     * the corresponding dish details from Firestore. Updates the UI elements (name, image, rating)
     * with the dish information. Sets up a click listener on the dish of the day card
     * to navigate to the detailed Dish Page Fragment when clicked.
     */
    private void loadDishOfTheDay() {
        if(getView() == null){
            return;
        }
        DatabaseReference dishOfTheDayRef = FirebaseDatabase.getInstance().getReference("dishOfTheDay");

        dishOfTheDayRef.get().addOnSuccessListener(snapshot -> {
            String dishId = snapshot.getValue(String.class);
            if (dishId != null) {
                FirebaseFirestore.getInstance().collection("dishes").document(dishId).get()
                        .addOnSuccessListener(document -> {
                            Dish dish = document.toObject(Dish.class);
                            if (dish != null) {
                                // Update UI
                                TextView tvDishName = requireView().findViewById(R.id.tvDishName);
                                ImageView ivDishOfTheDay = requireView().findViewById(R.id.ivDishOfTheDay);
                                RatingBar ratingBar = requireView().findViewById(R.id.ratingDishOfTheDay);

                                tvDishName.setText("Dish of the day: " + dish.getName());
                                Glide.with(requireContext()).load(dish.getImageUrl()).into(ivDishOfTheDay);
                                ratingBar.setRating(dish.getAverageRating());

                                // Handle Dish of the day click
                                cardDishOfTheDay.setOnClickListener(v -> {
                                    // Save scanned dish to SharedPreferences
                                    SharedPreferences preferences = requireContext().getSharedPreferences("AppPreferences", Context.MODE_PRIVATE);
                                    SharedPreferences.Editor editor = preferences.edit();
                                    editor.putString("lastScannedId", dishId);
                                    editor.apply();
                                    loadFragment(new DishPageFragment(), "Dish of the day");
                                });
                            }
                        });
            }
        });
    }

    /**
     * Loads user statistics from the database if a user is currently logged in.
     * This method fetches the count of scanned dishes, complaints filed, and likes received
     * by the current user and updates the corresponding UI elements.
     */
    private void loadUserStatistics() {
        if (currentUser != null) {
            fetchScannedDishesCount();
            fetchComplaintCount();
            //fetchLikesCount();
        }
    }

    /**
     * Fetches the count of scanned dishes for the current user from Firestore and updates the UI.
     * It retrieves the user document, checks for the "scannedDishes" field, and sets the text
     * of the {@code tvScannedDishes} TextView with the retrieved count.
     */
    private void fetchScannedDishesCount() {
        DocumentReference userRef = db.collection("users").document(currentUser.getUid());
        userRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists() && documentSnapshot.contains("scannedDishes")) {
                int scannedDishes = documentSnapshot.getLong("scannedDishes").intValue();
                tvScannedDishes.setText("Dishes scanned: " + scannedDishes);
            }
        });
    }

    /**
     * Fetches the number of complaints filed by the current user from Firestore
     * and updates the corresponding TextView.
     */
    private void fetchComplaintCount() {
        db.collection("complaints")
                .whereEqualTo("userID", currentUser.getUid())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int complaintCount = queryDocumentSnapshots.size();
                    tvComplaintCount.setText("Complaints filed: " + complaintCount);
                });
    }

    /*
     * Fetches the total number of likes received by the current user's comments
     * from the "comments" collection in Firestore.
     * Updates the {@link #tvLikesCount} TextView with the calculated total likes.
     */
    /*private void fetchLikesCount() {
        db.collection("comments")
                .whereEqualTo("userId", currentUser.getUid())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int totalLikes = 0;
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        if (document.contains("likeCount")) {
                            totalLikes += document.getLong("likeCount").intValue();
                        }
                    }
                    tvLikesCount.setText("Likes recieved: " + totalLikes);
                });
    }*/
}