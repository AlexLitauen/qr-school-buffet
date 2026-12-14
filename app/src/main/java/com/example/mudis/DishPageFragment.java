package com.example.mudis;

import static android.content.Intent.getIntent;
import static android.os.VibrationEffect.DEFAULT_AMPLITUDE;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.VibrationEffect;
import android.os.VibratorManager;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * A {@link Fragment} subclass for displaying details of a specific dish, including comments and ratings.
 * It also provides functionality for users to submit ratings, view allergen information, and file complaints.
 */
public class DishPageFragment extends Fragment implements View.OnClickListener{

    //private RecyclerView rvCommentaries; // RecyclerView for displaying comments
    //private CommentAdapter commentAdapter; // Adapter for the RecyclerView
    //private ArrayList<Comment> commentList; // List of comments
    private ImageView ivDishImage; // ImageView for the dish image
    private TextView tvDishPrice, tvDishDescription, tvDishName; // TextViews for displaying dish details
    private RatingBar rbUserRating; // RatingBar for the user's rating
    private RatingBar rbDishRating; // RatingBar for the dish's rating
    private TextView tvRating, tvRatingCount; // TextViews for displaying ratings
    private Button btAllergies, btComplaint, btAddToCart; // Buttons for viewing allergies and submitting complaints
    private ImageView ivVegan; // ImageView for indicating if the dish is vegan
    private Dish dish; // The dish object to display
    private FirebaseUser currentUser; // The current user
    private FirebaseFirestore db; // Firebase Firestore database
    private RatingBar.OnRatingBarChangeListener ratingBarChangeListener; // Listener for rating changes
    private static final int PICK_IMAGE_REQUEST = 1; // Request code for image selection
    private Uri selectedImageUri = null; // URI of the selected image
    private String dishId; // ID of the dish
    private AlertDialog allergyDialog; // Dialog for displaying allergies
    private AlertDialog complaintDialog; // Dialog for submitting complaints
    private ArrayList<String> userAllergies = new ArrayList<>(); // List of user's allergies

    /**
     * Called to have the fragment instantiate its user interface view.
     * This is optional, and non-graphical fragments can return null (which is the default implementation).
     * This will be called between {@link #onCreate(Bundle)} and {@link #onActivityCreated(Bundle)}.
     * <p>A default implementation returns a new LayoutInflater connecting to this fragment's context
     * and an empty ViewGroup to use as the parent for the returned view.
     *
     * @param inflater The LayoutInflater object that can be used to inflate
     *                      any views in the fragment,
     * @param container If non-null, this is the parent view that the fragment's UI will be attached to.
     *                      The fragment should not add the view itself, but this can be used to generate
     *                      the LayoutParams for the view.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     *                      from a previous saved state as given here.
     * @return Return the View for the fragment's UI, or null.
     */
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_dish_page, container, false);

        // Load dish id from the sp
        SharedPreferences preferences = getActivity().getSharedPreferences("AppPreferences", Context.MODE_PRIVATE);
        dishId = preferences.getString("lastScannedId", null);

        // Convert the document snapshot to a Dish object using the parsed id
        db = FirebaseFirestore.getInstance();
        assert dishId != null;
        DocumentReference dishRef = db.collection("dishes").document(dishId);

        // Load dish details
        dishRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                dish = documentSnapshot.toObject(Dish.class);
                // Once dish is set, load dish info
                loadDishInfo(view);

            } else {
                Log.d("dishload", "No such document");
            }
        }).addOnFailureListener(e -> {
            Log.d("dishload", "Error getting documents: ", e);
        });

        return view;
    }

    /**
     * Loads and displays information about the dish including name, image, price,
     * description, vegan status, ratings, and comments. It also sets up listeners
     * for user interactions such as rating the dish, viewing allergies, and
     * submitting complaints.
     *
     * @param view The root view of the fragment's layout.
     */
    private void loadDishInfo(View view) {
        // Load dish details
        db = FirebaseFirestore.getInstance();
        tvDishName = view.findViewById(R.id.tvDishName);
        tvDishName.setText(dish.getName());
        ivDishImage = view.findViewById(R.id.ivDishImage);
        Glide.with(this).load(dish.getImageUrl()).into(ivDishImage);
        tvDishPrice = view.findViewById(R.id.tvDishPrice);
        tvDishPrice.setText("Price: ₪" + dish.getPrice());
        tvDishDescription = view.findViewById(R.id.tvDishDescription);
        tvDishDescription.setText(dish.getDescription());
        ivVegan = view.findViewById(R.id.ivVegan);
        Log.d("vegan", String.valueOf(dish.getIsVegan()));
        ivVegan.setVisibility(dish.getIsVegan() ? View.VISIBLE : View.GONE);

        // Load rating
        rbUserRating = view.findViewById(R.id.rbUserRating);
        rbDishRating = view.findViewById(R.id.rbDishRating);
        tvRating = view.findViewById(R.id.tvRating);
        tvRatingCount = view.findViewById(R.id.tvRatingCount);
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        // Load user rating and total rating
        loadRatings();

        // Set up RatingBar change listener
        ratingBarChangeListener = (ratingBar, rating, fromUser) -> {
            if (fromUser) {  // Only proceed if the rating change was from the user
                if (currentUser != null) {
                    submitRating(rating);
                } else {
                    Toast.makeText(getContext(), "Please log in to submit a rating.", Toast.LENGTH_SHORT).show();
                    ratingBar.setRating(0); // Reset to 0 if user not logged in
                }
            }
        };

        // Attach the listener to the RatingBar
        rbUserRating.setOnRatingBarChangeListener(ratingBarChangeListener);

        // Initialize the RecyclerView and set its layout manager
        /*rvCommentaries = view.findViewById(R.id.rvCommentaries);
        rvCommentaries.setLayoutManager(new LinearLayoutManager(getContext()));

        // Initialize the comments list and adapter
        commentList = new ArrayList<>();
        commentAdapter = new CommentAdapter(commentList, getContext(), dish.getDishId());
        rvCommentaries.setAdapter(commentAdapter);

        // Load comments from the database and update the recyclerview
        loadComments();

        commentAdapter.notifyDataSetChanged();*/

        // View allergies button
        btAllergies = view.findViewById(R.id.btAllergies);
        btAllergies.setOnClickListener(this);

        // Send complaint button
        btComplaint = view.findViewById(R.id.btComplaint);
        btComplaint.setOnClickListener(this);

        // Add to cart button
        btAddToCart = view.findViewById(R.id.btAddToCart);
        btAddToCart.setOnClickListener(this);

        // Check if user is allergic to dish
        if(currentUser != null) {
            fetchUserAllergies(currentUser.getUid(), userAllergies, () ->
                    checkUserAllergies(userAllergies, dish.getAllergies()));
        }
    }

    /**
     * Checks if the user has any allergies that match the allergens in the dish.
     * If there are matching allergens, it shows an allergy warning dialog.
     *
     * @param userAllergies The list of allergies the user has.
     * @param dishAllergens The list of allergens present in the dish.
     */
    private void checkUserAllergies(List<String> userAllergies, List<String> dishAllergens) {
        List<String> matchingAllergens = new ArrayList<>();

        // Check if user has any allergies that match the dish's allergens
        for (String allergen : dishAllergens) {
            if (userAllergies.contains(allergen)) {
                matchingAllergens.add(allergen);
            }
        }

        // Show warning dialog if there are matching allergens
        if (!matchingAllergens.isEmpty()) {
            showAllergyWarningDialog(matchingAllergens);
        }
    }

    /**
     * Displays an AlertDialog warning the user about matching allergens found in the dish based on their profile.
     *
     * @param matchingAllergens A list of strings representing the allergens in the dish
     *                          that the user is allergic to.
     */
    private void showAllergyWarningDialog(List<String> matchingAllergens) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Allergy Warning");
        builder.setMessage("You are allergic to: " + TextUtils.join(", ", matchingAllergens) +
                ". Please check the allergen list for more details.");
        builder.setPositiveButton("OK", (dialog, which) -> dialog.dismiss());
        AlertDialog dialog = builder.create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(requireContext(), R.color.red));
    }

    /**
     * Fetches the current user's allergy list from Firestore.
     *
     * @param userId The ID of the user whose allergies to fetch.
     * @param userAllergies A mutable list to store the fetched allergies. This list will be cleared
     *                      and repopulated with the fetched allergies.
     * @param onComplete A {@link Runnable} to be executed when the fetch operation is complete,
     *                   regardless of success or failure.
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

    /*
     * Loads comments for the current dish from Firestore.
     * The comments are filtered by the dish ID and ordered by like count in descending order.
     * The loaded comments are added to the {@link #commentList} and the {@link #commentAdapter} is notified of the data change.
     */
    /*private void loadComments() {

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("comments")
                .whereEqualTo("dishId", dish.getDishId())
                .orderBy("likeCount", Query.Direction.DESCENDING)  // Sorts by like count
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        commentList.clear();
                        for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                            Comment comment = document.toObject(Comment.class);
                            if (comment != null) {
                                comment.setId(document.getId()); // Ensure comment ID is set
                                commentList.add(comment);
                                commentAdapter.notifyDataSetChanged();
                            }
                        }
                        Log.d("comments", "Comments loaded: " + commentList.size());
                    } else {
                        Log.d("comments", "No comments found in the database.");
                    }
                })
                .addOnFailureListener(e -> Log.e("Debug", "Firestore query failed", e));
    }*/


    /**
     * Loads the current dish's average rating and rating count from the `dish` object
     * and displays them in the corresponding TextViews and RatingBar.
     * It then attempts to load the logged-in user's individual rating from Firestore
     * for the current dish and updates the user's RatingBar accordingly.
     * If the user is not logged in or has not rated the dish, the user's RatingBar is set to 0.
     */
    private void loadRatings() {
        // Load current rating details from the Dish object
        tvRating.setText(String.format(Locale.ENGLISH, "%.2g", dish.getAverageRating()));
        tvRatingCount.setText(String.format(Locale.ENGLISH, "(%d)", dish.getRatingCount()));
        rbDishRating.setRating(dish.getAverageRating());

        // Load the user's individual rating from Firestore if the user is logged in
        if (currentUser != null) {
            DocumentReference dishRef = db.collection("dishes").document(dish.getDishId());

            dishRef.get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // Fetch the ratings map from Firestore for the specific dish
                    Map<String, Object> ratingsMap = (Map<String, Object>) documentSnapshot.get("ratings");

                    if (ratingsMap != null && ratingsMap.containsKey(currentUser.getUid())) {
                        // Get the user's rating from the map
                        Double userRatingDouble = (Double) ratingsMap.get(currentUser.getUid());
                        float userRating = userRatingDouble != null ? userRatingDouble.floatValue() : 0;
                        rbUserRating.setRating(userRating);  // Set user's rating in the UI
                    } else {
                        rbUserRating.setRating(0);  // Default to 0 if user hasn't rated
                    }
                }
            }).addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Error loading user rating.", Toast.LENGTH_SHORT).show();
            });
        }
    }

    /**
     * Submits the user's rating for the current dish to Firestore.
     * This method uses a Firestore transaction to ensure atomicity
     * when updating the dish's total rating, rating count, and individual user ratings.
     * It also updates the local Dish object and the UI after successful submission.
     *
     * @param rating The rating (as a float) provided by the user.
     */
    private void submitRating(float rating) {
        DocumentReference dishRef = db.collection("dishes").document(dish.getDishId());

        db.runTransaction(transaction -> {
            // Fetch the dish document (for totalRating and ratingCount)
            DocumentSnapshot dishSnapshot = transaction.get(dishRef);
            float totalRating = 0;
            int ratingCount = 0;
            Map<String, Object> ratingsMap = new HashMap<>();

            if (dishSnapshot.exists()) {
                totalRating = dishSnapshot.getDouble("totalRating") != null ? dishSnapshot.getDouble("totalRating").floatValue() : 0;
                ratingCount = dishSnapshot.getLong("ratingCount") != null ? dishSnapshot.getLong("ratingCount").intValue() : 0;
                ratingsMap = (Map<String, Object>) dishSnapshot.get("ratings"); // Load current ratings
                if (ratingsMap == null) {
                    ratingsMap = new HashMap<>();
                }
            }

            // Fetch the users' rating map
            float previousUserRating = ratingsMap.containsKey(currentUser.getUid()) ?
                    ((Double) ratingsMap.get(currentUser.getUid())).floatValue() : 0;

            // Update total rating and rating count
            float newTotalRating = totalRating - previousUserRating + rating;
            if (previousUserRating == 0) {
                ratingCount += 1; // Increment count only if it's a new rating
            }

            // Update ratings map with the new rating
            ratingsMap.put(currentUser.getUid(), rating);

            // Update the dish's totalRating, ratingCount, and ratings map
            transaction.update(dishRef, "totalRating", newTotalRating,
                            "ratingCount", ratingCount,
                                                "ratings", ratingsMap);

            // Update local dish object
            dish.setTotalRating(newTotalRating);
            dish.setRatingCount(ratingCount);

            return null;
        }).addOnSuccessListener(aVoid -> {
            // Update UI with new rating

            // Temporarily remove listener before setting the rating
            rbUserRating.setOnRatingBarChangeListener(null);
            rbUserRating.setRating(rating);  // Set rating programmatically
            rbUserRating.setOnRatingBarChangeListener(ratingBarChangeListener);  // Reattach the listener

            tvRating.setText(String.format(Locale.ENGLISH, "%.2g", dish.getAverageRating()));
            tvRatingCount.setText(String.format(Locale.ENGLISH, "(%d)", dish.getRatingCount()));
            rbDishRating.setRating(dish.getAverageRating());
            Toast.makeText(getContext(), "Rating submitted!", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> {
            Toast.makeText(getContext(), "Failed to submit rating. Please try again.", Toast.LENGTH_SHORT).show();
        });
    }

    /**
     * Handles click events for the views on the dish page.
     * Handles clicks on the allergy and complaint buttons.
     *
     * @param v The view that was clicked.
     */
    @Override
    public void onClick(View v) {
        if (v == btAllergies) {
            showAllergyPopup(); // Show the allergy popup
        }
        else if(v == btComplaint) {
            showComplaintPopup(); // Show the complaint popup
        }
        else if(v == btAddToCart){
            if (dish != null) {
                SharedPrefCartHelper.addDishToCart(requireContext(), dish.getDishId());
            }
        }
    }
    /**
     * Displays a pop-up dialog showing the allergy information for the current dish.
     * If the dish has no allergies, a message is displayed.
     * If the dish has allergies, they are displayed in a RecyclerView.
     * The dialog can be dismissed by clicking a close button or by clicking outside the dialog.
     */
    private void showAllergyPopup() {
        // Inflate the custom layout for allergies pop-up
        View allergyPopupView = LayoutInflater.from(getContext()).inflate(R.layout.popup_allergies, null);
        TextView tvAllergyMessage = allergyPopupView.findViewById(R.id.tvAllergyMessage);
        RecyclerView rvAllergies = allergyPopupView.findViewById(R.id.rvAllergies);
        ImageView btCloseAllergies = allergyPopupView.findViewById(R.id.btCloseAllergies);

        // Check if the dish has any allergies
        if (dish.getAllergies().isEmpty()) {
            // Display message if no allergens are present
            tvAllergyMessage.setText("This dish is allergen-free!");
            rvAllergies.setVisibility(View.GONE); // Hide RecyclerView
        } else {
            // Display the list of allergens in RecyclerView
            tvAllergyMessage.setVisibility(View.GONE); // Hide message
            rvAllergies.setLayoutManager(new LinearLayoutManager(getContext()));
            AllergyAdapter allergyAdapter = new AllergyAdapter(userAllergies, dish.getAllergies());
            rvAllergies.setAdapter(allergyAdapter);
        }

        // Build and display the pop-up dialog
        allergyDialog = new AlertDialog.Builder(getContext())
                .setView(allergyPopupView)
                .setCancelable(true)
                .create();

        // Dismiss the dialog when "X" button is clicked
        btCloseAllergies.setOnClickListener(view -> allergyDialog.dismiss());

        // Set custom background for the dialog
        if (allergyDialog.getWindow() != null) {
            allergyDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        allergyDialog.show();
    }
    /**
     * Displays a popup dialog for submitting a complaint.
     * This dialog allows the user to enter a complaint title, text, select a complaint type
     * (either general or related to a specific dish), and optionally attach a photo.
     * The complaint is then submitted to the database.
     */
    private void showComplaintPopup() {
        // Inflate the complaint layout
        View complaintView = LayoutInflater.from(getContext()).inflate(R.layout.fragment_complaint, null);

        // Initialize views in the popup layout

        ImageView ivComplaintPhoto = complaintView.findViewById(R.id.ivComplaintPhoto);
        // Initially, set the tint to white
        ivComplaintPhoto.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);

        // Initialize other views
        EditText etComplaintTitle = complaintView.findViewById(R.id.etComplaintTitle);
        EditText etComplaintText = complaintView.findViewById(R.id.etComplaintText);
        Spinner spinnerComplaintType = complaintView.findViewById(R.id.spinnerComplaintType);
        ImageView btCloseComplaint = complaintView.findViewById(R.id.btCloseAllergies);
        View btSendComplaint = complaintView.findViewById(R.id.btSendComplaint);

        // Set up the spinner with dish-specific and general options
        getDishOptions(dishOptions -> {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
                    android.R.layout.simple_spinner_item, dishOptions);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerComplaintType.setAdapter(adapter);
        });

        // Open gallery to pick a photo when the ImageView is clicked
        ivComplaintPhoto.setOnClickListener(v -> openGallery());

        // Close the popup when the close button is clicked
        btCloseComplaint.setOnClickListener(v -> complaintDialog.dismiss());

        // Handle complaint submission
        btSendComplaint.setOnClickListener(v -> {
            String title = etComplaintTitle.getText().toString().trim();
            String text = etComplaintText.getText().toString().trim();
            String type = spinnerComplaintType.getSelectedItem().toString();

            if (title.isEmpty() || text.isEmpty()) {
                Toast.makeText(getContext(), "Please fill in all fields.", Toast.LENGTH_SHORT).show();
            }
            else {
                // Submit the complaint to the database
                submitComplaint(title, text, type, selectedImageUri);
                // Notify user and close popup
                Toast.makeText(getContext(), "Complaint submitted!", Toast.LENGTH_SHORT).show();
                complaintDialog.dismiss();
            }
        });

        // Build and display the pop-up dialog
        complaintDialog = new AlertDialog.Builder(getContext())
                .setView(complaintView)
                .setCancelable(true)
                .create();

        // Set custom background for the dialog
        if (complaintDialog.getWindow() != null) {
            complaintDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        complaintDialog.show();
    }

    /**
     * Opens the gallery application on the device to allow the user to pick an image.
     * The selected image will be returned as a result to the fragment's
     * {@link #onActivityResult(int, int, Intent)} method.
     */
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    /**
     * Handles the result of the activity started for picking an image.
     * If an image is successfully selected, it loads the image, scales it
     * to fit the ImageView in the complaint dialog, and sets it.
     *
     * @param requestCode The integer request code originally supplied to startActivityForResult(),
     *                    allowing you to identify who this result came from.
     * @param resultCode  The integer result code returned by the child activity through its setResult().
     * @param data        An Intent, which can return result data to the caller (various data can be attached to Intent "extras").
     */
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            selectedImageUri = data.getData();
            // Get the image size and scale it down to fit in memory
            ImageView ivComplaintPhoto = complaintDialog.findViewById(R.id.ivComplaintPhoto);
            ivComplaintPhoto.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout () {
                    // Remove the listener to avoid multiple calls
                    ivComplaintPhoto.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                    // Get the image size and scale it down to fit in memory
                    try {
                        Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContext().getContentResolver(), selectedImageUri);
                        Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, ivComplaintPhoto.getWidth(), ivComplaintPhoto.getHeight(), true);
                        ivComplaintPhoto.setImageBitmap(scaledBitmap); // Load scaled image
                        ivComplaintPhoto.setVisibility(View.VISIBLE); // Make sure it's visible
                        ivComplaintPhoto.setBackgroundColor(Color.TRANSPARENT); // Hide background
                        ivComplaintPhoto.clearColorFilter(); // Remove tint
                    } catch (IOException e) {
                        Log.e("ImageLoad", "Error loading image" + e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * Submits a complaint to the Firebase Firestore database.
     * Creates a new document in the "complaints" collection. Includes the user's ID (or "anonymous"),
     * complaint title, text, type, a default answer, and the current date.
     * If a photo URI is provided, the photo is uploaded to Firebase Storage, and the download URL
     * is added to the complaint data before saving to Firestore.
     * Provides success or failure Toast messages.
     *
     * @param title    The title of the complaint.
     * @param text     The detailed text of the complaint.
     * @param type     The type of the complaint (e.g., related to a specific dish or general).
     * @param photoUri An optional URI of a photo associated with the complaint. Can be null.
     */
    private void submitComplaint(String title, String text, String type, Uri photoUri) {
        // Firebase database reference
        DocumentReference complaintRef = FirebaseFirestore.getInstance()
                .collection("complaints")
                .document();

        Map<String, Object> complaintData = new HashMap<>(); // Map to store complaint data
        // Set user ID if logged in, otherwise set as "anonymous"
        if (currentUser != null) { complaintData.put("userID", currentUser.getUid()); }
        else { complaintData.put("userID", "anonymous"); }
        // Set other complaint data
        complaintData.put("title", title);
        complaintData.put("text", text);
        complaintData.put("type", type);
        complaintData.put("answer", "No answer yet...");
        complaintData.put("date", new SimpleDateFormat("dd.MM.yyyy", Locale.ENGLISH).format(new Date()));

        if (photoUri != null) {
            // Reference to Firebase Storage where the image will be saved
            StorageReference photoRef = FirebaseStorage.getInstance()
                    .getReference("complaint_photos/" + complaintRef.getId() + ".jpg");

            // Upload the image to Firebase Storage
            photoRef.putFile(photoUri).addOnSuccessListener(taskSnapshot ->
                    photoRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        complaintData.put("photoUrl", uri.toString());

                        // Once the image URL is obtained, save the complaint data to Firestore
                        complaintRef.set(complaintData).addOnSuccessListener(aVoid -> {
                            Toast.makeText(getContext(), "Complaint submitted successfully!", Toast.LENGTH_SHORT).show();
                        }).addOnFailureListener(e -> {
                            Toast.makeText(getContext(), "Failed to submit complaint.", Toast.LENGTH_SHORT).show();
                        });
                    })
            ).addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Failed to upload image.", Toast.LENGTH_SHORT).show();
            });
        } else {
            // No image; just store the complaint data
            complaintRef.set(complaintData).addOnSuccessListener(aVoid -> {
                Toast.makeText(getContext(), "Complaint submitted successfully!", Toast.LENGTH_SHORT).show();
            }).addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Failed to submit complaint.", Toast.LENGTH_SHORT).show();
            });
        }
    }

    /**
     * Retrieves a list of dish names from the Firestore database to be used as options
     * for the complaint type spinner. Includes a default "General complaint" option.
     * The results are returned asynchronously via a callback.
     *
     * @param callback The callback to be triggered upon successful retrieval of dish options
     *                 or in case of failure. It will receive an array of dish names
     *                 (including the "General complaint" option).
     */
    private void getDishOptions(DishOptionsCallback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        List<String> dishOptionsList = new ArrayList<>();
        dishOptionsList.add("General complaint");  // Add default option for general complaints

        db.collection("dishes")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                        String dishName = document.getString("name"); // Assuming "name" field exists for each dish
                        if (dishName != null) {
                            dishOptionsList.add(dishName);
                        }
                    }
                    // Convert List to Array and trigger callback
                    String[] dishOptionsArray = dishOptionsList.toArray(new String[0]);
                    callback.onDishOptionsRetrieved(dishOptionsArray);
                })
                .addOnFailureListener(e -> {
                    Log.d("getDishOptions", "Failed to retrieve dish names: ", e);
                    callback.onDishOptionsRetrieved(new String[]{"General complaint"}); // Return default in case of failure
                });
    }
    /**
     * Callback interface for receiving dish options once they are retrieved from the database.
     */
    public interface DishOptionsCallback {
        void onDishOptionsRetrieved(String[] dishOptions);
    }
    /**
     * Listener for the spinner to handle selection events for dish options.
     * This listener changes the text color of the selected item in the spinner
     * to red and sets the text size to 5.
     */
    private AdapterView.OnItemSelectedListener onDishOptionSelected = new AdapterView.OnItemSelectedListener() {
        public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            ((TextView) parent.getChildAt(pos)).setTextColor(Color.RED);
            ((TextView) parent.getChildAt(pos)).setTextSize(5);
        }

        public void onNothingSelected(AdapterView<?> parent) {

        }
    };
}