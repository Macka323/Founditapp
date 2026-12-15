package com.example.foundit;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.foundit.data.model.User;

public class EditProfileDialogFragment extends DialogFragment {

    public static final String REQUEST_KEY = "edit_profile_request";
    public static final String RESULT_NAME = "result_name";
    public static final String RESULT_EMAIL = "result_email";
    public static final String RESULT_PHONE = "result_phone";
    public static final String RESULT_CITY = "result_city";
    public static final String RESULT_AVATAR_INDEX = "result_avatar_index";
    public static final String RESULT_AVATAR_URI = "result_avatar_uri";

    private static final String ARG_NAME = "arg_name";
    private static final String ARG_EMAIL = "arg_email";
    private static final String ARG_PHONE = "arg_phone";
    private static final String ARG_CITY = "arg_city";
    private static final String ARG_AVATAR_INDEX = "arg_avatar_index";
    private static final String ARG_AVATAR_URI = "arg_avatar_uri";
    private static final String STATE_AVATAR_INDEX = "state_avatar_index";
    private static final String STATE_AVATAR_URI = "state_avatar_uri";

    private int selectedAvatarIndex = 0;
    private String selectedAvatarUri = "";
    private ImageView ivAvatarPreview;
    private Button btnUseNoPicture;

    private final DialogPhotoPicker photoPicker = new DialogPhotoPicker(
            this,
            "avatar",
            ImageStorageHelper.MAX_AVATAR_IMAGE_EDGE,
            savedPath -> {
                selectedAvatarUri = savedPath;
                updateAvatarSelectionUI();
            }
    );

    public static EditProfileDialogFragment newInstance(@NonNull User user) {
        EditProfileDialogFragment fragment = new EditProfileDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_NAME, user.getDisplayName());
        args.putString(ARG_EMAIL, user.getEmail());
        args.putString(ARG_PHONE, user.getPhone());
        args.putString(ARG_CITY, user.getCity());
        args.putInt(ARG_AVATAR_INDEX, user.getAvatarIndex());
        args.putString(ARG_AVATAR_URI, user.getAvatarUri());
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_edit_profile, null);

        photoPicker.restoreInstanceState(savedInstanceState);
        Bundle args = getArguments();
        if (savedInstanceState != null) {
            selectedAvatarIndex = savedInstanceState.getInt(STATE_AVATAR_INDEX, 0);
            selectedAvatarUri = savedInstanceState.getString(STATE_AVATAR_URI, "");
        } else if (args != null) {
            selectedAvatarIndex = args.getInt(ARG_AVATAR_INDEX, 0);
            selectedAvatarUri = args.getString(ARG_AVATAR_URI, "");
        }

        EditText etName = view.findViewById(R.id.etEditName);
        EditText etEmail = view.findViewById(R.id.etEditEmail);
        EditText etPhone = view.findViewById(R.id.etEditPhone);
        EditText etCity = view.findViewById(R.id.etEditCity);

        setupAvatarPicker(view);

        if (args != null && savedInstanceState == null) {
            etName.setText(args.getString(ARG_NAME, ""));
            etEmail.setText(args.getString(ARG_EMAIL, ""));
            etPhone.setText(args.getString(ARG_PHONE, ""));
            etCity.setText(args.getString(ARG_CITY, ""));
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(view)
                .create();

        view.findViewById(R.id.btnCancelEdit).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.btnSaveProfile).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String city = etCity.getText().toString().trim();

            if (TextUtils.isEmpty(name)) {
                etName.setError(getString(R.string.profile_error_name_required));
                etName.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.setError(getString(R.string.profile_error_email_invalid));
                etEmail.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(city)) {
                etCity.setError(getString(R.string.profile_error_city_required));
                etCity.requestFocus();
                return;
            }

            Bundle result = new Bundle();
            result.putString(RESULT_NAME, name);
            result.putString(RESULT_EMAIL, email);
            result.putString(RESULT_PHONE, phone);
            result.putString(RESULT_CITY, city);
            result.putInt(RESULT_AVATAR_INDEX, selectedAvatarIndex);
            result.putString(RESULT_AVATAR_URI, selectedAvatarUri);

            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
            dismiss();
        });

        return dialog;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        photoPicker.saveInstanceState(outState);
        outState.putInt(STATE_AVATAR_INDEX, selectedAvatarIndex);
        outState.putString(STATE_AVATAR_URI, selectedAvatarUri);
    }

    private void setupAvatarPicker(View view) {
        ivAvatarPreview = view.findViewById(R.id.ivAvatarPreview);
        ivAvatarPreview.setClipToOutline(true);

        view.findViewById(R.id.btnAvatarPickGallery).setOnClickListener(v -> photoPicker.launchGallery());
        view.findViewById(R.id.btnAvatarTakePhoto).setOnClickListener(v -> photoPicker.launchCamera());

        btnUseNoPicture = view.findViewById(R.id.btnAvatarUseNoPicture);
        btnUseNoPicture.setOnClickListener(v -> {
            selectedAvatarIndex = 0;
            selectedAvatarUri = "";
            updateAvatarSelectionUI();
        });

        updateAvatarSelectionUI();
    }

    private void updateAvatarSelectionUI() {
        boolean hasCustom = !TextUtils.isEmpty(selectedAvatarUri);
        if (btnUseNoPicture != null) {
            btnUseNoPicture.setBackgroundResource(
                    !hasCustom ? R.drawable.bg_filter_pill_selected : R.drawable.bg_button_secondary
            );
        }
        if (ivAvatarPreview != null) {
            ImageStorageHelper.loadAvatarIntoView(
                    ivAvatarPreview,
                    selectedAvatarUri,
                    selectedAvatarIndex,
                    14
            );
        }
    }
}
