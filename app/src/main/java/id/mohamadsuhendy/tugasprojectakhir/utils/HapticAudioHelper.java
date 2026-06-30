package id.mohamadsuhendy.tugasprojectakhir.utils;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

public class HapticAudioHelper {

    private Vibrator vibrator;
    private ToneGenerator toneGenerator;

    public HapticAudioHelper(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vibratorManager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vibratorManager != null) {
                vibrator = vibratorManager.getDefaultVibrator();
            }
        } else {
            vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        }

        // Initialize ToneGenerator for playing frequencies
        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
        } catch (RuntimeException e) {
            // ToneGenerator may fail on some devices
            toneGenerator = null;
        }
    }

    public void vibrateTick() {
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(50);
            }
        }
    }

    public void vibratePattern(long[] pattern, int repeat) {
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, repeat));
            } else {
                vibrator.vibrate(pattern, repeat);
            }
        }
    }

    /**
     * Cancels any ongoing vibration immediately.
     */
    public void cancelVibration() {
        if (vibrator != null) {
            vibrator.cancel();
        }
    }

    public void playTone(int toneType, int durationMs) {
        if (toneGenerator != null) {
            toneGenerator.startTone(toneType, durationMs);
        }
    }

    public void stopTone() {
        if (toneGenerator != null) {
            toneGenerator.stopTone();
        }
    }

    public void release() {
        cancelVibration();
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
    }
}
