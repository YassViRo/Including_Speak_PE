package com.example.includingspeakpe.utils;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.util.Log;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.List;

public class TFLiteHelper {

    private Interpreter interpreter;
    private List<String> labels;

    public TFLiteHelper(AssetManager assetManager, String modelPath, String labelsPath) {
        try {
            interpreter = new Interpreter(loadModelFile(assetManager, modelPath));
            labels = loadLabels(assetManager, labelsPath);
        } catch (IOException e) {
            Log.e("TFLiteHelper", "Error al cargar modelo o labels", e);
        }
    }

    private MappedByteBuffer loadModelFile(AssetManager assetManager, String modelPath) throws IOException {
        AssetFileDescriptor fileDescriptor = assetManager.openFd(modelPath);
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();

        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    private List<String> loadLabels(AssetManager assetManager, String labelsPath) throws IOException {
        List<String> labelsList = new ArrayList<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(assetManager.open(labelsPath)));
        String line;
        while ((line = reader.readLine()) != null) {
            labelsList.add(line);
        }
        reader.close();
        return labelsList;
    }

    public Interpreter getInterpreter() {
        return interpreter;
    }

    public List<String> getLabels() {
        return labels;
    }
}
