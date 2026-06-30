package id.mohamadsuhendy.tugasprojectakhir;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import id.mohamadsuhendy.tugasprojectakhir.databinding.ActivityMainBinding;
import id.mohamadsuhendy.tugasprojectakhir.utils.HapticAudioHelper;
import id.mohamadsuhendy.tugasprojectakhir.utils.TTSManager;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private HapticAudioHelper hapticAudioHelper;
    private TTSManager ttsManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        hapticAudioHelper = new HapticAudioHelper(this);
        ttsManager = TTSManager.getInstance(this);

        binding.btnScanner.setOnClickListener(v -> {
            hapticAudioHelper.vibrateTick();
            ttsManager.speak("Penerjemah Isyarat");
            startActivity(new Intent(this, SignScannerActivity.class));
        });

        binding.btnHistory.setOnClickListener(v -> {
            hapticAudioHelper.vibrateTick();
            ttsManager.speak("Riwayat Terjemahan");
            startActivity(new Intent(this, HistoryActivity.class));
        });

        binding.btnDictionary.setOnClickListener(v -> {
            hapticAudioHelper.vibrateTick();
            ttsManager.speak("Kamus Isyarat");
            startActivity(new Intent(this, DictionaryActivity.class));
        });

        binding.btnQuiz.setOnClickListener(v -> {
            hapticAudioHelper.vibrateTick();
            ttsManager.speak("Kuis");
            startActivity(new Intent(this, QuizActivity.class));
        });

        binding.btnPractice.setOnClickListener(v -> {
            hapticAudioHelper.vibrateTick();
            ttsManager.speak("Praktik Isyarat A I");
            startActivity(new Intent(this, PracticeActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Speak welcome message
        TTSManager.getInstance(this).speak("Aplikasi IsyaratKu siap digunakan. Silakan pilih fitur di layar.");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        hapticAudioHelper.release();
    }
}