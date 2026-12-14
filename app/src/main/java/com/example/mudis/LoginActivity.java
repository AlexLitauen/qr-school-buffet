package com.example.mudis;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;


/**
 * Activity for handling user login.
 * This activity allows users to log in using their email and password.
 * It interacts with Firebase Authentication for user sign-in and saves login status
 * and user data in SharedPreferences and Firebase Realtime Database.
 */
public class LoginActivity extends AppCompatActivity implements View.OnClickListener{
    private EditText edEmail; // Email input field
    private EditText edPassword; // Password input field
    private Button btLogin; // Login button
    private TextView tvSignupRedirect; // Redirect to signup button
    private FirebaseAuth mAuth; // Firebase Authentication instance
    public UserModel myUser; // Model for user data

    /**
     * Called when the activity is first created.
     * Initializes views, hides the action bar, and sets up the back button to go to the HomeActivity.
     *
     * @param savedInstanceState If the activity is being re-initialized after
     *     previously being shut down then this Bundle contains the data it most
     *     recently supplied in {@link #onSaveInstanceState}.  <b>Note: Otherwise it is null.</b>
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        initViews();

        // Hide the Action Bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        OnBackPressedCallback callback = new OnBackPressedCallback(true /* enabled by default */) {
            @Override
            public void handleOnBackPressed() {
                // Redirect to home
                Intent homeIntent = new Intent(LoginActivity.this, HomeActivity.class);
                startActivity(homeIntent);
                finish();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }

    /**
     * Initializes views, sets up click listeners, and initializes FirebaseAuth.
     */
    private void initViews(){
        edEmail = findViewById(R.id.ed_LoginEmail);
        edPassword = findViewById(R.id.ed_LoginPassword);
        btLogin = findViewById(R.id.btLogin);
        tvSignupRedirect = findViewById(R.id.tvSignupRedirect);
        btLogin.setOnClickListener(this);
        tvSignupRedirect.setOnClickListener(this);

        mAuth = FirebaseAuth.getInstance();
    }

    /**
     * Handles click events for the views in the LoginActivity.
     * <p>
     * If the clicked view is the login button (`btLogin`), it retrieves the email and password
     * from the corresponding EditText fields, creates a `UserModel` object, and initiates the
     * login process by calling the `login` method.
     * </p>
     * <p>
     * If the clicked view is the signup redirect TextView (`tvSignupRedirect`), it creates an
     * Intent to navigate to the `SignUpActivity` and starts that activity.
     * </p>
     *
     * @param view The View that was clicked.
     */
    @Override
    public void onClick(View view) {
        if(view == btLogin){
            String email = edEmail.getText().toString();
            String password = edPassword.getText().toString();
            myUser = new UserModel(email, password);
            login(email, password);
        }
        if(view == tvSignupRedirect){
            Intent signupIntent = new Intent(LoginActivity.this, SignUpActivity.class);
            startActivity(signupIntent);
        }
    }

    /**
     * Attempts to log in a user with the provided email and password using Firebase Authentication.
     * If successful, the user's login information is saved to the Firebase Realtime Database
     * and SharedPreferences, and the user is redirected to the HomeActivity.
     * If unsuccessful, an appropriate message is displayed to the user.
     *
     * @param email The email address of the user attempting to log in.
     * @param password The password of the user attempting to log in.
     */
    private void login(String email, String password) {

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            // Sign in success, update UI with the signed-in user's information
                            Log.d("login", "signInWithEmail:success");
                            FirebaseUser user = mAuth.getCurrentUser();
                            Toast.makeText(LoginActivity.this, "Authentication succeded." + mAuth.getUid(),
                                    Toast.LENGTH_SHORT).show();

                            // Save user data in Firebase Realtime Database
                            FirebaseDatabase database = FirebaseDatabase.getInstance();

                            DatabaseReference myRef = database.getReference("users/" ); // / for child
                            myRef.child("login").child(user.getUid()).setValue(myUser.getEmail());

                            // Save user data in SharedPreferences
                            saveUserDataSP(email);

                            // Redirect back to HomeActivity with RESULT_OK
                            redirectHome();

                        } else {
                            // If sign in fails, display a message to the user.
                            Log.w("login", "signInWithEmail:failure", task.getException());
                            Toast.makeText(LoginActivity.this, "Authentication failed. Such a user doesn't exist",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    /**
     * Saves the user's login state and email address in SharedPreferences.
     * This method sets a flag indicating that the user is logged in and stores their email.
     *
     * @param email The email address of the logged-in user.
     */
    private void saveUserDataSP(String email){
        SharedPreferences sharedPref = getSharedPreferences("UserPreferences", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putBoolean("isLoggedIn", true);
        editor.putString("userEmail", email);
        editor.apply();
    }

    /**
     * Redirects the user to the HomeActivity after successful login.
     * Sets a result indicating successful authentication and finishes the LoginActivity.
     */
    private void redirectHome(){
        Intent returnIntent = new Intent(LoginActivity.this, HomeActivity.class);
        returnIntent.putExtra("openProfile", true); // Optional
        setResult(RESULT_OK, returnIntent);
        startActivity(returnIntent);
        finish();
    }

}
