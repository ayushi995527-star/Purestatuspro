package com.purestatus.pro;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.*;
import android.graphics.Color;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.transformer.*;

import java.io.*;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.File;

public class MainActivity extends Activity {

    TextView status;
    Button compress;
    Uri selectedVideo;
    Transformer transformer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(17);
        layout.setPadding(30,30,30,30);
        layout.setBackgroundColor(Color.rgb(15,18,28));

        TextView title = new TextView(this);
        title.setText("PURESTATUS PRO");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);

        status = new TextView(this);
        status.setText("HD VIDEO COMPRESSOR");
        status.setTextColor(Color.WHITE);
        status.setPadding(10,30,10,30);

        Button select = new Button(this);
        select.setText("SELECT VIDEO");

        compress = new Button(this);
        compress.setText("COMPRESS VIDEO");
        compress.setEnabled(false);

        layout.addView(title);
        layout.addView(status);
        layout.addView(select);
        layout.addView(compress);
        setContentView(layout);

        select.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("video/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent,100);
        });

        compress.setOnClickListener(v -> startCompression());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode,resultCode,data);

        if(requestCode == 100 && resultCode == RESULT_OK && data != null) {
            selectedVideo = data.getData();

            status.setText("Video selected. Ready to compress!");
            compress.setEnabled(true);
        }
    }

    private void startCompression() {
        try {
            File folder = new File(getCacheDir(),"PureStatus");
            if (!folder.exists()) folder.mkdirs();

            File output = new File(folder,"PureStatus_HD.mp4");
            if (output.exists()) output.delete();

            DefaultEncoderFactory encoderFactory =
                new DefaultEncoderFactory.Builder(this)
                    .setRequestedVideoEncoderSettings(
                        new VideoEncoderSettings.Builder()
                            .setBitrate(5000000)
                            .build()
                    ).build();

            transformer = new Transformer.Builder(this)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(encoderFactory)
                .addListener(new Transformer.Listener() {

                    @Override
                    public void onCompleted(
                        Composition composition,
                        ExportResult result
                    ) {
                        runOnUiThread(() ->
                            status.setText("Compression done! Saving to Gallery...")
                        );

                        new Thread(() -> saveToGallery(output)).start();
                    }

                    @Override
                    public void onError(
                        Composition composition,
                        ExportResult result,
                        ExportException exception
                    ) {
                        runOnUiThread(() -> {
                            status.setText("Export error: " + exception.getMessage());
                            compress.setEnabled(true);
                        });
                    }
                }).build();

            EditedMediaItem edited = new EditedMediaItem.Builder(
                MediaItem.fromUri(selectedVideo)
            ).build();

            compress.setEnabled(false);
            status.setText("Compressing video...");
            transformer.start(edited,output.getAbsolutePath());

        } catch(Exception e) {
            status.setText("Error: " + e.getMessage());
            compress.setEnabled(true);
        }
    }

    private void saveToGallery(File file) {
        Uri savedUri = null;

        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Video.Media.DISPLAY_NAME,
                "PureStatus_" + System.currentTimeMillis() + ".mp4");
            values.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");

            if (android.os.Build.VERSION.SDK_INT >= 29) {
                values.put(MediaStore.Video.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_MOVIES + "/PureStatus");
                values.put(MediaStore.Video.Media.IS_PENDING,1);
            }

            savedUri = getContentResolver().insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values
            );

            if (savedUri == null) throw new Exception("Gallery entry creation failed");

            try (InputStream in = new FileInputStream(file);
                 OutputStream out = getContentResolver().openOutputStream(savedUri)) {

                if (out == null) throw new Exception("Cannot open Gallery output");

                byte[] buffer = new byte[8192];
                int length;

                while ((length = in.read(buffer)) != -1) {
                    out.write(buffer,0,length);
                }
                out.flush();
            }

            if (android.os.Build.VERSION.SDK_INT >= 29) {
                ContentValues done = new ContentValues();
                done.put(MediaStore.Video.Media.IS_PENDING,0);
                getContentResolver().update(savedUri,done,null,null);
            }

            runOnUiThread(() -> {
                status.setText("SUCCESS! Video saved in Gallery:\nMovies/PureStatus");
                compress.setEnabled(true);
            });

        } catch(Exception e) {
            if (savedUri != null) {
                getContentResolver().delete(savedUri,null,null);
            }

            runOnUiThread(() -> {
                status.setText("Gallery save failed: " + e.getMessage());
                compress.setEnabled(true);
            });
        }
    }
}
