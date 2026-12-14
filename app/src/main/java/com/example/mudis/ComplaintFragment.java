package com.example.mudis;

import static java.security.AccessController.getContext;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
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


/**
 * A simple {@link Fragment} subclass for submitting complaints.
 * This fragment allows users to submit complaints with a title, text,
 * type (selected from a spinner including dish names and a general option),
 * and an optional photo. Complaints are stored in Firebase Firestore,
 * and associated photos are stored in Firebase Storage.
 */
public class ComplaintFragment extends Fragment {
    private ImageView ivComplaintPhoto; // ImageView for displaying the selected photo
    private EditText etComplaintTitle, etComplaintText; // EditTexts for title and text
    private Spinner spinnerComplaintType; // Spinner for selecting complaint type
    private View tvTitle, btSendComplaint, divider; // Views for title, send button, and divider
    private Uri selectedImageUri; // URI for the selected image
    private static final int PICK_IMAGE_REQUEST = 1; // Request code for image selection
    private FirebaseUser currentUser; // Current user's information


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
     * This is optional, and non-graphical fragments can return null (which
     * is the default implementation).  This will be called between
     * {@link #onCreate(Bundle)} and {@link #onActivityCreated(Bundle)}.
     *
     * <p>If you return a View from here, you will later be called in
     * {@link #onDestroyView()} when the view is being released.
     *
     * @param inflater The LayoutInflater object that can be used to inflate
     *                 any views in the fragment,
     * @param container If non-null, this is the parent view that the fragment's
     *                  UI should be attached to.  The fragment should not add the view itself,
     *                  but this can be used to generate the LayoutParams of the view.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     *                           from a previous saved state as given here.
     * @return Return the View for the fragment's UI, or null.
     */
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the complaint layout
        View view = inflater.inflate(R.layout.fragment_complaint, container, false);
        initViews(view);
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        return view;
    }
    /**
     * Initializes the views and sets up listeners for the complaint fragment.
     * This includes finding and setting up:
     * - The ImageView for the complaint photo, including setting an initial tint and a click listener to open the gallery.
     * - Hiding the title and divider views and setting the background color.
     * - The EditText fields for the complaint title and text.
     * - The Spinner for selecting the complaint type, populated with dish-specific and general options.
     * - The Button for sending the complaint, including input validation and a click listener to submit the complaint.
     *
     * @param view The root view of the complaint fragment.
     */
    private void initViews(View view){
        ivComplaintPhoto = view.findViewById(R.id.ivComplaintPhoto);
        // Initially, set the tint to pastel
        ivComplaintPhoto.setColorFilter(ContextCompat.getColor(requireContext(), R.color.pastel), PorterDuff.Mode.SRC_IN);

        // Hide title and background
        tvTitle = view.findViewById(R.id.tvTitle);
        tvTitle.setVisibility(View.GONE);
        view.setBackgroundColor(getResources().getColor(R.color.pastel));
        divider = view.findViewById(R.id.divider);
        divider.setVisibility(View.GONE);

        // Initialize other views
        etComplaintTitle = view.findViewById(R.id.etComplaintTitle);
        etComplaintText = view.findViewById(R.id.etComplaintText);
        spinnerComplaintType = view.findViewById(R.id.spinnerComplaintType);
        btSendComplaint = view.findViewById(R.id.btSendComplaint);

        // Set up the spinner with dish-specific and general options
        getDishOptions(dishOptions -> {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
                    android.R.layout.simple_spinner_item, dishOptions);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerComplaintType.setAdapter(adapter);
        });

        // Open gallery to pick a photo when the ImageView is clicked
        ivComplaintPhoto.setOnClickListener(v -> openGallery());


        // Handle complaint submission
        btSendComplaint.setOnClickListener(v -> {
            String title = etComplaintTitle.getText().toString().trim();
            String text = etComplaintText.getText().toString().trim();
            String type = spinnerComplaintType.getSelectedItem().toString();

            if (title.isEmpty() || text.isEmpty()) { // Check for empty fields
                Toast.makeText(getActivity(), "Please fill in all fields.", Toast.LENGTH_SHORT).show();
            }
            else {
                // Submit the complaint to the database
                submitComplaint(title, text, type, selectedImageUri);
                // Notify user and close popup
                Toast.makeText(getActivity(), "Complaint submitted!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Opens the device's gallery to allow the user to pick an image.
     * The selected image URI is then handled in the {@link #onActivityResult(int, int, Intent)} method.
     */
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    /**
     * Handles the result of the activity started for picking an image.
     * If an image is successfully selected, it loads the image, scales it to fit
     * the ImageView, and sets it as the source for the ImageView.
     *
     * @param requestCode The integer request code originally supplied to startActivityForResult(),
     *                    allowing you to identify who this result came from.
     * @param resultCode  The integer result code returned by the child activity through its setResult().
     * @param data        An Intent, which can return result data to the caller (various data can be attached
     *                    as extras).
     */
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            selectedImageUri = data.getData();
            // Get the image size and scale it down to fit in memory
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
     * Submits the complaint data to the Firebase Firestore database.
     * Includes handling for uploading an optional photo to Firebase Storage.
     *
     * @param title    The title of the complaint.
     * @param text     The main text description of the complaint.
     * @param type     The type of complaint (e.g., a specific dish or general).
     * @param photoUri The Uri of the photo attached to the complaint, or null if no photo.
     */
    private void submitComplaint(String title, String text, String type, Uri photoUri) {
        // Firebase database reference
        DocumentReference complaintRef = FirebaseFirestore.getInstance()
                .collection("complaints")
                .document();

        Map<String, Object> complaintData = new HashMap<>();
        // Set user ID if logged in
        if (currentUser != null) { complaintData.put("userID", currentUser.getUid()); }
        // Set anonymous user ID if not logged in
        else { complaintData.put("userID", "anonymous"); }
        // Set complaint data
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
                        saveComplaint(complaintRef, complaintData);
                    })
            ).addOnFailureListener(e -> {
                Toast.makeText(getContext(), "Failed to upload image.", Toast.LENGTH_SHORT).show();
            });
        } else {
            // No image; just store the complaint data
            saveComplaint(complaintRef, complaintData);
        }
        // Rebuild fragment after sending
        FragmentTransaction ft = getParentFragmentManager().beginTransaction();
        ft.replace(R.id.fragment_container, new ComplaintFragment());
        ft.commit();
    }

    /**
     * Retrieves the list of dish names from Firestore and a "General complaint" option
     * to be used as options for the complaint type spinner.
     *
     * @param callback The callback to be triggered when the dish options are retrieved.
     *                 The callback will receive an array of Strings containing the dish names
     *                 and the "General complaint" option.
     */
    private void getDishOptions(DishPageFragment.DishOptionsCallback callback) {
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
     * Callback interface for retrieving dish options.
     */
    public interface DishOptionsCallback {
        void onDishOptionsRetrieved(String[] dishOptions);
    }
    /**
     * Listener for the complaint type spinner.
     * Changes the color and size of the selected item's text.
     */
    private AdapterView.OnItemSelectedListener onDishOptionSelected = new AdapterView.OnItemSelectedListener() {
        public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
            ((TextView) parent.getChildAt(pos)).setTextColor(Color.RED);
            ((TextView) parent.getChildAt(pos)).setTextSize(5);
        }

        public void onNothingSelected(AdapterView<?> parent) {

        }
    };

    /**
     * Saves the complaint data to the specified Firestore document reference.
     * Displays a success or failure toast message upon completion.
     *
     * @param ref           The DocumentReference pointing to the Firestore document where the complaint data will be saved.
     * @param complaintData A Map containing the complaint data to be saved.
     */
    private void saveComplaint(DocumentReference ref, Map<String, Object> complaintData) {
        ref.set(complaintData).addOnSuccessListener(aVoid -> {
            if (getContext() != null) {
                try {
                    Thread.sleep(100); // Wait 100ms for consistency
                    Toast.makeText(getContext(), "Complaint submitted!", Toast.LENGTH_SHORT).show();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt(); // Restore interrupted status
                    Log.e("ComplaintFragment", "Thread sleep interrupted", ex);
                }
            }
        }).addOnFailureListener(e -> {
            if (getContext() != null) {
                try {
                    Thread.sleep(100); // Wait 100ms for consistency
                    Toast.makeText(getContext(), "Failed to submit complaint.", Toast.LENGTH_SHORT).show();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt(); // Restore interrupted status
                    Log.e("ComplaintFragment", "Thread sleep interrupted", ex);
                }
            }
        });
    }
}