package com.example.mudis;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDialogFragment;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import android.Manifest;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import okhttp3.Callback;
import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * A dialog fragment for adding or editing a dish.
 * This class handles the UI for inputting dish details such as name, description, price,
 * vegan status, allergies, and image. It also manages interactions with Firebase Firestore
 * for saving or updating dish information and Firebase Storage for image uploads.
 */
public class AddDishDialog extends AppCompatDialogFragment {

    private static final int PICK_IMAGE_REQUEST = 1;
    private ImageView imageDish;
    private static final int REQUEST_IMAGE_CAPTURE = 2;
    private static final int REQUEST_CAPTURE_AND_GALLERY = 3;
    private EditText editTextName, editTextDescription, editTextPrice;
    private CheckBox checkBoxVegan;
    private Button buttonSelectImage, buttonGenerateDescription, buttonSelectAllergies;
    private TextView textViewSelectedAllergies;
    private Uri imageUri;
    private Uri photoUri;
    private Dish dishToEdit = null;
    private WorkerMenuFragment parentFragment;
    private static final String[] ALL_ALLERGIES = {
            "Chicken", "Nuts", "Dairy", "Eggs", "Soy", "Wheat",
            "Gluten", "Fish", "Sesame", "Celery", "Legumes",
            "Potato", "Onion", "Mustard", "Spices"
    };
    private boolean[] checkedItems = new boolean[ALL_ALLERGIES.length];
    private List<String> selectedAllergies = new ArrayList<>();
    private String promptText1 = "Describe this ";
    private String promptText2 = " image for use in the health app in this format:\n" +
            "[short description] (1 sentence)\n" +
            "[a bulleted list of ingredients]\n" +
            "[estimated number of calories]." +
            "don't write any additional content like 'surely' etc.";
    private String OPENAI_API_KEY = "YOUR_OPENAI_API_KEY";

    /**
     * Sets the dish that is currently being edited.
     *
     * This method is typically called when the user selects a dish to modify
     * from a list or menu. The provided `dish` object will then be used
     * to populate editing fields or forms, allowing the user to make changes.
     *
     * @param dish The {@link Dish} object to be set as the dish to edit.
     *             If `null`, it indicates that no dish is currently selected for editing.
     */
    public void setDishToEdit(Dish dish) {
        this.dishToEdit = dish;
    }
    /**
     * Called when the fragment becomes visible.
     * Overrides the default behavior to set the text color of the dialog's
     * positive and negative buttons to red.
     */
    @Override
    public void onStart() {
        super.onStart();
        AlertDialog dialog = (AlertDialog) getDialog();
        if (dialog != null) {
            Button positiveButton = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            Button negativeButton = dialog.getButton(DialogInterface.BUTTON_NEGATIVE);
            int red = ContextCompat.getColor(requireContext(), R.color.red);
            if (positiveButton != null) positiveButton.setTextColor(red);
            if (negativeButton != null) negativeButton.setTextColor(red);
        }
    }
    /**
     * Called when the dialog is being created.
     * This method inflates the dialog's layout, initializes its views, and sets up the dialog's
     * title and buttons.
     *
     * @param savedInstanceState If the dialog is being re-initialized after
     *                           previously being shut down then this Bundle contains the data it most
     *                           recently supplied in {@link #onSaveInstanceState(Bundle)}.
     *                           <b><i>Note: Otherwise it is null.</i></b>
     * @return The created Dialog instance.
     */
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        View view = LayoutInflater.from(getActivity()).inflate(R.layout.dialog_add_dish, null);

        initViews(view);

        builder.setView(view)
                .setTitle(dishToEdit == null ? "Add Dish" : "Edit Dish")
                .setPositiveButton(dishToEdit == null ? "Add" : "Save", (dialog, which) -> saveDish())
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        return builder.create();
    }

    /**
     * Initializes the views in the fragment.
     * This method finds the views by their IDs, sets up click listeners for the image and allergy selection buttons,
     * and populates the fields if a dish is being edited.
     *
     * @param view The root view of the fragment's layout.
     */
    private void initViews(View view) {
        imageDish = view.findViewById(R.id.imageDish);
        editTextName = view.findViewById(R.id.editTextName);
        editTextDescription = view.findViewById(R.id.editTextDescription);
        editTextPrice = view.findViewById(R.id.editTextPrice);
        checkBoxVegan = view.findViewById(R.id.checkBoxVegan);
        buttonGenerateDescription = view.findViewById(R.id.buttonGenerateDescription);
        buttonSelectImage = view.findViewById(R.id.buttonSelectImage);
        buttonSelectAllergies = view.findViewById(R.id.buttonSelectAllergies);
        textViewSelectedAllergies = view.findViewById(R.id.textViewSelectedAllergies);



        // Select image button
        buttonSelectImage.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(getActivity(), new String[]{Manifest.permission.CAMERA}, 200);
            } else {
                openImageChooser();
            }
        });

        // Generate description
        buttonGenerateDescription.setOnClickListener(v -> {
            if(!editTextName.getText().toString().isEmpty()) {
                if (imageUri != null) {
                    try {
                        InputStream inputStream = getContext().getContentResolver().openInputStream(imageUri);
                        byte[] imageBytes = null;
                        imageBytes = getBytesFromInputStream(inputStream);
                        String base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP);
                        analyzeImageWithOpenAI(base64Image, editTextName.getText().toString());
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
                else if(dishToEdit.getImageUrl() != null) {
                    Glide.with(requireContext())
                            .asBitmap()
                            .load(dishToEdit.getImageUrl())
                            .into(new CustomTarget<Bitmap>() {
                                @Override
                                public void onResourceReady(Bitmap resource, Transition<? super Bitmap> transition) {
                                    ByteArrayOutputStream stream = new ByteArrayOutputStream();
                                    resource.compress(Bitmap.CompressFormat.JPEG, 90, stream);
                                    byte[] imageBytes = stream.toByteArray();
                                    String base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP);

                                    analyzeImageWithOpenAI(base64Image, editTextName.getText().toString());
                                }

                                @Override
                                public void onLoadCleared(Drawable placeholder) {}
                            });

                }
            }
        });

        // Select allergies
        buttonSelectAllergies.setOnClickListener(v -> {
            AlertDialog.Builder allergiesBuilder = new AlertDialog.Builder(getContext());
            allergiesBuilder.setTitle("Select Allergies");
            allergiesBuilder.setMultiChoiceItems(ALL_ALLERGIES, checkedItems, (dialog, which, isChecked) -> {
                checkedItems[which] = isChecked;
            });
            allergiesBuilder.setPositiveButton("OK", (dialog, which) -> {
                selectedAllergies.clear();
                for (int i = 0; i < checkedItems.length; i++) {
                    if (checkedItems[i]) {
                        selectedAllergies.add(ALL_ALLERGIES[i]);
                    }
                }
                textViewSelectedAllergies.setText(String.join(", ", selectedAllergies));
            });
            allergiesBuilder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

            AlertDialog dialog = allergiesBuilder.create();
            dialog.show();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(v.getContext(), R.color.red));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(ContextCompat.getColor(v.getContext(), R.color.red));
        });

        // If editing an existing dish
        if (dishToEdit != null) {
            populateFields();
        }
    }

    /**
     * Populates the input fields with the details of the dish being edited.
     * This method is called when the view is created and an existing dish is being edited.
     * It sets the text of the name, description, and price fields.
     * It checks the vegan checkbox based on the dish's vegan status.
     * If the dish has an image URL, it loads the image using Glide.
     * It initializes the {@code selectedAllergies} list with the dish's allergies (or an empty list if none).
     * It updates the {@code checkedItems} array to reflect which allergies are selected for the dish.
     * Finally, it sets the text of the selected allergies TextView to display the currently selected allergies.
     */
    private void populateFields() {
        editTextName.setText(dishToEdit.getName());
        editTextDescription.setText(dishToEdit.getDescription());
        editTextPrice.setText(String.valueOf(dishToEdit.getPrice()));
        checkBoxVegan.setChecked(dishToEdit.getIsVegan());

        if (dishToEdit.getImageUrl() != null && !dishToEdit.getImageUrl().isEmpty()) {
            Glide.with(requireContext())
                    .load(dishToEdit.getImageUrl())
                    .placeholder(R.drawable.dish_placeholder)
                    .into(imageDish);
        }

        selectedAllergies = dishToEdit.getAllergies() != null ? dishToEdit.getAllergies() : new ArrayList<>();

        for (int i = 0; i < ALL_ALLERGIES.length; i++) {
            checkedItems[i] = selectedAllergies.contains(ALL_ALLERGIES[i]);
        }
        textViewSelectedAllergies.setText(String.join(", ", selectedAllergies));
    }

    /**
     * Saves or updates a dish based on the user's input.
     * <p>
     * This method retrieves the dish's details (name, description, price, vegan status, allergies, and the selected image URI)
     * from the input fields. It performs validation to ensure that the name and price are not empty.
     * <p>
     * If {@code dishToEdit} is not null, it signifies that an existing dish is being edited.
     * In this case, the {@link #updateDishInFirestore(String, String, String, List, double, boolean, Uri)}
     * method is called to update the dish's information in Firestore.
     * <p>
     * If {@code dishToEdit} is null, it indicates that a new dish is being added.
     * If an image has been selected (i.e., {@code imageUri} is not null),
     * the {@link #uploadImageAndSaveDish(String, String, List, double, boolean, Uri)} method is invoked.
     * This method first uploads the image to storage and then saves the dish details (including the image URL) to Firestore.
     */
    private void saveDish() {
        String name = editTextName.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();
        String priceStr = editTextPrice.getText().toString().trim();
        boolean isVegan = checkBoxVegan.isChecked();

        if (name.isEmpty() || priceStr.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        double price = Double.parseDouble(priceStr);

        if (dishToEdit != null) {
            // Editing existing dish
            updateDishInFirestore(dishToEdit.getDishId(), name, description, selectedAllergies, price, isVegan, imageUri);
        } else {
            // Adding new dish
            if (imageUri != null) {
                uploadImageAndSaveDish(name, description, selectedAllergies, price, isVegan, imageUri);
            } else {
                saveDishToFirestore(name, description, selectedAllergies, price, isVegan, null);
            }
        }
    }

    /**
     * Opens an image chooser dialog that allows the user to select an image from the gallery or capture a new image using the camera.
     *
     * The method performs the following steps:
     * 1. Creates an Intent to pick an image from the gallery (EXTERNAL_CONTENT_URI).
     * 2. Creates an Intent to capture an image using the camera (ACTION_IMAGE_CAPTURE).
     * 3. Attempts to create a temporary file to store the captured camera image using `createImageFile()`.
     *    - If file creation is successful:
     *        - It obtains a content URI for the file using `FileProvider` to ensure proper access permissions.
     *        - It sets this URI as the `EXTRA_OUTPUT` for the camera intent, so the captured image is saved to this file.
     *    - If file creation fails (IOException), it prints the stack trace.
     * 4. Creates a chooser Intent that initially presents the gallery intent.
     * 5. Adds the camera intent as an `EXTRA_INITIAL_INTENTS` to the chooser. This allows the user to select either the gallery or the camera from the chooser dialog.
     * 6. Starts the chooser activity for a result using `startActivityForResult` with the `REQUEST_CAPTURE_AND_GALLERY` request code.
     *    The result (selected image URI or captured image URI) will be handled in the `onActivityResult` method.
     */
    private void openImageChooser() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryIntent.setType("image/*");

        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        File photoFile = null;
        try {
            photoFile = createImageFile();
        } catch (IOException ex) {
            ex.printStackTrace();
        }

        if (photoFile != null) {
            photoUri = FileProvider.getUriForFile(getContext(), "com.example.manabriyaovdim.fileprovider", photoFile);
            cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
        }

        Intent chooser = Intent.createChooser(galleryIntent, "Choose image");
        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{cameraIntent});

        startActivityForResult(chooser, REQUEST_CAPTURE_AND_GALLERY);
    }

    /**
     * Creates an image file with a unique name based on the current timestamp.
     * The file is created in the app's external pictures directory.
     *
     * @return A File object representing the created image file.
     * @throws IOException If an error occurs while creating the file.
     */
    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        return image;
    }

    /**
     * Handles the result of an activity launched for a result.
     * This method is called when an activity that was started with startActivityForResult() finishes.
     *
     * @param requestCode The integer request code originally supplied to startActivityForResult(),
     *                    allowing you to identify who this result came from.
     * @param resultCode  The integer result code returned by the child activity through its setResult().
     * @param data        An Intent, which can return result data to the caller (various data can be
     *                    attached to Intent "extras").
     */
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE_AND_GALLERY && resultCode == Activity.RESULT_OK) {
            imageUri = null;

            if (data != null && data.getData() != null) {
                imageUri = data.getData();
            } else if (photoUri != null) {
                imageUri = photoUri;
            }

            if (imageUri != null) {
                imageDish.setImageURI(imageUri);
            }
        }
    }

    /**
     * Uploads an image to Firebase Storage and then saves the dish details (including the image URL) to Firestore.
     *
     * This method first uploads the provided image `Uri` to a designated path in Firebase Storage.
     * Upon successful upload, it retrieves the download URL of the uploaded image.
     * Finally, it calls the `saveDishToFirestore` method to store all the dish information,
     * including the obtained image URL, in the Firestore database.
     *
     * @param name The name of the dish.
     * @param description A description of the dish.
     * @param allergies A list of strings representing potential allergies associated with the dish.
     * @param price The price of the dish.
     * @param isVegan A boolean indicating whether the dish is vegan.
     * @param imageUri The Uri of the image to be uploaded for the dish.
     */
    private void uploadImageAndSaveDish(String name, String description, List<String> allergies, double price, boolean isVegan, Uri imageUri) {
        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference storageRef = storage.getReference().child("dishImages/" + System.currentTimeMillis() + ".jpg");

        storageRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    String imageUrl = uri.toString();
                    saveDishToFirestore(name, description, allergies, price, isVegan, imageUrl);
                }))
                .addOnFailureListener(e ->{});
    }

    /**
     * Saves a new dish to Firestore.
     *
     * Creates a new dish document in the "dishes" collection with the provided details.
     * After successful creation, it updates the document with its generated "dishId".
     * Includes a 1-second delay, dismisses the current dialog/fragment, and then
     * calls `initializeData()` on the `MenuActivity` (if applicable) to refresh data.
     *
     * @param name The dish's name.
     * @param description The dish's description.
     * @param allergies List of allergens.
     * @param price The dish's price.
     * @param isVegan True if the dish is vegan.
     * @param imageUrl Optional URL for the dish's image.
     */
    private void saveDishToFirestore(String name, String description, List<String> allergies, double price, boolean isVegan, @Nullable String imageUrl) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Map<String, Object> dish = new HashMap<>();
        dish.put("name", name);
        dish.put("description", description);
        dish.put("allergies", allergies);
        dish.put("price", price);
        dish.put("isVegan", isVegan);
        if (imageUrl != null) {
            dish.put("imageUrl", imageUrl);
        }

        db.collection("dishes")
                .add(dish)
                .addOnSuccessListener(documentReference -> {
                    String generatedId = documentReference.getId();

                    documentReference.update("dishId", generatedId)
                            .addOnSuccessListener(aVoid -> {
                                /*Activity activity = getActivity();
                                if (activity instanceof MenuActivity) {
                                    ((MenuActivity) activity).initializeData();
                                }*/
                                if (parentFragment != null) {
                                    parentFragment.initializeData();
                                }
                                dismiss();
                            })
                            .addOnFailureListener(e -> {

                            });
                });
    }

    /**
     * Updates an existing dish in Firestore.
     * <p>
     * This method handles both updating the dish's textual information and, if a new image URI is provided,
     * uploading the new image to Firebase Storage and then updating the dish's image URL in Firestore.
     * If no new image URI is provided, only the textual fields are updated, and the existing image URL remains unchanged.
     *
     * @param dishId        The unique ID of the dish to be updated. This is crucial for locating the correct document in Firestore.
     * @param name          The new name of the dish.
     * @param description   The new description of the dish.
     * @param allergies     A list of strings representing the new allergy information for the dish.
     * @param price         The new price of the dish.
     * @param isVegan       A boolean indicating whether the dish is vegan (true) or not (false) after the update.
     * @param newImageUri   A {@link Uri} pointing to the new image for the dish. If this is {@code null},
     *                      the existing image of the dish will not be changed. If a new image is provided,
     *                      it will be uploaded to Firebase Storage, and its download URL will be stored
     *                      in Firestore.
     */
    private void updateDishInFirestore(String dishId, String name, String description, List<String> allergies, double price, boolean isVegan, @Nullable Uri newImageUri) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        if (newImageUri != null) {
            FirebaseStorage storage = FirebaseStorage.getInstance();
            StorageReference storageRef = storage.getReference().child("dishes/" + System.currentTimeMillis() + ".jpg");

            storageRef.putFile(newImageUri)
                    .addOnSuccessListener(taskSnapshot -> storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String imageUrl = uri.toString();
                        updateDishFields(dishId, name, description, allergies, price, isVegan, imageUrl);
                    }))
                    .addOnFailureListener(e -> {});
        } else {
            updateDishFields(dishId, name, description, allergies, price, isVegan, null);
        }
    }

    /**
     * Updates specified fields of a dish in Firestore.
     *
     * Constructs a map of updated fields and applies them to the dish
     * document identified by `dishId`. The `imageUrl` is only updated
     * if a non-null value is provided.
     *
     * On success, notifies `dishChangedListener` (if set) and dismisses the UI.
     * Failures are currently ignored.
     *
     * @param dishId ID of the dish to update.
     * @param name New name for the dish.
     * @param description New description.
     * @param allergies Updated list of allergies.
     * @param price New price.
     * @param isVegan Whether the dish is vegan.
     * @param imageUrl New image URL (optional, null if not changing).
     */
    private void updateDishFields(String dishId, String name, String description, List<String> allergies, double price, boolean isVegan, @Nullable String imageUrl) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Map<String, Object> updatedFields = new HashMap<>();
        updatedFields.put("name", name);
        updatedFields.put("description", description);
        updatedFields.put("allergies", allergies);
        updatedFields.put("price", price);
        updatedFields.put("isVegan", isVegan);
        if (imageUrl != null) {
            updatedFields.put("imageUrl", imageUrl);
        }

        db.collection("dishes").document(dishId)
                .update(updatedFields)
                .addOnSuccessListener(aVoid -> {
                    /*if (dishChangedListener != null) {
                        dishChangedListener.onDishChanged();
                    }*/
                    if (parentFragment != null) {
                        parentFragment.initializeData();
                    }
                    dismiss();
                })
                .addOnFailureListener(e ->{});
    }

    public void setParentFragment(WorkerMenuFragment parentFragment) {
        this.parentFragment = parentFragment;
    }
    public void analyzeImageWithOpenAI(String base64Image, String dishTitle) {

        try {
            JSONObject imagePart = new JSONObject();
            imagePart.put("type", "image_url");
            JSONObject imageUrl = new JSONObject();
            imageUrl.put("url", "data:image/jpeg;base64," + base64Image);
            imagePart.put("image_url", imageUrl);

            JSONObject textPart = new JSONObject();
            textPart.put("type", "text");
            textPart.put("text", promptText1 + dishTitle + promptText2);

            JSONArray contentArray = new JSONArray();
            contentArray.put(textPart);
            contentArray.put(imagePart);

            JSONObject messageObject = new JSONObject();
            messageObject.put("role", "user");
            messageObject.put("content", contentArray);

            JSONArray messagesArray = new JSONArray();
            messagesArray.put(messageObject);

            JSONObject requestBodyJson = new JSONObject();
            requestBodyJson.put("model", "gpt-4o");
            requestBodyJson.put("messages", messagesArray);
            requestBodyJson.put("max_tokens", 300);

            RequestBody body = RequestBody.create(
                    requestBodyJson.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url("https://api.openai.com/v1/chat/completions")
                    .addHeader("Authorization", "Bearer " + OPENAI_API_KEY)
                    .post(body)
                    .build();

            OkHttpClient client = new OkHttpClient();
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    e.printStackTrace();
                    new Handler(Looper.getMainLooper()).post(() -> {
                        Toast.makeText(getContext(), "Network error", Toast.LENGTH_SHORT).show();
                    });
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        String responseData = response.body().string();
                        try {
                            JSONObject json = new JSONObject(responseData);
                            JSONArray choices = json.getJSONArray("choices");
                            String reply = choices.getJSONObject(0)
                                    .getJSONObject("message")
                                    .getString("content");

                            new Handler(Looper.getMainLooper()).post(() -> {
                                editTextDescription.setText(reply);
                                Toast.makeText(getContext(), "Your desciption is ready!", Toast.LENGTH_SHORT).show();
                            });

                        } catch (JSONException e) {
                            e.printStackTrace();
                        }
                    } else {
                        new Handler(Looper.getMainLooper()).post(() -> {
                            Toast.makeText(getContext(), "Response error from API", Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            new Handler(Looper.getMainLooper()).post(() -> {
                Toast.makeText(getContext(), "Error describing image", Toast.LENGTH_SHORT).show();
            });
        }
    }

    public byte[] getBytesFromInputStream(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int nRead;
        byte[] data = new byte[16384];  // 16KB buffer

        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }

        buffer.flush();
        return buffer.toByteArray();
    }
}