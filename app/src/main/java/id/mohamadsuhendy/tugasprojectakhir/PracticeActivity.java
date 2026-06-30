package id.mohamadsuhendy.tugasprojectakhir;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.gesturerecognizer.GestureRecognizer;
import com.google.mediapipe.tasks.vision.gesturerecognizer.GestureRecognizerResult;
import com.google.mediapipe.tasks.components.containers.Category;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import id.mohamadsuhendy.tugasprojectakhir.databinding.ActivityPracticeBinding;
import id.mohamadsuhendy.tugasprojectakhir.utils.HapticAudioHelper;
import id.mohamadsuhendy.tugasprojectakhir.utils.TTSManager;

public class PracticeActivity extends AppCompatActivity {

    private static final String TAG = "PracticeActivity";
    private static final int CAMERA_PERMISSION_CODE = 10;

    private ActivityPracticeBinding binding;
    private HapticAudioHelper hapticAudioHelper;
    private TTSManager ttsManager;
    private ExecutorService cameraExecutor;
    private GestureRecognizer gestureRecognizer;

    private List<String> challenges;
    private String currentTarget = "";
    private long lastSuccessTime = 0;
    
    // Reverse map to map readable names to MediaPipe internal names
    private static final Map<String, String> REVERSE_MAP = new HashMap<>();
    static {
        REVERSE_MAP.put("Bagus! 👍", "Thumb_Up");
        REVERSE_MAP.put("Tidak Bagus 👎", "Thumb_Down");
        REVERSE_MAP.put("Halo / Berhenti ✋", "Open_Palm");
        REVERSE_MAP.put("Ya / Setuju ✊", "Closed_Fist");
        REVERSE_MAP.put("Perhatikan ☝️", "Pointing_Up");
        REVERSE_MAP.put("Damai / Dua ✌️", "Victory");
        REVERSE_MAP.put("Aku Sayang Kamu 🤟", "ILoveYou");
        REVERSE_MAP.put("Huruf L 👆", "Huruf L");
        REVERSE_MAP.put("Huruf I 🤙", "Huruf I");
        REVERSE_MAP.put("Huruf B 🖐️", "Huruf B");
        REVERSE_MAP.put("Huruf D / Angka 1 ☝️", "Huruf D / Angka 1");
        REVERSE_MAP.put("Huruf W / Angka 3 🤟", "Huruf W / Angka 3");
        REVERSE_MAP.put("Huruf Y / Santai 🤙", "Huruf Y / Santai");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPracticeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        hapticAudioHelper = new HapticAudioHelper(this);
        ttsManager = TTSManager.getInstance(this);
        cameraExecutor = Executors.newSingleThreadExecutor();
        
        challenges = new ArrayList<>(REVERSE_MAP.keySet());

        setupGestureRecognizer();

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnSkip.setOnClickListener(v -> nextChallenge());
        
        nextChallenge();
    }
    
    private void nextChallenge() {
        if (challenges.isEmpty()) return;
        Random random = new Random();
        currentTarget = challenges.get(random.nextInt(challenges.size()));
        binding.tvTargetGesture.setText(currentTarget);
        binding.tvFeedback.setText("Arahkan tangan ke kamera...");
        ttsManager.speak("Peragakan isyarat: " + currentTarget);
    }

    private void setupGestureRecognizer() {
        try {
            BaseOptions baseOptions = BaseOptions.builder()
                    .setModelAssetPath("gesture_recognizer.task")
                    .build();

            GestureRecognizer.GestureRecognizerOptions options =
                    GestureRecognizer.GestureRecognizerOptions.builder()
                            .setBaseOptions(baseOptions)
                            .setRunningMode(RunningMode.IMAGE)
                            .setNumHands(1)
                            .setMinHandDetectionConfidence(0.3f)
                            .setMinTrackingConfidence(0.3f)
                            .setMinHandPresenceConfidence(0.3f)
                            .build();

            gestureRecognizer = GestureRecognizer.createFromOptions(this, options);
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize GestureRecognizer", e);
            runOnUiThread(() -> Toast.makeText(this, "Gagal memuat model AI", Toast.LENGTH_LONG).show());
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(binding.viewFinder.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, this::processImage);

                CameraSelector cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA;
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Camera binding failed", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void processImage(ImageProxy imageProxy) {
        if (gestureRecognizer == null) {
            imageProxy.close();
            return;
        }

        try {
            Bitmap bitmap = imageProxy.toBitmap();
            // Only rotate — do NOT mirror. PreviewView handles front camera mirroring.
            int rotationDegrees = imageProxy.getImageInfo().getRotationDegrees();
            Matrix matrix = new Matrix();
            matrix.postRotate(rotationDegrees);
            Bitmap processedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);

            final int finalWidth = processedBitmap.getWidth();
            final int finalHeight = processedBitmap.getHeight();

            MPImage mpImage = new BitmapImageBuilder(processedBitmap).build();
            GestureRecognizerResult result = gestureRecognizer.recognize(mpImage);

            runOnUiThread(() -> {
                if (result.landmarks() != null && !result.landmarks().isEmpty()) {
                    binding.handOverlay.setResults(
                            result.landmarks(),
                            finalWidth,
                            finalHeight
                    );
                } else {
                    binding.handOverlay.clear();
                }

                String gestureName = "None";

                if (result.gestures() != null && !result.gestures().isEmpty() && !result.gestures().get(0).isEmpty()) {
                    Category topGesture = result.gestures().get(0).get(0);
                    if (topGesture.score() > 0.60f && !topGesture.categoryName().equals("None")) {
                        gestureName = topGesture.categoryName();
                    }
                }

                if (gestureName.equals("None") && result.landmarks() != null && !result.landmarks().isEmpty()) {
                    String customGesture = detectCustomGesture(result.landmarks().get(0));
                    if (!customGesture.equals("None")) {
                        gestureName = customGesture;
                    }
                }
                
                long now = System.currentTimeMillis();
                if (now - lastSuccessTime < 2000) {
                    return; // Cooldown
                }

                if (!gestureName.equals("None")) {
                    String expectedInternalName = REVERSE_MAP.get(currentTarget);
                    
                    if (gestureName.equals(expectedInternalName)) {
                        binding.tvFeedback.setText("Berhasil! 🎉");
                        hapticAudioHelper.vibrateTick();
                        ttsManager.speak("Benar sekali!");
                        lastSuccessTime = now;
                        
                        binding.tvFeedback.postDelayed(this::nextChallenge, 2000);
                    } else {
                        binding.tvFeedback.setText("Terdeteksi: " + getReadableName(gestureName));
                    }
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error processing image", e);
        } finally {
            imageProxy.close();
        }
    }
    
    private String getReadableName(String internalName) {
        for (Map.Entry<String, String> entry : REVERSE_MAP.entrySet()) {
            if (entry.getValue().equals(internalName)) {
                return entry.getKey();
            }
        }
        return internalName;
    }

    // --- CUSTOM HEURISTIC GESTURE ALGORITHM ---
    private String detectCustomGesture(List<NormalizedLandmark> landmarks) {
        if (landmarks == null || landmarks.size() < 21) return "None";

        boolean thumbIsOpen = isThumbOpen(landmarks);
        boolean indexIsOpen = isFingerOpen(landmarks, 5, 6, 8);
        boolean middleIsOpen = isFingerOpen(landmarks, 9, 10, 12);
        boolean ringIsOpen = isFingerOpen(landmarks, 13, 14, 16);
        boolean pinkyIsOpen = isFingerOpen(landmarks, 17, 18, 20);

        if (thumbIsOpen && indexIsOpen && !middleIsOpen && !ringIsOpen && !pinkyIsOpen) return "Huruf L";
        if (!thumbIsOpen && !indexIsOpen && !middleIsOpen && !ringIsOpen && pinkyIsOpen) return "Huruf I";
        if (!thumbIsOpen && indexIsOpen && middleIsOpen && ringIsOpen && pinkyIsOpen) return "Huruf B";
        if (!thumbIsOpen && indexIsOpen && !middleIsOpen && !ringIsOpen && !pinkyIsOpen) return "Huruf D / Angka 1";
        if (!thumbIsOpen && indexIsOpen && middleIsOpen && ringIsOpen && !pinkyIsOpen) return "Huruf W / Angka 3";
        if (thumbIsOpen && !indexIsOpen && !middleIsOpen && !ringIsOpen && pinkyIsOpen) return "Huruf Y / Santai";

        return "None";
    }

    private boolean isFingerOpen(List<NormalizedLandmark> landmarks, int mcpIdx, int pipIdx, int tipIdx) {
        NormalizedLandmark wrist = landmarks.get(0);
        NormalizedLandmark pip = landmarks.get(pipIdx);
        NormalizedLandmark tip = landmarks.get(tipIdx);
        return getDistance(wrist, tip) > getDistance(wrist, pip);
    }

    private boolean isThumbOpen(List<NormalizedLandmark> landmarks) {
        NormalizedLandmark tip = landmarks.get(4);
        NormalizedLandmark ip = landmarks.get(3);
        NormalizedLandmark pinkyMcp = landmarks.get(17);
        return getDistance(pinkyMcp, tip) > getDistance(pinkyMcp, ip); 
    }

    private float getDistance(NormalizedLandmark a, NormalizedLandmark b) {
        return (float) Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2));
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE && allPermissionsGranted()) {
            startCamera();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (gestureRecognizer != null) gestureRecognizer.close();
        hapticAudioHelper.release();
    }
}
