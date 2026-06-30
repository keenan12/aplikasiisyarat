package id.mohamadsuhendy.tugasprojectakhir.utils;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.util.Log;

import java.util.Locale;

public class TTSManager implements TextToSpeech.OnInitListener {

    private static final String TAG = "TTSManager";
    private TextToSpeech tts;
    private boolean isLoaded = false;
    private static TTSManager instance;

    private TTSManager(Context context) {
        tts = new TextToSpeech(context, this);
    }

    public static TTSManager getInstance(Context context) {
        if (instance == null) {
            instance = new TTSManager(context.getApplicationContext());
        }
        return instance;
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            Locale locale = new Locale("id", "ID"); // Default to Indonesian
            int result = tts.setLanguage(locale);

            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "Indonesian not supported, falling back to English");
                int fallbackResult = tts.setLanguage(Locale.US);
                if (fallbackResult != TextToSpeech.LANG_MISSING_DATA && fallbackResult != TextToSpeech.LANG_NOT_SUPPORTED) {
                    isLoaded = true; // FIX: Mark as loaded even with fallback language
                } else {
                    Log.e(TAG, "English also not supported");
                }
            } else {
                isLoaded = true;
            }
            
            // Set speech rate slightly slower for accessibility
            tts.setSpeechRate(0.9f);
        } else {
            Log.e(TAG, "TTS Initialization failed with status: " + status);
        }
    }

    public void speak(String text) {
        if (isLoaded && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_utterance");
        }
    }

    public void speakAppend(String text) {
        if (isLoaded && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_ADD, null, "tts_utterance_append");
        }
    }

    public void stop() {
        if (tts != null) {
            tts.stop();
        }
    }

    public void shutdown() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        instance = null;
    }
}
