package com.example.includingspeakpe.activities;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.includingspeakpe.R;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker;
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SimpleHandDetectionActivity extends AppCompatActivity {
    private static final String TAG = "HandDetectionActivity";
    private static final int CAMERA_PERMISSION_CODE = 1001;
    private static final int TARGET_WIDTH = 640;
    private static final int TARGET_HEIGHT = 480;

    private HandLandmarker handLandmarker;
    private ExecutorService cameraExecutor;
    private ImageView overlayImageView;
    private PreviewView previewView;
    private Bitmap latestBitmap;
    private boolean isProcessing = false;

    private final Paint landmarkPaint;
    private final Paint connectionPaint;

    private FaceLandmarker faceLandmarker;

    private Bitmap bufferedBitmap;
    private final Object bitmapLock = new Object();

    private volatile HandLandmarkerResult latestHandResult;
    private volatile FaceLandmarkerResult latestFaceResult;
    private static final int[][] HAND_CONNECTIONS = {
            {0, 1}, {1, 2}, {2, 3}, {3, 4},
            {0, 5}, {5, 6}, {6, 7}, {7, 8},
            {5, 9}, {9, 10}, {10, 11}, {11, 12},
            {9, 13}, {13, 14}, {14, 15}, {15, 16},
            {13, 17}, {17, 18}, {18, 19}, {19, 20},
            {0, 17},
    };

    public SimpleHandDetectionActivity() {
        landmarkPaint = new Paint();
        landmarkPaint.setColor(Color.RED);
        landmarkPaint.setStyle(Paint.Style.FILL);
        landmarkPaint.setStrokeWidth(8f);

        connectionPaint = new Paint();
        connectionPaint.setColor(Color.GREEN);
        connectionPaint.setStyle(Paint.Style.STROKE);
        connectionPaint.setStrokeWidth(4f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_hand_detection);

        overlayImageView = findViewById(R.id.overlay_image_view);
        previewView = findViewById(R.id.preview_view);

        cameraExecutor = Executors.newSingleThreadExecutor();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_CODE);
        } else {
            initializeHandLandmarker();
            initializeFaceLandmarker();
        }
    }

    private void initializeHandLandmarker() {
        try {
            BaseOptions.Builder baseOptionsBuilder = BaseOptions.builder()
                    .setModelAssetPath("hand_landmarker.task");

            HandLandmarker.HandLandmarkerOptions options = HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(baseOptionsBuilder.build())
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setNumHands(2)
                    .setResultListener(this::onHandLandmarkerResult)
                    .setErrorListener(this::onHandLandmarkerError)
                    .build();

            handLandmarker = HandLandmarker.createFromOptions(this, options);
            startCamera();
        } catch (Exception e) {
            Log.e(TAG, "Error initializing HandLandmarker: ", e);
            Toast.makeText(this, "Error initializing hand detection", Toast.LENGTH_SHORT).show();
        }
    }


    private void initializeFaceLandmarker() {
        try {
            BaseOptions.Builder baseOptionsBuilder = BaseOptions.builder()
                    .setModelAssetPath("face_landmarker.task");

            FaceLandmarker.FaceLandmarkerOptions options = FaceLandmarker.FaceLandmarkerOptions.builder()
                    .setBaseOptions(baseOptionsBuilder.build())
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setNumFaces(1)
                    .setResultListener(this::onFaceLandmarkerResult)
                    .setErrorListener(error -> Log.e(TAG, "FaceLandmarker error: " + error.getMessage()))
                    .build();

            faceLandmarker = FaceLandmarker.createFromOptions(this, options);
        } catch (Exception e) {
            Log.e(TAG, "Error initializing FaceLandmarker: ", e);
            Toast.makeText(this, "Error initializing face detection", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateOverlayBitmap() {
        if (latestBitmap == null) return;

        synchronized (bitmapLock) {
            if (bufferedBitmap == null) {
                bufferedBitmap = latestBitmap.copy(Bitmap.Config.ARGB_8888, true);
            } else {
                Canvas clearCanvas = new Canvas(bufferedBitmap);
                clearCanvas.drawBitmap(latestBitmap, 0, 0, null);
            }

            Canvas canvas = new Canvas(bufferedBitmap);

            // Dibujar landmarks de la mano si existen
            if (latestHandResult != null && !latestHandResult.landmarks().isEmpty()) {
                for (List<NormalizedLandmark> landmarks : latestHandResult.landmarks()) {
                    for (int[] connection : HAND_CONNECTIONS) {
                        NormalizedLandmark start = landmarks.get(connection[0]);
                        NormalizedLandmark end = landmarks.get(connection[1]);

                        canvas.drawLine(
                                start.x() * bufferedBitmap.getWidth(),
                                start.y() * bufferedBitmap.getHeight(),
                                end.x() * bufferedBitmap.getWidth(),
                                end.y() * bufferedBitmap.getHeight(),
                                connectionPaint
                        );
                    }

                    for (NormalizedLandmark landmark : landmarks) {
                        canvas.drawCircle(
                                landmark.x() * bufferedBitmap.getWidth(),
                                landmark.y() * bufferedBitmap.getHeight(),
                                8f,
                                landmarkPaint
                        );
                    }
                }
            }

            // Dibujar landmarks del rostro (ojos)
            if (latestFaceResult != null && !latestFaceResult.faceLandmarks().isEmpty()) {
                Paint eyePaint = new Paint();
                eyePaint.setColor(Color.BLUE);
                eyePaint.setStyle(Paint.Style.FILL);
                eyePaint.setStrokeWidth(8f);

                List<NormalizedLandmark> landmarks = latestFaceResult.faceLandmarks().get(0);
                NormalizedLandmark leftEye = landmarks.get(468);
                NormalizedLandmark rightEye = landmarks.get(473);

                canvas.drawCircle(leftEye.x() * bufferedBitmap.getWidth(),
                        leftEye.y() * bufferedBitmap.getHeight(),
                        10f, eyePaint);
                canvas.drawCircle(rightEye.x() * bufferedBitmap.getWidth(),
                        rightEye.y() * bufferedBitmap.getHeight(),
                        10f, eyePaint);
            }

            runOnUiThread(() -> overlayImageView.setImageBitmap(bufferedBitmap));
        }
    }

    private void onFaceLandmarkerResult(FaceLandmarkerResult result, MPImage image) {
        latestFaceResult = result;
        updateOverlayBitmap();
    }

    private void onHandLandmarkerResult(HandLandmarkerResult result, MPImage image) {
        latestHandResult = result;
        updateOverlayBitmap();
    }


    private void onHandLandmarkerError(RuntimeException error) {
        Log.e(TAG, "Hand detection error: " + error.getMessage());
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder()
                        .setTargetResolution(new Size(TARGET_WIDTH, TARGET_HEIGHT))
                        .build();

                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(TARGET_WIDTH, TARGET_HEIGHT))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, this::analyzeImage);

                CameraSelector cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error starting camera: ", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private Bitmap imageProxyToBitmap(ImageProxy imageProxy) {
        ImageProxy.PlaneProxy[] planes = imageProxy.getPlanes();
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();

        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();

        byte[] nv21 = new byte[ySize + uSize + vSize];
        yBuffer.get(nv21, 0, ySize);
        byte[] uBytes = new byte[uSize];
        byte[] vBytes = new byte[vSize];
        uBuffer.get(uBytes);
        vBuffer.get(vBytes);

        for (int i = 0; i < uSize; i++) {
            nv21[ySize + (i * 2)] = vBytes[i];
            nv21[ySize + (i * 2) + 1] = uBytes[i];
        }

        YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21,
                imageProxy.getWidth(), imageProxy.getHeight(), null);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(
                new Rect(0, 0, imageProxy.getWidth(), imageProxy.getHeight()),
                100,  // Calidad máxima
                out
        );

        byte[] jpegBytes = out.toByteArray();
        Bitmap bitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.length);

        Matrix matrix = new Matrix();
        matrix.postRotate(imageProxy.getImageInfo().getRotationDegrees());
        matrix.postScale(-1f, 1f);  // espejo horizontal (cámara frontal)

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }


    private void analyzeImage(@NonNull ImageProxy imageProxy) {
        if (isProcessing) {
            imageProxy.close();
            return;
        }

        isProcessing = true;

        try {
            Bitmap bitmap = imageProxyToBitmap(imageProxy);
            if (bitmap == null) {
                Log.e(TAG, "Failed to convert ImageProxy to Bitmap");
                return;
            }

            latestBitmap = bitmap;
            MPImage mpImage = new BitmapImageBuilder(bitmap).build();

            handLandmarker.detectAsync(mpImage, imageProxy.getImageInfo().getTimestamp());
            faceLandmarker.detectAsync(mpImage, imageProxy.getImageInfo().getTimestamp());

        } catch (Exception e) {
            Log.e(TAG, "Error analyzing image: ", e);
        } finally {
            imageProxy.close();
            isProcessing = false;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initializeHandLandmarker();
            } else {
                Toast.makeText(this, "Camera permission is required", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handLandmarker != null) {
            handLandmarker.close();
        }
        if (faceLandmarker != null) {
            faceLandmarker.close();
        }
        cameraExecutor.shutdown();
    }

}
