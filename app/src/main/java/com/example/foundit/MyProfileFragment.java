package com.example.foundit;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.foundit.data.UserSession;
import com.example.foundit.data.model.User;
import com.example.foundit.ui.login.LoginActivity;
import com.example.foundit.ui.login.ResetPasswordDialogFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment displaying the user's profile details and actions to modify the profile or log out.
 */
public class MyProfileFragment extends Fragment {

    private ImageView ivProfileAvatar;
    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvProfileCityBadge;
    private TextView tvDetailName;
    private TextView tvDetailEmail;
    private TextView tvDetailPhone;
    private TextView tvDetailCity;
    private TextView tvDetailUserId;
    private TextView pillThemeSystem;
    private TextView pillThemeLight;
    private TextView pillThemeDark;

    private UserSession loginRepository;

    private final DialogPhotoPicker photoPicker = new DialogPhotoPicker(
            this,
            "avatar",
            ImageStorageHelper.MAX_AVATAR_IMAGE_EDGE,
            this::applyCustomAvatar
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_my_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        photoPicker.restoreInstanceState(savedInstanceState);
        loginRepository = UserSession.getInstance(requireContext());

        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar);
        tvProfileName = view.findViewById(R.id.tvProfileName);
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail);
        tvProfileCityBadge = view.findViewById(R.id.tvProfileCityBadge);
        tvDetailName = view.findViewById(R.id.tvDetailName);
        tvDetailEmail = view.findViewById(R.id.tvDetailEmail);
        tvDetailPhone = view.findViewById(R.id.tvDetailPhone);
        tvDetailCity = view.findViewById(R.id.tvDetailCity);
        tvDetailUserId = view.findViewById(R.id.tvDetailUserId);
        pillThemeSystem = view.findViewById(R.id.pillThemeSystem);
        pillThemeLight = view.findViewById(R.id.pillThemeLight);
        pillThemeDark = view.findViewById(R.id.pillThemeDark);

        setupThemeSelector();

        ivProfileAvatar.setClipToOutline(true);

        getChildFragmentManager().setFragmentResultListener(
                EditProfileDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    loginRepository.updateUserProfile(
                            result.getString(EditProfileDialogFragment.RESULT_NAME, ""),
                            result.getString(EditProfileDialogFragment.RESULT_EMAIL, ""),
                            result.getString(EditProfileDialogFragment.RESULT_PHONE, ""),
                            result.getString(EditProfileDialogFragment.RESULT_CITY, ""),
                            result.getInt(EditProfileDialogFragment.RESULT_AVATAR_INDEX, 0),
                            result.getString(EditProfileDialogFragment.RESULT_AVATAR_URI, "")
                    );
                    User updatedUser = loginRepository.getLoggedInUser();
                    if (updatedUser == null) {
                        navigateToLogin();
                        return;
                    }
                    bindUserProfile(updatedUser);
                    Toast.makeText(requireContext(), R.string.profile_updated, Toast.LENGTH_SHORT).show();
                }
        );

        getChildFragmentManager().setFragmentResultListener(
                ResetPasswordDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> Toast.makeText(
                        requireContext(),
                        R.string.reset_password_success_profile,
                        Toast.LENGTH_SHORT
                ).show()
        );

        User currentUser = loginRepository.getLoggedInUser();
        if (currentUser == null) {
            navigateToLogin();
            return;
        }
        bindUserProfile(currentUser);

        view.findViewById(R.id.avatarContainer).setOnClickListener(v -> showAvatarOptionsDialog());
        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> {
            User user = loginRepository.getLoggedInUser();
            if (user == null) {
                navigateToLogin();
                return;
            }
            EditProfileDialogFragment.newInstance(user)
                    .show(getChildFragmentManager(), "EditProfileDialog");
        });
        view.findViewById(R.id.btnResetPassword).setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag("ResetPasswordDialog") == null) {
                User user = loginRepository.getLoggedInUser();
                if (user == null) {
                    navigateToLogin();
                    return;
                }
                ResetPasswordDialogFragment.newForProfile(user.getEmail())
                        .show(getChildFragmentManager(), "ResetPasswordDialog");
            }
        });
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> logoutUser());
    }

    private void setupThemeSelector() {
        updateThemePillsUI(ThemeManager.getSavedMode(requireContext()));
        pillThemeSystem.setOnClickListener(v -> selectThemeMode(ThemeManager.MODE_SYSTEM));
        pillThemeLight.setOnClickListener(v -> selectThemeMode(ThemeManager.MODE_LIGHT));
        pillThemeDark.setOnClickListener(v -> selectThemeMode(ThemeManager.MODE_DARK));
    }

    private void selectThemeMode(int mode) {
        if (ThemeManager.getSavedMode(requireContext()) == mode) {
            return;
        }
        updateThemePillsUI(mode);
        ThemeManager.setThemeMode(requireContext(), mode);
    }

    private void updateThemePillsUI(int activeMode) {
        int selectedColor = ContextCompat.getColor(requireContext(), R.color.brand_accent);
        int unselectedColor = ContextCompat.getColor(requireContext(), R.color.text_secondary);

        pillThemeSystem.setBackgroundResource(activeMode == ThemeManager.MODE_SYSTEM
                ? R.drawable.bg_filter_pill_selected
                : R.drawable.bg_filter_pill_unselected);
        pillThemeSystem.setTextColor(activeMode == ThemeManager.MODE_SYSTEM ? selectedColor : unselectedColor);

        pillThemeLight.setBackgroundResource(activeMode == ThemeManager.MODE_LIGHT
                ? R.drawable.bg_filter_pill_selected
                : R.drawable.bg_filter_pill_unselected);
        pillThemeLight.setTextColor(activeMode == ThemeManager.MODE_LIGHT ? selectedColor : unselectedColor);

        pillThemeDark.setBackgroundResource(activeMode == ThemeManager.MODE_DARK
                ? R.drawable.bg_filter_pill_selected
                : R.drawable.bg_filter_pill_unselected);
        pillThemeDark.setTextColor(activeMode == ThemeManager.MODE_DARK ? selectedColor : unselectedColor);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        photoPicker.saveInstanceState(outState);
    }

    private void showAvatarOptionsDialog() {
        User user = loginRepository.getLoggedInUser();
        if (user == null) {
            navigateToLogin();
            return;
        }
        List<String> options = new ArrayList<>();
        options.add(getString(R.string.profile_photo_take));
        options.add(getString(R.string.profile_photo_gallery));
        if (user.hasCustomAvatar()) {
            options.add(getString(R.string.profile_photo_remove));
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_change_photo_title)
                .setItems(options.toArray(new String[0]), (dialog, which) -> {
                    if (which == 0) {
                        photoPicker.launchCamera();
                    } else if (which == 1) {
                        photoPicker.launchGallery();
                    } else if (which == 2) {
                        applyCustomAvatar("");
                    }
                })
                .show();
    }

    private void applyCustomAvatar(@NonNull String avatarUri) {
        User user = loginRepository.getLoggedInUser();
        if (user == null) {
            navigateToLogin();
            return;
        }
        loginRepository.updateUserProfile(
                user.getDisplayName(),
                user.getEmail(),
                user.getPhone(),
                user.getCity(),
                user.getAvatarIndex(),
                avatarUri
        );
        User updatedUser = loginRepository.getLoggedInUser();
        if (updatedUser == null) {
            navigateToLogin();
            return;
        }
        bindUserProfile(updatedUser);
        Toast.makeText(requireContext(), R.string.profile_updated, Toast.LENGTH_SHORT).show();
    }

    private void bindUserProfile(@NonNull User user) {
        ImageStorageHelper.loadAvatarIntoView(
                ivProfileAvatar,
                user.getAvatarUri(),
                user.getAvatarIndex(),
                18
        );

        String displayName = user.getDisplayName();
        String email = user.getEmail();
        String city = user.getCity();
        String phone = TextUtils.isEmpty(user.getPhone())
                ? getString(R.string.profile_no_phone)
                : user.getPhone();

        tvProfileName.setText(displayName);
        tvProfileEmail.setText(email);
        tvProfileCityBadge.setText(city);

        tvDetailName.setText(displayName);
        tvDetailEmail.setText(email);
        tvDetailPhone.setText(phone);
        tvDetailCity.setText(city);
        tvDetailUserId.setText(formatShortUserId(user.getUserId()));
    }

    private String formatShortUserId(String userId) {
        if (TextUtils.isEmpty(userId)) {
            return "USR-000000";
        }
        String clean = userId.replace("-", "").toUpperCase();
        String shortCode = clean.length() > 8 ? clean.substring(0, 8) : clean;
        return "USR-" + shortCode;
    }

    private void logoutUser() {
        loginRepository.logout();
        Toast.makeText(requireContext(), R.string.profile_logged_out, Toast.LENGTH_SHORT).show();
        navigateToLogin();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }
}
