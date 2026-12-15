package com.example.foundit;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.io.File;

/**
 * Shared gallery and camera photo-picking helper for dialog fragments.
 */
public class DialogPhotoPicker {

    public interface OnPhotoSavedListener {
        void onPhotoSaved(@NonNull String savedPath);
    }

    private static final String STATE_PENDING_CAMERA_PATH = "state_pending_camera_path";

    private final Fragment fragment;
    private final String filePrefix;
    private final int maxEdgePx;
    private final OnPhotoSavedListener listener;
    private String pendingCameraFilePath = "";

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher;
    private final ActivityResultLauncher<Uri> takePictureLauncher;
    private final ActivityResultLauncher<String> cameraPermissionLauncher;

    public DialogPhotoPicker(
            @NonNull Fragment fragment,
            @NonNull String filePrefix,
            int maxEdgePx,
            @NonNull OnPhotoSavedListener listener
    ) {
        this.fragment = fragment;
        this.filePrefix = filePrefix;
        this.maxEdgePx = maxEdgePx;
        this.listener = listener;

        this.pickMediaLauncher = fragment.registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri == null || !fragment.isAdded()) {
                        return;
                    }
                    String savedPath = ImageStorageHelper.saveImageFromUri(
                            fragment.requireContext(), uri, filePrefix, maxEdgePx
                    );
                    deliverResult(savedPath);
                }
        );

        this.takePictureLauncher = fragment.registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (!fragment.isAdded()) {
                        return;
                    }
                    if (Boolean.TRUE.equals(success) && !TextUtils.isEmpty(pendingCameraFilePath)) {
                        String savedPath = ImageStorageHelper.saveImageFromFile(
                                fragment.requireContext(), new File(pendingCameraFilePath), filePrefix, maxEdgePx
                        );
                        deliverResult(savedPath);
                    }
                    pendingCameraFilePath = "";
                }
        );

        this.cameraPermissionLauncher = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (!fragment.isAdded()) {
                        return;
                    }
                    if (Boolean.TRUE.equals(granted)) {
                        launchCamera();
                    } else {
                        Toast.makeText(
                                fragment.requireContext(),
                                R.string.photo_camera_permission_denied,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    private void deliverResult(@Nullable String savedPath) {
        if (savedPath != null) {
            listener.onPhotoSaved(savedPath);
        } else {
            Toast.makeText(fragment.requireContext(), R.string.photo_load_failed, Toast.LENGTH_SHORT).show();
        }
    }

    public void launchGallery() {
        try {
            pickMediaLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                            .build()
            );
        } catch (ActivityNotFoundException e) {
            Toast.makeText(fragment.requireContext(), R.string.photo_no_gallery_app, Toast.LENGTH_SHORT).show();
        }
    }

    public void launchCamera() {
        if (ContextCompat.checkSelfPermission(fragment.requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            return;
        }
        try {
            File tempFile = ImageStorageHelper.createTempCameraFile(fragment.requireContext());
            pendingCameraFilePath = tempFile.getAbsolutePath();
            Uri outputUri = ImageStorageHelper.getUriForFile(fragment.requireContext(), tempFile);
            takePictureLauncher.launch(outputUri);
        } catch (ActivityNotFoundException e) {
            pendingCameraFilePath = "";
            Toast.makeText(fragment.requireContext(), R.string.photo_no_camera_app, Toast.LENGTH_SHORT).show();
        }
    }

    public void saveInstanceState(@NonNull Bundle outState) {
        outState.putString(STATE_PENDING_CAMERA_PATH, pendingCameraFilePath);
    }

    public void restoreInstanceState(@Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            pendingCameraFilePath = savedInstanceState.getString(STATE_PENDING_CAMERA_PATH, "");
        }
    }
}
