package com.example.foundit;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import androidx.core.content.ContextCompat;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.foundit.data.ItemManager;
import com.example.foundit.data.UserSession;
import com.example.foundit.data.model.Item;
import com.example.foundit.data.model.User;

public class DetailsActivity extends AppCompatActivity {

    public static final String EXTRA_ITEM_ID = "extra_item_id";
    public static final String EXTRA_ITEM_NAME = "extra_item_name";
    public static final String EXTRA_ITEM_IMAGE = "extra_item_image";
    public static final String EXTRA_ITEM_IMAGE_URI = "extra_item_image_uri";
    public static final String EXTRA_ITEM_LOCATION = "extra_item_location";
    public static final String EXTRA_ITEM_IS_FOUND = "extra_item_is_found";
    public static final String EXTRA_ITEM_DESCRIPTION = "extra_item_description";
    public static final String EXTRA_ITEM_DATE = "extra_item_date";
    public static final String EXTRA_ITEM_CONTACT_NAME = "extra_item_contact_name";
    public static final String EXTRA_ITEM_CONTACT_PHONE = "extra_item_contact_phone";
    public static final String EXTRA_ITEM_CREATOR_USER_ID = "extra_item_creator_user_id";

    private Item currentItem;
    private ImageView ivDetailImage;
    private TextView tvDetailStatusBadge;
    private TextView tvDetailDate;
    private TextView tvDetailItemName;
    private TextView tvDetailLocation;
    private TextView tvDetailDescription;
    private TextView tvDetailContactName;
    private TextView tvDetailContactPhone;
    private Button btnContactOwner;
    private Button btnEditItem;
    private Button btnDeleteItem;

    public static Intent createIntent(Context context, Item item) {
        Intent intent = new Intent(context, DetailsActivity.class);
        intent.putExtra(EXTRA_ITEM_ID, item.getId());
        intent.putExtra(EXTRA_ITEM_NAME, item.getName());
        intent.putExtra(EXTRA_ITEM_IMAGE, item.getImageResId());
        intent.putExtra(EXTRA_ITEM_IMAGE_URI, item.getImageUri());
        intent.putExtra(EXTRA_ITEM_LOCATION, item.getLocation());
        intent.putExtra(EXTRA_ITEM_IS_FOUND, item.isFound());
        intent.putExtra(EXTRA_ITEM_DESCRIPTION, item.getDescription());
        intent.putExtra(EXTRA_ITEM_DATE, item.getDate());
        intent.putExtra(EXTRA_ITEM_CONTACT_NAME, item.getContactName());
        intent.putExtra(EXTRA_ITEM_CONTACT_PHONE, item.getContactPhone());
        intent.putExtra(EXTRA_ITEM_CREATOR_USER_ID, item.getCreatorUserId());
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_details);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Toolbar toolbar = findViewById(R.id.detailsToolbar);
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setTitle(R.string.details_title);
        }

        Intent intent = getIntent();
        String itemId = intent.getStringExtra(EXTRA_ITEM_ID);
        currentItem = ItemManager.getInstance(this).getItemById(itemId);
        if (currentItem == null) {
            currentItem = new Item(
                    itemId,
                    intent.getStringExtra(EXTRA_ITEM_NAME),
                    intent.getIntExtra(EXTRA_ITEM_IMAGE, R.drawable.ic_no_picture),
                    intent.getStringExtra(EXTRA_ITEM_LOCATION),
                    intent.getBooleanExtra(EXTRA_ITEM_IS_FOUND, true),
                    intent.getStringExtra(EXTRA_ITEM_DESCRIPTION),
                    intent.getStringExtra(EXTRA_ITEM_DATE),
                    intent.getStringExtra(EXTRA_ITEM_CONTACT_NAME),
                    intent.getStringExtra(EXTRA_ITEM_CONTACT_PHONE),
                    intent.getStringExtra(EXTRA_ITEM_IMAGE_URI),
                    Double.NaN,
                    Double.NaN,
                    intent.getStringExtra(EXTRA_ITEM_CREATOR_USER_ID)
            );
        }

        ivDetailImage = findViewById(R.id.ivDetailImage);
        tvDetailStatusBadge = findViewById(R.id.tvDetailStatusBadge);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailItemName = findViewById(R.id.tvDetailItemName);
        tvDetailLocation = findViewById(R.id.tvDetailLocation);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        tvDetailContactName = findViewById(R.id.tvDetailContactName);
        tvDetailContactPhone = findViewById(R.id.tvDetailContactPhone);
        btnContactOwner = findViewById(R.id.btnContactOwner);
        Button btnViewOnMap = findViewById(R.id.btnViewOnMap);
        btnEditItem = findViewById(R.id.btnEditItem);
        btnDeleteItem = findViewById(R.id.btnDeleteItem);

        bindItem(currentItem);

        getSupportFragmentManager().setFragmentResultListener(
                ItemEditorDialogFragment.REQUEST_KEY,
                this,
                (requestKey, result) -> {
                    String updatedId = result.getString(ItemEditorDialogFragment.RESULT_ITEM_ID);
                    Item reloaded = ItemManager.getInstance(this).getItemById(updatedId);
                    if (reloaded != null) {
                        currentItem = reloaded;
                        bindItem(currentItem);
                    }
                }
        );

        btnContactOwner.setOnClickListener(v -> {
            String phone = currentItem != null ? currentItem.getContactPhone() : "";
            if (TextUtils.isEmpty(phone)) {
                Toast.makeText(this, R.string.profile_no_phone, Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone));
                startActivity(dialIntent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, R.string.details_no_dialer, Toast.LENGTH_SHORT).show();
            }
        });

        btnViewOnMap.setOnClickListener(v -> {
            if (currentItem == null) {
                return;
            }
            Intent mapIntent = new Intent(this, MainActivity.class);
            mapIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            mapIntent.putExtra(MainActivity.EXTRA_OPEN_MAP_ITEM_ID, currentItem.getId());
            startActivity(mapIntent);
        });

        btnEditItem.setOnClickListener(v -> {
            if (currentItem == null) {
                return;
            }
            if (!isCurrentUserOwner(currentItem)) {
                Toast.makeText(this, R.string.details_edit_not_allowed, Toast.LENGTH_SHORT).show();
                return;
            }
            ItemEditorDialogFragment.newEditInstance(currentItem)
                    .show(getSupportFragmentManager(), "EditItemDialog");
        });

        btnDeleteItem.setOnClickListener(v -> {
            if (currentItem == null) {
                return;
            }
            if (!isCurrentUserOwner(currentItem)) {
                Toast.makeText(this, R.string.details_edit_not_allowed, Toast.LENGTH_SHORT).show();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle(R.string.details_delete_confirm_title)
                    .setMessage(R.string.details_delete_confirm_message)
                    .setNegativeButton(R.string.item_editor_cancel, null)
                    .setPositiveButton(R.string.details_delete_confirm_positive, (dialog, which) -> {
                        User user = UserSession.getInstance(this).getLoggedInUser();
                        String currentUserId = user != null ? user.getUserId() : null;
                        boolean deleted = ItemManager.getInstance(this)
                                .deleteItem(currentItem.getId(), currentUserId);
                        if (deleted) {
                            Toast.makeText(this, R.string.item_deleted, Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(this, R.string.details_edit_not_allowed, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .show();
        });
    }

    private void bindItem(@NonNull Item item) {
        ImageStorageHelper.loadImageIntoView(ivDetailImage, item.getImageUri(), item.getImageResId());
        tvDetailItemName.setText(!TextUtils.isEmpty(item.getName())
                ? item.getName()
                : getString(R.string.details_title));
        tvDetailDate.setText(!TextUtils.isEmpty(item.getDate()) ? item.getDate() : "");
        tvDetailDescription.setText(!TextUtils.isEmpty(item.getDescription()) ? item.getDescription() : "");
        tvDetailContactName.setText(!TextUtils.isEmpty(item.getContactName()) ? item.getContactName() : "");
        tvDetailContactPhone.setText(!TextUtils.isEmpty(item.getContactPhone())
                ? item.getContactPhone()
                : getString(R.string.profile_no_phone));

        String safeLocation = !TextUtils.isEmpty(item.getLocation()) ? item.getLocation() : "";
        if (item.isFound()) {
            tvDetailStatusBadge.setText(R.string.item_badge_found);
            tvDetailStatusBadge.setBackgroundResource(R.drawable.bg_badge_found);
            tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.badge_found_text));
            tvDetailLocation.setText(getString(R.string.item_found_at, safeLocation));
            btnContactOwner.setText(R.string.details_contact_finder);
        } else {
            tvDetailStatusBadge.setText(R.string.item_badge_lost);
            tvDetailStatusBadge.setBackgroundResource(R.drawable.bg_badge_lost);
            tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.badge_lost_text));
            tvDetailLocation.setText(getString(R.string.item_lost_at, safeLocation));
            btnContactOwner.setText(R.string.details_contact_owner);
        }

        int ownerActionVisibility = isCurrentUserOwner(item) ? android.view.View.VISIBLE : android.view.View.GONE;
        btnEditItem.setVisibility(ownerActionVisibility);
        btnDeleteItem.setVisibility(ownerActionVisibility);
    }

    private boolean isCurrentUserOwner(@androidx.annotation.Nullable Item item) {
        if (item == null) {
            return false;
        }
        User user = UserSession.getInstance(this).getLoggedInUser();
        return user != null && item.isOwnedBy(user.getUserId());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
