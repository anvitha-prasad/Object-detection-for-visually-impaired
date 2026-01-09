package com.example.objectdetection;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.objectdetection.ML.Classifier;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.objectdetection.yolo.BoundingBox;
import com.example.objectdetection.yolo.Constants;
import com.example.objectdetection.yolo.Detector;
import com.example.objectdetection.yolo.OverlayView;

import com.google.mediapipe.tasks.components.containers.Category;
import com.google.mediapipe.tasks.components.containers.Detection;
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetectionResult;

import java.io.FileDescriptor;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ObjectDetection extends AppCompatActivity implements Detector.DetectorListener {

    private static final int REQUEST_IMAGE_CAPTURE = 1;
    private static final int REQUEST_IMAGE_GALLERY = 2;
    private static final String[] REQUIRED_PERMISSIONS = new String[]{Manifest.permission.CAMERA};

    private ImageView imageView;
    private OverlayView overlayView;
    private TextView inferenceTimeText;

    private Detector detector;
    private ExecutorService executorService;
    private TextToSpeech textToSpeech;
    private GestureDetector gestureDetector;

    private final ActivityResultLauncher<String[]> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                // Permissions granted or denied
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_object_detection);

        imageView = findViewById(R.id.imageView);
        overlayView = findViewById(R.id.overlay);
        inferenceTimeText = findViewById(R.id.inferenceTime);

        executorService = Executors.newSingleThreadExecutor();

        // Initialize Detector
        executorService.execute(() -> detector = new Detector(
                getApplicationContext(),
                Constants.MODEL_PATH,
                Constants.LABELS_PATH,
                this
        ));

        // Initialize Text To Speech
        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech.setLanguage(Locale.US);
            }
        });

        // Request permissions
        if (!allPermissionsGranted()) {
            requestPermissionLauncher.launch(REQUIRED_PERMISSIONS);
        }

        // Gesture Detector → Single tap and Long press
        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                openGallery();
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                openCamera();
            }

            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }
        });

        // Set touch listener on ImageView
        imageView.setOnTouchListener((v, event) -> gestureDetector.onTouchEvent(event));
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_IMAGE_GALLERY);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        Bitmap selectedBitmap = null;

        if (requestCode == REQUEST_IMAGE_CAPTURE) {
            // From Camera
            Bundle extras = data.getExtras();
            Bitmap capturedBitmap = (Bitmap) extras.get("data");

            if (capturedBitmap != null) {
                selectedBitmap = resizeWithAspectRatio(capturedBitmap, 640, 640);
            }

        } else if (requestCode == REQUEST_IMAGE_GALLERY) {
            // From Gallery
            Uri imageUri = data.getData();
            try {
                Bitmap galleryBitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
                selectedBitmap = resizeWithAspectRatio(galleryBitmap, 640, 640);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (selectedBitmap != null) {
            imageView.setImageBitmap(selectedBitmap);

            if (detector != null) {
                detector.detect(selectedBitmap);
            }
        }
    }

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (detector != null) {
            detector.close();
        }
        executorService.shutdown();

        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
    }

    @Override
    public void onEmptyDetect() {
        runOnUiThread(() -> overlayView.clear());
    }

    @Override
    public void onDetect(List<BoundingBox> boundingBoxes, long inferenceTime) {
        runOnUiThread(() -> {
            inferenceTimeText.setText(inferenceTime + " ms");
            overlayView.setResults(boundingBoxes);

            StringBuilder detectedObjects = new StringBuilder();
            for (BoundingBox box : boundingBoxes) {
                detectedObjects.append(box.clsName).append(", ");
            }

            String speakText = detectedObjects.toString();
            if (!speakText.isEmpty()) {
                textToSpeech.speak("Detected " + speakText, TextToSpeech.QUEUE_FLUSH, null, null);
            }
        });
    }

    /**
     * Resize bitmap to target size with aspect ratio maintained and padding
     */
    private Bitmap resizeWithAspectRatio(Bitmap bitmap, int targetWidth, int targetHeight) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        float ratio = Math.min((float) targetWidth / width, (float) targetHeight / height);
        int newWidth = Math.round(width * ratio);
        int newHeight = Math.round(height * ratio);

        Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);

        Bitmap outputBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(outputBitmap);
        canvas.drawColor(Color.BLACK);
        canvas.drawBitmap(scaledBitmap, (targetWidth - newWidth) / 2f, (targetHeight - newHeight) / 2f, null);

        return outputBitmap;
    }
}
