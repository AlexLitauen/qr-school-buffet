package com.example.mudis;

import static android.content.Context.MODE_PRIVATE;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import android.os.Handler;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.request.target.Target;
import com.google.android.flexbox.AlignItems;
import com.google.android.flexbox.FlexDirection;
import com.google.android.flexbox.FlexboxLayoutManager;
import com.google.android.flexbox.JustifyContent;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A fragment that displays the user's profile information, including profile picture, username, and tabs for commentaries and complaints.
 * It allows users to manage their allergies and change their profile picture and username.
 */
public class UserProfileFragment extends Fragment implements View.OnClickListener {

    private static final int PICK_IMAGE_REQUEST = 1; // Request code for image selection
    private TabLayout tabLayout; // TabLayout for tabs
    private ViewPager2 viewPager; // ViewPager2 for displaying fragments
    private ProfilePagerAdapter profilePagerAdapter; // Adapter for ViewPager2
    private View logoutButton; // Logout button
    private View manageAllergiesButton; // Manage allergies button
    private ImageView ivProfileImage; // Profile image
    private TextView tvProfileName; // Profile name
    private ImageView ivEditIcon; // Edit icon
    private View loadingOverlay; // Loading overlay
    private RequestOptions requestOptions; // Request options for Glide
    private FirebaseUser currentUser; // Current user
    private ArrayList<String> userAllergies = new ArrayList<>(); // User allergies
    private ArrayList<String> availableAllergies = new ArrayList<>(); // Available allergies
    private UserAllergiesAdapter userAllergiesAdapter; // User allergies adapter
    private AvailableAllergiesAdapter availableAllergiesAdapter; // Available allergies adapter
    private static final List<String> ALL_ALLERGIES = Arrays.asList( // All allergies
            "Chicken", "Nuts", "Dairy", "Eggs", "Soy", "Wheat",
            "Gluten", "Fish", "Sesame", "Celery", "Legumes",
            "Potato", "Onion", "Mustard", "Spices"
    );

    /**
     * Called to inflate the fragment's user interface.
     *
     * @param inflater The LayoutInflater object that can be used to inflate views.
     * @param container The parent view that the fragment's UI should be attached to.
     * @param savedInstanceState If non-null, this fragment is being re-constructed from a previous saved state.
     * @return The View for the fragment's UI, or null.
     */
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_user_profile, container, false);

        // Set title in action bar
        Objects.requireNonNull(((AppCompatActivity) requireActivity()).getSupportActionBar()).setTitle("My Profile");

        initViews(view);

        return view;
    }

    /**
     * Initializes the views in the fragment's layout. This includes setting up the TabLayout and
     * ViewPager2 for displaying commentary and complaint lists, configuring click listeners for
     * the logout and manage allergies buttons, and initializing the profile image and name views.
     * It also sets up the loading overlay and initiates the process of loading the user's profile
     * data.
     *
     * @param view The root view of the fragment's layout.
     */
    private void initViews(View view) {
        // Initialize TabLayout and ViewPager2
        tabLayout = view.findViewById(R.id.tabLayout);
        viewPager = view.findViewById(R.id.viewPager);

        // Set up the ViewPager2 with the adapter
        profilePagerAdapter = new ProfilePagerAdapter(this);
        viewPager.setAdapter(profilePagerAdapter);

        // Hide the "My Commentaries" tab and make only "My Complaints" visible
        // by default, without allowing tab switching.
        tabLayout.setVisibility(View.GONE); // Hide the TabLayout
        viewPager.setCurrentItem(1); // Set the ViewPager to show the "My Complaints" tab (index 1)
        viewPager.setUserInputEnabled(false); // Disable swiping between tabs

        // Link TabLayout and ViewPager2
//        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
//            if (position == 0) {
//                tab.setText("My Commentaries");
//            } else {
//                tab.setText("My Complaints");
//            }
//        }).attach();

        // Handle logout button click
        logoutButton = view.findViewById(R.id.btLogout);
        logoutButton.setOnClickListener(this);

        // Handle manage allergies button click
        manageAllergiesButton = view.findViewById(R.id.btManage);
        manageAllergiesButton.setOnClickListener(this);

        // pfp and nickname
        tvProfileName = view.findViewById(R.id.tvProfileName);
        ivProfileImage = view.findViewById(R.id.ivProfileImage);
        ivEditIcon = view.findViewById(R.id.ivEditIcon);
        tvProfileName.setOnClickListener(this);
        ivProfileImage.setOnClickListener(this);
        ivEditIcon.setOnClickListener(this);


        // Reference the loading overlay
        loadingOverlay = view.findViewById(R.id.loadingOverlay);

        requestOptions = new RequestOptions()
                .dontAnimate() // Disable animation, to prevent premature view refreshes
                .dontTransform(); // Avoid transformation, to have full control over the image load process

        // Show loading spinner
        showLoading();

        // Display the user profile
        loadUserProfile();
    }

    /**
     * Handles click events for various views within the user profile fragment.
     * This includes the logout button, manage allergies button, profile image,
     * edit icon, and profile name (for changing username).
     *
     * @param v The View that was clicked.
     */
    @Override
    public void onClick(View v)
    {
        if(v == logoutButton) {
            // Inform the user with toast
            Toast.makeText(getContext(), "Logged out!", Toast.LENGTH_SHORT);

            FirebaseAuth.getInstance().signOut(); // Log out from Firebase

            // Clear login state from SharedPreferences
            SharedPreferences sharedPreferences = getActivity().getSharedPreferences("UserPreferences", MODE_PRIVATE);
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putBoolean("isLoggedIn", false);
            editor.apply();

            // Redirect to home
            Intent homeIntent = new Intent(getActivity(), HomeActivity.class);
            startActivity(homeIntent);
            getActivity().finish();
        }
        else if(v == manageAllergiesButton) {
            showManageAllergiesPopup();
        }
        else if(v == ivProfileImage || v == ivEditIcon){
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        }
        else if(v == tvProfileName) {
            showChangeUsernameDialog();
        }
    }

    /**
     * Displays a popup dialog to manage user allergies.
     * The popup allows the user to view their current allergies and select from available allergies.
     * Changes are saved to the user's profile in Firestore.
     */
    private void showManageAllergiesPopup() {
        // Inflate the popup layout
        View popupView = LayoutInflater.from(getContext()).inflate(R.layout.popup_manage_allergies, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setView(popupView);
        AlertDialog dialog = builder.create();

        // Initialize views
        RecyclerView userAllergiesRV = popupView.findViewById(R.id.rv_user_allergies);
        RecyclerView availableAllergiesRV = popupView.findViewById(R.id.rv_available_allergies);
        View saveButton = popupView.findViewById(R.id.btSave);

        // Fetch user allergies and available allergies
        fetchUserAllergies(currentUser.getUid(), userAllergies, () -> {
            fetchAvailableAllergies(ALL_ALLERGIES, userAllergies, availableAllergies);

            // User Allergies FlexBox (More beautiful RecyclerView)
            FlexboxLayoutManager userFlexBoxLayoutManager = new FlexboxLayoutManager(getContext());
            userFlexBoxLayoutManager.setFlexDirection(FlexDirection.ROW); // Items flow horizontally
            userFlexBoxLayoutManager.setJustifyContent(JustifyContent.CENTER); // Center items vertically
            userFlexBoxLayoutManager.setAlignItems(AlignItems.CENTER); // Center items horizontally

            // Available Allergies FlexBox
            FlexboxLayoutManager availableFlexBoxLayoutManager = new FlexboxLayoutManager(getContext());
            availableFlexBoxLayoutManager.setFlexDirection(FlexDirection.ROW); // Items flow horizontally
            availableFlexBoxLayoutManager.setJustifyContent(JustifyContent.CENTER); // Center items vertically
            availableFlexBoxLayoutManager.setAlignItems(AlignItems.CENTER); // Center items horizontally

            // Declare adapters as final variables outside to ensure they can be accessed and updated
            final UserAllergiesAdapter[] userAllergiesAdapter = new UserAllergiesAdapter[1];
            final AvailableAllergiesAdapter[] availableAllergiesAdapter = new AvailableAllergiesAdapter[1];

            // Inside the fetch logic
            userAllergiesAdapter[0] = new UserAllergiesAdapter(userAllergies, allergen -> {
                // Add to available list and remove from user's list
                availableAllergies.add(allergen);
                userAllergies.remove(allergen);
                availableAllergiesAdapter[0].notifyDataSetChanged();
                userAllergiesAdapter[0].notifyDataSetChanged();
            });

            availableAllergiesAdapter[0] = new AvailableAllergiesAdapter(availableAllergies, allergen -> {
                // Add to user's list and remove from available list
                userAllergies.add(allergen);
                availableAllergies.remove(allergen);
                availableAllergiesAdapter[0].notifyDataSetChanged();
                userAllergiesAdapter[0].notifyDataSetChanged();
            });

            // RecyclerView setup
            userAllergiesRV.setLayoutManager(userFlexBoxLayoutManager);
            userAllergiesRV.setAdapter(userAllergiesAdapter[0]);

            availableAllergiesRV.setLayoutManager(availableFlexBoxLayoutManager);
            availableAllergiesRV.setAdapter(availableAllergiesAdapter[0]);

            // Save Button
            saveButton.setOnClickListener(v -> {
                saveUserAllergies(
                        currentUser.getUid(),
                        userAllergies,
                        new OnSaveCompleteListener() {
                            @Override
                            public void onSuccess() {
                                Toast.makeText(getContext(), "Allergies saved successfully!", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                            }

                            @Override
                            public void onFailure(Exception e) {
                                Toast.makeText(getContext(), "Failed to save allergies: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                );
            });


            // Set custom background for the dialog
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }

            dialog.show();
        });
    }


    /**
     * Filters the list of all available allergies to identify those not already selected by the user.
     * The resulting list of available allergies is stored in the provided {@code availableAllergies} list.
     *
     * @param allAllergies       A list containing all possible allergy options.
     * @param userAllergies      A list containing the allergies currently selected by the user.
     * @param availableAllergies An empty list that will be populated with the allergies from {@code allAllergies}
     *                           that are not present in {@code userAllergies}. This list will be cleared
     *                           before adding available allergies.
     */
    private void fetchAvailableAllergies(List<String> allAllergies, List<String> userAllergies,
                                         List<String> availableAllergies) {
        availableAllergies.clear();
        availableAllergies.addAll(allAllergies);
        availableAllergies.removeAll(userAllergies);
    }

    /**
     * Fetches the user's allergies from Firestore.
     *
     * @param userId        The unique ID of the user whose allergies are to be fetched.
     * @param userAllergies A mutable list to store the fetched allergies. This list will be cleared and populated with the user's allergies.
     * @param onComplete    A Runnable to be executed when the fetch operation is complete, regardless of success or failure.
     */
    private void fetchUserAllergies(String userId, List<String> userAllergies, Runnable onComplete) {
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists() && documentSnapshot.contains("allergies")) {
                        List<String> allergies = (List<String>) documentSnapshot.get("allergies");
                        if (allergies != null) {
                            userAllergies.clear();
                            userAllergies.addAll(allergies);
                        }
                    }
                    onComplete.run(); // Notify completion
                })
                .addOnFailureListener(e -> {
                    Log.e("FetchUserAllergies", "Error fetching user allergies", e);
                    onComplete.run(); // Still notify to avoid blocking
                });
    }

    /**
     * Saves the user's allergies to Firestore.
     *
     * @param userId        The ID of the user.
     * @param userAllergies The list of allergies to save for the user.
     * @param listener      A listener to be notified upon completion of the save operation.
     */
    public void saveUserAllergies(String userId, List<String> userAllergies, OnSaveCompleteListener listener) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference userRef = db.collection("users").document(userId);

        userRef.update("allergies", userAllergies)
                .addOnSuccessListener(aVoid -> listener.onSuccess())
                .addOnFailureListener(e -> {
                    Log.e("SaveUserAllergies", "Error saving user allergies", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Interface for handling the completion of a save operation.
     */
    public interface OnSaveCompleteListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    /**
     * Displays a dialog box to allow the user to change their username.
     * The dialog includes an input field for the new username and buttons to save or cancel.
     * If the user enters a non-empty username and clicks "Save", the {@link #updateUsernameInDatabase(String)}
     * method is called to update the username in the database.
     * The dialog buttons are styled with a specific color.
     */
    private void showChangeUsernameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Change Username");

        // Create an EditText input field
        final EditText input = new EditText(requireContext());
        input.setHint("Enter new username");
        builder.setView(input);

        // Set positive and negative buttons
        builder.setPositiveButton("Save", (dialog, which) -> {
            String newUsername = input.getText().toString().trim();
            if (!newUsername.isEmpty()) {
                updateUsernameInDatabase(newUsername);
            } else {
                Toast.makeText(getContext(), "Username cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();

        // Change button colors
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(requireContext(), R.color.red));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(requireContext(), R.color.red));
    }

    /**
     * Updates the user's nickname in the Firestore database.
     * Retrieves the current user's UID and updates the "nickname" field in their
     * corresponding document in the "users" collection. Displays a Toast message
     * indicating the success or failure of the update and updates the username in the UI.
     *
     * @param newUsername The new username to set for the current user.
     */
    private void updateUsernameInDatabase(String newUsername) {
        if (currentUser != null) {
            String userId = currentUser.getUid();
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(userId)
                    .update("nickname", newUsername)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(getContext(), "Username updated successfully!", Toast.LENGTH_SHORT).show();
                        // Update the username in the UI
                        tvProfileName.setText(newUsername);
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(getContext(), "Failed to update username. Try again.", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    /**
     * Loads the user's profile data (nickname and profile image) from Firestore and updates
     * the corresponding UI elements. It also handles the loading and displaying of the profile
     * image using Glide, including placeholder and error handling. A loading spinner is
     * shown during the data fetching and image loading process and hidden upon completion
     * or failure. If the user is not logged in, a warning is logged.
     */
    public void loadUserProfile() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String uid = currentUser.getUid(); // Use UID to reference the user document

            // Fetch the user document using the UID as the document ID
            DocumentReference userRef = db.collection("users").document(uid);

            userRef.get().addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                @Override
                public void onSuccess(DocumentSnapshot documentSnapshot) {
                    if (documentSnapshot.exists()) {
                        // Retrieve the user details
                        String nickname = documentSnapshot.getString("nickname");
                        String profileImageUrl = documentSnapshot.getString("profileImageUrl");

                        // Update the UI with the user's profile data
                        if (nickname != null) {
                            tvProfileName.setText(nickname);
                        }

                        if (profileImageUrl != null && !profileImageUrl.isEmpty() &&!profileImageUrl.equals("default_url_or_empty")) {
                            // Load the profile image using Glide (not a method due to the hideLoading() nesting
                            Glide.with(getContext())
                                    .load(profileImageUrl)
                                    .placeholder(R.drawable.profile_placeholder)  // Placeholder while loading
                                    .error(R.drawable.profile_placeholder)    // Default image if an error occurs
                                    .circleCrop() // Crop the image to a circle
                                    .listener(new RequestListener<Drawable>() { // Glide load success listener
                                        // (optional, only needed for correct hideloading() timing because glide runs in the background)
                                        @Override
                                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {

                                            // Hide loading spinner even if the image fails to load
                                            hideLoading();

                                            Log.e("Glide", "Image load failed", e);
                                            return false; // Return false to allow Glide to handle the error by itself
                                        }

                                        @Override
                                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {

                                            hideLoading();

                                            return false; // Let Glide handle the image setting
                                        }
                                    })
                                    .into(ivProfileImage);

                            // Hide loading spinner on image put success
                            hideLoading();
                        }
                        else {
                            ivProfileImage.setImageResource(R.drawable.profile_placeholder);
                            // Hide loading spinner on no image found
                            hideLoading();
                        }

                    } else {
                        // Handle the case where the document does not exist
                        Log.d("ProfileFragment", "No such document");
                        // Hide loading spinner on no document
                        hideLoading();
                    }
                }
            }).addOnFailureListener(new OnFailureListener() {
                @Override
                public void onFailure(@NonNull Exception e) {
                    Log.w("ProfileFragment", "Error fetching document", e);
                    // Hide loading spinner on failure
                    hideLoading();
                }
            });
        } else {
            // No user
            Log.w("ProfileFragment", "User is not logged in.");
            hideLoading();
        }
    }

    /**
     * Handles the result of an activity started with {@code startActivityForResult}.
     * Specifically, this method processes the result of picking an image from the gallery.
     * If an image was successfully picked, it retrieves the image URI, shows a loading spinner,
     * and initiates the process of uploading the image to Firebase Storage.
     *
     * @param requestCode The integer request code originally supplied to startActivityForResult(),
     *                    allowing you to identify who this result came from.
     * @param resultCode  The integer result code returned by the child activity through its setResult().
     * @param data        An Intent, which can return result data to the caller (various data can be attached
     *                    as extras).
     */
    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == getActivity().RESULT_OK && data != null && data.getData() != null) {
            Uri imageUri = data.getData();

            showLoading();

            // Upload the image to Firebase Storage
            uploadImageToStorage(imageUri);

        }
    }

    /**
     * Uploads the selected image to Firebase Storage and saves the download URL in Firestore.
     * The image is stored in a directory named "profileImages" with the user's UID as the filename.
     * After successful upload, the download URL is retrieved and saved in the user's document
     * in the "users" collection in Firestore under the field "profileImageUrl".
     * A loading spinner is shown during the upload process and hidden upon successful
     * update of the profile image URL in Firestore or if there's an error during upload.
     *
     * @param imageUri The Uri of the image selected by the user.
     */
    private void uploadImageToStorage(Uri imageUri) {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Reference to Firebase Storage
        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference storageRef = storage.getReference();
        StorageReference profileImageRef = storageRef.child("profileImages/" + userId + ".jpg");

        // Upload the file to Firebase Storage
        profileImageRef.putFile(imageUri)
                .addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
                    @Override
                    public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                        // Get the download URL
                        profileImageRef.getDownloadUrl().addOnSuccessListener(new OnSuccessListener<Uri>() {
                            @Override
                            public void onSuccess(Uri downloadUri) {
                                // Show loading spinner
                                showLoading();

                                // Save the download URL in Firestore
                                saveProfileImageUrlToFirestore(downloadUri.toString());
                            }
                        });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e("UserProfileFragment", "Error uploading image", e);
                    }
                });
    }

    /**
     * Saves the provided download URL of the profile image to the user's document in Firestore.
     * After successfully updating Firestore, it loads the new image into the profile ImageView
     * using Glide and hides the loading spinner.
     *
     * @param downloadUrl The download URL of the profile image from Firebase Storage.
     */
    private void saveProfileImageUrlToFirestore(String downloadUrl) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Update Firestore with the new profile image URL
        Map<String, Object> updates = new HashMap<>();
        updates.put("profileImageUrl", downloadUrl);

        db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Log.d("UserProfileFragment", "Profile image URL updated successfully in Firestore");

                        // Immediately update the ImageView with the new image using Glide
                        // (not a direct upload of user's image to ImageView because of the required .circleCrop() method)
                        Glide.with(getContext())
                                .load(downloadUrl)
                                .placeholder(R.drawable.profile_placeholder)  // Placeholder while loading
                                .error(R.drawable.profile_placeholder)    // Default image if an error occurs
                                .circleCrop() // Crop the image to a circle
                                .listener(new RequestListener<Drawable>() { // Glide load success listener
                                    // (optional, only needed for correct hideloading() timing because glide runs in the background)
                                    @Override
                                    public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {

                                        // Hide loading spinner even if the image fails to load
                                        hideLoading();

                                        Log.e("Glide", "Image load failed", e);
                                        return false; // Return false to allow Glide to handle the error by itself
                                    }

                                    @Override
                                    public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {

                                        hideLoading();

                                        return false; // Let Glide handle the image setting
                                    }
                                })
                                .into(ivProfileImage);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.w("UserProfileFragment", "Error updating profile image URL in Firestore", e);
                        hideLoading();
                    }
                });
    }


    /**
     * Shows the loading spinner overlay.
     * This makes the loading overlay View visible.
     */
    private void showLoading() {
        loadingOverlay.setVisibility(View.VISIBLE);
    }

    /**
     * Hides the loading overlay (spinner) by setting its visibility to GONE.
     * This method should be called when an asynchronous operation that required
     * the loading indicator is completed.
     */
    private void hideLoading() {
        loadingOverlay.setVisibility(View.GONE);
    }
}