package com.example.mudis;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.graphics.PorterDuff;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.zxing.ResultPoint;
import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

import java.util.List;
import java.util.Objects;

/**
 * A custom Fragment for handling QR code scanning using the zxing library.
 * This fragment manages the camera view, flash functionality, and navigation
 * upon successful QR code scanning. It also interacts with Firestore to fetch
 * dish information and update user scan counts.
 */
public class CustomCaptureFragment extends Fragment {

    private DecoratedBarcodeView barcodeScannerView; // View for scanning QR codes
    private ImageButton flashButton; // Button to toggle flash
    private boolean isFlashOn = false; // Flag to track flash state
    private CameraManager cameraManager; // Manager for camera operations
    private Vibrator vibrator; // Vibrator for feedback
    private String cameraId; // ID of the camera used for scanning
    private NavigationView navigationView; // Navigation view for handling menu items
    private MenuItem dishItem; // MenuItem representing the scanned dish

    /**
     * Called to have the fragment instantiate its user interface view.
     * This is optional, and non-graphical fragments can return null (which is the default implementation).
     * This will be called between onCreate(Bundle) and onActivityCreated(Bundle).
     *
     * @param inflater The LayoutInflater object that can be used to inflate
     * the view.
     * @param container If non-null, this is the parent view that the fragment's
     * UI should be attached to. The fragment should not add the view itself,
     * but this can be used to generate the LayoutParams of the view.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     * from a previous saved state as given here.
     *
     * @return Return the View for the fragment's UI, or null.
     */
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_custom_capture, container, false);

        Objects.requireNonNull(((AppCompatActivity) requireActivity()).getSupportActionBar()).setTitle("QR Scanner");

        initViews(view);

        // Request camera permission if needed
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 100);
        } else {
            startScanner();
        }

        return view;
    }

    /**
     * Initializes the views and components used in the fragment.
     * This includes finding the flash button, barcode scanner view, navigation view,
     * the menu item for scanned dishes, and the camera manager. It also sets up
     * the click listener for the flash button.
     *
     * @param view The root view of the fragment's layout.
     */
    private void initViews(View view) {
        flashButton = view.findViewById(R.id.custom_button);
        barcodeScannerView = view.findViewById(R.id.zxing_barcode_scanner);
        navigationView = requireActivity().findViewById(R.id.nav_view);
        dishItem = navigationView.getMenu().findItem(R.id.nav_scanned);
        cameraManager = (CameraManager) requireContext().getSystemService(Context.CAMERA_SERVICE);

        try {
            cameraId = cameraManager.getCameraIdList()[0]; // Use the first camera
        } catch (CameraAccessException e) {
            Log.e("camera", "CameraAccessException: " + e.getMessage());
        }

        flashButton.setOnClickListener(v -> toggleFlash());
    }

    /**
     * Starts the barcode scanner in continuous decode mode.
     * It sets up a callback to handle the results of the scan.
     * Upon a successful scan with non-null text, the scanner is paused
     * and the {@link #openDishPage(String)} method is called with the scanned text.
     */
    private void startScanner() {
        barcodeScannerView.decodeContinuous(new BarcodeCallback() {
            /**
             * Handles the result of a barcode scan.
             * If a barcode is successfully scanned and has text content,
             * pauses the scanner and opens the dish page corresponding to the scanned ID.
             *
             * @param result The result of the barcode scan.
             */
            @Override
            public void barcodeResult(BarcodeResult result) {
                if (result.getText() != null) {
                    barcodeScannerView.pause();
                    openDishPage(result.getText());
                }
            }

            /**
             * Not used in this implementation. Provides a list of potential result points during scanning.
             *
             * @param resultPoints A list of possible result points.
             */
            @Override
            public void possibleResultPoints(List<ResultPoint> resultPoints) {}
        });
    }

    /**
     * Toggles the flash (torch) of the camera on and off.
     * Updates the state of the flash button accordingly.
     */
    private void toggleFlash() {
        isFlashOn = !isFlashOn; // Toggle the flash state
        if (isFlashOn) {
            barcodeScannerView.setTorchOn(); // Turn on the flash
            // Change the color of the flash button
            flashButton.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.pastel));
            flashButton.setColorFilter(ContextCompat.getColor(requireContext(), R.color.red), PorterDuff.Mode.SRC_IN);
        } else {
            barcodeScannerView.setTorchOff(); // Turn off the flash
            // Change the color of the flash button
            flashButton.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.red));
            flashButton.setColorFilter(ContextCompat.getColor(requireContext(), R.color.pastel), PorterDuff.Mode.SRC_IN);
        }
    }

    /**
     * Opens the DishPageFragment for the given dish ID.
     * Fetches dish data from Firestore, notifies the user,
     * increments the user's scan counter, provides haptic feedback,
     * saves the scanned dish ID to SharedPreferences,
     * navigates to the DishPageFragment with custom animations,
     * updates the action bar title, and highlights the corresponding
     * item in the navigation view. If the dish ID is not found in
     * Firestore, a toast message is displayed.
     *
     * @param dishId The ID of the dish to open.
     */
    private void openDishPage(String dishId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference dishRef = db.collection("dishes").document(dishId);

        dishRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                // Notify the user
                Toast.makeText(getContext(), "Scan successful!", Toast.LENGTH_LONG).show();

                // Increment his scan count for stats
                incrementScanCounter();

                // Vibrate on successful scan
                VibratorManager vibratorManager = (VibratorManager) requireContext().getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = vibratorManager.getDefaultVibrator();
                VibrationEffect vibrationEffect = VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE);
                vibrator.vibrate(vibrationEffect);

                // Save scanned dish to SharedPreferences
                SharedPreferences preferences = requireContext().getSharedPreferences("AppPreferences", Context.MODE_PRIVATE);
                SharedPreferences.Editor editor = preferences.edit();
                editor.putString("lastScannedId", dishId);
                editor.apply();

                // Load DishPageFragment
                DishPageFragment dishPageFragment = new DishPageFragment();

                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();

                // Add custom animations
                transaction.setCustomAnimations(
                        R.anim.enter_from_right,  // Enter animation for the new fragment
                        R.anim.exit_to_left,      // Exit animation for the current fragment
                        R.anim.enter_from_left,   // Enter animation for the current fragment when returning
                        R.anim.exit_to_right      // Exit animation for the new fragment when returning
                );

                // Replace the current fragment with DishPageFragment
                transaction.replace(R.id.fragment_container, dishPageFragment);
                transaction.addToBackStack(null);

                transaction.commitAllowingStateLoss();

                // Set title
                Objects.requireNonNull(((AppCompatActivity) requireActivity()).getSupportActionBar()).setTitle("Scanned Dish");

                // Check dish menu item
                for (int i = 0; i < navigationView.getMenu().size(); i++) {
                    // Uncheck all items
                    MenuItem menuItem = navigationView.getMenu().getItem(i);
                    menuItem.setChecked(false);
                    View view = navigationView.findViewById(menuItem.getItemId());
                    if (view != null) view.setBackgroundColor(getResources().getColor(R.color.pastel));
                }

                dishItem.setChecked(true); // Check new item
                View view = navigationView.findViewById(dishItem.getItemId());
                view.setBackgroundColor(getResources().getColor(R.color.red));

            } else {
                Toast.makeText(getContext(), "Seems like that dish doesn't exist. Maybe try again?", Toast.LENGTH_LONG).show();
            }
        }).addOnFailureListener(e -> Log.e("Firestore", "Error fetching document", e));
    }

    /**
     * Increments the scan counter for the current authenticated user in Firestore.
     * If the user is logged in, it fetches the user document from the "users" collection.
     * It then checks if the "scannedDishes" field exists.
     * If the field does not exist, it initializes it to 1.
     * If the field exists, it increments the current value by 1.
     * Logs an error if the update fails.
     */
    private void incrementScanCounter() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            DocumentReference userRef = db.collection("users").document(currentUser.getUid());

            userRef.get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // Check if "scannedDishes" field exists
                    Long currentCount = documentSnapshot.getLong("scannedDishes");
                    if (currentCount == null) {
                        // Field does not exist, initialize it to 1
                        userRef.update("scannedDishes", 1);
                    } else {
                        // Field exists, increment the value
                        userRef.update("scannedDishes", currentCount + 1);
                    }
                }
            }).addOnFailureListener(e -> Log.e("Firestore", "Failed to update scan count", e));
        }
    }

    /**
     * Called when the fragment is visible to the user and actively running.
     * Resumes the barcode scanner view.
     */
    @Override
    public void onResume() {
        super.onResume();
        barcodeScannerView.resume();
    }

    /**
     * Called when the fragment is no longer in the foreground.
     * Pauses the barcode scanner to stop preview and scanning.
     */
    @Override
    public void onPause() {
        super.onPause();
        barcodeScannerView.pause();
    }
}
