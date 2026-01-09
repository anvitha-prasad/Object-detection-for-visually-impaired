package com.example.objectdetection;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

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
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.widget.TextView;


import com.google.mediapipe.tasks.components.containers.Category;
import com.google.mediapipe.tasks.components.containers.Detection;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetectionResult;

import java.io.FileDescriptor;
import java.io.IOException;
import java.security.Permission;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements ObjectDetectorHelper.DetectorListener,TextToSpeech.OnInitListener {

    private static final int RESULT_LOAD_IMAGE = 123;
    public static final int IMAGE_CAPTURE_CODE = 654;
    private static final int PERMISSION_CODE = 321;
    ImageView innerImage;
    private Uri image_uri;
String denomination1, totalAmount1 ;
    TextView textview2, textview3;
    private final float CONFIDENCE_THRESHOLD = 0.3f;

    private TextToSpeech textToSpeech;  //..
    int totalAmount = 0;
    ObjectDetectorHelper objectDetectorHelper;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        textToSpeech = new TextToSpeech(this, this);//..


        textview2 = findViewById(R.id.textView3);
        textview3 = findViewById(R.id.textView4);
        innerImage = findViewById(R.id.imageView2);
        innerImage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                startActivityForResult(galleryIntent, RESULT_LOAD_IMAGE);
            }
        });

        innerImage.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M){
                    if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_DENIED || checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            == PackageManager.PERMISSION_DENIED){
                        String[] permission = {Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE};
                        requestPermissions(permission, PERMISSION_CODE);
                    }
                    else {
                        openCamera();
                    }
                }

                else {
                    openCamera();
                }
                return false;
            }
        });

        objectDetectorHelper = new ObjectDetectorHelper(0.5f,ObjectDetectorHelper.MAX_RESULTS_DEFAULT,ObjectDetectorHelper.DELEGATE_CPU,"des.tflite", RunningMode.IMAGE,getApplicationContext(),this);


    }

    //open camera to capture picture
    private void openCamera() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.TITLE, "New Picture");
        values.put(MediaStore.Images.Media.DESCRIPTION, "From the Camera");
        image_uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, image_uri);
        startActivityForResult(cameraIntent, IMAGE_CAPTURE_CODE);


//        String serverUrl = "http://192.168.29.50:8080"; // Replace with your laptop's IP address
//        Intent webViewIntent = new Intent(this, WebViewActivity.class);
//        webViewIntent.putExtra("url", serverUrl);
//        startActivity(webViewIntent);
    }



    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RESULT_LOAD_IMAGE && resultCode == RESULT_OK && data != null){
            image_uri = data.getData();
            doInference();
        }

        if (requestCode == IMAGE_CAPTURE_CODE && resultCode == RESULT_OK){
            doInference();
        }
    }

//    //Passing image to the model, getting the results and drawing rectangles
//    public void  doInference(){
//        Bitmap bitmap = uriToBitmap(image_uri);
//        innerImage.setImageBitmap(bitmap);
//        Bitmap mutableBmp = bitmap.copy(Bitmap.Config.ARGB_8888,true);
//        Canvas canvas = new Canvas(mutableBmp);
//        Paint paint = new Paint();
//        paint.setColor(Color.RED);
//        paint.setStyle(Paint.Style.STROKE);
//        paint.setStrokeWidth((mutableBmp.getWidth() / 95));
//
//        Paint paintText = new Paint();
//        paintText.setColor(Color.BLUE);
//        paintText.setTextSize(mutableBmp.getWidth()/10);
//
//        ObjectDetectorHelper.ResultBundle resultBundle = objectDetectorHelper.detectImage(bitmap);
//        if(resultBundle != null){
//            Log.d("tryRess","results are not null");
//            List<ObjectDetectionResult> resultList = resultBundle.getResults();
//            StringBuilder speechText = new StringBuilder("I found ");
//            for (ObjectDetectionResult singleResult: resultList) {
//                List<Detection> detectionList =singleResult.detections();
//                for(Detection detection : detectionList){
//                    float confidence = 0;
//                    String objectName = "";
//                    for(Category category : detection.categories()){
//                        if(category.score()>confidence){
//                            confidence = category.score();
//                            objectName = category.categoryName();
//                        }
//                    }
//
//                    canvas.drawRect(detection.boundingBox(),paint);
//                    canvas.drawText(objectName,detection.boundingBox().left,detection.boundingBox().top,paintText);
//                    // Add object name to speech text
//                    speechText.append(objectName).append("   Rupees,");
//                }
//            }// Remove the trailing comma and space
//            if (speechText.length() > 8) {
//                speechText.delete(speechText.length() - 2, speechText.length());
//            }
//
//            // Speak the result
//            speakResult(speechText.toString());
//            innerImage.setImageBitmap(mutableBmp);
//        }else{
//            Log.d("tryRess","results are null");
//        }
//    }

    public void doInference() {
        Bitmap bitmap = uriToBitmap(image_uri);
        innerImage.setImageBitmap(bitmap);
        Bitmap mutableBmp = bitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(mutableBmp);
        Paint paint = new Paint();
        paint.setColor(Color.RED);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth((mutableBmp.getWidth() / 95));

        Paint paintText = new Paint();
        paintText.setColor(Color.BLUE);
        paintText.setTextSize(mutableBmp.getWidth() / 10);

        ObjectDetectorHelper.ResultBundle resultBundle = objectDetectorHelper.detectImage(bitmap);
        if (resultBundle != null) {
            Log.d("tryRess", "results are not null");
            List<ObjectDetectionResult> resultList = resultBundle.getResults();
            StringBuilder speechText = new StringBuilder("I found ");
//            int totalAmount = 0;

            for (ObjectDetectionResult singleResult : resultList) {
                List<Detection> detectionList = singleResult.detections();
                for (Detection detection : detectionList) {
                    float confidence = 0;
                    String objectName = "";
                    for (Category category : detection.categories()) {
                        if (category.score() > confidence) {
                            confidence = category.score();
                            objectName = category.categoryName();
                        }
                    }

                    // Check if the detected object is a currency note
                    if (isCurrency(objectName)) {
                        int denomination = getDenomination(objectName);
                        denomination1 = Integer.toString(denomination);
                        // Update total amount
                        totalAmount += denomination;

                        canvas.drawRect(detection.boundingBox(), paint);
                        canvas.drawText(objectName, detection.boundingBox().left, detection.boundingBox().top, paintText);

                        // Add object name to speech text
//                        speechText.append(objectName).append("   ");
                    }
                }
            }
textview2.setText("Detected Amount: "+denomination1);
            textview3.setText("Total Amount:"+String.valueOf(totalAmount));
            // Append total amount to speech text
            speechText.append("Detected Amount: "+denomination1).append(" rupees");
            speechText.append("Total Amount:"+String.valueOf(totalAmount)).append(" rupees");

            // Speak the result
            speakResult(speechText.toString());
            innerImage.setImageBitmap(mutableBmp);
        } else {
            Log.d("tryRess", "results are null");
        }
    }

    // Helper function to check if the detected object is a currency note
    private boolean isCurrency(String objectName) {
        // Add your logic here to identify currency notes based on class names
        // For example, you can check if objectName is one of the currency denominations
        return objectName.equals("10") || objectName.equals("20") || objectName.equals("50") ||
                objectName.equals("100") || objectName.equals("200") || objectName.equals("500") || objectName.equals("1000");
    }

    // Helper function to get the denomination value from the object name
    private int getDenomination(String objectName) {
        // Add your logic here to map object names to their corresponding denominations
        switch (objectName) {
            case "10": return 10;
            case "20": return 20;
            case "50": return 50;
            case "100": return 100;
            case "200": return 200;
            case "500": return 500;
            case "1000": return 1000;
            default: return 0; // Default value if not recognized
        }
    }


    //TODO rotate image if image captured on sumsong devices
    //Most phone cameras are landscape, meaning if you take the photo in portrait, the resulting photos will be rotated 90 degrees.
    @SuppressLint("Range")
    public Bitmap rotateBitmap(Bitmap input){
        String[] orientationColumn = {MediaStore.Images.Media.ORIENTATION};
        Cursor cur = getContentResolver().query(image_uri, orientationColumn, null, null, null);
        int orientation = -1;
        if (cur != null && cur.moveToFirst()) {
            orientation = cur.getInt(cur.getColumnIndex(orientationColumn[0]));
        }
        Log.d("tryOrientation",orientation+"");
        Matrix rotationMatrix = new Matrix();
        rotationMatrix.setRotate(orientation);
        Bitmap cropped = Bitmap.createBitmap(input,0,0, input.getWidth(), input.getHeight(), rotationMatrix, true);
        return cropped;
    }


    //takes image uri as input and return that image in a bitmap format
    private Bitmap uriToBitmap(Uri selectedFileUri) {
        try {
            ParcelFileDescriptor parcelFileDescriptor =
                    getContentResolver().openFileDescriptor(selectedFileUri, "r");
            FileDescriptor fileDescriptor = parcelFileDescriptor.getFileDescriptor();
            Bitmap image = BitmapFactory.decodeFileDescriptor(fileDescriptor);

            parcelFileDescriptor.close();
            return image;
        } catch (IOException e) {
            e.printStackTrace();
        }
        return  null;
    }

    //If user gives permission then launch camera
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if(requestCode == PERMISSION_CODE && grantResults.length>0 && grantResults[0] == PackageManager.PERMISSION_GRANTED){
            openCamera();
        }
    }


    @Override
    public void onResults(ObjectDetectorHelper.ResultBundle var1) {
        if (var1 != null) {
            List<ObjectDetectionResult> resultList = var1.getResults();
            StringBuilder speechText = new StringBuilder("I found ");

            for (ObjectDetectionResult singleResult : resultList) {
                List<Detection> detectionList = singleResult.detections();
                for (Detection detection : detectionList) {
                    float confidence = 0;
                    String objectName = "";
                    for (Category category : detection.categories()) {
                        if (category.score() > confidence) {
                            confidence = category.score();
                            objectName = category.categoryName();
                        }
                    }

                    // Add object name to speech text
                    speechText.append(objectName).append(",");
                }
            }

            // Remove the trailing comma and space
            if (speechText.length() > 2) {
                speechText.delete(speechText.length() - 2, speechText.length());
            }

            // Speak the result
            speakResult(speechText.toString());
        }
    }

    // Initialize TextToSpeech
    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int result = textToSpeech.setLanguage(Locale.US);

            if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("TextToSpeech", "Language is not supported.");
            }
        } else {
            Log.e("TextToSpeech", "Initialization failed.");
        }
    }
    // Speak the result
    private void speakResult(String text) {
        textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
    }

    // Release TextToSpeech when the activity is destroyed
    @Override
    protected void onDestroy() {
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
        super.onDestroy();
    }


    @Override
    public void onError(String var1, int var2) {

    }



}
