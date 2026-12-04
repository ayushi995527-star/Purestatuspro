package com.purestatus.pro;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.widget.*;
import android.view.Gravity;
import android.graphics.Color;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.transformer.*;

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
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(30, 30, 30, 30);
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
            getContentResolver().takePersistableUriPermission(
                selectedVideo,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
            status.setText("Video selected. Ready to compress!");
            compress.setEnabled(true);
        }
    }

    private void startCompression() {
        try {
            File folder = new File(
                getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                "PureStatus"
            );
            folder.mkdirs();

            File output = new File(folder,"PureStatus_HD.mp4");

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
                        runOnUiThread(() -> {
                            status.setText("COMPLETE! Saved:\n" + output.getAbsolutePath());
                            compress.setEnabled(true);
                        });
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
            status.setText("Compressing video... Please wait.");
            transformer.start(edited,output.getAbsolutePath());

        } catch(Exception e) {
            status.setText("Error: " + e.getMessage());
            compress.setEnabled(true);
        }
    }
}
