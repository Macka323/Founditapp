package com.example.foundit.data.model;

/**
 * Data class that captures user information for logged in users retrieved from UserSession
 */
public class User {

    private String userId;
    private String displayName;
    private String email;
    private String phone;
    private String city;
    private int itemsFoundCount;
    private int itemsLostCount;
    private int avatarIndex;
    private String avatarUri;

    public User(String userId, String displayName) {
        this(
                userId,
                displayName,
                "",
                "",
                "",
                0,
                0,
                0
        );
    }

    public User(
            String userId,
            String displayName,
            String email,
            String phone,
            String city,
            int itemsFoundCount,
            int itemsLostCount,
            int avatarIndex
    ) {
        this(userId, displayName, email, phone, city, itemsFoundCount, itemsLostCount, avatarIndex, "");
    }

    public User(
            String userId,
            String displayName,
            String email,
            String phone,
            String city,
            int itemsFoundCount,
            int itemsLostCount,
            int avatarIndex,
            String avatarUri
    ) {
        this.userId = userId;
        this.displayName = displayName;
        this.email = email;
        this.phone = phone;
        this.city = city;
        this.itemsFoundCount = itemsFoundCount;
        this.itemsLostCount = itemsLostCount;
        this.avatarIndex = avatarIndex;
        this.avatarUri = avatarUri != null ? avatarUri : "";
    }

    public String getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public int getItemsFoundCount() {
        return itemsFoundCount;
    }

    public void setItemsFoundCount(int itemsFoundCount) {
        this.itemsFoundCount = itemsFoundCount;
    }

    public int getItemsLostCount() {
        return itemsLostCount;
    }

    public void setItemsLostCount(int itemsLostCount) {
        this.itemsLostCount = itemsLostCount;
    }

    public int getAvatarIndex() {
        return avatarIndex;
    }

    public void setAvatarIndex(int avatarIndex) {
        this.avatarIndex = avatarIndex;
    }

    public String getAvatarUri() {
        return avatarUri;
    }

    public void setAvatarUri(String avatarUri) {
        this.avatarUri = avatarUri != null ? avatarUri : "";
    }

    public boolean hasCustomAvatar() {
        return avatarUri != null && !avatarUri.trim().isEmpty();
    }
}
