package id.mohamadsuhendy.tugasprojectakhir;

import android.media.ToneGenerator;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.mohamadsuhendy.tugasprojectakhir.utils.HapticAudioHelper;
import id.mohamadsuhendy.tugasprojectakhir.utils.TTSManager;

public class QuizActivity extends AppCompatActivity {

    private TTSManager ttsManager;
    private HapticAudioHelper hapticAudioHelper;

    private TextView tvScore, tvQuestionNumber, tvQuestionEmoji, tvQuestionHint;
    private MaterialButton btnOption1, btnOption2, btnOption3, btnOption4;
    private LinearProgressIndicator progressBar;

    private int score = 0;
    private int currentIndex = 0;
    private boolean answered = false;

    private List<QuizItem> quizItems;

    static class QuizItem {
        String emoji;
        String gestureName;
        String correctAnswer;

        QuizItem(String emoji, String gestureName, String correctAnswer) {
            this.emoji = emoji;
            this.gestureName = gestureName;
            this.correctAnswer = correctAnswer;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        ttsManager = TTSManager.getInstance(this);
        hapticAudioHelper = new HapticAudioHelper(this);

        tvScore = findViewById(R.id.tvScore);
        tvQuestionNumber = findViewById(R.id.tvQuestionNumber);
        tvQuestionEmoji = findViewById(R.id.tvQuestionEmoji);
        tvQuestionHint = findViewById(R.id.tvQuestionHint);
        progressBar = findViewById(R.id.progressBar);
        btnOption1 = findViewById(R.id.btnOption1);
        btnOption2 = findViewById(R.id.btnOption2);
        btnOption3 = findViewById(R.id.btnOption3);
        btnOption4 = findViewById(R.id.btnOption4);
        ImageButton btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        setupQuiz();
        loadQuestion();

        btnOption1.setOnClickListener(v -> checkAnswer(btnOption1));
        btnOption2.setOnClickListener(v -> checkAnswer(btnOption2));
        btnOption3.setOnClickListener(v -> checkAnswer(btnOption3));
        btnOption4.setOnClickListener(v -> checkAnswer(btnOption4));
    }

    private void setupQuiz() {
        quizItems = new ArrayList<>();
        quizItems.add(new QuizItem("👍", "Thumb Up", "Bagus!"));
        quizItems.add(new QuizItem("👎", "Thumb Down", "Tidak Bagus"));
        quizItems.add(new QuizItem("✋", "Open Palm", "Halo / Berhenti"));
        quizItems.add(new QuizItem("✊", "Closed Fist", "Ya / Setuju"));
        quizItems.add(new QuizItem("☝️", "Pointing Up", "Perhatikan"));
        quizItems.add(new QuizItem("✌️", "Victory", "Damai / Dua"));
        quizItems.add(new QuizItem("🤟", "I Love You", "Aku Sayang Kamu"));
        quizItems.add(new QuizItem("✊", "Huruf A", "Kepalan tangan"));
        quizItems.add(new QuizItem("🖐️", "Huruf B", "Telapak terbuka"));
        quizItems.add(new QuizItem("👆", "Huruf L", "Telunjuk & jempol L"));
        Collections.shuffle(quizItems);
        progressBar.setMax(quizItems.size());
    }

    private void loadQuestion() {
        if (currentIndex >= quizItems.size()) {
            showFinalResult();
            return;
        }

        answered = false;
        QuizItem item = quizItems.get(currentIndex);

        tvQuestionNumber.setText("Pertanyaan " + (currentIndex + 1) + " / " + quizItems.size());
        tvQuestionEmoji.setText(item.emoji);
        tvQuestionHint.setText("(" + item.gestureName + ")");
        progressBar.setProgress(currentIndex);

        // Generate 4 options (1 correct + 3 wrong)
        List<String> allAnswers = new ArrayList<>();
        allAnswers.add(item.correctAnswer);

        // Pool of wrong answers
        List<String> wrongPool = new ArrayList<>();
        wrongPool.add("Bagus!");
        wrongPool.add("Tidak Bagus");
        wrongPool.add("Halo / Berhenti");
        wrongPool.add("Ya / Setuju");
        wrongPool.add("Perhatikan");
        wrongPool.add("Damai / Dua");
        wrongPool.add("Aku Sayang Kamu");
        wrongPool.add("Kepalan tangan");
        wrongPool.add("Telapak terbuka");
        wrongPool.add("Telunjuk & jempol L");
        wrongPool.remove(item.correctAnswer);
        Collections.shuffle(wrongPool);

        for (int i = 0; i < 3 && i < wrongPool.size(); i++) {
            allAnswers.add(wrongPool.get(i));
        }
        Collections.shuffle(allAnswers);

        MaterialButton[] buttons = {btnOption1, btnOption2, btnOption3, btnOption4};
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setText(allAnswers.get(i));
            buttons[i].setEnabled(true);
            // Force white background + dark text for visibility in ALL themes
            buttons[i].setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
            buttons[i].setStrokeColorResource(R.color.primary);
            buttons[i].setTextColor(0xFF0F172A); // Dark slate text
        }

        ttsManager.speak("Pertanyaan " + (currentIndex + 1) + ". " + item.gestureName + " berarti apa?");
    }

    private void checkAnswer(MaterialButton selectedBtn) {
        if (answered) return;
        answered = true;

        QuizItem item = quizItems.get(currentIndex);
        String selected = selectedBtn.getText().toString();

        MaterialButton[] buttons = {btnOption1, btnOption2, btnOption3, btnOption4};

        if (selected.equals(item.correctAnswer)) {
            score += 10;
            selectedBtn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.success)));
            selectedBtn.setTextColor(getColor(R.color.white));
            hapticAudioHelper.playTone(ToneGenerator.TONE_PROP_PROMPT, 500);
            ttsManager.speak("Benar! " + item.correctAnswer);
        } else {
            selectedBtn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.error)));
            selectedBtn.setTextColor(getColor(R.color.white));
            // Highlight the correct answer
            for (MaterialButton btn : buttons) {
                if (btn.getText().toString().equals(item.correctAnswer)) {
                    btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.success)));
                    btn.setTextColor(getColor(R.color.white));
                }
            }
            hapticAudioHelper.playTone(ToneGenerator.TONE_CDMA_SOFT_ERROR_LITE, 500);
            ttsManager.speak("Salah. Jawaban yang benar: " + item.correctAnswer);
        }

        tvScore.setText("Skor: " + score);

        // Disable all buttons
        for (MaterialButton btn : buttons) {
            btn.setEnabled(false);
        }

        // Load next question after delay
        tvQuestionEmoji.postDelayed(() -> {
            currentIndex++;
            loadQuestion();
        }, 2500);
    }

    private void showFinalResult() {
        tvQuestionNumber.setText("Kuis Selesai!");
        tvQuestionHint.setText("");

        int totalPossible = quizItems.size() * 10;
        float percentage = (float) score / totalPossible * 100;

        String emoji;
        String message;
        if (percentage >= 80) {
            emoji = "🏆";
            message = "Luar Biasa!";
        } else if (percentage >= 60) {
            emoji = "⭐";
            message = "Bagus!";
        } else if (percentage >= 40) {
            emoji = "💪";
            message = "Terus Belajar!";
        } else {
            emoji = "📚";
            message = "Ayo Coba Lagi!";
        }

        tvQuestionEmoji.setText(emoji);
        tvQuestionHint.setText(message + "\nSkor Akhir: " + score + " / " + totalPossible);
        tvQuestionHint.setTextSize(18);
        tvQuestionHint.setTextColor(getColor(R.color.text_primary));
        progressBar.setProgress(quizItems.size());

        MaterialButton[] buttons = {btnOption1, btnOption2, btnOption3, btnOption4};
        for (MaterialButton btn : buttons) {
            btn.setVisibility(android.view.View.GONE);
        }

        ttsManager.speak("Kuis selesai! " + message + " Skor akhir Anda " + score + " dari " + totalPossible);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        hapticAudioHelper.release();
    }
}
