package com.example.includingspeakpe.activities;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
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
import android.speech.tts.Voice;
import android.util.Log;
import android.util.Pair;
import android.util.Size;
import android.speech.tts.UtteranceProgressListener;
import java.util.Set;
import android.widget.ImageView;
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
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ApiResponse;
import com.example.includingspeakpe.models.TraduccionRequest;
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

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import java.util.Locale;
import android.speech.tts.TextToSpeech;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TraducirSenasVoz extends AppCompatActivity {

    // === Parámetros de cámara y procesamiento general ===
    private boolean isFrontCamera = false; // Cámara frontal o trasera
    private CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA; // Selector de cámara
    private static final int CAMERA_PERMISSION_CODE = 1001; // Código de permiso de cámara
    private static final String TAG = "HandDetectionActivity"; // Tag de logs
    private static final int TARGET_WIDTH = 640;  // Ancho de la imagen objetivo
    private static final int TARGET_HEIGHT = 480; // Alto de la imagen objetivo

    // === Detección de landmarks ===
    private HandLandmarker handLandmarker; // Detector de manos
    private FaceLandmarker faceLandmarker; // Detector de rostro

    private volatile HandLandmarkerResult latestHandResult; // Resultado actual de manos
    private volatile FaceLandmarkerResult latestFaceResult; // Resultado actual de cara

    // === Variables de procesamiento de frames ===
    private boolean isProcessing = false; // Control de procesamiento concurrente
    private Bitmap latestBitmap; // Último frame de la cámara
    private Bitmap bufferedBitmap; // Frame para overlay
    private final Object bitmapLock = new Object(); // Lock de concurrencia para el bitmap

    // === Ejecutor de la cámara ===
    private ExecutorService cameraExecutor; // Executor de hilos para la cámara

    // === Vistas UI ===
    private ImageView overlayImageView; // Imagen de overlay para dibujar landmarks
    private PreviewView previewView; // Vista de la cámara

    // === Dibujo de landmarks ===
    private final Paint landmarkPaint; // Puntos
    private final Paint connectionPaint; // Conexiones entre puntos

    // === Modelo TensorFlow Lite ===
    private Interpreter tfliteInterpreter; // Modelo TFLite
    private List<String> labels; // Etiquetas de salida del modelo

    // === Parámetros del modelo (estructura de entrada) ===
    private static final int MAX_FRAMES = 60; // Frames secuenciales para el modelo
    private static final int NUM_HANDS = 2; // Máx. cantidad de manos
    private static final int NUM_LANDMARKS = 21; // Puntos por mano
    private static final int LANDMARK_DIMS = 3; // Dimensiones (x,y,z)
    private static final int NUM_EYE_POINTS = 32; // Puntos por ojo
    private static final int NUM_IMPORTANT_HAND_POINTS = 5; // Puntas de los dedos
    private static final int EYE_FEATURES = 4; // No usado realmente (puede eliminarse)
    private static final int FEATURE_LENGTH = 550; // Longitud total del vector de entrada

    // === Variables de control de gestos ===
    private TextToSpeech tts; // Síntesis de voz
    private String previousGesture = ""; // Último gesto detectado

    private int framesValidos = 0; // Frames válidos (con manos)
    private int framesConsistentes = 0; // Frames consistentes (gesto estable)
    private float[] ultimoInputVector = null; // Último vector de entrada (para comparar)

    private static final int MIN_FRAMES_VALIDOS = 12; // Mínimos frames válidos
    private static final int MIN_FRAMES_CONSISTENTES = 6; // Mínimos frames consistentes

    private static final float UMBRAL_MINIMO_CONFIANZA = 0.85f; // Umbral de confianza del modelo
    private static final float SIMILITUD_UMBRAL = 0.85f; // Umbral de similitud entre frames

    private Deque<float[]> framesBuffer = new ArrayDeque<>(); // Buffer circular de frames

    private static final long MAX_PROCESSING_TIME_MS = 5000; // Tiempo máx. de espera sin manos (5s)
    private long gestureStartTime = System.currentTimeMillis(); // Inicio del tiempo del gesto

    private static final int GESTURE_HISTORY_SIZE = 3; // Tamaño de historial de gestos para consistencia
    private final Deque<String> gestureHistory = new ArrayDeque<>();

    private String lastGesture = ""; // Último gesto mostrado
    private long lastGestureTime = 0; // Tiempo de último gesto mostrado
    private static final long GESTURE_DISPLAY_DURATION_MS = 2000; // Tiempo de visualización (2s)

    // === Índices de puntos específicos de rostro y manos ===
    private static final int[] INDICES_PUNTOS_OJO_IZQ = {33, 7, 163, 144, 145, 153, 154, 155, 133, 173, 157, 158, 159, 160, 161, 246}; // Ojo izquierdo
    private static final int[] INDICES_PUNTOS_OJO_DER = {362, 382, 381, 380, 374, 373, 390, 249, 263, 466, 388, 387, 386, 385, 384, 398}; // Ojo derecho
    private static final int[] PUNTOS_MANO_IMPORTANTES = {4, 8, 12, 16, 20}; // Puntas de dedos

    private static final int[][] HAND_CONNECTIONS = {
            {0, 1}, {1, 2}, {2, 3}, {3, 4},
            {0, 5}, {5, 6}, {6, 7}, {7, 8},
            {5, 9}, {9, 10}, {10, 11}, {11, 12},
            {9, 13}, {13, 14}, {14, 15}, {15, 16},
            {13, 17}, {17, 18}, {18, 19}, {19, 20},
            {0, 17},
    };

    public TraducirSenasVoz() {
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
        setContentView(R.layout.activity_traducir_senas_voz);

        overlayImageView = findViewById(R.id.overlay_image_view);
        previewView = findViewById(R.id.preview_view);

        findViewById(R.id.card_microfono).setOnClickListener(v -> {
            // Alternar entre cámara frontal y trasera
            isFrontCamera = !isFrontCamera;
            cameraSelector = isFrontCamera
                    ? CameraSelector.DEFAULT_FRONT_CAMERA
                    : CameraSelector.DEFAULT_BACK_CAMERA;
            startCamera();
        });

        // NUEVO: botón CardView gris para regresar
        findViewById(R.id.card_regresar).setOnClickListener(v -> {
            finish();
        });

        ImageView btnAtras = findViewById(R.id.btn_atras);
        btnAtras.setOnClickListener(v -> finish());

        // Inicializa TTS
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                // Configurar idioma
                int result = tts.setLanguage(new Locale("es", "ES"));

                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e(TAG, "Idioma no soportado");
                    // Intentar con español genérico
                    tts.setLanguage(new Locale("es"));
                }

                // Buscar y configurar voz masculina
                Set<Voice> voices = tts.getVoices();
                if (voices != null) {
                    for (Voice voice : voices) {
                        if (voice.getLocale().getLanguage().equals("es")) {
                            // Preferir voces que no sean de alta calidad (menos propensas a deletrear)
                            if (!(voice.getQuality() == Voice.QUALITY_VERY_HIGH)) {
                                tts.setVoice(voice);
                                Log.d(TAG, "Voz seleccionada: " + voice.getName());
                                break;
                            }
                        }
                    }
                }

                // Configurar parámetros de velocidad y tono
                tts.setSpeechRate(0.85f); // Más lento para mejor pronunciación
                tts.setPitch(0.95f);

                // Configurar parámetros adicionales para evitar deletreo
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {
                        Log.d(TAG, "TTS iniciado: " + utteranceId);
                    }

                    @Override
                    public void onDone(String utteranceId) {
                        Log.d(TAG, "TTS completado: " + utteranceId);
                        runOnUiThread(() -> {
                            framesBuffer.clear();
                            framesValidos = 0;
                            framesConsistentes = 0;
                            ultimoInputVector = null;
                            gestureHistory.clear();
                        });
                    }

                    @Override
                    public void onError(String utteranceId) {
                        Log.e(TAG, "Error en TTS: " + utteranceId);
                        runOnUiThread(() -> Toast.makeText(TraducirSenasVoz.this, "Error en TTS", Toast.LENGTH_SHORT).show());
                    }
                });
            } else {
                Log.e(TAG, "Error inicializando TTS");
            }
        });

        cameraExecutor = Executors.newSingleThreadExecutor();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_CODE);
        } else {
            initializeHandLandmarker();
            initializeFaceLandmarker();
            initializeTFLite();
        }
    }

    private static final Set<String> palabrasDirectas = new HashSet<>(Arrays.asList(
            "TELEFONO", "AHI"
    ));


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

    private float calcularSimilitud(float[] a, float[] b) {
        if (a == null || b == null || a.length != b.length) return 0f;
        float suma = 0f, sumaA = 0f, sumaB = 0f;
        for (int i = 0; i < a.length; i++) {
            suma += a[i] * b[i];
            sumaA += a[i] * a[i];
            sumaB += b[i] * b[i];
        }
        if (sumaA == 0 || sumaB == 0) return 0f;
        return suma / (float) (Math.sqrt(sumaA) * Math.sqrt(sumaB)); // Cosine similarity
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
            Log.d(TAG, "FaceLandmarker cargado correctamente");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing FaceLandmarker: ", e);
            Toast.makeText(this, "Error initializing face detection", Toast.LENGTH_SHORT).show();
        }
    }

    private void initializeTFLite() {
        try {
            Log.d(TAG, "Cargando modelo TFLite...");
            Interpreter.Options options = new Interpreter.Options();
            options.setUseNNAPI(false);

            tfliteInterpreter = new Interpreter(loadModelFile("modelo_gestos_with_full_features.tflite"), options);
            Log.d(TAG, "Modelo TFLite cargado correctamente");

            labels = loadLabels("labels_with_full_features.txt");
            Log.d(TAG, "Etiquetas cargadas correctamente: " + labels.size());
        } catch (IOException e) {
            Log.e(TAG, "Error initializing TensorFlow Lite.", e);
        } catch (Exception e) {
            Log.e(TAG, "Unexpected error initializing TFLite", e);
        }
    }

    private float[][][] createInputSequence() {
        float[][][] inputSequence = new float[1][MAX_FRAMES][FEATURE_LENGTH];
        List<float[]> bufferList = new ArrayList<>(framesBuffer);

        for (int i = 0; i < MAX_FRAMES; i++) {
            float[] frameData;
            if (i < bufferList.size()) {
                frameData = bufferList.get(i);
                if (frameData.length < FEATURE_LENGTH) {
                    float[] tmp = new float[FEATURE_LENGTH];
                    System.arraycopy(frameData, 0, tmp, 0, frameData.length);
                    frameData = tmp;
                }
            } else {
                frameData = new float[FEATURE_LENGTH];
            }
            inputSequence[0][i] = frameData;
        }
        return inputSequence;
    }


    private MappedByteBuffer loadModelFile(String modelName) throws IOException {
        AssetFileDescriptor fileDescriptor = getAssets().openFd(modelName);
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    private List<String> loadLabels(String fileName) throws IOException {
        InputStream is = getAssets().open(fileName);
        BufferedReader reader = new BufferedReader(new InputStreamReader(is));
        List<String> labelsList = new ArrayList<>();
        String line;
        while ((line = reader.readLine()) != null) {
            labelsList.add(line);
        }
        reader.close();
        return labelsList;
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

            // ... (dibujar landmarks de mano y cara como ya tienes)

            if (latestHandResult != null && !latestHandResult.landmarks().isEmpty()) {
                for (List<NormalizedLandmark> landmarks : latestHandResult.landmarks()) {
                    // Dibuja conexiones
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
                    // Dibuja puntos
                    for (NormalizedLandmark landmark : landmarks) {
                        canvas.drawCircle(
                                landmark.x() * bufferedBitmap.getWidth(),
                                landmark.y() * bufferedBitmap.getHeight(),
                                8f, landmarkPaint
                        );
                    }
                }
            }

            if (latestFaceResult != null && !latestFaceResult.faceLandmarks().isEmpty()) {
                Paint eyePaint = new Paint();
                eyePaint.setColor(Color.BLUE);
                eyePaint.setStyle(Paint.Style.FILL);
                eyePaint.setStrokeWidth(8f);

                List<NormalizedLandmark> faceLandmarks = latestFaceResult.faceLandmarks().get(0);
                if (faceLandmarks.size() > 473) {
                    NormalizedLandmark leftEye = faceLandmarks.get(468);
                    NormalizedLandmark rightEye = faceLandmarks.get(473);

                    canvas.drawCircle(
                            leftEye.x() * bufferedBitmap.getWidth(),
                            leftEye.y() * bufferedBitmap.getHeight(),
                            10f, eyePaint
                    );
                    canvas.drawCircle(
                            rightEye.x() * bufferedBitmap.getWidth(),
                            rightEye.y() * bufferedBitmap.getHeight(),
                            10f, eyePaint
                    );
                }
            }

            float[] inputVector = createInputVector(latestHandResult, latestFaceResult);

            // --- CONTROL DE FRAMES VÁLIDOS Y CONSISTENTES ---
            boolean hayManos = (latestHandResult != null && !latestHandResult.landmarks().isEmpty());

            if (!hayManos && (System.currentTimeMillis() - gestureStartTime) > MAX_PROCESSING_TIME_MS) {
                framesBuffer.clear();
                framesValidos = 0;
                framesConsistentes = 0;
                ultimoInputVector = null;
                gestureStartTime = System.currentTimeMillis();
            }

            if (hayManos) {
                framesValidos++;
                // Si es el primer frame o el gesto es muy similar al anterior, cuenta como consistente
                if (ultimoInputVector != null && calcularSimilitud(ultimoInputVector, inputVector) > SIMILITUD_UMBRAL) {
                    framesConsistentes++;
                } else {
                    framesConsistentes = 1; // Reinicia consistencia si el gesto cambia mucho
                }
                ultimoInputVector = inputVector.clone();
            } else {
                framesValidos = Math.max(0, framesValidos - 2); // Penaliza frames sin manos
                framesConsistentes = 0;
                ultimoInputVector = null;
            }

            if (framesBuffer.size() == MAX_FRAMES) {
                framesBuffer.pollFirst(); // Eliminar el frame más antiguo
            }
            framesBuffer.addLast(inputVector);

            long currentTime = System.currentTimeMillis();

            if (
                    framesBuffer.size() == MAX_FRAMES &&
                            framesValidos >= MIN_FRAMES_VALIDOS &&
                            framesConsistentes >= MIN_FRAMES_CONSISTENTES
            ) {
                if (!tts.isSpeaking()) {
                    try {
                        float[][][] inputSequence = createInputSequence();
                        Pair<String, Float> result = runGestureInference(inputSequence);
                        String detectedGesture = result.first;
                        float maxConfidence = result.second;

                        if (maxConfidence >= UMBRAL_MINIMO_CONFIANZA && isConsistentGesture(detectedGesture)) {
                            if (!detectedGesture.equals(previousGesture)) {
                                speak(detectedGesture);
                                previousGesture = detectedGesture;
                                registrarTraduccion("senas_a_voz", detectedGesture, detectedGesture);
                            }

                            lastGesture = detectedGesture;
                            lastGestureTime = currentTime;
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error durante la inferencia de gestos", e);
                    }
                }
            }

            // === BARRA DE PROGRESO: mostrar solo mientras no se cumple la condición de predicción ===
            if (
                    framesBuffer.size() < MAX_FRAMES ||
                            framesValidos < MIN_FRAMES_VALIDOS ||
                            framesConsistentes < MIN_FRAMES_CONSISTENTES
            ) {
                float p1 = Math.min(1f, framesBuffer.size() / (float)MAX_FRAMES);
                float p2 = Math.min(1f, framesValidos / (float)MIN_FRAMES_VALIDOS);
                float p3 = Math.min(1f, framesConsistentes / (float)MIN_FRAMES_CONSISTENTES);
                float progreso = (p1 + p2 + p3) / 3f;
                int barraWidth = (int)(bufferedBitmap.getWidth() * 0.5f);
                int barraHeight = 20;
                int barraX = 30;
                int barraY = 130;

                // Barra base
                Paint barraFondo = new Paint();
                barraFondo.setColor(Color.DKGRAY);
                canvas.drawRect(barraX, barraY, barraX + barraWidth, barraY + barraHeight, barraFondo);

                // Barra progreso
                Paint barraProgreso = new Paint();
                barraProgreso.setColor(Color.CYAN);
                canvas.drawRect(barraX, barraY, barraX + (int)(barraWidth * progreso), barraY + barraHeight, barraProgreso);

                Paint textoBarra = new Paint();
                textoBarra.setColor(Color.WHITE);
                textoBarra.setTextSize(28f);
                canvas.drawText(
                        "Progreso: " + (int)(progreso * 100) + "%",
                        barraX, barraY + barraHeight + 35, textoBarra
                );
            }

            // Mostrar último gesto mientras no expire el tiempo
            if (currentTime - lastGestureTime < GESTURE_DISPLAY_DURATION_MS && !lastGesture.isEmpty()) {
                Paint backgroundPaint = new Paint();
                backgroundPaint.setColor(Color.argb(150, 0, 0, 0));
                canvas.drawRect(20, 20, bufferedBitmap.getWidth() - 20, 100, backgroundPaint);

                Paint textPaint = new Paint();
                textPaint.setColor(Color.YELLOW);
                textPaint.setTextSize(44f);
                textPaint.setFakeBoldText(true);
                canvas.drawText(lastGesture, 30, 70, textPaint);
            }

            runOnUiThread(() -> overlayImageView.setImageBitmap(bufferedBitmap));
        }
    }

    private boolean isConsistentGesture(String gesture) {
        if (gestureHistory.size() >= GESTURE_HISTORY_SIZE) {
            gestureHistory.pollFirst();
        }
        gestureHistory.addLast(gesture);

        return gestureHistory.stream().allMatch(g -> g.equals(gesture));
    }

    // Metodo para hablar
    private void speak(String text) {
        if (tts != null && text != null && text.length() > 1) {  // evita texto de un solo caracter
            tts.stop();
            String processedText = preprocessTextForTTS(text);
            Bundle params = new Bundle();
            params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "gesture_" + System.currentTimeMillis());

            tts.speak(processedText, TextToSpeech.QUEUE_FLUSH, params, null);
        }
    }


    private String preprocessTextForTTS(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        // Convertir a minúsculas
        String processed = text.toLowerCase();

        switch (processed) {
            case "telefono":
                return "teléfono";
            case "ahi":
                return "ahí";
            default:
                // Para palabras no reconocidas, agregar puntos para forzar pronunciación de palabra
                if (processed.length() > 3 && processed.equals(processed.toUpperCase())) {
                    // Si viene en mayúsculas, es probable que se deletree
                    return processed.toLowerCase().replaceAll("(.)", "$1. ").trim();
                }
                return processed;
        }
    }

    private float[] createInputVector(HandLandmarkerResult handResult, FaceLandmarkerResult faceResult) {
        List<Float> inputList = new ArrayList<>();

        // 1. Landmarks de manos (2 manos x 21 x 3)
        for (int handIdx = 0; handIdx < NUM_HANDS; handIdx++) {
            if (handResult != null && handResult.landmarks().size() > handIdx) {
                List<NormalizedLandmark> handLandmarks = handResult.landmarks().get(handIdx);
                for (NormalizedLandmark lm : handLandmarks) {
                    inputList.add(lm.x());
                    inputList.add(lm.y());
                    inputList.add(lm.z());
                }
            } else {
                for (int i = 0; i < NUM_LANDMARKS * LANDMARK_DIMS; i++) inputList.add(0f);
            }
        }

        // 2. Landmarks de los ojos (32 x 3)
        List<NormalizedLandmark> faceLandmarks = null;
        if (faceResult != null && !faceResult.faceLandmarks().isEmpty()) {
            faceLandmarks = faceResult.faceLandmarks().get(0);
            for (int idx : INDICES_PUNTOS_OJO_IZQ) {
                NormalizedLandmark lm = faceLandmarks.get(idx);
                inputList.add(lm.x());
                inputList.add(lm.y());
                inputList.add(lm.z());
            }
            for (int idx : INDICES_PUNTOS_OJO_DER) {
                NormalizedLandmark lm = faceLandmarks.get(idx);
                inputList.add(lm.x());
                inputList.add(lm.y());
                inputList.add(lm.z());
            }
        } else {
            for (int i = 0; i < NUM_EYE_POINTS * 3; i++) inputList.add(0f);
        }

        // 3. Distancias detalladas mano-ojo (2 manos x 5 dedos x 32 puntos ojo)
        for (int handIdx = 0; handIdx < NUM_HANDS; handIdx++) {
            if (handResult != null && handResult.landmarks().size() > handIdx && faceLandmarks != null) {
                List<NormalizedLandmark> handLandmarks = handResult.landmarks().get(handIdx);

                for (int puntoMano : PUNTOS_MANO_IMPORTANTES) {
                    NormalizedLandmark lmMano = handLandmarks.get(puntoMano);

                    for (int idx : INDICES_PUNTOS_OJO_IZQ) {
                        NormalizedLandmark lmOjo = faceLandmarks.get(idx);
                        float d = distancia3D(lmMano, lmOjo);
                        inputList.add(d);
                    }
                    for (int idx : INDICES_PUNTOS_OJO_DER) {
                        NormalizedLandmark lmOjo = faceLandmarks.get(idx);
                        float d = distancia3D(lmMano, lmOjo);
                        inputList.add(d);
                    }
                }
            } else {
                for (int i = 0; i < NUM_IMPORTANT_HAND_POINTS * NUM_EYE_POINTS; i++) inputList.add(0f);
            }
        }

        // 4. Distancias mínimas de cada mano a cada ojo (4 features)
        for (int handIdx = 0; handIdx < NUM_HANDS; handIdx++) {
            if (handResult != null && handResult.landmarks().size() > handIdx && faceLandmarks != null) {
                List<NormalizedLandmark> handLandmarks = handResult.landmarks().get(handIdx);

                // Al ojo izquierdo
                float minDistIzq = Float.MAX_VALUE;
                for (int puntoMano : PUNTOS_MANO_IMPORTANTES) {
                    NormalizedLandmark lmMano = handLandmarks.get(puntoMano);
                    for (int idx : INDICES_PUNTOS_OJO_IZQ) {
                        NormalizedLandmark lmOjo = faceLandmarks.get(idx);
                        float d = distancia2D(lmMano, lmOjo);
                        if (d < minDistIzq) minDistIzq = d;
                    }
                }
                // Al ojo derecho
                float minDistDer = Float.MAX_VALUE;
                for (int puntoMano : PUNTOS_MANO_IMPORTANTES) {
                    NormalizedLandmark lmMano = handLandmarks.get(puntoMano);
                    for (int idx : INDICES_PUNTOS_OJO_DER) {
                        NormalizedLandmark lmOjo = faceLandmarks.get(idx);
                        float d = distancia2D(lmMano, lmOjo);
                        if (d < minDistDer) minDistDer = d;
                    }
                }
                inputList.add(minDistIzq == Float.MAX_VALUE ? 0f : minDistIzq);
                inputList.add(minDistDer == Float.MAX_VALUE ? 0f : minDistDer);
            } else {
                inputList.add(0f); // izq
                inputList.add(0f); // der
            }
        }

        // 5. Distancia centro de palma a centro de cada ojo (4 features)
        for (int handIdx = 0; handIdx < NUM_HANDS; handIdx++) {
            if (handResult != null && handResult.landmarks().size() > handIdx && faceLandmarks != null) {
                List<NormalizedLandmark> handLandmarks = handResult.landmarks().get(handIdx);
                NormalizedLandmark centroPalma = handLandmarks.get(0); // punto 0 = centro palma

                float centroOjoIzqX = 0f, centroOjoIzqY = 0f;
                for (int idx : INDICES_PUNTOS_OJO_IZQ) {
                    NormalizedLandmark lm = faceLandmarks.get(idx);
                    centroOjoIzqX += lm.x();
                    centroOjoIzqY += lm.y();
                }
                centroOjoIzqX /= INDICES_PUNTOS_OJO_IZQ.length;
                centroOjoIzqY /= INDICES_PUNTOS_OJO_IZQ.length;

                float centroOjoDerX = 0f, centroOjoDerY = 0f;
                for (int idx : INDICES_PUNTOS_OJO_DER) {
                    NormalizedLandmark lm = faceLandmarks.get(idx);
                    centroOjoDerX += lm.x();
                    centroOjoDerY += lm.y();
                }
                centroOjoDerX /= INDICES_PUNTOS_OJO_DER.length;
                centroOjoDerY /= INDICES_PUNTOS_OJO_DER.length;

                // Distancias (euclideana 2D)
                float distCentroIzq = (float) Math.sqrt(Math.pow(centroPalma.x() - centroOjoIzqX, 2) + Math.pow(centroPalma.y() - centroOjoIzqY, 2));
                float distCentroDer = (float) Math.sqrt(Math.pow(centroPalma.x() - centroOjoDerX, 2) + Math.pow(centroPalma.y() - centroOjoDerY, 2));
                inputList.add(distCentroIzq);
                inputList.add(distCentroDer);
            } else {
                inputList.add(0f);
                inputList.add(0f);
            }
        }

        // --- Completamos a 550 features si faltan ---
        float[] inputArray = new float[FEATURE_LENGTH];
        for (int i = 0; i < FEATURE_LENGTH; i++) {
            inputArray[i] = (i < inputList.size()) ? inputList.get(i) : 0f;
        }
        return inputArray;
    }

    private float distancia3D(NormalizedLandmark a, NormalizedLandmark b) {
        return (float) Math.sqrt(
                Math.pow(a.x() - b.x(), 2) +
                        Math.pow(a.y() - b.y(), 2) +
                        Math.pow(a.z() - b.z(), 2));
    }
    private float distancia2D(NormalizedLandmark a, NormalizedLandmark b) {
        return (float) Math.sqrt(
                Math.pow(a.x() - b.x(), 2) +
                        Math.pow(a.y() - b.y(), 2));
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

    private Pair<String, Float> runGestureInference(float[][][] inputSequence) {
        float[][] output = new float[1][labels.size()];
        tfliteInterpreter.run(inputSequence, output);

        int maxIndex = 0;
        float maxConfidence = output[0][0];
        for (int i = 1; i < labels.size(); i++) {
            if (output[0][i] > maxConfidence) {
                maxConfidence = output[0][i];
                maxIndex = i;
            }
        }
        String detectedLabel = labels.get(maxIndex);
        if (palabrasDirectas.contains(detectedLabel)) {
            return new Pair<>(detectedLabel, maxConfidence);
        } else {
            // aquí podrías tener un manejo distinto si deseas, por ahora es directo
            return new Pair<>(detectedLabel, maxConfidence);
        }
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
        if (isFrontCamera) {
            matrix.postScale(-1f, 1f);  // espejo horizontal SOLO para la cámara frontal
        }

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

    private void registrarTraduccion(String tipo, String textoEntrada, String textoSalida) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int idSesion = prefs.getInt("id_sesion", -1);
        String token = prefs.getString("token", null);

        if (idSesion == -1 || token == null) {
            Toast.makeText(this, "Sesión inválida", Toast.LENGTH_SHORT).show();
            return;
        }

        // Fecha y hora actual
        TimeZone tz = TimeZone.getTimeZone("America/Lima");
        SimpleDateFormat sdfFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat sdfHora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        sdfFecha.setTimeZone(tz);
        sdfHora.setTimeZone(tz);
        String fecha = sdfFecha.format(new Date());
        String hora = sdfHora.format(new Date());

        TraduccionRequest request = new TraduccionRequest(
                idSesion, tipo, fecha, hora, textoEntrada, textoSalida
        );

        ApiClient.getApiService().crearTraduccion("Bearer " + token, request)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        if (response.isSuccessful()) {
                            Log.d("Traduccion", "Traducción registrada correctamente");
                        } else {
                            Log.e("Traduccion", "Error al registrar traducción");
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        Log.e("Traduccion", "Error de conexión: " + t.getMessage());
                    }
                });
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
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (tfliteInterpreter != null) {
            tfliteInterpreter.close();
        }
        if (handLandmarker != null) {
            handLandmarker.close();
        }
        if (faceLandmarker != null) {
            faceLandmarker.close();
        }
        cameraExecutor.shutdown();
    }
}
