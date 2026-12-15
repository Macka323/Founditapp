package com.example.foundit.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.provider.BaseColumns;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foundit.data.model.Item;
import com.example.foundit.data.model.User;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLiteOpenHelper managing the FoundIt database schema, migrations, metadata,
 * and CRUD operations for {@link Item} and {@link User} records.
 */
public class Database extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "foundit.db";
    public static final int DATABASE_VERSION = 4;

    private static final String META_KEY_LAST_LOGGED_IN_USER_ID = "last_logged_in_user_id";
    private static final String DEFAULT_ITEM_ORDER_BY =
            ItemsEntry.COLUMN_SORT_ORDER + " DESC, " + ItemsEntry._ID + " DESC";

    private static volatile Database instance;

    public static final class ItemsEntry implements BaseColumns {
        public static final String TABLE_NAME = "items";
        public static final String COLUMN_ITEM_ID = "item_id";
        public static final String COLUMN_NAME = "name";
        public static final String COLUMN_IMAGE_INDEX = "image_index";
        public static final String COLUMN_IMAGE_URI = "image_uri";
        public static final String COLUMN_LOCATION = "location";
        public static final String COLUMN_IS_FOUND = "is_found";
        public static final String COLUMN_DESCRIPTION = "description";
        public static final String COLUMN_DATE = "date";
        public static final String COLUMN_CONTACT_NAME = "contact_name";
        public static final String COLUMN_CONTACT_PHONE = "contact_phone";
        public static final String COLUMN_LATITUDE = "latitude";
        public static final String COLUMN_LONGITUDE = "longitude";
        public static final String COLUMN_SORT_ORDER = "sort_order";
        public static final String COLUMN_CREATOR_USER_ID = "creator_user_id";
    }

    public static final class UsersEntry implements BaseColumns {
        public static final String TABLE_NAME = "users";
        public static final String COLUMN_USER_ID = "user_id";
        public static final String COLUMN_NORMALIZED_EMAIL = "normalized_email";
        public static final String COLUMN_PASSWORD_HASH = "password_hash";
        public static final String COLUMN_DISPLAY_NAME = "display_name";
        public static final String COLUMN_EMAIL = "email";
        public static final String COLUMN_PHONE = "phone";
        public static final String COLUMN_CITY = "city";
        public static final String COLUMN_FOUND_COUNT = "found_count";
        public static final String COLUMN_LOST_COUNT = "lost_count";
        public static final String COLUMN_AVATAR_INDEX = "avatar_index";
        public static final String COLUMN_AVATAR_URI = "avatar_uri";
    }

    public static final class MetaEntry {
        public static final String TABLE_NAME = "app_meta";
        public static final String COLUMN_KEY = "meta_key";
        public static final String COLUMN_VALUE = "meta_value";
    }

    public static class UserRecord {
        @NonNull
        public final User user;
        @NonNull
        public final String normalizedEmail;
        @NonNull
        public final String passwordHash;

        public UserRecord(
                @NonNull User user,
                @NonNull String normalizedEmail,
                @NonNull String passwordHash
        ) {
            this.user = user;
            this.normalizedEmail = normalizedEmail;
            this.passwordHash = passwordHash;
        }
    }

    private static final String SQL_CREATE_ITEMS_TABLE =
            "CREATE TABLE " + ItemsEntry.TABLE_NAME + " ("
                    + ItemsEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + ItemsEntry.COLUMN_ITEM_ID + " TEXT NOT NULL UNIQUE, "
                    + ItemsEntry.COLUMN_NAME + " TEXT NOT NULL, "
                    + ItemsEntry.COLUMN_IMAGE_INDEX + " INTEGER NOT NULL DEFAULT 0, "
                    + ItemsEntry.COLUMN_IMAGE_URI + " TEXT NOT NULL DEFAULT '', "
                    + ItemsEntry.COLUMN_LOCATION + " TEXT NOT NULL DEFAULT '', "
                    + ItemsEntry.COLUMN_IS_FOUND + " INTEGER NOT NULL DEFAULT 1, "
                    + ItemsEntry.COLUMN_DESCRIPTION + " TEXT NOT NULL DEFAULT '', "
                    + ItemsEntry.COLUMN_DATE + " TEXT NOT NULL DEFAULT '', "
                    + ItemsEntry.COLUMN_CONTACT_NAME + " TEXT NOT NULL DEFAULT '', "
                    + ItemsEntry.COLUMN_CONTACT_PHONE + " TEXT NOT NULL DEFAULT '', "
                    + ItemsEntry.COLUMN_LATITUDE + " REAL, "
                    + ItemsEntry.COLUMN_LONGITUDE + " REAL, "
                    + ItemsEntry.COLUMN_SORT_ORDER + " INTEGER NOT NULL DEFAULT 0, "
                    + ItemsEntry.COLUMN_CREATOR_USER_ID + " TEXT NOT NULL DEFAULT ''"
                    + ")";

    private static final String SQL_CREATE_USERS_TABLE =
            "CREATE TABLE " + UsersEntry.TABLE_NAME + " ("
                    + UsersEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + UsersEntry.COLUMN_USER_ID + " TEXT NOT NULL UNIQUE, "
                    + UsersEntry.COLUMN_NORMALIZED_EMAIL + " TEXT NOT NULL UNIQUE, "
                    + UsersEntry.COLUMN_PASSWORD_HASH + " TEXT NOT NULL, "
                    + UsersEntry.COLUMN_DISPLAY_NAME + " TEXT NOT NULL, "
                    + UsersEntry.COLUMN_EMAIL + " TEXT NOT NULL, "
                    + UsersEntry.COLUMN_PHONE + " TEXT NOT NULL DEFAULT '', "
                    + UsersEntry.COLUMN_CITY + " TEXT NOT NULL DEFAULT 'Skopje', "
                    + UsersEntry.COLUMN_FOUND_COUNT + " INTEGER NOT NULL DEFAULT 0, "
                    + UsersEntry.COLUMN_LOST_COUNT + " INTEGER NOT NULL DEFAULT 0, "
                    + UsersEntry.COLUMN_AVATAR_INDEX + " INTEGER NOT NULL DEFAULT 0, "
                    + UsersEntry.COLUMN_AVATAR_URI + " TEXT NOT NULL DEFAULT ''"
                    + ")";

    private static final String SQL_CREATE_META_TABLE =
            "CREATE TABLE " + MetaEntry.TABLE_NAME + " ("
                    + MetaEntry.COLUMN_KEY + " TEXT PRIMARY KEY, "
                    + MetaEntry.COLUMN_VALUE + " TEXT NOT NULL"
                    + ")";

    public static Database getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (Database.class) {
                if (instance == null) {
                    instance = new Database(
                            context.getApplicationContext(),
                            DATABASE_NAME
                    );
                }
            }
        }
        return instance;
    }

    public Database(@NonNull Context context, @Nullable String databaseName) {
        super(context, databaseName, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_ITEMS_TABLE);
        db.execSQL(SQL_CREATE_USERS_TABLE);
        db.execSQL(SQL_CREATE_META_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + ItemsEntry.TABLE_NAME
                    + " ADD COLUMN " + ItemsEntry.COLUMN_IMAGE_URI + " TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE " + UsersEntry.TABLE_NAME
                    + " ADD COLUMN " + UsersEntry.COLUMN_AVATAR_URI + " TEXT NOT NULL DEFAULT ''");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + ItemsEntry.TABLE_NAME
                    + " ADD COLUMN " + ItemsEntry.COLUMN_LATITUDE + " REAL");
            db.execSQL("ALTER TABLE " + ItemsEntry.TABLE_NAME
                    + " ADD COLUMN " + ItemsEntry.COLUMN_LONGITUDE + " REAL");
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + ItemsEntry.TABLE_NAME
                    + " ADD COLUMN " + ItemsEntry.COLUMN_CREATOR_USER_ID + " TEXT NOT NULL DEFAULT ''");
        }
    }

    // region Metadata

    @Nullable
    public String getMetaValue(@NonNull String key) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                MetaEntry.TABLE_NAME,
                new String[]{MetaEntry.COLUMN_VALUE},
                MetaEntry.COLUMN_KEY + " = ?",
                new String[]{key},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                return cursor.getString(0);
            }
            return null;
        }
    }

    public void setMetaValue(@NonNull String key, @Nullable String value) {
        SQLiteDatabase db = getWritableDatabase();
        if (value == null || value.isEmpty()) {
            db.delete(
                    MetaEntry.TABLE_NAME,
                    MetaEntry.COLUMN_KEY + " = ?",
                    new String[]{key}
            );
            return;
        }
        ContentValues values = new ContentValues();
        values.put(MetaEntry.COLUMN_KEY, key);
        values.put(MetaEntry.COLUMN_VALUE, value);
        db.insertWithOnConflict(
                MetaEntry.TABLE_NAME,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
        );
    }

    @Nullable
    public String getLastLoggedInUserId() {
        return getMetaValue(META_KEY_LAST_LOGGED_IN_USER_ID);
    }

    public void setLastLoggedInUserId(@Nullable String userId) {
        setMetaValue(META_KEY_LAST_LOGGED_IN_USER_ID, userId);
    }

    // endregion

    // region Item CRUD

    public boolean insertItem(@NonNull Item item) {
        SQLiteDatabase db = getWritableDatabase();
        int nextSortOrder = getNextSortOrder(db);
        ContentValues values = toItemContentValues(item, nextSortOrder);
        long rowId = db.insert(ItemsEntry.TABLE_NAME, null, values);
        return rowId != -1;
    }

    @NonNull
    public List<Item> getAllItems() {
        SQLiteDatabase db = getReadableDatabase();
        List<Item> items = new ArrayList<>();
        try (Cursor cursor = db.query(
                ItemsEntry.TABLE_NAME,
                null,
                null,
                null,
                null,
                null,
                DEFAULT_ITEM_ORDER_BY
        )) {
            while (cursor.moveToNext()) {
                items.add(itemFromCursor(cursor));
            }
        }
        return items;
    }

    @NonNull
    public List<Item> getItemsByStatus(boolean isFound) {
        SQLiteDatabase db = getReadableDatabase();
        List<Item> items = new ArrayList<>();
        try (Cursor cursor = db.query(
                ItemsEntry.TABLE_NAME,
                null,
                ItemsEntry.COLUMN_IS_FOUND + " = ?",
                new String[]{isFound ? "1" : "0"},
                null,
                null,
                DEFAULT_ITEM_ORDER_BY
        )) {
            while (cursor.moveToNext()) {
                items.add(itemFromCursor(cursor));
            }
        }
        return items;
    }

    @NonNull
    public List<Item> getItemsByCreator(@NonNull String creatorUserId) {
        SQLiteDatabase db = getReadableDatabase();
        List<Item> items = new ArrayList<>();
        try (Cursor cursor = db.query(
                ItemsEntry.TABLE_NAME,
                null,
                ItemsEntry.COLUMN_CREATOR_USER_ID + " = ?",
                new String[]{creatorUserId},
                null,
                null,
                DEFAULT_ITEM_ORDER_BY
        )) {
            while (cursor.moveToNext()) {
                items.add(itemFromCursor(cursor));
            }
        }
        return items;
    }

    @Nullable
    public Item getItemById(@NonNull String id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                ItemsEntry.TABLE_NAME,
                null,
                ItemsEntry.COLUMN_ITEM_ID + " = ?",
                new String[]{id},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                return itemFromCursor(cursor);
            }
            return null;
        }
    }

    public boolean updateItem(@NonNull Item item) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toItemUpdateContentValues(item);
        int rowsAffected = db.update(
                ItemsEntry.TABLE_NAME,
                values,
                ItemsEntry.COLUMN_ITEM_ID + " = ?",
                new String[]{item.getId()}
        );
        return rowsAffected > 0;
    }

    public boolean deleteItem(@NonNull String id) {
        SQLiteDatabase db = getWritableDatabase();
        int rowsDeleted = db.delete(
                ItemsEntry.TABLE_NAME,
                ItemsEntry.COLUMN_ITEM_ID + " = ?",
                new String[]{id}
        );
        return rowsDeleted > 0;
    }

    private int getNextSortOrder(@NonNull SQLiteDatabase db) {
        try (Cursor cursor = db.rawQuery(
                "SELECT COALESCE(MAX(" + ItemsEntry.COLUMN_SORT_ORDER + "), 0) + 1 FROM "
                        + ItemsEntry.TABLE_NAME,
                null
        )) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
            return 1;
        }
    }

    @NonNull
    private static ContentValues toItemContentValues(@NonNull Item item, int sortOrder) {
        ContentValues values = toItemUpdateContentValues(item);
        values.put(ItemsEntry.COLUMN_ITEM_ID, item.getId());
        values.put(ItemsEntry.COLUMN_SORT_ORDER, sortOrder);
        return values;
    }

    @NonNull
    private static ContentValues toItemUpdateContentValues(@NonNull Item item) {
        ContentValues values = new ContentValues();
        values.put(ItemsEntry.COLUMN_NAME, safeString(item.getName()));
        values.put(ItemsEntry.COLUMN_IMAGE_INDEX, Item.imageIndexForResId(item.getImageResId()));
        values.put(ItemsEntry.COLUMN_IMAGE_URI, safeString(item.getImageUri()));
        values.put(ItemsEntry.COLUMN_LOCATION, safeString(item.getLocation()));
        values.put(ItemsEntry.COLUMN_IS_FOUND, item.isFound() ? 1 : 0);
        values.put(ItemsEntry.COLUMN_DESCRIPTION, safeString(item.getDescription()));
        values.put(ItemsEntry.COLUMN_DATE, safeString(item.getDate()));
        values.put(ItemsEntry.COLUMN_CONTACT_NAME, safeString(item.getContactName()));
        values.put(ItemsEntry.COLUMN_CONTACT_PHONE, safeString(item.getContactPhone()));
        values.put(ItemsEntry.COLUMN_CREATOR_USER_ID, safeString(item.getCreatorUserId()));
        if (item.hasCoordinates()) {
            values.put(ItemsEntry.COLUMN_LATITUDE, item.getLatitude());
            values.put(ItemsEntry.COLUMN_LONGITUDE, item.getLongitude());
        } else {
            values.putNull(ItemsEntry.COLUMN_LATITUDE);
            values.putNull(ItemsEntry.COLUMN_LONGITUDE);
        }
        return values;
    }

    @NonNull
    private static Item itemFromCursor(@NonNull Cursor cursor) {
        String id = cursor.getString(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_ITEM_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_NAME));
        int imageIndex = cursor.getInt(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_IMAGE_INDEX));
        int imageResId = Item.imageResIdForIndex(imageIndex);
        int imageUriIdx = cursor.getColumnIndex(ItemsEntry.COLUMN_IMAGE_URI);
        String imageUri = imageUriIdx >= 0 ? cursor.getString(imageUriIdx) : "";
        String location = cursor.getString(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_LOCATION));
        boolean isFound = cursor.getInt(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_IS_FOUND)) == 1;
        String description = cursor.getString(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_DESCRIPTION));
        String date = cursor.getString(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_DATE));
        String contactName = cursor.getString(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_CONTACT_NAME));
        String contactPhone = cursor.getString(cursor.getColumnIndexOrThrow(ItemsEntry.COLUMN_CONTACT_PHONE));
        int creatorIdx = cursor.getColumnIndex(ItemsEntry.COLUMN_CREATOR_USER_ID);
        String creatorUserId = creatorIdx >= 0 ? cursor.getString(creatorIdx) : "";
        int latIdx = cursor.getColumnIndex(ItemsEntry.COLUMN_LATITUDE);
        int lngIdx = cursor.getColumnIndex(ItemsEntry.COLUMN_LONGITUDE);
        double latitude = (latIdx >= 0 && !cursor.isNull(latIdx)) ? cursor.getDouble(latIdx) : Double.NaN;
        double longitude = (lngIdx >= 0 && !cursor.isNull(lngIdx)) ? cursor.getDouble(lngIdx) : Double.NaN;

        return new Item(
                id,
                safeString(name),
                imageResId,
                safeString(location),
                isFound,
                safeString(description),
                safeString(date),
                safeString(contactName),
                safeString(contactPhone),
                safeString(imageUri),
                latitude,
                longitude,
                safeString(creatorUserId)
        );
    }

    // endregion

    // region User CRUD

    public boolean existsByNormalizedEmail(@NonNull String normalizedEmail) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                UsersEntry.TABLE_NAME,
                new String[]{UsersEntry._ID},
                UsersEntry.COLUMN_NORMALIZED_EMAIL + " = ?",
                new String[]{normalizedEmail},
                null,
                null,
                null,
                "1"
        )) {
            return cursor.moveToFirst();
        }
    }

    @Nullable
    public UserRecord findUserByNormalizedEmail(@NonNull String normalizedEmail) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                UsersEntry.TABLE_NAME,
                null,
                UsersEntry.COLUMN_NORMALIZED_EMAIL + " = ?",
                new String[]{normalizedEmail},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                return userFromCursor(cursor);
            }
            return null;
        }
    }

    @Nullable
    public UserRecord findUserById(@NonNull String userId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                UsersEntry.TABLE_NAME,
                null,
                UsersEntry.COLUMN_USER_ID + " = ?",
                new String[]{userId},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                return userFromCursor(cursor);
            }
            return null;
        }
    }

    @NonNull
    public List<User> getAllUsers() {
        SQLiteDatabase db = getReadableDatabase();
        List<User> users = new ArrayList<>();
        try (Cursor cursor = db.query(
                UsersEntry.TABLE_NAME,
                null,
                null,
                null,
                null,
                null,
                UsersEntry._ID + " ASC"
        )) {
            while (cursor.moveToNext()) {
                users.add(userFromCursor(cursor).user);
            }
        }
        return users;
    }

    public boolean insertUser(@NonNull UserRecord record) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toUserContentValues(record);
        long rowId = db.insert(UsersEntry.TABLE_NAME, null, values);
        return rowId != -1;
    }

    public boolean updateUser(
            @NonNull String existingNormalizedEmail,
            @NonNull UserRecord updatedRecord
    ) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toUserContentValues(updatedRecord);
        int rowsAffected = db.update(
                UsersEntry.TABLE_NAME,
                values,
                UsersEntry.COLUMN_NORMALIZED_EMAIL + " = ?",
                new String[]{existingNormalizedEmail}
        );
        return rowsAffected > 0;
    }

    public boolean deleteUserByNormalizedEmail(@NonNull String normalizedEmail) {
        SQLiteDatabase db = getWritableDatabase();
        int rowsDeleted = db.delete(
                UsersEntry.TABLE_NAME,
                UsersEntry.COLUMN_NORMALIZED_EMAIL + " = ?",
                new String[]{normalizedEmail}
        );
        return rowsDeleted > 0;
    }

    public boolean deleteUserById(@NonNull String userId) {
        SQLiteDatabase db = getWritableDatabase();
        int rowsDeleted = db.delete(
                UsersEntry.TABLE_NAME,
                UsersEntry.COLUMN_USER_ID + " = ?",
                new String[]{userId}
        );
        return rowsDeleted > 0;
    }

    @NonNull
    private static ContentValues toUserContentValues(@NonNull UserRecord record) {
        User user = record.user;
        ContentValues values = new ContentValues();
        values.put(UsersEntry.COLUMN_USER_ID, safeString(user.getUserId()));
        values.put(UsersEntry.COLUMN_NORMALIZED_EMAIL, record.normalizedEmail);
        values.put(UsersEntry.COLUMN_PASSWORD_HASH, record.passwordHash);
        values.put(UsersEntry.COLUMN_DISPLAY_NAME, safeString(user.getDisplayName()));
        values.put(UsersEntry.COLUMN_EMAIL, safeString(user.getEmail()));
        values.put(UsersEntry.COLUMN_PHONE, safeString(user.getPhone()));
        values.put(UsersEntry.COLUMN_CITY, safeString(user.getCity()));
        values.put(UsersEntry.COLUMN_FOUND_COUNT, user.getItemsFoundCount());
        values.put(UsersEntry.COLUMN_LOST_COUNT, user.getItemsLostCount());
        values.put(UsersEntry.COLUMN_AVATAR_INDEX, user.getAvatarIndex());
        values.put(UsersEntry.COLUMN_AVATAR_URI, safeString(user.getAvatarUri()));
        return values;
    }

    @NonNull
    private static UserRecord userFromCursor(@NonNull Cursor cursor) {
        String userId = cursor.getString(cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_USER_ID));
        String normalizedEmail = cursor.getString(
                cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_NORMALIZED_EMAIL)
        );
        String passwordHash = cursor.getString(
                cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_PASSWORD_HASH)
        );
        String displayName = cursor.getString(
                cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_DISPLAY_NAME)
        );
        String email = cursor.getString(cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_EMAIL));
        String phone = cursor.getString(cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_PHONE));
        String city = cursor.getString(cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_CITY));
        int foundCount = cursor.getInt(cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_FOUND_COUNT));
        int lostCount = cursor.getInt(cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_LOST_COUNT));
        int avatarIndex = cursor.getInt(cursor.getColumnIndexOrThrow(UsersEntry.COLUMN_AVATAR_INDEX));
        int avatarUriIdx = cursor.getColumnIndex(UsersEntry.COLUMN_AVATAR_URI);
        String avatarUri = avatarUriIdx >= 0 ? cursor.getString(avatarUriIdx) : "";

        User user = new User(
                userId,
                safeString(displayName),
                safeString(email),
                safeString(phone),
                safeString(city),
                foundCount,
                lostCount,
                avatarIndex,
                safeString(avatarUri)
        );
        return new UserRecord(user, safeString(normalizedEmail), safeString(passwordHash));
    }

    // endregion

    @NonNull
    private static String safeString(@Nullable String value) {
        return value != null ? value : "";
    }
}
