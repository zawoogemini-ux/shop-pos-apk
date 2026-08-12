package com.example.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;

import com.example.R;

import java.io.File;
import java.io.InputStream;

public class LocalImageLoader {

    public static void loadThumbnail(ImageView imageView, String imagePath) {
        if (imageView == null) return;

        if (imagePath == null || imagePath.trim().isEmpty()) {
            imageView.setImageResource(R.drawable.ic_product);
            return;
        }

        try {
            Context context = imageView.getContext();
            String path = imagePath.trim();

            if (path.startsWith("content://") || path.startsWith("file://")) {
                Uri uri = Uri.parse(path);
                try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
                    Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap);
                        return;
                    }
                } catch (Exception ignored) {}
                imageView.setImageURI(uri);
            } else {
                File file = new File(path);
                if (file.exists() && file.isFile()) {
                    Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap);
                        return;
                    }
                }
                imageView.setImageResource(R.drawable.ic_product);
            }
        } catch (Exception e) {
            imageView.setImageResource(R.drawable.ic_product);
        }
    }
}
