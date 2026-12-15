package com.example.foundit.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foundit.data.model.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Manages authentication state, user accounts, and user CRUD persistence via {@link Database}.
 */
public class UserSession {

    public static final int MIN_PASSWORD_LENGTH = 6;

    public enum AuthStatus {
        SUCCESS,
        USER_NOT_FOUND,
        INVALID_PASSWORD
    }

    public enum UpdateAccountStatus {
        SUCCESS,
        USER_NOT_FOUND,
        INVALID_PASSWORD
    }

    public static class AuthResult {
        private final AuthStatus status;
        @Nullable
        private final User user;

        public AuthResult(AuthStatus status, @Nullable User user) {
            this.status = status;
            this.user = user;
        }

        public AuthStatus getStatus() {
            return status;
        }

        @Nullable
        public User getUser() {
            return user;
        }
    }

    private static volatile UserSession instance;

    private final Database db;
    private User user;

    UserSession(@NonNull Database db) {
        this.db = db;
        this.user = getLastLoggedInUser();
    }

    public static UserSession getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (UserSession.class) {
                if (instance == null) {
                    instance = new UserSession(Database.getInstance(context.getApplicationContext()));
                }
            }
        }
        return instance;
    }

    public boolean isLoggedIn() {
        return user != null;
    }

    @Nullable
    public User getLoggedInUser() {
        return user;
    }

    public void logout() {
        user = null;
        db.setLastLoggedInUserId(null);
    }

    public boolean accountExists(@Nullable String email) {
        String normalized = normalizeEmail(email);
        if (normalized.isEmpty()) {
            return false;
        }
        return db.existsByNormalizedEmail(normalized);
    }

    @NonNull
    public List<User> getAllAccounts() {
        return db.getAllUsers();
    }

    @Nullable
    public User getUserById(@Nullable String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }
        Database.UserRecord record = db.findUserById(userId.trim());
        return record != null ? record.user : null;
    }

    public void updateUserProfile(
            String displayName,
            String email,
            String phone,
            String city,
            int avatarIndex,
            String avatarUri
    ) {
        String previousEmail = user != null ? user.getEmail() : null;
        if (user == null) {
            user = new User(UUID.randomUUID().toString(), displayName);
        }
        user.setDisplayName(displayName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setCity(city);
        user.setAvatarIndex(avatarIndex);
        user.setAvatarUri(avatarUri);
        updateAccount(user, previousEmail, null);
        db.setLastLoggedInUserId(user.getUserId());
    }

    @NonNull
    public AuthResult login(@Nullable String email, @Nullable String password) {
        String normalized = normalizeEmail(email);
        if (normalized.isEmpty()) {
            return new AuthResult(AuthStatus.USER_NOT_FOUND, null);
        }

        Database.UserRecord record = db.findUserByNormalizedEmail(normalized);
        if (record == null) {
            return new AuthResult(AuthStatus.USER_NOT_FOUND, null);
        }

        String actualHash = hashPassword(
                record.user.getUserId(),
                password != null ? password : ""
        );
        if (!record.passwordHash.equals(actualHash)) {
            return new AuthResult(AuthStatus.INVALID_PASSWORD, null);
        }

        user = record.user;
        db.setLastLoggedInUserId(user.getUserId());
        return new AuthResult(AuthStatus.SUCCESS, record.user);
    }

    @Nullable
    public User register(
            @NonNull String email,
            @NonNull String password,
            @NonNull String fullName,
            @NonNull String phone,
            @NonNull String city,
            int avatarIndex,
            @Nullable String avatarUri
    ) {
        try {
            String trimmedEmail = email.trim();
            String normalized = normalizeEmail(trimmedEmail);
            if (normalized.isEmpty() || db.existsByNormalizedEmail(normalized)) {
                return null;
            }
            String userId = UUID.randomUUID().toString();
            String passwordHash = hashPassword(userId, password);

            User created = new User(
                    userId,
                    fullName.trim(),
                    trimmedEmail,
                    phone.trim(),
                    city.trim(),
                    0,
                    0,
                    avatarIndex,
                    avatarUri != null ? avatarUri.trim() : ""
            );
            boolean inserted = db.insertUser(new Database.UserRecord(created, normalized, passwordHash));
            if (!inserted) {
                return null;
            }
            user = created;
            db.setLastLoggedInUserId(created.getUserId());
            return created;
        } catch (Exception e) {
            return null;
        }
    }

    @NonNull
    public UpdateAccountStatus updateAccount(
            @Nullable String email,
            @Nullable String newPassword
    ) {
        String normalized = normalizeEmail(email);
        if (normalized.isEmpty()) {
            return UpdateAccountStatus.USER_NOT_FOUND;
        }
        if (newPassword == null || newPassword.trim().length() < MIN_PASSWORD_LENGTH) {
            return UpdateAccountStatus.INVALID_PASSWORD;
        }
        Database.UserRecord existing = db.findUserByNormalizedEmail(normalized);
        if (existing == null) {
            return UpdateAccountStatus.USER_NOT_FOUND;
        }
        return updateAccount(existing.user, existing.normalizedEmail, newPassword);
    }

    @NonNull
    public UpdateAccountStatus updateAccount(@Nullable String newPassword) {
        if (user == null) {
            return UpdateAccountStatus.USER_NOT_FOUND;
        }
        if (newPassword == null) {
            return UpdateAccountStatus.INVALID_PASSWORD;
        }
        return updateAccount(user, user.getEmail(), newPassword);
    }

    @NonNull
    public UpdateAccountStatus updateAccount(
            @NonNull User targetUser,
            @Nullable String previousEmail,
            @Nullable String newPassword
    ) {
        String newNormalized = normalizeEmail(targetUser.getEmail());
        if (newNormalized.isEmpty()) {
            return UpdateAccountStatus.USER_NOT_FOUND;
        }
        if (newPassword != null && newPassword.trim().length() < MIN_PASSWORD_LENGTH) {
            return UpdateAccountStatus.INVALID_PASSWORD;
        }

        String oldNormalized = normalizeEmail(previousEmail);
        String lookupEmail = !oldNormalized.isEmpty() && db.existsByNormalizedEmail(oldNormalized)
                ? oldNormalized
                : (db.existsByNormalizedEmail(newNormalized) ? newNormalized : "");

        if (!lookupEmail.isEmpty()) {
            Database.UserRecord existing = db.findUserByNormalizedEmail(lookupEmail);
            if (existing == null) {
                return UpdateAccountStatus.USER_NOT_FOUND;
            }
            String passwordHash = newPassword != null
                    ? hashPassword(targetUser.getUserId(), newPassword)
                    : existing.passwordHash;
            boolean updated = db.updateUser(
                    lookupEmail,
                    new Database.UserRecord(targetUser, newNormalized, passwordHash)
            );
            return updated ? UpdateAccountStatus.SUCCESS : UpdateAccountStatus.USER_NOT_FOUND;
        }

        if (newPassword != null) {
            return UpdateAccountStatus.USER_NOT_FOUND;
        }
        boolean inserted = db.insertUser(new Database.UserRecord(targetUser, newNormalized, ""));
        return inserted ? UpdateAccountStatus.SUCCESS : UpdateAccountStatus.USER_NOT_FOUND;
    }

    public boolean deleteAccount(@Nullable String email) {
        String normalized = normalizeEmail(email);
        if (normalized.isEmpty()) {
            return false;
        }
        Database.UserRecord existing = db.findUserByNormalizedEmail(normalized);
        if (existing != null) {
            String deletedUserId = existing.user.getUserId();
            if (user != null && deletedUserId.equals(user.getUserId())) {
                user = null;
            }
            if (deletedUserId.equals(db.getLastLoggedInUserId())) {
                db.setLastLoggedInUserId(null);
            }
        }
        return db.deleteUserByNormalizedEmail(normalized);
    }

    @Nullable
    private User getLastLoggedInUser() {
        String userId = db.getLastLoggedInUserId();
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }
        Database.UserRecord record = db.findUserById(userId);
        if (record == null) {
            db.setLastLoggedInUserId(null);
            return null;
        }
        return record.user;
    }

    private static String normalizeEmail(@Nullable String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.US);
    }

    private static String hashPassword(String userId, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = userId + ":" + password;
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hashBytes.length * 2);
            for (byte b : hashBytes) {
                hex.append(String.format(Locale.US, "%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
