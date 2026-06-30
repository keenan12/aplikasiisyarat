package id.mohamadsuhendy.tugasprojectakhir;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;

import java.util.List;

/**
 * Custom view that draws hand skeleton (landmarks + connections) on top of camera preview.
 * 
 * Because the front camera preview is mirrored by CameraX but the AI model
 * processes the raw (un-mirrored) image, we need to flip the X coordinates
 * when drawing so the skeleton aligns with the mirrored preview.
 */
public class HandOverlayView extends View {

    private List<List<NormalizedLandmark>> handLandmarks;
    private int imageWidth = 1;
    private int imageHeight = 1;
    private boolean isFrontCamera = true; // default to front camera

    private final Paint dotPaint;
    private final Paint linePaint;
    private final Paint thumbPaint;
    private final Paint glowPaint;

    // MediaPipe hand landmark connections
    private static final int[][] HAND_CONNECTIONS = {
            {0, 1}, {1, 2}, {2, 3}, {3, 4},
            {0, 5}, {5, 6}, {6, 7}, {7, 8},
            {0, 9}, {9, 10}, {10, 11}, {11, 12},
            {0, 13}, {13, 14}, {14, 15}, {15, 16},
            {0, 17}, {17, 18}, {18, 19}, {19, 20},
            {5, 9}, {9, 13}, {13, 17}
    };

    public HandOverlayView(Context context) {
        this(context, null);
    }

    public HandOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);

        dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotPaint.setColor(Color.parseColor("#00E5FF"));
        dotPaint.setStyle(Paint.Style.FILL);

        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(Color.parseColor("#80DEEA"));
        linePaint.setStrokeWidth(6f);
        linePaint.setStyle(Paint.Style.STROKE);

        thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        thumbPaint.setColor(Color.parseColor("#FF4081"));
        thumbPaint.setStyle(Paint.Style.FILL);

        glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setColor(Color.parseColor("#4000E5FF"));
        glowPaint.setStyle(Paint.Style.FILL);
    }

    public void setResults(List<List<NormalizedLandmark>> landmarks, int inputWidth, int inputHeight) {
        this.handLandmarks = landmarks;
        this.imageWidth = inputWidth;
        this.imageHeight = inputHeight;
        postInvalidate();
    }
    
    public void setFrontCamera(boolean frontCamera) {
        this.isFrontCamera = frontCamera;
    }

    public void clear() {
        this.handLandmarks = null;
        postInvalidate();
    }
    
    /**
     * Convert a normalized landmark coordinate to view coordinates,
     * accounting for aspect ratio and front camera mirroring.
     */
    private float toViewX(float normalizedX, float viewWidth, float scaleFactor, float offsetX) {
        float x = normalizedX * imageWidth * scaleFactor + offsetX;
        if (isFrontCamera) {
            // Mirror X because preview is mirrored but AI coordinates are not
            x = viewWidth - x;
        }
        return x;
    }
    
    private float toViewY(float normalizedY, float viewHeight, float scaleFactor, float offsetY) {
        return normalizedY * imageHeight * scaleFactor + offsetY;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (handLandmarks == null || handLandmarks.isEmpty()) {
            return;
        }

        float viewWidth = getWidth();
        float viewHeight = getHeight();

        // Calculate scale and offset for proper aspect-ratio mapping.
        // PreviewView fillCenter scales to fill and centers the overflow.
        float imageAspect = (float) imageWidth / imageHeight;
        float viewAspect = viewWidth / viewHeight;

        float scaleFactor;
        float offsetX = 0;
        float offsetY = 0;

        if (imageAspect > viewAspect) {
            scaleFactor = viewHeight / imageHeight;
            offsetX = (viewWidth - imageWidth * scaleFactor) / 2f;
        } else {
            scaleFactor = viewWidth / imageWidth;
            offsetY = (viewHeight - imageHeight * scaleFactor) / 2f;
        }

        for (List<NormalizedLandmark> hand : handLandmarks) {
            // Draw connections
            for (int[] connection : HAND_CONNECTIONS) {
                NormalizedLandmark start = hand.get(connection[0]);
                NormalizedLandmark end = hand.get(connection[1]);

                float startX = toViewX(start.x(), viewWidth, scaleFactor, offsetX);
                float startY = toViewY(start.y(), viewHeight, scaleFactor, offsetY);
                float endX = toViewX(end.x(), viewWidth, scaleFactor, offsetX);
                float endY = toViewY(end.y(), viewHeight, scaleFactor, offsetY);

                canvas.drawLine(startX, startY, endX, endY, linePaint);
            }

            // Draw landmarks (dots)
            for (int i = 0; i < hand.size(); i++) {
                NormalizedLandmark landmark = hand.get(i);
                float x = toViewX(landmark.x(), viewWidth, scaleFactor, offsetX);
                float y = toViewY(landmark.y(), viewHeight, scaleFactor, offsetY);

                boolean isFingertip = (i == 4 || i == 8 || i == 12 || i == 16 || i == 20);
                float radius = isFingertip ? 14f : 8f;

                if (isFingertip) {
                    canvas.drawCircle(x, y, radius * 2.5f, glowPaint);
                }

                if (i == 4) {
                    canvas.drawCircle(x, y, radius, thumbPaint);
                } else {
                    canvas.drawCircle(x, y, radius, dotPaint);
                }
            }
        }
    }
}
