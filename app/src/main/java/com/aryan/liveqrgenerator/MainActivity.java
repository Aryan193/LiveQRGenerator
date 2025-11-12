package com.aryan.liveqrgenerator;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import java.io.OutputStream;

public class MainActivity extends AppCompatActivity {
    private EditText etText;
    private ImageView ivQR;
    private ImageButton btnSave;
    private Bitmap currentQR;
    String defaultText = "Welcome to QR Generator";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etText = findViewById(R.id.etText);
        ivQR = findViewById(R.id.ivQR);
        btnSave = findViewById(R.id.btnSave);


        showDefaultText();
        focusAndOpenKeyboard();
        setOnClickAndTouchListener();

    }

    //for default and empty EditText condition
    private void showDefaultText() {
        generateAndShowQR(defaultText);
    }
    private void focusAndOpenKeyboard(){
        etText.requestFocus();

        etText.postDelayed(() -> {
            etText.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.showSoftInput(etText, InputMethodManager.SHOW_IMPLICIT);
        }, 300);
    }

    private void setOnClickAndTouchListener() {
        etText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s == null || s.toString().trim().isEmpty()) {
                    generateAndShowQR(defaultText);
                } else {
                    generateAndShowQR(s.toString());
                }
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                    saveQR(currentQR);
            }
        });
    }

    private void generateAndShowQR(String text) {
        if (text == null || text.trim().isEmpty()) {
            text = defaultText; // fallback default text
        }

        String finalText = text;

        // new thread is for background works as all things are done on main thread which is making app laggy while typing
        new Thread(() -> {
            try {
                int qrSizeDp = 250;
                int size = (int) (qrSizeDp * getResources().getDisplayMetrics().density);

                MultiFormatWriter writer = new MultiFormatWriter();
                BitMatrix matrix = writer.encode(finalText, BarcodeFormat.QR_CODE, size, size);

                // Fast pixel array instead of setPixel()
                int[] pixels = new int[size * size];
                int qrColor = 0xFFFFFFFF;     // white
                int transparent = 0x00000000; // transparent

                for (int y = 0; y < size; y++) {
                    int offset = y * size;
                    for (int x = 0; x < size; x++) {
                        pixels[offset + x] = matrix.get(x, y) ? qrColor : transparent;
                    }
                }

                Bitmap bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888);

                // Update UI on main thread
                runOnUiThread(() -> {
                    currentQR = bitmap;
                    ivQR.setImageBitmap(currentQR);
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void saveQR(Bitmap bitmap) {
        try {
            String fileName = "QR_" + System.currentTimeMillis() + ".png";
            ContentResolver resolver = getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/SimpleQRGenerator");

            Uri imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            OutputStream outputStream = resolver.openOutputStream(imageUri);

            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
            outputStream.flush();
            outputStream.close();

            showSaveDialog(imageUri);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to save QR: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showSaveDialog(Uri imageUri) {

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_layout, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.show();

        Button btnOpen = dialogView.findViewById(R.id.btnOpen);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);

        btnOpen.setOnClickListener(v -> {
            try {
                // Open the saved image in the Gallery or default image viewer
                Intent openIntent = new Intent(Intent.ACTION_VIEW);
                openIntent.setDataAndType(imageUri, "image/*");
                openIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(openIntent);
            } catch (Exception e) {
                Toast.makeText(this, "Unable to open image", Toast.LENGTH_SHORT).show();
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

    }
}