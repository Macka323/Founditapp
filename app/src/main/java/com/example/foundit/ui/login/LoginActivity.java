package com.example.foundit.ui.login;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.foundit.MainActivity;
import com.example.foundit.R;
import com.example.foundit.data.UserSession;
import com.example.foundit.data.model.User;
import com.example.foundit.databinding.ActivityLoginBinding;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG_CREATE_ACCOUNT = "CreateAccountDialog";
    private static final String TAG_RESET_PASSWORD = "ResetPasswordDialog";

    private UserSession loginRepository;
    private ActivityLoginBinding binding;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        loginRepository = UserSession.getInstance(this);
        User existingUser = loginRepository.getLoggedInUser();
        if (existingUser != null) {
            completeLogin(existingUser.getDisplayName(), false);
            return;
        }

        WindowCompat.enableEdgeToEdge(getWindow());

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        getSupportFragmentManager().setFragmentResultListener(
                CreateAccountDialogFragment.REQUEST_KEY,
                this,
                (requestKey, result) -> {
                    binding.loading.setVisibility(View.VISIBLE);
                    User created = loginRepository.register(
                            result.getString(CreateAccountDialogFragment.RESULT_EMAIL, ""),
                            result.getString(CreateAccountDialogFragment.RESULT_PASSWORD, ""),
                            result.getString(CreateAccountDialogFragment.RESULT_NAME, ""),
                            result.getString(CreateAccountDialogFragment.RESULT_PHONE, ""),
                            result.getString(CreateAccountDialogFragment.RESULT_CITY, ""),
                            result.getInt(CreateAccountDialogFragment.RESULT_AVATAR_INDEX, 0),
                            result.getString(CreateAccountDialogFragment.RESULT_AVATAR_URI, "")
                    );
                    binding.loading.setVisibility(View.GONE);
                    if (created != null) {
                        completeLogin(created.getDisplayName(), true);
                    } else {
                        showError(R.string.login_error_create_failed);
                    }
                }
        );

        getSupportFragmentManager().setFragmentResultListener(
                ResetPasswordDialogFragment.REQUEST_KEY,
                this,
                (requestKey, result) -> {
                    String resetEmail = result.getString(ResetPasswordDialogFragment.RESULT_EMAIL, "");
                    if (!resetEmail.isEmpty()) {
                        binding.username.setText(resetEmail);
                    }
                    binding.password.setText("");
                    binding.tvLoginError.setVisibility(View.GONE);
                    binding.password.requestFocus();
                    Toast.makeText(
                            getApplicationContext(),
                            R.string.reset_password_success_login,
                            Toast.LENGTH_LONG
                    ).show();
                }
        );

        TextWatcher formWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                validateForm();
            }
        };
        binding.username.addTextChangedListener(formWatcher);
        binding.password.addTextChangedListener(formWatcher);

        binding.password.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE && binding.login.isEnabled()) {
                attemptLogin();
            }
            return false;
        });

        binding.login.setOnClickListener(v -> attemptLogin());
        binding.tvForgotPassword.setOnClickListener(v -> {
            if (getSupportFragmentManager().findFragmentByTag(TAG_RESET_PASSWORD) == null) {
                ResetPasswordDialogFragment.newForLogin(binding.username.getText().toString().trim())
                        .show(getSupportFragmentManager(), TAG_RESET_PASSWORD);
            }
        });
    }

    private void validateForm() {
        binding.tvLoginError.setVisibility(View.GONE);
        String email = binding.username.getText().toString();
        String password = binding.password.getText().toString();

        boolean emailValid = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
        boolean passwordValid = password.trim().length() >= 6;
        boolean valid = emailValid && passwordValid;

        binding.login.setEnabled(valid);
        binding.login.setAlpha(valid ? 1.0f : 0.5f);
        binding.username.setError(!email.isEmpty() && !emailValid ? getString(R.string.invalid_username) : null);
        binding.password.setError(!password.isEmpty() && !passwordValid ? getString(R.string.invalid_password) : null);
    }

    private void attemptLogin() {
        binding.tvLoginError.setVisibility(View.GONE);
        binding.loading.setVisibility(View.VISIBLE);

        String trimmedEmail = binding.username.getText().toString().trim();
        String password = binding.password.getText().toString();
        UserSession.AuthResult result = loginRepository.login(trimmedEmail, password);
        binding.loading.setVisibility(View.GONE);

        if (result.getStatus() == UserSession.AuthStatus.SUCCESS && result.getUser() != null) {
            completeLogin(result.getUser().getDisplayName(), false);
        } else if (result.getStatus() == UserSession.AuthStatus.USER_NOT_FOUND) {
            if (getSupportFragmentManager().findFragmentByTag(TAG_CREATE_ACCOUNT) == null) {
                CreateAccountDialogFragment.newInstance(trimmedEmail, password)
                        .show(getSupportFragmentManager(), TAG_CREATE_ACCOUNT);
            }
        } else {
            showError(R.string.login_error_wrong_password);
        }
    }

    private void showError(int messageRes) {
        binding.tvLoginError.setText(messageRes);
        binding.tvLoginError.setVisibility(View.VISIBLE);
        Toast.makeText(getApplicationContext(), messageRes, Toast.LENGTH_SHORT).show();
    }

    private void completeLogin(String displayName, boolean isNewAccount) {
        String welcome = isNewAccount
                ? getString(R.string.welcome_new_account, displayName)
                : getString(R.string.welcome_returning, displayName);
        startActivity(new Intent(getApplicationContext(), MainActivity.class));
        Toast.makeText(getApplicationContext(), welcome, Toast.LENGTH_LONG).show();
        setResult(Activity.RESULT_OK);
        finish();
    }
}
