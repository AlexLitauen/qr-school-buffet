package com.example.mudis;

import static android.os.VibrationEffect.DEFAULT_AMPLITUDE;

import android.content.Intent;
import android.hardware.Camera;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.os.CombinedVibration;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import android.content.Context;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.zxing.ResultPoint;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;
import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

import java.util.List;

public class CustomCaptureActivity extends AppCompatActivity implements View.OnClickListener {

    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;
    private DecoratedBarcodeView barcodeScannerView;
    private Button flashButton;
    private boolean isFlashOn = false;
    private CameraManager cameraManager;
    private String cameraId;
    Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_custom_capture);

        initViews();

        // Check if camera permission is granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            // If not granted, request permission
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
        } else {
            // Permission already granted, start the scanner
            startScanner();
        }

        getSupportActionBar().setTitle("QR Scanner");
    }

    private void initViews() {
        // Initialize views
        flashButton = findViewById(R.id.custom_button);
        barcodeScannerView = findViewById(R.id.zxing_barcode_scanner);
        cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);

        try {
            cameraId = cameraManager.getCameraIdList()[0];
        } catch (CameraAccessException e) {
            Log.d("camera", "CameraAccessException: " + e.getMessage());
        }
        // Set click listener for the flash button
        flashButton.setOnClickListener(this);
    }

    // Start the barcode scanner
    private void startScanner() {
        barcodeScannerView.decodeContinuous(new BarcodeCallback() {
            @Override
            public void barcodeResult(BarcodeResult result) {
                if (result.getText() != null) {
                    // Handle the scanned QR code
                    //Toast.makeText(CustomCaptureActivity.this, "Scanned: " + result.getText(), Toast.LENGTH_LONG).show();
                    barcodeScannerView.pause();
                    String dishId = result.getText();
                    // Redirect to dish page
                    openDishPage(dishId);
                }
            }

            @Override
            public void possibleResultPoints(List<ResultPoint> resultPoints) {
                // Optional visual feedback
            }
        });
    }

    // Handle permission result
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, start scanner
                startScanner();
            }
            else {
                // Permission denied
                Toast.makeText(CustomCaptureActivity.this, "Camera permission is required to scan QR codes", Toast.LENGTH_SHORT).show();
            }
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            barcodeScannerView.resume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        barcodeScannerView.pause();
    }

    // Handle flash button click
    @Override
    public void onClick(View v) {
        if (barcodeScannerView != null) {
            isFlashOn = !isFlashOn;
            if (isFlashOn) {
                barcodeScannerView.setTorchOn(); // Turn on the flashlight
                flashButton.setText("Turn Off Flashlight");
            } else {
                barcodeScannerView.setTorchOff(); // Turn off the flashlight
                flashButton.setText("Turn On Flashlight");
            }
        } else {
            Toast.makeText(CustomCaptureActivity.this, "Barcode scanner not initialized", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        //return to a previous activity
        super.onBackPressed();
        Intent homeIntent = new Intent(CustomCaptureActivity.this, HomeActivity.class);
        startActivity(homeIntent);
        finish();
    }

    // On scanned qr code, redirect to dish page
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() != null) {
                String dishId = result.getContents();
                // Redirect to dish page
                openDishPage(dishId);
            }
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void openDishPage(String dishId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference dishRef = db.collection("dishes").document(dishId);

        dishRef.get().addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
            @Override
            public void onSuccess(DocumentSnapshot documentSnapshot) {
                if (documentSnapshot.exists()) {

                    // Vibrate on successful scan
                    VibratorManager vibratorManager = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                    vibrator = vibratorManager.getDefaultVibrator();
                    VibrationEffect vibrationEffect = VibrationEffect.createOneShot(100, DEFAULT_AMPLITUDE);
                    vibrator.vibrate(vibrationEffect);

                    // Pass the dishId to the dish fragment
                    Intent intent = new Intent(CustomCaptureActivity.this, HomeActivity.class);
                    intent.putExtra("dishId", dishId);
                    startActivity(intent);
                }
                else {
                    Toast.makeText(CustomCaptureActivity.this, "Seems like that dish doesn't exist. Maybe try again?", Toast.LENGTH_LONG).show();
                }
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception e) {
                Log.e("Firestore", "Error fetching document", e);
            }
        });
    }

}