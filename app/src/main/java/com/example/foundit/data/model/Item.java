package com.example.foundit.data.model;

import androidx.annotation.Nullable;

import com.example.foundit.R;

import java.util.UUID;

/**
 * Data model representing a lost or found item listing.
 */
public class Item {

    public static final int[] ITEM_IMAGE_DRAWABLES = new int[]{
            R.drawable.ic_no_picture
    };

    private final String id;
    private final String name;
    private final int imageResId;
    private final String imageUri;
    private final String location;
    private final boolean isFound;
    private final String description;
    private final String date;
    private final String contactName;
    private final String contactPhone;
    private final String creatorUserId;
    private final double latitude;
    private final double longitude;

    public Item(
            String name,
            int imageResId,
            String location,
            boolean isFound,
            String description,
            String date,
            String contactName,
            String contactPhone
    ) {
        this(
                UUID.randomUUID().toString(),
                name,
                imageResId,
                location,
                isFound,
                description,
                date,
                contactName,
                contactPhone
        );
    }

    public Item(
            String id,
            String name,
            int imageResId,
            String location,
            boolean isFound,
            String description,
            String date,
            String contactName,
            String contactPhone
    ) {
        this(id, name, imageResId, location, isFound, description, date, contactName, contactPhone, "");
    }

    public Item(
            String id,
            String name,
            int imageResId,
            String location,
            boolean isFound,
            String description,
            String date,
            String contactName,
            String contactPhone,
            String imageUri
    ) {
        this(
                id,
                name,
                imageResId,
                location,
                isFound,
                description,
                date,
                contactName,
                contactPhone,
                imageUri,
                Double.NaN,
                Double.NaN
        );
    }

    public Item(
            String id,
            String name,
            int imageResId,
            String location,
            boolean isFound,
            String description,
            String date,
            String contactName,
            String contactPhone,
            String imageUri,
            double latitude,
            double longitude
    ) {
        this(
                id,
                name,
                imageResId,
                location,
                isFound,
                description,
                date,
                contactName,
                contactPhone,
                imageUri,
                latitude,
                longitude,
                ""
        );
    }

    public Item(
            String id,
            String name,
            int imageResId,
            String location,
            boolean isFound,
            String description,
            String date,
            String contactName,
            String contactPhone,
            String imageUri,
            double latitude,
            double longitude,
            String creatorUserId
    ) {
        this.id = id != null && !id.trim().isEmpty() ? id : UUID.randomUUID().toString();
        this.name = name;
        this.imageResId = imageResId;
        this.imageUri = imageUri != null ? imageUri : "";
        this.location = location;
        this.isFound = isFound;
        this.description = description;
        this.date = date;
        this.contactName = contactName;
        this.contactPhone = contactPhone;
        this.creatorUserId = creatorUserId != null ? creatorUserId.trim() : "";
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getId() {
        return id;
    }

    public static int imageIndexForResId(int imageResId) {
        for (int i = 0; i < ITEM_IMAGE_DRAWABLES.length; i++) {
            if (ITEM_IMAGE_DRAWABLES[i] == imageResId) {
                return i;
            }
        }
        return 0;
    }

    public static int imageResIdForIndex(int index) {
        if (index >= 0 && index < ITEM_IMAGE_DRAWABLES.length) {
            return ITEM_IMAGE_DRAWABLES[index];
        }
        return R.drawable.ic_no_picture;
    }

    public String getName() {
        return name;
    }

    public int getImageResId() {
        return imageResId;
    }

    public String getImageUri() {
        return imageUri;
    }

    public boolean hasCustomImage() {
        return imageUri != null && !imageUri.trim().isEmpty();
    }

    public String getLocation() {
        return location;
    }

    public boolean isFound() {
        return isFound;
    }

    public String getDescription() {
        return description;
    }

    public String getDate() {
        return date;
    }

    public String getContactName() {
        return contactName;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public String getCreatorUserId() {
        return creatorUserId;
    }

    public boolean isOwnedBy(@Nullable String userId) {
        if (creatorUserId.isEmpty() || userId == null) {
            return false;
        }
        String trimmed = userId.trim();
        return !trimmed.isEmpty() && creatorUserId.equals(trimmed);
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public boolean hasCoordinates() {
        return !Double.isNaN(latitude)
                && !Double.isNaN(longitude)
                && Double.isFinite(latitude)
                && Double.isFinite(longitude);
    }
}
