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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import id.mohamadsuhendy.tugasprojectakhir.database.AppDatabase;
import id.mohamadsuhendy.tugasprojectakhir.database.TranslationHistory;
import id.mohamadsuhendy.tugasprojectakhir.databinding.ActivitySignScannerBinding;
import id.mohamadsuhendy.tugasprojectakhir.utils.HapticAudioHelper;
import id.mohamadsuhendy.tugasprojectakhir.utils.TTSManager;

public class SignScannerActivity extends AppCompatActivity {

    private static final String TAG = "SignScanner";
    private static final int CAMERA_PERMISSION_CODE = 10;

    private ActivitySignScannerBinding binding;
    private HapticAudioHelper hapticAudioHelper;
    private TTSManager ttsManager;
    private ExecutorService cameraExecutor;

    private GestureRecognizer gestureRecognizer;
    private String lastGesture = "";
    private long lastGestureTime = 0;

    // Mapping gesture names to Indonesian translations
    private static final Map<String, String> GESTURE_MAP = new HashMap<>();
    static {
        // Built-in MediaPipe Gestures
        GESTURE_MAP.put("Thumb_Up", "Bagus! 👍");
        GESTURE_MAP.put("Thumb_Down", "Tidak Bagus 👎");
        GESTURE_MAP.put("Open_Palm", "Halo / Berhenti ✋");
        GESTURE_MAP.put("Closed_Fist", "Ya / Setuju ✊");
        GESTURE_MAP.put("Pointing_Up", "Perhatikan ☝️");
        GESTURE_MAP.put("Victory", "Damai / Dua ✌️");
        GESTURE_MAP.put("ILoveYou", "Aku Sayang Kamu 🤟");

        // Custom Heuristic Gestures
        GESTURE_MAP.put("Huruf L", "Huruf L 👆");
        GESTURE_MAP.put("Huruf I", "Huruf I 🤙");
        GESTURE_MAP.put("Huruf B", "Huruf B 🖐️");
        GESTURE_MAP.put("Huruf D / Angka 1", "Huruf D / Angka 1 ☝️");
        GESTURE_MAP.put("Huruf W / Angka 3", "Huruf W / Angka 3 🤟");
        GESTURE_MAP.put("Huruf Y / Santai", "Huruf Y / Santai 🤙");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignScannerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        hapticAudioHelper = new HapticAudioHelper(this);
        ttsManager = TTSManager.getInstance(this);
        cameraExecutor = Executors.newSingleThreadExecutor();

        setupGestureRecognizer();

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        }

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnSpeak.setOnClickListener(v -> {
            String currentText = binding.tvGestureName.getText().toString();
            if (!currentText.equals("Arahkan tangan ke kamera...")) {
                ttsManager.speak(currentText);
                hapticAudioHelper.vibrateTick();
            }
        });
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
            Log.d(TAG, "GestureRecognizer initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize GestureRecognizer", e);
            runOnUiThread(() -> Toast.makeText(this, "Gagal memuat model AI: " + e.getMessage(), Toast.LENGTH_LONG).show());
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

                // Use FRONT camera for sign language (user faces camera)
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
            // Rotate the image to upright based on sensor orientation.
            // Do NOT mirror here — CameraX PreviewView already handles mirroring
            // for the front camera display, and we want MediaPipe's landmark
            // coordinates to match the raw (un-mirrored) coordinate space.
            int rotationDegrees = imageProxy.getImageInfo().getRotationDegrees();
            Matrix matrix = new Matrix();
            matrix.postRotate(rotationDegrees);
            Bitmap processedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);

            // These are the ACTUAL dimensions after rotation (may be swapped vs original)
            final int finalWidth = processedBitmap.getWidth();
            final int finalHeight = processedBitmap.getHeight();

            MPImage mpImage = new BitmapImageBuilder(processedBitmap).build();
            GestureRecognizerResult result = gestureRecognizer.recognize(mpImage);

            runOnUiThread(() -> {
                // Update hand overlay with PROCESSED dimensions
                if (result.landmarks() != null && !result.landmarks().isEmpty()) {
                    binding.handOverlay.setResults(
                            result.landmarks(),
                            finalWidth,
                            finalHeight
                    );
                } else {
                    binding.handOverlay.clear();
                }

                // Default to MediaPipe's result
                String gestureName = "None";
                float confidence = 0f;

                if (result.gestures() != null && !result.gestures().isEmpty() && !result.gestures().get(0).isEmpty()) {
                    Category topGesture = result.gestures().get(0).get(0);
                    if (topGesture.score() > 0.60f && !topGesture.categoryName().equals("None")) {
                        gestureName = topGesture.categoryName();
                        confidence = topGesture.score();
                    }
                }

                // If MediaPipe didn't find anything, use our Custom Math Algorithm
                if (gestureName.equals("None") && result.landmarks() != null && !result.landmarks().isEmpty()) {
                    String customGesture = detectCustomGesture(result.landmarks().get(0));
                    if (!customGesture.equals("None")) {
                        gestureName = customGesture;
                        confidence = 0.99f;
                    }
                }

                if (!gestureName.equals("None")) {
                    String translation = GESTURE_MAP.getOrDefault(gestureName, gestureName);

                    binding.tvGestureName.setText(translation);
                    binding.tvGestureConfidence.setText(
                            String.format("Keyakinan: %.0f%% | Isyarat: %s", confidence * 100, gestureName)
                    );

                    // Auto-speak if new gesture detected (with 3s cooldown)
                    long now = System.currentTimeMillis();
                    if (!gestureName.equals(lastGesture) || (now - lastGestureTime > 3000)) {
                        lastGesture = gestureName;
                        lastGestureTime = now;
                        ttsManager.speak(translation);
                        hapticAudioHelper.vibrateTick();

                        // Save to history
                        saveToHistory(gestureName, translation, confidence);
                    }
                } else {
                    binding.tvGestureName.setText("Arahkan tangan ke kamera...");
                    binding.tvGestureConfidence.setText("Tunjukkan isyarat tangan Anda");
                    lastGesture = "";
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error processing image", e);
        } finally {
            imageProxy.close();
        }
    }



    private void saveToHistory(String gestureName, String translation, float confidence) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(this);
                TranslationHistory history = new TranslationHistory();
                history.gestureName = gestureName;
                history.translation = translation;
                history.confidence = confidence;
                history.timestamp = System.currentTimeMillis();
                db.historyDao().insert(history);
            } catch (Exception e) {
                Log.e(TAG, "Failed to save history", e);
            }
        });
    }

    // --- CUSTOM HEURISTIC GESTURE ALGORITHM ---
    private String detectCustomGesture(List<NormalizedLandmark> landmarks) {
        if (landmarks == null || landmarks.size() < 21) return "None";

        boolean thumbIsOpen = isThumbOpen(landmarks);
        boolean indexIsOpen = isFingerOpen(landmarks, 5, 6, 8);
        boolean middleIsOpen = isFingerOpen(landmarks, 9, 10, 12);
        boolean ringIsOpen = isFingerOpen(landmarks, 13, 14, 16);
        boolean pinkyIsOpen = isFingerOpen(landmarks, 17, 18, 20);

        // Huruf L: Thumb and Index open, others closed
        if (thumbIsOpen && indexIsOpen && !middleIsOpen && !ringIsOpen && !pinkyIsOpen) {
            return "Huruf L";
        }
        
        // Huruf I: Only pinky is open
        if (!thumbIsOpen && !indexIsOpen && !middleIsOpen && !ringIsOpen && pinkyIsOpen) {
            return "Huruf I";
        }
        
        // Huruf B: 4 fingers open, thumb folded
        if (!thumbIsOpen && indexIsOpen && middleIsOpen && ringIsOpen && pinkyIsOpen) {
            return "Huruf B";
        }

        // Huruf D / Angka 1: Only index open
        if (!thumbIsOpen && indexIsOpen && !middleIsOpen && !ringIsOpen && !pinkyIsOpen) {
            return "Huruf D / Angka 1";
        }

        // Huruf W / Angka 3: Index, middle, ring open
        if (!thumbIsOpen && indexIsOpen && middleIsOpen && ringIsOpen && !pinkyIsOpen) {
            return "Huruf W / Angka 3";
        }

        // Huruf Y: Thumb and pinky open
        if (thumbIsOpen && !indexIsOpen && !middleIsOpen && !ringIsOpen && pinkyIsOpen) {
            return "Huruf Y / Santai";
        }

        return "None";
    }

    private boolean isFingerOpen(List<NormalizedLandmark> landmarks, int mcpIdx, int pipIdx, int tipIdx) {
        NormalizedLandmark wrist = landmarks.get(0);
        NormalizedLandmark pip = landmarks.get(pipIdx);
        NormalizedLandmark tip = landmarks.get(tipIdx);
        
        float distTip = getDistance(wrist, tip);
        float distPip = getDistance(wrist, pip);
        
        return distTip > distPip;
    }

    private boolean isThumbOpen(List<NormalizedLandmark> landmarks) {
        NormalizedLandmark tip = landmarks.get(4);
        NormalizedLandmark ip = landmarks.get(3);
        NormalizedLandmark pinkyMcp = landmarks.get(17);
        
        float distTip = getDistance(pinkyMcp, tip);
        float distIp = getDistance(pinkyMcp, ip);
        
        return distTip > distIp; 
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
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                ttsManager.speak("Izin kamera ditolak.");
                Toast.makeText(this, "Izin kamera ditolak.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        ttsManager.speak("Penerjemah Isyarat aktif. Arahkan tangan ke kamera depan.");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (gestureRecognizer != null) gestureRecognizer.close();
        hapticAudioHelper.release();
    }
}
