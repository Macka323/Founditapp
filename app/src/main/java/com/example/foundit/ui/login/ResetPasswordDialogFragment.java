package com.example.foundit.ui.login;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.foundit.R;
import com.example.foundit.data.UserSession;

/**
 * Reusable dialog for resetting a user's password from either the login screen
 * or the profile settings screen.
 */
public class ResetPasswordDialogFragment extends DialogFragment {

    public static final String REQUEST_KEY = "reset_password_request";
    public static final String RESULT_EMAIL = "result_email";

    private static final String ARG_REQUIRE_EMAIL = "arg_require_email";
    private static final String ARG_EMAIL = "arg_email";

    public static ResetPasswordDialogFragment newForLogin(@Nullable String prefilledEmail) {
        ResetPasswordDialogFragment fragment = new ResetPasswordDialogFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_REQUIRE_EMAIL, true);
        args.putString(ARG_EMAIL, prefilledEmail != null ? prefilledEmail : "");
        fragment.setArguments(args);
        return fragment;
    }

    public static ResetPasswordDialogFragment newForProfile(@NonNull String accountEmail) {
        ResetPasswordDialogFragment fragment = new ResetPasswordDialogFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_REQUIRE_EMAIL, false);
        args.putString(ARG_EMAIL, accountEmail);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_reset_password, null);

        Bundle args = getArguments();
        boolean requireEmail = args == null || args.getBoolean(ARG_REQUIRE_EMAIL, true);
        String argEmail = args != null ? args.getString(ARG_EMAIL, "") : "";

        TextView tvSubtitle = view.findViewById(R.id.tvResetPasswordSubtitle);
        View layoutEmail = view.findViewById(R.id.layoutResetEmail);
        EditText etEmail = view.findViewById(R.id.etResetEmail);
        EditText etNewPassword = view.findViewById(R.id.etResetNewPassword);
        EditText etConfirmPassword = view.findViewById(R.id.etResetConfirmPassword);

        if (requireEmail) {
            layoutEmail.setVisibility(View.VISIBLE);
            tvSubtitle.setText(R.string.reset_password_subtitle_login);
            if (savedInstanceState == null && !TextUtils.isEmpty(argEmail)) {
                etEmail.setText(argEmail);
            }
        } else {
            layoutEmail.setVisibility(View.GONE);
            tvSubtitle.setText(getString(R.string.reset_password_subtitle_profile, argEmail));
        }

        Runnable submitAction = () -> {
            etEmail.setError(null);
            etNewPassword.setError(null);
            etConfirmPassword.setError(null);

            String email = requireEmail ? etEmail.getText().toString().trim() : argEmail;
            if (requireEmail && (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches())) {
                etEmail.setError(getString(R.string.invalid_username));
                etEmail.requestFocus();
                return;
            }

            String newPassword = etNewPassword.getText().toString();
            if (newPassword.trim().length() < UserSession.MIN_PASSWORD_LENGTH) {
                etNewPassword.setError(getString(R.string.invalid_password));
                etNewPassword.requestFocus();
                return;
            }

            String confirmPassword = etConfirmPassword.getText().toString();
            if (!newPassword.equals(confirmPassword)) {
                etConfirmPassword.setError(getString(R.string.reset_password_error_mismatch));
                etConfirmPassword.requestFocus();
                return;
            }

            UserSession session = UserSession.getInstance(requireContext());
            UserSession.UpdateAccountStatus status = requireEmail
                    ? session.updateAccount(email, newPassword)
                    : session.updateAccount(newPassword);

            if (status == UserSession.UpdateAccountStatus.SUCCESS) {
                Bundle result = new Bundle();
                result.putString(RESULT_EMAIL, email);
                getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
                dismiss();
            } else if (status == UserSession.UpdateAccountStatus.INVALID_PASSWORD) {
                etNewPassword.setError(getString(R.string.invalid_password));
                etNewPassword.requestFocus();
            } else {
                if (requireEmail) {
                    etEmail.setError(getString(R.string.reset_password_error_user_not_found));
                    etEmail.requestFocus();
                } else {
                    Toast.makeText(
                            requireContext(),
                            R.string.reset_password_error_user_not_found,
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }
        };

        view.findViewById(R.id.btnCancelResetPassword).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.btnConfirmResetPassword).setOnClickListener(v -> submitAction.run());
        etConfirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitAction.run();
                return true;
            }
            return false;
        });

        return new AlertDialog.Builder(requireContext())
                .setView(view)
                .create();
    }
}
