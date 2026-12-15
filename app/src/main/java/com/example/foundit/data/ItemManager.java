package com.example.foundit.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foundit.data.model.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Local repository for persisting lost and found {@link Item} listings.
 * Backed by {@link Database}.
 */
public class ItemManager {

    private static volatile ItemManager instance;

    private final Database db;

    public static ItemManager getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (ItemManager.class) {
                if (instance == null) {
                    instance = new ItemManager(Database.getInstance(context));
                }
            }
        }
        return instance;
    }

    public ItemManager(@NonNull Database db) {
        this.db = db;
    }

    @NonNull
    public List<Item> getAllItems() {
        return db.getAllItems();
    }

    @NonNull
    public List<Item> getItemsByStatus(boolean isFound) {
        return db.getItemsByStatus(isFound);
    }

    @NonNull
    public List<Item> getItemsByCreator(@Nullable String creatorUserId) {
        String trimmedId = trimOrEmpty(creatorUserId);
        if (trimmedId.isEmpty()) {
            return new ArrayList<>();
        }
        return db.getItemsByCreator(trimmedId);
    }

    @Nullable
    public Item getItemById(@Nullable String id) {
        if (trimOrEmpty(id).isEmpty()) {
            return null;
        }
        return db.getItemById(id);
    }

    @NonNull
    public Item addItem(
            @NonNull String name,
            int imageResId,
            @NonNull String location,
            boolean isFound,
            @NonNull String description,
            @NonNull String date,
            @NonNull String contactName,
            @Nullable String contactPhone,
            @Nullable String imageUri,
            double latitude,
            double longitude,
            @Nullable String creatorUserId
    ) {
        String id = UUID.randomUUID().toString();
        Item item = new Item(
                id,
                name.trim(),
                imageResId,
                location.trim(),
                isFound,
                description.trim(),
                date.trim(),
                contactName.trim(),
                trimOrEmpty(contactPhone),
                trimOrEmpty(imageUri),
                latitude,
                longitude,
                trimOrEmpty(creatorUserId)
        );
        db.insertItem(item);
        return item;
    }

    public boolean updateItem(@NonNull Item updatedItem, @Nullable String requestingUserId) {
        Item existing = getOwnedItem(updatedItem.getId(), requestingUserId);
        if (existing == null) {
            return false;
        }
        Item normalized = new Item(
                existing.getId(),
                updatedItem.getName(),
                updatedItem.getImageResId(),
                updatedItem.getLocation(),
                updatedItem.isFound(),
                updatedItem.getDescription(),
                updatedItem.getDate(),
                updatedItem.getContactName(),
                updatedItem.getContactPhone(),
                updatedItem.getImageUri(),
                updatedItem.getLatitude(),
                updatedItem.getLongitude(),
                existing.getCreatorUserId()
        );
        return db.updateItem(normalized);
    }

    public boolean deleteItem(@Nullable String id, @Nullable String requestingUserId) {
        if (getOwnedItem(id, requestingUserId) == null) {
            return false;
        }
        return db.deleteItem(id);
    }

    @Nullable
    private Item getOwnedItem(@Nullable String id, @Nullable String requestingUserId) {
        Item existing = getItemById(id);
        if (existing == null || !existing.isOwnedBy(requestingUserId)) {
            return null;
        }
        return existing;
    }

    @NonNull
    private static String trimOrEmpty(@Nullable String value) {
        return value != null ? value.trim() : "";
    }
}
