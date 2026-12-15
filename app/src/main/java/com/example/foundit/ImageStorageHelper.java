package com.example.foundit;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.text.TextUtils;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

/**
 * Helper for saving camera/gallery images into app-private storage with EXIF orientation
 * handling, downscaling, and in-memory LRU caching for smooth list rendering.
 */
public final class ImageStorageHelper {

    public static final int[] AVATAR_DRAWABLES = new int[]{
            R.drawable.twotone_person_24
    };

    public static final int MAX_ITEM_IMAGE_EDGE = 1280;
    public static final int MAX_AVATAR_IMAGE_EDGE = 512;
    private static final int JPEG_QUALITY = 85;
    private static final int CACHE_SIZE_KB = 8 * 1024;

    private static final LruCache<String, Bitmap> BITMAP_CACHE = new LruCache<String, Bitmap>(CACHE_SIZE_KB) {
        @Override
        protected int sizeOf(@NonNull String key, @NonNull Bitmap value) {
            return Math.max(1, value.getByteCount() / 1024);
        }
    };

    private ImageStorageHelper() {
    }

    @NonNull
    public static File createTempCameraFile(@NonNull Context context) {
        File cameraDir = new File(context.getCacheDir(), "camera");
        if (!cameraDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            cameraDir.mkdirs();
        }
        return new File(cameraDir, "capture_" + UUID.randomUUID() + ".jpg");
    }

    @NonNull
    public static Uri getUriForFile(@NonNull Context context, @NonNull File file) {
        return FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                file
        );
    }

    @Nullable
    public static String saveImageFromUri(
            @NonNull Context context,
            @NonNull Uri sourceUri,
            @NonNull String prefix,
            int maxEdgePx
    ) {
        ContentResolver resolver = context.getContentResolver();
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = resolver.openInputStream(sourceUri)) {
                if (in == null) {
                    return null;
                }
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }

            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx);

            Bitmap decoded;
            try (InputStream in = resolver.openInputStream(sourceUri)) {
                if (in == null) {
                    return null;
                }
                decoded = BitmapFactory.decodeStream(in, null, decodeOpts);
            }
            if (decoded == null) {
                return null;
            }

            int orientation = ExifInterface.ORIENTATION_NORMAL;
            try (InputStream exifIn = resolver.openInputStream(sourceUri)) {
                if (exifIn != null) {
                    ExifInterface exif = new ExifInterface(exifIn);
                    orientation = exif.getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                    );
                }
            } catch (IOException ignored) {
                // EXIF is optional; proceed with normal orientation.
            }

            return processAndSaveBitmap(context, decoded, orientation, prefix, maxEdgePx);
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    public static String saveImageFromFile(
            @NonNull Context context,
            @NonNull File sourceFile,
            @NonNull String prefix,
            int maxEdgePx
    ) {
        if (!sourceFile.isFile()) {
            return null;
        }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(sourceFile.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }

            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx);

            Bitmap decoded = BitmapFactory.decodeFile(sourceFile.getAbsolutePath(), decodeOpts);
            if (decoded == null) {
                return null;
            }

            int orientation = ExifInterface.ORIENTATION_NORMAL;
            try {
                ExifInterface exif = new ExifInterface(sourceFile.getAbsolutePath());
                orientation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                );
            } catch (IOException ignored) {
                // EXIF is optional; proceed with normal orientation.
            }

            return processAndSaveBitmap(context, decoded, orientation, prefix, maxEdgePx);
        } catch (Exception e) {
            return null;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            sourceFile.delete();
        }
    }

    public static boolean loadImageIntoView(
            @NonNull ImageView imageView,
            @Nullable String imagePath,
            @DrawableRes int fallbackResId
    ) {
        Bitmap bitmap = loadCachedBitmap(imagePath);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setPadding(0, 0, 0, 0);
            imageView.clearColorFilter();
            return true;
        }
        imageView.setImageResource(fallbackResId);
        if (fallbackResId == R.drawable.ic_no_picture) {
            imageView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            int pad = (int) (12 * imageView.getResources().getDisplayMetrics().density);
            imageView.setPadding(pad, pad, pad, pad);
            imageView.setColorFilter(ContextCompat.getColor(imageView.getContext(), R.color.icon_muted));
        } else {
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setPadding(0, 0, 0, 0);
            imageView.clearColorFilter();
        }
        return false;
    }

    public static void loadAvatarIntoView(
            @NonNull ImageView imageView,
            @Nullable String avatarPath,
            int avatarIndex,
            int iconPaddingDp
    ) {
        Bitmap bitmap = loadCachedBitmap(avatarPath);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setPadding(0, 0, 0, 0);
            imageView.clearColorFilter();
            return;
        }

        int clamped = avatarIndex;
        if (clamped < 0 || clamped >= AVATAR_DRAWABLES.length) {
            clamped = 0;
        }
        imageView.setImageResource(AVATAR_DRAWABLES[clamped]);
        if (clamped == AVATAR_DRAWABLES.length - 1) {
            imageView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            int pad = (int) (iconPaddingDp * imageView.getResources().getDisplayMetrics().density);
            imageView.setPadding(pad, pad, pad, pad);
            imageView.setColorFilter(ContextCompat.getColor(imageView.getContext(), R.color.teal_200));
        } else {
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setPadding(0, 0, 0, 0);
            imageView.clearColorFilter();
        }
    }

    @Nullable
    private static Bitmap loadCachedBitmap(@Nullable String imagePath) {
        if (TextUtils.isEmpty(imagePath)) {
            return null;
        }
        Bitmap cached = BITMAP_CACHE.get(imagePath);
        if (cached != null && !cached.isRecycled()) {
            return cached;
        }
        File file = new File(imagePath);
        if (!file.isFile()) {
            return null;
        }
        Bitmap decoded = BitmapFactory.decodeFile(imagePath);
        if (decoded != null) {
            BITMAP_CACHE.put(imagePath, decoded);
        }
        return decoded;
    }

    @Nullable
    private static String processAndSaveBitmap(
            @NonNull Context context,
            @NonNull Bitmap source,
            int orientation,
            @NonNull String prefix,
            int maxEdgePx
    ) {
        Bitmap oriented = applyExifOrientation(source, orientation);
        if (oriented != source) {
            source.recycle();
        }

        Bitmap scaled = downscaleIfNeeded(oriented, maxEdgePx);
        if (scaled != oriented) {
            oriented.recycle();
        }

        File imagesDir = new File(context.getFilesDir(), "images");
        if (!imagesDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            imagesDir.mkdirs();
        }
        File outFile = new File(imagesDir, prefix + "_" + UUID.randomUUID() + ".jpg");
        try (FileOutputStream out = new FileOutputStream(outFile)) {
            if (!scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                return null;
            }
            out.flush();
            String path = outFile.getAbsolutePath();
            BITMAP_CACHE.put(path, scaled);
            return path;
        } catch (IOException e) {
            return null;
        }
    }

    private static int computeInSampleSize(int width, int height, int maxEdgePx) {
        int inSampleSize = 1;
        int maxDim = Math.max(width, height);
        while ((maxDim / inSampleSize) > maxEdgePx * 2) {
            inSampleSize *= 2;
        }
        return inSampleSize;
    }

    @NonNull
    private static Bitmap applyExifOrientation(@NonNull Bitmap bitmap, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270f);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.preScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.preScale(1f, -1f);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                matrix.postRotate(90f);
                matrix.preScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                matrix.postRotate(270f);
                matrix.preScale(-1f, 1f);
                break;
            default:
                return bitmap;
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    @NonNull
    private static Bitmap downscaleIfNeeded(@NonNull Bitmap bitmap, int maxEdgePx) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int maxDim = Math.max(width, height);
        if (maxDim <= maxEdgePx) {
            return bitmap;
        }
        float scale = (float) maxEdgePx / (float) maxDim;
        int targetW = Math.max(1, Math.round(width * scale));
        int targetH = Math.max(1, Math.round(height * scale));
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true);
    }
}
