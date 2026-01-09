package com.example.objectdetection;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Vibrator;
import android.view.View;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

public class MainActivity2 extends AppCompatActivity {

    RelativeLayout layout;
    private TTS tts;
    private TextView t1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main2);

        layout = findViewById(R.id.relativeLayout);
        tts = new TTS(this, Locale.ENGLISH);
        TextView text = findViewById(R.id.textview1);
        Vibrator vibe = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        t1 = findViewById(R.id.textview11);

        // Set a timer to speak the welcome message 2 seconds after the activity starts
        Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                tts.speak("Welcome to DRISHTI app. Swipe left to count Currency notes, Swipe right to detect text, Swipe up to detect currency note,Swipe Down to detect object");
            }
        }, 2000); // 2000 milliseconds = 2 seconds

        t1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                tts.speak("Welcome to DRISHTI app. Swipe left to count Currency notes, Swipe right to detect text, Swipe up to detect currency note,Swipe Down to detect object");
            }
        });

        layout.setOnTouchListener(new OnSwipeTouchListener(MainActivity2.this) {
            public void onClick() {
                vibe.vibrate(200);
                tts.speak("Swipe left to detect Currency notes");
                tts.speak("Swipe right to detect text");
            }

            @Override
            public void onSwipeLeft() {
                super.onSwipeLeft();
                tts.speak("Do Single tap to open the gallery and long press on screen to open camera and start counting and tap hear the counted amount");
                vibe.vibrate(200);
                startActivity(new Intent(MainActivity2.this, MainActivity.class));
                Toast.makeText(MainActivity2.this, "Swipe Left gesture detected", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onSwipeRight() {
                super.onSwipeRight();
                tts.speak("Put the camera in front of the text");
                vibe.vibrate(200);
                startActivity(new Intent(MainActivity2.this, TextToSpeech.class));
                Toast.makeText(MainActivity2.this, "Swipe Right gesture detected", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onSwipeUp() {
                super.onSwipeUp();
                tts.speak("Do single tap to open the gallery and long press on screen to open camera start detecting");
                vibe.vibrate(200);
                startActivity(new Intent(MainActivity2.this, DetectNotes.class));
                Toast.makeText(MainActivity2.this, "Swipe Up gesture detected", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onSwipeDown() {
                super.onSwipeDown();
                tts.speak("You swiped down to detect Objects.");
                vibe.vibrate(200);
                startActivity(new Intent(MainActivity2.this, ObjectDetection.class)); // Replace with your desired activity
                Toast.makeText(MainActivity2.this, "Swipe Down gesture detected", Toast.LENGTH_SHORT).show();
            }
        });

    }
}
