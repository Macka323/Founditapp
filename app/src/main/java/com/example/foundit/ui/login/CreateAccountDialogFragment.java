package com.example.foundit.ui.login;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.foundit.DialogPhotoPicker;
import com.example.foundit.ImageStorageHelper;
import com.example.foundit.R;

/**
 * Dialog shown when a user signs in with an unrecognized email,
 * prompting them for their profile details before creating the account.
 */
public class CreateAccountDialogFragment extends DialogFragment {

    public static final String REQUEST_KEY = "create_account_request";
    public static final String RESULT_EMAIL = "result_email";
    public static final String RESULT_PASSWORD = "result_password";
    public static final String RESULT_NAME = "result_name";
    public static final String RESULT_PHONE = "result_phone";
    public static final String RESULT_CITY = "result_city";
    public static final String RESULT_AVATAR_INDEX = "result_avatar_index";
    public static final String RESULT_AVATAR_URI = "result_avatar_uri";

    private static final String ARG_EMAIL = "arg_email";
    private static final String ARG_PASSWORD = "arg_password";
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

    public static CreateAccountDialogFragment newInstance(@NonNull String email, @NonNull String password) {
        CreateAccountDialogFragment fragment = new CreateAccountDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_EMAIL, email);
        args.putString(ARG_PASSWORD, password);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_create_account, null);

        photoPicker.restoreInstanceState(savedInstanceState);
        if (savedInstanceState != null) {
            selectedAvatarIndex = savedInstanceState.getInt(STATE_AVATAR_INDEX, 0);
            selectedAvatarUri = savedInstanceState.getString(STATE_AVATAR_URI, "");
        }

        Bundle args = getArguments();
        String email = args != null ? args.getString(ARG_EMAIL, "") : "";
        String password = args != null ? args.getString(ARG_PASSWORD, "") : "";

        TextView tvNotice = view.findViewById(R.id.tvRegisterEmailNotice);
        tvNotice.setText(getString(R.string.register_subtitle, email));

        EditText etName = view.findViewById(R.id.etRegisterName);
        EditText etPhone = view.findViewById(R.id.etRegisterPhone);
        EditText etCity = view.findViewById(R.id.etRegisterCity);

        setupAvatarPicker(view);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(view)
                .create();

        view.findViewById(R.id.btnCancelRegister).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.btnConfirmRegister).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String city = etCity.getText().toString().trim();

            if (TextUtils.isEmpty(name)) {
                etName.setError(getString(R.string.profile_error_name_required));
                etName.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(phone)) {
                etPhone.setError(getString(R.string.register_error_phone_required));
                etPhone.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(city)) {
                etCity.setError(getString(R.string.profile_error_city_required));
                etCity.requestFocus();
                return;
            }

            Bundle result = new Bundle();
            result.putString(RESULT_EMAIL, email);
            result.putString(RESULT_PASSWORD, password);
            result.putString(RESULT_NAME, name);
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
