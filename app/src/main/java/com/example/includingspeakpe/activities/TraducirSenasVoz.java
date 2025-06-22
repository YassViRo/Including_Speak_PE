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
import java.util.Date;
import java.util.Deque;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import java.util.Locale;
import android.speech.tts.TextToSpeech;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TraducirSenasVoz extends AppCompatActivity {

    // === Parámetros de cámara y procesamiento general ===
    private boolean isFrontCamera = false;
    private CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
    private static final int CAMERA_PERMISSION_CODE = 1001;
    private static final String TAG = "HandDetectionActivity";
    private static final int TARGET_WIDTH = 640;
    private static final int TARGET_HEIGHT = 480;

    // === Detección de landmarks ===
    private HandLandmarker handLandmarker; //Detector de manos
    private FaceLandmarker faceLandmarker; //Detector de cara

    private volatile HandLandmarkerResult latestHandResult; //Última detección de manos (landmarks)
    private volatile FaceLandmarkerResult latestFaceResult; //Última detección de cara (landmarks)

    // === Variables de procesamiento de frames ===
    private volatile boolean isProcessing = false; //Controla si se está procesando un frame actualmente
    private Bitmap latestBitmap; //Última imagen de cámara (convertida a Bitmap)
    private Bitmap overlayBitmap; //Imagen sobre la que se dibuja el overlay
    private Canvas overlayCanvas; //Herramienta para dibujar en el overlayBitmap
    private final Object bitmapLock = new Object(); //Protege el acceso al overlayBitmap para evitar conflictos entre hilos

    // === Control de rendimiento ===
    private final AtomicLong lastOverlayUpdate = new AtomicLong(0); //Último momento en que se dibujó el overlay
    private static final long OVERLAY_UPDATE_INTERVAL_MS = 33; // Máxima frecuencia de dibujo (33 ms = 30 FPS)
    private volatile boolean needsOverlayUpdate = false; //Bandera que dice si hace falta redibujar

    // === Ejecutores optimizados ===
    private ExecutorService cameraExecutor; //Procesa los frames de la cámara
    private ExecutorService overlayExecutor; //Dibuja el overlay (gráficos superpuestos)

    // === Vistas UI ===
    private ImageView overlayImageView; //Imagen de la cámara (en tiempo real)
    private PreviewView previewView; //	El overlay (landmarks y gráficos superpuestos)

    // === Dibujo de landmarks optimizado ===
    private final Paint landmarkPaint; //Configura el color y estilo para dibujar los puntos de los landmarks de la mano.
    private final Paint connectionPaint; //Configura el color y estilo de las líneas que conectan los landmarks de la mano.
    private final Paint eyePaint; //Configura el dibujo de los landmarks de los ojos.
    private final Paint backgroundPaint; //Configura el fondo de la caja donde se muestra el nombre del gesto.
    private final Paint textPaint; //Configura el estilo del texto del gesto detectado.
    private final Paint progressBarPaint; //Configura el color de la barra de progreso.
    private final Paint progressTextPaint; //Configura el estilo del texto que muestra el porcentaje de progreso.

    // === Modelo TensorFlow Lite ===
    private Interpreter tfliteInterpreter; //Ejecuta el modelo de IA entrenado (modelo TFLite)
    private List<String> labels; //Lista de nombres de los gestos que el modelo puede predecir

    // === Parámetros del modelo ===
    private static final int MAX_FRAMES = 60;
    private static final int NUM_HANDS = 2;
    private static final int NUM_LANDMARKS = 21;
    private static final int LANDMARK_DIMS = 3;
    private static final int NUM_EYE_POINTS = 32;
    private static final int NUM_IMPORTANT_HAND_POINTS = 5;
    private static final int EYE_FEATURES = 4;
    private static final int FEATURE_LENGTH = 550;

    // === Variables de control de gestos ===
    private TextToSpeech tts;
    private String previousGesture = "";

    private volatile int framesValidos = 0;
    private volatile int framesConsistentes = 0;
    private volatile float[] ultimoInputVector = null;

    private static final int MIN_FRAMES_VALIDOS = 12;
    private static final int MIN_FRAMES_CONSISTENTES = 6;

    private static final float UMBRAL_MINIMO_CONFIANZA = 0.85f;
    private static final float SIMILITUD_UMBRAL = 0.85f;

    private final Deque<float[]> framesBuffer = new ArrayDeque<>();

    private static final long MAX_PROCESSING_TIME_MS = 5000;
    private volatile long gestureStartTime = System.currentTimeMillis();

    private static final int GESTURE_HISTORY_SIZE = 3;
    private final Deque<String> gestureHistory = new ArrayDeque<>();

    private volatile String lastGesture = "";
    private volatile long lastGestureTime = 0;
    private static final long GESTURE_DISPLAY_DURATION_MS = 2000;

    // === Índices de puntos específicos ===
    private static final int[] INDICES_PUNTOS_OJO_IZQ = {33, 7, 163, 144, 145, 153, 154, 155, 133, 173, 157, 158, 159, 160, 161, 246};
    private static final int[] INDICES_PUNTOS_OJO_DER = {362, 382, 381, 380, 374, 373, 390, 249, 263, 466, 388, 387, 386, 385, 384, 398};
    private static final int[] PUNTOS_MANO_IMPORTANTES = {4, 8, 12, 16, 20};

    private static final int[][] HAND_CONNECTIONS = {
            {0, 1}, {1, 2}, {2, 3}, {3, 4},
            {0, 5}, {5, 6}, {6, 7}, {7, 8},
            {5, 9}, {9, 10}, {10, 11}, {11, 12},
            {9, 13}, {13, 14}, {14, 15}, {15, 16},
            {13, 17}, {17, 18}, {18, 19}, {19, 20},
            {0, 17},
    };

    public TraducirSenasVoz() {
        // Inicializar paints una sola vez para mejor rendimiento
        landmarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        landmarkPaint.setColor(Color.RED);
        landmarkPaint.setStyle(Paint.Style.FILL); //Rellene el borde
        landmarkPaint.setStrokeWidth(6f); // Reducido para mejor rendimiento

        connectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        connectionPaint.setColor(Color.GREEN);
        connectionPaint.setStyle(Paint.Style.STROKE); //Solo utilice el borde
        connectionPaint.setStrokeWidth(3f); // Reducido para mejor rendimiento

        eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        eyePaint.setColor(Color.BLUE);
        eyePaint.setStyle(Paint.Style.FILL);
        eyePaint.setStrokeWidth(6f); //Grosor de la línea

        backgroundPaint = new Paint();
        backgroundPaint.setColor(Color.argb(150, 0, 0, 0));

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.YELLOW);
        textPaint.setTextSize(44f);
        textPaint.setFakeBoldText(true);

        progressBarPaint = new Paint();
        progressTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        progressTextPaint.setColor(Color.WHITE);
        progressTextPaint.setTextSize(28f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_traducir_senas_voz);

        overlayImageView = findViewById(R.id.overlay_image_view);
        previewView = findViewById(R.id.preview_view);

        findViewById(R.id.card_camara).setOnClickListener(v -> {
            isFrontCamera = !isFrontCamera;
            cameraSelector = isFrontCamera
                    ? CameraSelector.DEFAULT_FRONT_CAMERA
                    : CameraSelector.DEFAULT_BACK_CAMERA;
            startCamera();
        });

        findViewById(R.id.card_regresar).setOnClickListener(v -> finish());

        ImageView btnAtras = findViewById(R.id.btn_atras);
        btnAtras.setOnClickListener(v -> finish());

        initializeTTS();

        // Usar ejecutores optimizados
        cameraExecutor = Executors.newSingleThreadExecutor();
        overlayExecutor = Executors.newSingleThreadExecutor();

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

    private void initializeTTS() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("es", "ES"));

                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e(TAG, "Idioma no soportado");
                    tts.setLanguage(new Locale("es"));
                }

                Set<Voice> voices = tts.getVoices();
                if (voices != null) {
                    for (Voice voice : voices) {
                        if (voice.getLocale().getLanguage().equals("es")) {
                            if (!(voice.getQuality() == Voice.QUALITY_VERY_HIGH)) {
                                tts.setVoice(voice);
                                Log.d(TAG, "Voz seleccionada: " + voice.getName());
                                break;
                            }
                        }
                    }
                }

                tts.setSpeechRate(0.85f);
                tts.setPitch(0.95f);

                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {
                        Log.d(TAG, "TTS iniciado: " + utteranceId);
                    }

                    @Override
                    public void onDone(String utteranceId) {
                        if (isFinishing() || isDestroyed()) return;
                        Log.d(TAG, "TTS completado: " + utteranceId);
                        runOnUiThread(() -> resetGestureState());
                    }

                    @Override
                    public void onError(String utteranceId) {
                        if (isFinishing() || isDestroyed()) return;
                        Log.e(TAG, "Error en TTS: " + utteranceId);
                        runOnUiThread(() -> Toast.makeText(TraducirSenasVoz.this, "Error en TTS", Toast.LENGTH_SHORT).show());
                    }
                });
            } else {
                Log.e(TAG, "Error inicializando TTS");
            }
        });
    }

    private void resetGestureState() {
        synchronized (framesBuffer) { //synchronized: evitar problemas si otro hilo lo está usando al mismo tiempo
            framesBuffer.clear();
        }
        framesValidos = 0;
        framesConsistentes = 0;
        ultimoInputVector = null;
        synchronized (gestureHistory) {
            gestureHistory.clear();
        }
    }

    // === DETECTOR DE MANOS MEJORADO PARA MÁXIMA PRECISIÓN ===
    private void initializeHandLandmarker() {
        try {
            BaseOptions.Builder baseOptionsBuilder = BaseOptions.builder()
                    .setModelAssetPath("hand_landmarker.task");

            HandLandmarker.HandLandmarkerOptions options = HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(baseOptionsBuilder.build())
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setNumHands(2) // Detectar exactamente 2 manos

                    // === CONFIGURACIÓN ULTRA SENSIBLE PARA DETECCIÓN PRECISA ===
                    .setMinHandDetectionConfidence(0.5f)  // 0.3 MUY SENSIBLE: Detecta manos incluso con poca confianza
                    .setMinHandPresenceConfidence(0.5f)   // 0.2 ULTRA SENSIBLE: Mantiene tracking persistente
                    .setMinTrackingConfidence(0.3f)       // 0.1 MÁXIMA PERSISTENCIA: No pierde las manos fácilmente

                    .setResultListener(this::onHandLandmarkerResult)
                    .setErrorListener(this::onHandLandmarkerError)
                    .build();

            handLandmarker = HandLandmarker.createFromOptions(this, options);

            Log.d(TAG, "HandLandmarker inicializado con configuración ultra-precisa:");
            Log.d(TAG, "- Detección: 0.3 (muy sensible)");
            Log.d(TAG, "- Presencia: 0.2 (ultra sensible)");
            Log.d(TAG, "- Tracking: 0.1 (máxima persistencia)");

            startCamera();
        } catch (Exception e) {
            Log.e(TAG, "Error initializing HandLandmarker: ", e);
            Toast.makeText(this, "Error initializing hand detection", Toast.LENGTH_SHORT).show();
        }
    }

    // === CALLBACK MEJORADO PARA MANEJO EQUITATIVO DE AMBAS MANOS ===
    private void onHandLandmarkerResult(HandLandmarkerResult result, MPImage image) {
        // Validar que el resultado sea válido
        if (result == null) {
            Log.w(TAG, "Resultado de manos nulo recibido");
            return;
        }

        // Procesar resultado con prioridad equitativa para ambas manos
        if (result.landmarks().isEmpty()) {
            // No hay manos detectadas - mantener último resultado válido por un tiempo
            Log.d(TAG, "No se detectaron manos en este frame");
        } else {
            // Manos detectadas - procesar con igual prioridad
            int numManos = result.landmarks().size();
            Log.d(TAG, "Detectadas " + numManos + " mano(s) con igual prioridad");

            // Validar calidad de landmarks para cada mano
            for (int i = 0; i < numManos; i++) {
                List<NormalizedLandmark> landmarks = result.landmarks().get(i);
                if (landmarks.size() == 21) { // Verificar que tenga todos los landmarks
                    Log.d(TAG, "Mano " + (i+1) + ": 21 landmarks válidos detectados");
                } else {
                    Log.w(TAG, "Mano " + (i+1) + ": landmarks incompletos (" + landmarks.size() + "/21)");
                }
            }
        }

        // Actualizar resultado global
        latestHandResult = result;
        needsOverlayUpdate = true;
        updateOverlayBitmap();
    }

    private void onHandLandmarkerError(RuntimeException error) {
        Log.e(TAG, "Error crítico en detección de manos: " + error.getMessage());
        Log.e(TAG, "Reintentando detección en próximo frame...");

        // No resetear el detector, solo loggear el error para debugging
        // El sistema continuará intentando en el siguiente frame
    }

    private void initializeFaceLandmarker() {
        try {
            BaseOptions.Builder baseOptionsBuilder = BaseOptions.builder()
                    .setModelAssetPath("face_landmarker.task");

            FaceLandmarker.FaceLandmarkerOptions options = FaceLandmarker.FaceLandmarkerOptions.builder()
                    .setBaseOptions(baseOptionsBuilder.build())
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setNumFaces(1)
                    .setResultListener(this::onFaceLandmarkerResult) //Detecte algo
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
            options.setUseNNAPI(false); //no usa la aceleración del hardware
            options.setNumThreads(2); // Usa 2 hilos para ejecutar el modelo (mejor rendimiento).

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

    private MappedByteBuffer loadModelFile(String modelName) throws IOException {
        AssetFileDescriptor fileDescriptor = getAssets().openFd(modelName); //Abre el archivo del modelo desde la carpeta assets
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel(); //Crea un FileChannel para leer el archivo.
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength(); //Obtiene el tamaño y la posición del archivo.
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength); //Mapea el archivo completo en memoria (modo lectura).
    }

    private List<String> loadLabels(String fileName) throws IOException {
        InputStream is = getAssets().open(fileName);
        BufferedReader reader = new BufferedReader(new InputStreamReader(is)); //Abre el archivo como un flujo de texto, línea por línea.
        List<String> labelsList = new ArrayList<>();
        String line;
        while ((line = reader.readLine()) != null) { //Lee cada línea del archivo.
            labelsList.add(line); //Las agrega a la lista labelsList.
        }
        reader.close();
        return labelsList; //Cierra el archivo y devuelve la lista con todas las etiquetas cargadas.
    }

    private void updateOverlayBitmap() {
        long currentTime = System.currentTimeMillis();

        // Control de frecuencia de actualización del overlay
        if (currentTime - lastOverlayUpdate.get() < OVERLAY_UPDATE_INTERVAL_MS && !needsOverlayUpdate) {
            return;
        }

        if (latestBitmap == null) return;

        overlayExecutor.execute(() -> {
            synchronized (bitmapLock) {
                try {
                    // Inicializar bitmap de overlay si es necesario
                    if (overlayBitmap == null || overlayBitmap.getWidth() != latestBitmap.getWidth()
                            || overlayBitmap.getHeight() != latestBitmap.getHeight()) {
                        if (overlayBitmap != null && !overlayBitmap.isRecycled()) {
                            overlayBitmap.recycle();
                        }
                        overlayBitmap = Bitmap.createBitmap(
                                latestBitmap.getWidth(),
                                latestBitmap.getHeight(),
                                Bitmap.Config.ARGB_8888
                        );
                        overlayCanvas = new Canvas(overlayBitmap);
                    }

                    // Limpiar canvas
                    overlayCanvas.drawBitmap(latestBitmap, 0, 0, null);

                    // Dibujar landmarks de mano de forma optimizada
                    drawHandLandmarks(overlayCanvas);

                    // Dibujar landmarks de cara de forma optimizada
                    drawFaceLandmarks(overlayCanvas);

                    // Procesar gesto
                    processGesture(overlayCanvas, currentTime);

                    // Actualizar UI en el hilo principal
                    runOnUiThread(() -> overlayImageView.setImageBitmap(overlayBitmap));

                    lastOverlayUpdate.set(currentTime);
                    needsOverlayUpdate = false;

                } catch (Exception e) {
                    Log.e(TAG, "Error updating overlay: ", e);
                }
            }
        });
    }

    // === DIBUJO MEJORADO CON PRIORIDAD EQUITATIVA PARA AMBAS MANOS ===
    private void drawHandLandmarks(Canvas canvas) {
        HandLandmarkerResult handResult = latestHandResult;
        if (handResult != null && !handResult.landmarks().isEmpty()) {

            // Colores diferenciados para cada mano (pero con igual importancia visual)
            Paint[] handPaints = {
                    createHandPaint(Color.RED),    // Mano 1: Rojo
                    createHandPaint(Color.BLUE)    // Mano 2: Azul
            };

            Paint[] connectionPaints = {
                    createConnectionPaint(Color.GREEN),   // Conexiones mano 1: Verde
                    createConnectionPaint(Color.YELLOW)   // Conexiones mano 2: Amarillo
            };

            // Procesar cada mano con igual prioridad
            for (int handIndex = 0; handIndex < handResult.landmarks().size(); handIndex++) {
                List<NormalizedLandmark> landmarks = handResult.landmarks().get(handIndex);

                // Usar colores alternados pero con igual grosor/visibilidad
                Paint currentLandmarkPaint = handPaints[handIndex % 2];
                Paint currentConnectionPaint = connectionPaints[handIndex % 2];

                // Dibujar conexiones para esta mano
                for (int[] connection : HAND_CONNECTIONS) {
                    if (connection[0] < landmarks.size() && connection[1] < landmarks.size()) {
                        NormalizedLandmark start = landmarks.get(connection[0]);
                        NormalizedLandmark end = landmarks.get(connection[1]);
                        canvas.drawLine(
                                start.x() * canvas.getWidth(),
                                start.y() * canvas.getHeight(),
                                end.x() * canvas.getWidth(),
                                end.y() * canvas.getHeight(),
                                currentConnectionPaint
                        );
                    }
                }

                // Dibujar todos los landmarks importantes para esta mano
                for (int i : PUNTOS_MANO_IMPORTANTES) {
                    if (i < landmarks.size()) {
                        NormalizedLandmark landmark = landmarks.get(i);
                        canvas.drawCircle(
                                landmark.x() * canvas.getWidth(),
                                landmark.y() * canvas.getHeight(),
                                8f, // Tamaño consistente para ambas manos
                                currentLandmarkPaint
                        );
                    }
                }

                Log.d(TAG, "Dibujada mano " + (handIndex + 1) + " con " + landmarks.size() + " landmarks");
            }
        }
    }

    // Métodos auxiliares para crear paints consistentes
    private Paint createHandPaint(int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeWidth(8f); // Grosor consistente
        return paint;
    }

    private Paint createConnectionPaint(int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4f); // Grosor consistente
        return paint;
    }

    private void drawFaceLandmarks(Canvas canvas) {
        FaceLandmarkerResult faceResult = latestFaceResult;
        if (faceResult != null && !faceResult.faceLandmarks().isEmpty()) {
            List<NormalizedLandmark> faceLandmarks = faceResult.faceLandmarks().get(0);
            if (faceLandmarks.size() > 473) {
                // Dibujar solo puntos clave de los ojos
                NormalizedLandmark leftEye = faceLandmarks.get(468);
                NormalizedLandmark rightEye = faceLandmarks.get(473);

                canvas.drawCircle(
                        leftEye.x() * canvas.getWidth(),
                        leftEye.y() * canvas.getHeight(),
                        8f, eyePaint
                );
                canvas.drawCircle(
                        rightEye.x() * canvas.getWidth(),
                        rightEye.y() * canvas.getHeight(),
                        8f, eyePaint
                );
            }
        }
    }

    private void processGesture(Canvas canvas, long currentTime) {
        float[] inputVector = createInputVector(latestHandResult, latestFaceResult); //Convierte los datos de los landmarks (manos y cara) en un vector de entrada (los features que el modelo necesita).

        boolean hayManos = (latestHandResult != null && !latestHandResult.landmarks().isEmpty()); // Solo sigue procesando si hay manos detectadas.

        if (!hayManos && (currentTime - gestureStartTime) > MAX_PROCESSING_TIME_MS) { //i pasa mucho tiempo sin detectar manos, reinicia el estado.
            resetGestureState();
            gestureStartTime = currentTime;
        }

        if (hayManos) {
            framesValidos++; //Va contando cuántos frames seguidos tienen gestos similares (consistencia).
            if (ultimoInputVector != null && calcularSimilitud(ultimoInputVector, inputVector) > SIMILITUD_UMBRAL) { //Compara el vector actual con el anterior usando calcularSimilitud().
                framesConsistentes++;
            } else {
                framesConsistentes = 1;
            }
            ultimoInputVector = inputVector.clone();
        } else {
            framesValidos = Math.max(0, framesValidos - 2); //Va bajando el contador si dejan de aparecer manos.
            framesConsistentes = 0;
            ultimoInputVector = null;
        }

        if (hayManos) {
            synchronized (framesBuffer) { //Guarda los últimos vectores en una lista circular (framesBuffer) para crear la secuencia que el modelo necesita.
                if (framesBuffer.size() == MAX_FRAMES) {
                    framesBuffer.pollFirst();
                }
                framesBuffer.addLast(inputVector);
            }
        }

        // Procesar gesto si se cumplen las condiciones
        if (framesBuffer.size() == MAX_FRAMES &&
                framesValidos >= MIN_FRAMES_VALIDOS && //Hay suficientes frames acumulados.
                framesConsistentes >= MIN_FRAMES_CONSISTENTES) { //Hay suficiente consistencia.

            if (!tts.isSpeaking()) {
                try {
                    float[][][] inputSequence = createInputSequence();
                    Pair<String, Float> result = runGestureInference(inputSequence);
                    String detectedGesture = result.first;
                    float maxConfidence = result.second;

                    if (maxConfidence >= UMBRAL_MINIMO_CONFIANZA && isConsistentGesture(detectedGesture)) { //Si la confianza es suficiente y el gesto es consistente, lo acepta.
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

        // Dibujar progreso y gesto
        drawProgress(canvas);
        drawCurrentGesture(canvas, currentTime);
    }

    private void drawProgress(Canvas canvas) {
        if (framesBuffer.size() < MAX_FRAMES ||
                framesValidos < MIN_FRAMES_VALIDOS ||
                framesConsistentes < MIN_FRAMES_CONSISTENTES) {

            float p1 = Math.min(1f, framesBuffer.size() / (float)MAX_FRAMES);
            float p2 = Math.min(1f, framesValidos / (float)MIN_FRAMES_VALIDOS);
            float p3 = Math.min(1f, framesConsistentes / (float)MIN_FRAMES_CONSISTENTES);
            float progreso = (p1 + p2 + p3) / 3f;

            int barraWidth = (int)(canvas.getWidth() * 0.5f);
            int barraHeight = 20;
            int barraX = 30;
            int barraY = 130;

            // Barra base
            progressBarPaint.setColor(Color.DKGRAY);
            canvas.drawRect(barraX, barraY, barraX + barraWidth, barraY + barraHeight, progressBarPaint);

            // Barra progreso
            progressBarPaint.setColor(Color.CYAN);
            canvas.drawRect(barraX, barraY, barraX + (int)(barraWidth * progreso), barraY + barraHeight, progressBarPaint);

            canvas.drawText(
                    "Progreso: " + (int)(progreso * 100) + "%",
                    barraX, barraY + barraHeight + 35, progressTextPaint
            );
        }
    }

    private void drawCurrentGesture(Canvas canvas, long currentTime) {
        if (currentTime - lastGestureTime < GESTURE_DISPLAY_DURATION_MS && !lastGesture.isEmpty()) {
            canvas.drawRect(20, 20, canvas.getWidth() - 20, 100, backgroundPaint);
            canvas.drawText(lastGesture, 30, 70, textPaint);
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
        return suma / (float) (Math.sqrt(sumaA) * Math.sqrt(sumaB));
    }

    private float[][][] createInputSequence() {
        float[][][] inputSequence = new float[1][MAX_FRAMES][FEATURE_LENGTH];

        synchronized (framesBuffer) {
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
        }

        return inputSequence;
    }

    private boolean isConsistentGesture(String gesture) {
        synchronized (gestureHistory) {
            if (gestureHistory.size() >= GESTURE_HISTORY_SIZE) {
                gestureHistory.pollFirst();
            }
            gestureHistory.addLast(gesture);

            return gestureHistory.stream().allMatch(g -> g.equals(gesture));
        }
    }

    private void speak(String text) {
        if (tts != null && text != null && text.length() > 1) {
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

        String processed = text.toLowerCase();

        switch (processed) {
            case "telefono":
                return "teléfono";
            case "ahi":
                return "ahí";
            default:
                if (processed.length() > 3 && processed.equals(processed.toUpperCase())) {
                    return processed.toLowerCase().replaceAll("(.)", "$1. ").trim();
                }
                return processed;
        }
    }

    // === CREACIÓN DE VECTOR DE ENTRADA MEJORADO PARA AMBAS MANOS ===
    private float[] createInputVector(HandLandmarkerResult handResult, FaceLandmarkerResult faceResult) {
        List<Float> inputList = new ArrayList<>();

        // 1. Landmarks de manos (2 manos x 21 x 3) - PROCESAMIENTO EQUITATIVO
        for (int handIdx = 0; handIdx < NUM_HANDS; handIdx++) {
            if (handResult != null && handResult.landmarks().size() > handIdx) {
                List<NormalizedLandmark> handLandmarks = handResult.landmarks().get(handIdx);

                // Validar que la mano tenga todos los landmarks
                if (handLandmarks.size() >= NUM_LANDMARKS) {
                    for (int i = 0; i < NUM_LANDMARKS; i++) {
                        NormalizedLandmark lm = handLandmarks.get(i);
                        inputList.add(lm.x());
                        inputList.add(lm.y());
                        inputList.add(lm.z());
                    }
                    Log.d(TAG, "Mano " + (handIdx + 1) + ": landmarks procesados correctamente");
                } else {
                    // Rellenar con ceros si faltan landmarks
                    for (int i = 0; i < NUM_LANDMARKS * LANDMARK_DIMS; i++) inputList.add(0f);
                    Log.w(TAG, "Mano " + (handIdx + 1) + ": landmarks incompletos, rellenando con ceros");
                }
            } else {
                // No hay mano detectada en esta posición
                for (int i = 0; i < NUM_LANDMARKS * LANDMARK_DIMS; i++) inputList.add(0f);
                if (handIdx == 0) Log.d(TAG, "Mano izquierda: no detectada");
                if (handIdx == 1) Log.d(TAG, "Mano derecha: no detectada");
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

        // 3. Distancias detalladas mano-ojo (2 manos x 5 dedos x 32 puntos ojo) - EQUITATIVO
        for (int handIdx = 0; handIdx < NUM_HANDS; handIdx++) {
            if (handResult != null && handResult.landmarks().size() > handIdx && faceLandmarks != null) {
                List<NormalizedLandmark> handLandmarks = handResult.landmarks().get(handIdx);

                for (int puntoMano : PUNTOS_MANO_IMPORTANTES) {
                    if (puntoMano < handLandmarks.size()) {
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
                    } else {
                        // Rellenar con ceros si falta el landmark
                        for (int i = 0; i < NUM_EYE_POINTS; i++) inputList.add(0f);
                    }
                }
            } else {
                for (int i = 0; i < NUM_IMPORTANT_HAND_POINTS * NUM_EYE_POINTS; i++) inputList.add(0f);
            }
        }

        // 4. Distancias mínimas de cada mano a cada ojo (4 features) - EQUITATIVO
        for (int handIdx = 0; handIdx < NUM_HANDS; handIdx++) {
            if (handResult != null && handResult.landmarks().size() > handIdx && faceLandmarks != null) {
                List<NormalizedLandmark> handLandmarks = handResult.landmarks().get(handIdx);

                float minDistIzq = Float.MAX_VALUE;
                for (int puntoMano : PUNTOS_MANO_IMPORTANTES) {
                    if (puntoMano < handLandmarks.size()) {
                        NormalizedLandmark lmMano = handLandmarks.get(puntoMano);
                        for (int idx : INDICES_PUNTOS_OJO_IZQ) {
                            NormalizedLandmark lmOjo = faceLandmarks.get(idx);
                            float d = distancia2D(lmMano, lmOjo);
                            if (d < minDistIzq) minDistIzq = d;
                        }
                    }
                }
                float minDistDer = Float.MAX_VALUE;
                for (int puntoMano : PUNTOS_MANO_IMPORTANTES) {
                    if (puntoMano < handLandmarks.size()) {
                        NormalizedLandmark lmMano = handLandmarks.get(puntoMano);
                        for (int idx : INDICES_PUNTOS_OJO_DER) {
                            NormalizedLandmark lmOjo = faceLandmarks.get(idx);
                            float d = distancia2D(lmMano, lmOjo);
                            if (d < minDistDer) minDistDer = d;
                        }
                    }
                }
                inputList.add(minDistIzq == Float.MAX_VALUE ? 0f : minDistIzq);
                inputList.add(minDistDer == Float.MAX_VALUE ? 0f : minDistDer);
            } else {
                inputList.add(0f);
                inputList.add(0f);
            }
        }

        // 5. Distancia centro de palma a centro de cada ojo (4 features) - EQUITATIVO
        for (int handIdx = 0; handIdx < NUM_HANDS; handIdx++) {
            if (handResult != null && handResult.landmarks().size() > handIdx && faceLandmarks != null) {
                List<NormalizedLandmark> handLandmarks = handResult.landmarks().get(handIdx);
                if (handLandmarks.size() > 0) {
                    NormalizedLandmark centroPalma = handLandmarks.get(0);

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

                    float distCentroIzq = (float) Math.sqrt(Math.pow(centroPalma.x() - centroOjoIzqX, 2) + Math.pow(centroPalma.y() - centroOjoIzqY, 2));
                    float distCentroDer = (float) Math.sqrt(Math.pow(centroPalma.x() - centroOjoDerX, 2) + Math.pow(centroPalma.y() - centroOjoDerY, 2));
                    inputList.add(distCentroIzq);
                    inputList.add(distCentroDer);
                } else {
                    inputList.add(0f);
                    inputList.add(0f);
                }
            } else {
                inputList.add(0f);
                inputList.add(0f);
            }
        }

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
        needsOverlayUpdate = true;
        updateOverlayBitmap();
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
        return new Pair<>(detectedLabel, maxConfidence);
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
                100,
                out
        );

        byte[] jpegBytes = out.toByteArray();
        Bitmap bitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.length);

        Matrix matrix = new Matrix();
        matrix.postRotate(imageProxy.getImageInfo().getRotationDegrees());
        if (isFrontCamera) {
            matrix.postScale(-1f, 1f);
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    // === ANÁLISIS DE IMAGEN MEJORADO PARA MEJOR DETECCIÓN ===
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

            // Procesar de forma asíncrona para mejor rendimiento
            // Usar timestamp consistente para ambos detectores
            long timestamp = imageProxy.getImageInfo().getTimestamp();

            handLandmarker.detectAsync(mpImage, timestamp);
            faceLandmarker.detectAsync(mpImage, timestamp);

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
        if (tts != null) {
            tts.setOnUtteranceProgressListener(null); // <- Para evitar crash por callbacks tardíos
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
        if (overlayBitmap != null && !overlayBitmap.isRecycled()) {
            overlayBitmap.recycle();
        }
        if (cameraExecutor != null) {
            cameraExecutor.shutdownNow();   // <- shutdownNow, NO solo shutdown
        }
        if (overlayExecutor != null) {
            overlayExecutor.shutdownNow();  // <- shutdownNow, NO solo shutdown
        }
        super.onDestroy();
    }
}