package com.example.mudis;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.HashMap;
import java.util.Map;
import java.io.ByteArrayOutputStream;

/**
 * Activity for user registration and signup.
 * This activity handles user input for username, email, and password,
 * validates the input, and interacts with Firebase Authentication and Firestore
 * to create and store the new user's account information.
 * It also saves user session data in SharedPreferences and redirects to the HomeActivity upon successful signup.
 */
public class SignUpActivity extends AppCompatActivity implements View.OnClickListener{
    private EditText edUsername; // EditText for username
    private EditText edEmail; // EditText for email
    private EditText edPassword; // EditText for password
    private EditText edConfirmPassword; // EditText for confirm password
    private Button btSignup; // Button for signup
    private TextView tvLoginRedirect; // TextView for login redirect
    private FirebaseAuth mAuth; // Firebase Authentication instance
    public UserModel myUser; // Model for user data

    /**
     * Called when the activity is first created.
     * Sets up the view, initializes UI elements, hides the action bar, and handles the back button press.
     *
     * @param savedInstanceState If the activity is being re-initialized after
     *                           previously being shut down then this Bundle contains the data it most
     *                           recently supplied in {@link #onSaveInstanceState}.  <b>Note: Otherwise it is null.</b>
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_up);
        initViews();

        // Hide the Action Bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        OnBackPressedCallback callback = new OnBackPressedCallback(true /* enabled by default */) {
            @Override
            public void handleOnBackPressed() {
                // Redirect to home
                Intent homeIntent = new Intent(SignUpActivity.this, HomeActivity.class);
                startActivity(homeIntent);
                finish();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }

    /**
     * Initializes the UI elements of the SignUpActivity by finding their corresponding views in the layout
     * and setting up necessary listeners and instances.
     */
    private void initViews(){
        edUsername = findViewById(R.id.ed_SignupUsername);
        edEmail = findViewById(R.id.ed_SignupEmail);
        edPassword = findViewById(R.id.ed_SignupPassword);
        btSignup = findViewById(R.id.btSignup);
        tvLoginRedirect = findViewById(R.id.tvLoginRedirect);
        edConfirmPassword = findViewById(R.id.ed_SignupConfirm);

        btSignup.setOnClickListener(this);
        tvLoginRedirect.setOnClickListener(this);

        mAuth = FirebaseAuth.getInstance();
    }

    /**
     * Handles click events for the views in the SignUpActivity.
     * <p>
     * When the signup button is clicked, it retrieves the user input for username, email,
     * password, and confirm password. It checks if the passwords match and if all fields
     * are filled. If the input is valid, it creates a new {@link UserModel} and attempts
     * to sign up the user with Firebase authentication by calling the {@code signup} method.
     * If the passwords do not match or any field is empty, it displays a corresponding
     * Toast message.
     * </p>
     * <p>
     * When the login redirect text view is clicked, it creates an {@link Intent} to
     * navigate to the {@link LoginActivity} and starts that activity.
     * </p>
     *
     * @param v The view that was clicked.
     */
    @Override
    public void onClick(View v) {
        if(v == btSignup) {
            // Get user input
            String username = edUsername.getText().toString();
            String email = edEmail.getText().toString();
            String password = edPassword.getText().toString();
            String confirm = edConfirmPassword.getText().toString();
            // Validate input
            if (!password.equals(confirm)) {
                // Passwords do not match
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                edPassword.setText("");
                edConfirmPassword.setText("");
            } else if (username.isEmpty() ||
                    email.isEmpty() ||
                    password.isEmpty() ||
                    confirm.isEmpty()) {
                    // Fields are empty
                    Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                } else {
                    // Valid input, create new user and sign up
                    myUser = new UserModel(email, password);
                    myUser.setNickname(username);
                    signup(email, password);
                }
        }
        // Login redirect
        if(v == tvLoginRedirect){
            Intent loginIntent = new Intent(SignUpActivity.this, LoginActivity.class);
            startActivity(loginIntent);
        }
    }

    /**
     * Attempts to sign up a new user with Firebase Authentication.
     * If successful, it saves user data to the Firebase Realtime Database and Firestore,
     * saves the login state to SharedPreferences, and redirects the user to the HomeActivity.
     * If sign up fails, it displays an error message.
     *
     * @param email    The email address provided by the user.
     * @param password The password provided by the user.
     */
    private void signup(String email, String password) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            // Sign in success, update UI with the signed-in user's information
                            Log.d("signup", "createUserWithEmail:success");
                            FirebaseUser user = mAuth.getCurrentUser();
                            Toast.makeText(SignUpActivity.this, "Authentication succeeded.",
                                    Toast.LENGTH_SHORT).show();

                            // Save user data in Firebase Realtime Database
                            FirebaseDatabase database = FirebaseDatabase.getInstance();

                            DatabaseReference myRef = database.getReference("users/" ); // / for child
                            myRef.child("signup").child(user.getUid()).setValue(myUser.getEmail());

                            // Add the user to the Firestore database
                            saveToDB(myUser);

                            // Save user data in SharedPreferences
                            saveUserDataSP(email);

                            // Redirect back to HomeActivity with RESULT_OK
                            redirectHome();

                        } else {
                            // If sign up fails, display a message to the user.
                            Log.w("signup", "createUserWithEmail:failure", task.getException());
                            Toast.makeText(SignUpActivity.this, "Authentication failed.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    /**
     * Redirects the user to the {@link HomeActivity} after successful signup.
     * An intent is created to navigate to HomeActivity, and an extra flag "openProfile"
     * is added to indicate that the profile section should be opened upon arrival.
     * The result of this activity is set to {@link android.app.Activity#RESULT_OK}
     * and the HomeActivity is started. This activity is then finished.
     */
    private void redirectHome() {
        Intent returnIntent = new Intent(SignUpActivity.this, HomeActivity.class);
        returnIntent.putExtra("openProfile", true);
        setResult(RESULT_OK, returnIntent);
        startActivity(returnIntent);
        finish();
    }

    /**
     * Saves the user's login status and email to SharedPreferences.
     * This method is typically called after a successful user authentication.
     *
     * @param email The email address of the logged-in user.
     */
    private void saveUserDataSP(String email) {
        SharedPreferences sharedPref = getSharedPreferences("UserPreferences", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putBoolean("isLoggedIn", true);
        editor.putString("userEmail", email);
        editor.apply();
    }

    /**
     * Saves the user's data to the Firestore database.
     * The data includes the user's email and nickname. The user's unique ID (UID)
     * obtained from Firebase Authentication is used as the document ID in the "users"
     * collection. A default or empty string is used for the profile image URL initially.
     * Logs success or failure of the operation.
     *
     * @param myUser The {@link UserModel} object containing the user's data to be saved.
     */
    private void saveToDB(UserModel myUser) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            String uid = user.getUid();

            // Create a new user document
            Map<String, Object> userData = new HashMap<>();
            userData.put("email", myUser.getEmail());
            userData.put("nickname", myUser.getNickname());
            userData.put("profileImageUrl", "default_url_or_empty");

            // Save the user document using the UID as the document ID
            db.collection("users").document(uid)
                    .set(userData)
                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                        @Override
                        public void onSuccess(Void aVoid) {
                            Log.d("SaveToDB", "User data saved successfully");
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            Log.w("SaveToDB", "Error saving document", e);
                        }
                    });
        }
    }
}