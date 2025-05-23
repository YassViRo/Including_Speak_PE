package com.example.includingspeakpe.activities;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.util.Size;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.utils.ImageUtils;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.core.Delegate;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;

import org.tensorflow.lite.Interpreter;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public class CapturarSenasActivity extends AppCompatActivity {
    private static final String TAG = "CapturarSenas";
    private static final int NUM_LANDMARKS = 21;
    private static final int NUM_HANDS = 2;
    private static final float CONFIDENCE_THRESHOLD = 0.75f;
    private static final long PREDICTION_DELAY_MS = 2000;


    private PreviewView capturarPreviewView;
    private TextView capturarTvPrediccion;
    private HandLandmarker handLandmarker;
    private Interpreter tfliteInterpreter;
    private List<String> labels;
    private HandlerThread analysisThread;
    private Handler analysisHandler;
    private TextToSpeech tts;
    private long lastPredictionTime = 0;
    private String lastPrediction = "";

    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onStart() {
        super.onStart();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
        } else {
            startCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, "Permiso de cámara denegado", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_capturar_senas);

        capturarPreviewView = findViewById(R.id.capturar_preview_view);
        capturarTvPrediccion = findViewById(R.id.capturar_tv_prediccion);

        initializeHandlers();
        initializeTextToSpeech();
        initializeMediaPipe();
        initializeTFLite();
        startCamera();
    }

    private void initializeHandlers() {
        analysisThread = new HandlerThread("AnalysisThread");
        analysisThread.start();
        analysisHandler = new Handler(analysisThread.getLooper());
    }

    private void initializeTextToSpeech() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("es", "ES"));
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e(TAG, "Language not supported");
                }
            } else {
                Log.e(TAG, "TTS Initialization failed");
            }
        });
    }

    private void initializeMediaPipe() {
        try {
            BaseOptions baseOptions = BaseOptions.builder()
                    .setModelAssetPath("hand_landmarker.task")
                    .setDelegate(Delegate.CPU)
                    .build();

            HandLandmarker.HandLandmarkerOptions options = HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(baseOptions)
                    .setRunningMode(RunningMode.IMAGE)
                    .setNumHands(NUM_HANDS)
                    .build();

            handLandmarker = HandLandmarker.createFromOptions(this, options);
        } catch (Exception e) {
            Log.e(TAG, "Error initializing MediaPipe", e);
            showError("Error initializing hand detection");
        }
    }

    private void initializeTFLite() {
        try {
            MappedByteBuffer modelBuffer = loadModelFile("modelo_gestos_with_eyes.tflite");
            tfliteInterpreter = new Interpreter(modelBuffer);
            labels = loadLabels("labels_with_eyes.txt");
        } catch (IOException e) {
            Log.e(TAG, "Error initializing TFLite", e);
            showError("Error initializing sign recognition");
        }
    }

    private MappedByteBuffer loadModelFile(String modelPath) throws IOException {
        File cachedModelFile = new File(getCacheDir(), modelPath);
        if (!cachedModelFile.exists()) {
            copyAsset(modelPath, cachedModelFile.getAbsolutePath());
        }
        try (FileInputStream fis = new FileInputStream(cachedModelFile)) {
            FileChannel fileChannel = fis.getChannel();
            long declaredLength = fileChannel.size();
            return fileChannel.map(FileChannel.MapMode.READ_ONLY, 0, declaredLength);
        }
    }

    private void copyAsset(String assetName, String destinationPath) throws IOException {
        InputStream in = getAssets().open(assetName);
        File outFile = new File(destinationPath);
        FileOutputStream out = new FileOutputStream(outFile);
        byte[] buffer = new byte[1024];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        in.close();
        out.close();
    }

    private List<String> loadLabels(String labelPath) throws IOException {
        List<String> labels = new ArrayList<>();
        InputStream in = getAssets().open(labelPath);
        java.util.Scanner s = new java.util.Scanner(in).useDelimiter("\\A");
        String[] lines = s.hasNext() ? s.next().split("\n") : new String[0];
        for (String line : lines) {
            labels.add(line.trim());
        }
        return labels;
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindPreview(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Error starting camera", e);
                showError("Error starting camera");
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindPreview(ProcessCameraProvider cameraProvider) {
        Preview preview = new Preview.Builder()
                .setTargetResolution(new Size(1280, 720))
                .build();

        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                .build();

        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setTargetResolution(new Size(1280, 720))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        imageAnalysis.setAnalyzer(analysisHandler::post, this::analyzeImage);

        preview.setSurfaceProvider(capturarPreviewView.getSurfaceProvider());

        cameraProvider.unbindAll();
        cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);
    }

    private void analyzeImage(ImageProxy imageProxy) {
        try {
            Bitmap bitmap = ImageUtils.imageProxyToBitmap(imageProxy);
            if (bitmap == null) {
                return;
            }

            MPImage mpImage = new BitmapImageBuilder(bitmap).build();
            HandLandmarkerResult result = handLandmarker.detect(mpImage);

            if (result != null && !result.landmarks().isEmpty()) {
                float[] landmarks = extractLandmarks(result);
                if (landmarks != null) {
                    predictSign(landmarks);
                }
            } else {
                runOnUiThread(() -> capturarTvPrediccion.setText("No se detectaron manos"));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error analyzing image", e);
        } finally {
            imageProxy.close();
        }
    }

    private float[] extractLandmarks(HandLandmarkerResult result) {
        List<List<NormalizedLandmark>> multiHandLandmarks = result.landmarks();
        float[] landmarksArray = new float[NUM_HANDS * NUM_LANDMARKS * 3];

        for (int handIndex = 0; handIndex < NUM_HANDS; handIndex++) {
            if (handIndex < multiHandLandmarks.size()) {
                List<NormalizedLandmark> hand = multiHandLandmarks.get(handIndex);
                for (int lmIndex = 0; lmIndex < NUM_LANDMARKS; lmIndex++) {
                    int baseIndex = handIndex * NUM_LANDMARKS * 3 + lmIndex * 3;
                    if (lmIndex < hand.size()) {
                        NormalizedLandmark lm = hand.get(lmIndex);
                        landmarksArray[baseIndex] = lm.x();
                        landmarksArray[baseIndex + 1] = lm.y();
                        landmarksArray[baseIndex + 2] = lm.z();
                    }
                }
            }
        }
        return landmarksArray;
    }

    private void predictSign(float[] landmarks) {
        float[][] inputArray = new float[1][landmarks.length];
        inputArray[0] = landmarks;

        float[][] outputArray = new float[1][labels.size()];
        tfliteInterpreter.run(inputArray, outputArray);

        int maxIndex = 0;
        float maxConfidence = outputArray[0][0];
        for (int i = 1; i < outputArray[0].length; i++) {
            if (outputArray[0][i] > maxConfidence) {
                maxConfidence = outputArray[0][i];
                maxIndex = i;
            }
        }

        if (maxConfidence >= CONFIDENCE_THRESHOLD) {
            String prediction = labels.get(maxIndex);
            long currentTime = System.currentTimeMillis();

            if (currentTime - lastPredictionTime >= PREDICTION_DELAY_MS &&
                    !prediction.equals(lastPrediction)) {
                lastPrediction = prediction;
                lastPredictionTime = currentTime;

                final String finalPrediction = prediction;
                final float finalConfidence = maxConfidence;

                runOnUiThread(() -> {
                    capturarTvPrediccion.setText(String.format("%s (%.2f)",
                            finalPrediction, finalConfidence));
                    tts.speak(finalPrediction, TextToSpeech.QUEUE_FLUSH, null, null);
                });
            }
        }
    }

    private void showError(String message) {
        runOnUiThread(() -> {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            capturarTvPrediccion.setText("Error: " + message);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (analysisThread != null) {
            analysisThread.quitSafely();
        }
        if (handLandmarker != null) {
            handLandmarker.close();
        }
        if (tfliteInterpreter != null) {
            tfliteInterpreter.close();
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }
}