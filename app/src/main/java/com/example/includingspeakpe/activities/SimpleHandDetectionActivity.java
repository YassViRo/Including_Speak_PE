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
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.vision.core.RunningMode;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SimpleHandDetectionActivity extends AppCompatActivity {
    private static final String TAG = "SimpleHandDetectionActivity";
    private static final int CAMERA_PERMISSION_CODE = 1001;

    private HandLandmarker handLandmarker;
    private ExecutorService cameraExecutor;
    private ImageView overlayImageView;
    private PreviewView previewView;
    private boolean isFrontCamera = true;
    private Bitmap latestBitmap;

    private float minHandDetectionConfidence = 0.5f;
    private float minHandTrackingConfidence = 0.5f;
    private float minHandPresenceConfidence = 0.5f;
    private int maxNumHands = 2;
    private Camera camera;

    private static final int[][] HAND_CONNECTIONS = {
            {0,1}, {1,2}, {2,3}, {3,4},        // Pulgar
            {0,5}, {5,6}, {6,7}, {7,8},        // Índice
            {0,9}, {9,10}, {10,11}, {11,12},   // Medio
            {0,13}, {13,14}, {14,15}, {15,16}, // Anular
            {0,17}, {17,18}, {18,19}, {19,20}  // Meñique
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_hand_detection);

        overlayImageView = findViewById(R.id.overlay_image_view);
        previewView = findViewById(R.id.preview_view);

        if (overlayImageView == null || previewView == null) {
            Log.e(TAG, "Vista no encontrada en el layout!");
            Toast.makeText(this, "Error en la configuración de la interfaz", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        cameraExecutor = Executors.newSingleThreadExecutor();

        // Verificar si ya se tiene el permiso para la cámara
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            // Si no se tiene, solicitarlo
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        } else {
            // Si ya se tiene, inicializar el HandLandmarker y la cámara
            setupHandLandmarker();
            startCamera();
        }
    }

    private void setupHandLandmarker() {
        try {
            BaseOptions baseOptions = BaseOptions.builder()
                    .setModelAssetPath("hand_landmarker.task")
                    .build();

            HandLandmarker.HandLandmarkerOptions options =
                    HandLandmarker.HandLandmarkerOptions.builder()
                            .setBaseOptions(baseOptions)
                            .setNumHands(maxNumHands)
                            .setMinHandDetectionConfidence(minHandDetectionConfidence)
                            .setMinTrackingConfidence(minHandTrackingConfidence)
                            .setMinHandPresenceConfidence(minHandPresenceConfidence)
                            .setRunningMode(RunningMode.VIDEO)
                            .build();

            handLandmarker = HandLandmarker.createFromOptions(this, options);
            Log.i(TAG, "HandLandmarker initialized successfully");

        } catch (Exception e) {
            Log.e(TAG, "Error initializing HandLandmarker", e);
            Toast.makeText(this, "Error initializing HandLandmarker: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder()
                        .setTargetResolution(new Size(1280, 720))
                        .build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, this::analyzeImage);

                CameraSelector cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA;

                cameraProvider.unbindAll();
                camera = cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

                Log.i(TAG, "Camera started successfully");

            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error starting camera", e);
                Toast.makeText(this, "Error starting camera: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void analyzeImage(@NonNull ImageProxy imageProxy) {
        if (handLandmarker == null) {
            imageProxy.close();
            return;
        }

        try {
            Bitmap bitmap = toBitmap(imageProxy);
            if (bitmap == null) {
                Log.e(TAG, "Failed to convert ImageProxy to Bitmap");
                imageProxy.close();
                return;
            }

            int rotationDegrees = imageProxy.getImageInfo().getRotationDegrees();
            bitmap = rotateAndFlipBitmap(bitmap, rotationDegrees, isFrontCamera);
            latestBitmap = bitmap;

            MPImage mpImage = new BitmapImageBuilder(bitmap).build();
            long timestamp = System.currentTimeMillis();

            HandLandmarkerResult result = handLandmarker.detectForVideo(mpImage, timestamp);

            if (result != null && !result.landmarks().isEmpty()) {
                Log.d(TAG, "Hands detected: " + result.landmarks().size());
                Bitmap overlayBitmap = drawLandmarksOnBitmap(bitmap, result.landmarks());
                runOnUiThread(() -> overlayImageView.setImageBitmap(overlayBitmap));
            } else {
                Bitmap finalBitmap = bitmap;
                runOnUiThread(() -> overlayImageView.setImageBitmap(finalBitmap));
            }

        } catch (Exception e) {
            Log.e(TAG, "Error during image analysis", e);
        } finally {
            imageProxy.close();
        }
    }

    private Bitmap rotateAndFlipBitmap(Bitmap bitmap, int rotationDegrees, boolean isFrontCamera) {
        Matrix matrix = new Matrix();
        matrix.postRotate(rotationDegrees);
        if (isFrontCamera) {
            matrix.postScale(-1f, 1f, bitmap.getWidth() / 2f, bitmap.getHeight() / 2f);
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    private Bitmap toBitmap(ImageProxy imageProxy) {
        try {
            ByteBuffer buffer = imageProxy.getPlanes()[0].getBuffer();
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);

            if (imageProxy.getFormat() == ImageFormat.YUV_420_888) {
                YuvImage yuvImage = new YuvImage(bytes,
                        ImageFormat.NV21, imageProxy.getWidth(), imageProxy.getHeight(), null);

                ByteArrayOutputStream out = new ByteArrayOutputStream();
                yuvImage.compressToJpeg(new Rect(0, 0, imageProxy.getWidth(), imageProxy.getHeight()), 100, out);

                byte[] jpegBytes = out.toByteArray();
                return BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.length);
            }
            else if (imageProxy.getFormat() == ImageFormat.JPEG) {
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            }

            Log.e(TAG, "Unsupported image format: " + imageProxy.getFormat());
            return null;
        } catch (Exception e) {
            Log.e(TAG, "Error converting ImageProxy to Bitmap: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private Bitmap drawLandmarksOnBitmap(Bitmap bitmap, List<List<NormalizedLandmark>> allHandsLandmarks) {
        Bitmap mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(mutableBitmap);

        Paint paintCircle = new Paint();
        paintCircle.setColor(Color.RED);
        paintCircle.setStyle(Paint.Style.FILL);
        paintCircle.setStrokeWidth(8f);

        Paint paintLine = new Paint();
        paintLine.setColor(Color.GREEN);
        paintLine.setStyle(Paint.Style.STROKE);
        paintLine.setStrokeWidth(4f);

        for (List<NormalizedLandmark> handLandmarks : allHandsLandmarks) {
            for (NormalizedLandmark landmark : handLandmarks) {
                float x = landmark.x() * bitmap.getWidth();
                float y = landmark.y() * bitmap.getHeight();
                canvas.drawCircle(x, y, 8f, paintCircle);
            }

            for (int[] connection : HAND_CONNECTIONS) {
                int startIdx = connection[0];
                int endIdx = connection[1];

                if (startIdx < handLandmarks.size() && endIdx < handLandmarks.size()) {
                    float startX = handLandmarks.get(startIdx).x() * bitmap.getWidth();
                    float startY = handLandmarks.get(startIdx).y() * bitmap.getHeight();
                    float endX = handLandmarks.get(endIdx).x() * bitmap.getWidth();
                    float endY = handLandmarks.get(endIdx).y() * bitmap.getHeight();
                    canvas.drawLine(startX, startY, endX, endY, paintLine);
                }
            }
        }

        return mutableBitmap;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handLandmarker != null) {
            handLandmarker.close();
            handLandmarker = null;
        }
        cameraExecutor.shutdown();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Si el permiso es concedido, inicializamos la cámara
                setupHandLandmarker();
                startCamera();
            } else {
                // Si el permiso es denegado, mostramos un mensaje y cerramos la actividad
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }
}
