package com.example.foundit;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.example.foundit.data.ItemManager;
import com.example.foundit.data.UserSession;
import com.example.foundit.data.model.Item;
import com.example.foundit.data.model.User;

import java.util.Calendar;

/**
 * Dialog for creating a new lost/found item or editing an existing item.
 */
public class ItemEditorDialogFragment extends DialogFragment {

    public static final String REQUEST_KEY = "item_editor_request";
    public static final String RESULT_ITEM_ID = "result_item_id";
    public static final String RESULT_IS_EDIT = "result_is_edit";

    private static final String ARG_IS_EDIT = "arg_is_edit";
    private static final String ARG_ITEM_ID = "arg_item_id";
    private static final String ARG_NAME = "arg_name";
    private static final String ARG_IMAGE_INDEX = "arg_image_index";
    private static final String ARG_IMAGE_URI = "arg_image_uri";
    private static final String ARG_LOCATION = "arg_location";
    private static final String ARG_IS_FOUND = "arg_is_found";
    private static final String ARG_DESCRIPTION = "arg_description";
    private static final String ARG_DATE = "arg_date";
    private static final String ARG_CONTACT_NAME = "arg_contact_name";
    private static final String ARG_CONTACT_PHONE = "arg_contact_phone";
    private static final String ARG_CREATOR_USER_ID = "arg_creator_user_id";
    private static final String ARG_REPORTER_USER_ID = "arg_reporter_user_id";
    private static final String ARG_LATITUDE = "arg_latitude";
    private static final String ARG_LONGITUDE = "arg_longitude";

    private static final String STATE_IS_FOUND = "state_is_found";
    private static final String STATE_IMAGE_INDEX = "state_image_index";
    private static final String STATE_IMAGE_URI = "state_image_uri";
    private static final String STATE_DATE_KEY = "state_date_key";
    private static final String STATE_LATITUDE = "state_latitude";
    private static final String STATE_LONGITUDE = "state_longitude";

    private boolean isEdit = false;
    private String editingItemId = "";
    private String editingCreatorUserId = "";
    private boolean isFound = false;
    private int selectedImageIndex = 0;
    private String selectedImageUri = "";
    private int selectedDateKey = 0;
    private double selectedLatitude = Double.NaN;
    private double selectedLongitude = Double.NaN;

    private TextView pillStatusLost;
    private TextView pillStatusFound;
    private TextView tvItemDate;
    private ImageView ivPhotoPreview;
    private Button btnUseNoPicture;
    private EditText etCity;
    private TextView tvItemMapLocationLabel;
    private TextView tvItemMapPinSummary;
    private Button btnItemChooseOnMap;
    private Button btnItemClearMapPin;
    private TextView tvItemMapPinError;

    private final DialogPhotoPicker photoPicker = new DialogPhotoPicker(
            this,
            "item",
            ImageStorageHelper.MAX_ITEM_IMAGE_EDGE,
            savedPath -> {
                selectedImageUri = savedPath;
                updatePhotoSelectionUI();
            }
    );

    public static ItemEditorDialogFragment newCreateInstance(boolean defaultIsFound) {
        ItemEditorDialogFragment fragment = new ItemEditorDialogFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_IS_EDIT, false);
        args.putBoolean(ARG_IS_FOUND, defaultIsFound);
        fragment.setArguments(args);
        return fragment;
    }

    public static ItemEditorDialogFragment newEditInstance(@NonNull Item item) {
        ItemEditorDialogFragment fragment = new ItemEditorDialogFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_IS_EDIT, true);
        args.putString(ARG_ITEM_ID, item.getId());
        args.putString(ARG_NAME, item.getName());
        args.putInt(ARG_IMAGE_INDEX, Item.imageIndexForResId(item.getImageResId()));
        args.putString(ARG_IMAGE_URI, item.getImageUri());
        args.putString(ARG_LOCATION, item.getLocation());
        args.putBoolean(ARG_IS_FOUND, item.isFound());
        args.putString(ARG_DESCRIPTION, item.getDescription());
        args.putString(ARG_DATE, item.getDate());
        args.putString(ARG_CONTACT_NAME, item.getContactName());
        args.putString(ARG_CONTACT_PHONE, item.getContactPhone());
        args.putString(ARG_CREATOR_USER_ID, item.getCreatorUserId());
        if (item.hasCoordinates()) {
            args.putDouble(ARG_LATITUDE, item.getLatitude());
            args.putDouble(ARG_LONGITUDE, item.getLongitude());
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getChildFragmentManager().setFragmentResultListener(
                MapLocationPickerDialogFragment.REQUEST_KEY,
                this,
                (requestKey, result) -> {
                    if (result.getBoolean(MapLocationPickerDialogFragment.RESULT_CLEARED, false)) {
                        selectedLatitude = Double.NaN;
                        selectedLongitude = Double.NaN;
                    } else {
                        selectedLatitude = result.getDouble(MapLocationPickerDialogFragment.RESULT_LAT, Double.NaN);
                        selectedLongitude = result.getDouble(MapLocationPickerDialogFragment.RESULT_LNG, Double.NaN);
                    }
                    updateMapLocationUI();
                }
        );
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_item_editor, null);

        Bundle args = getArguments();
        isEdit = args != null && args.getBoolean(ARG_IS_EDIT, false);
        editingItemId = args != null ? args.getString(ARG_ITEM_ID, "") : "";
        editingCreatorUserId = args != null ? args.getString(ARG_CREATOR_USER_ID, "") : "";

        photoPicker.restoreInstanceState(savedInstanceState);
        if (savedInstanceState != null) {
            isFound = savedInstanceState.getBoolean(STATE_IS_FOUND, false);
            selectedImageIndex = savedInstanceState.getInt(STATE_IMAGE_INDEX, 0);
            selectedImageUri = savedInstanceState.getString(STATE_IMAGE_URI, "");
            selectedDateKey = savedInstanceState.getInt(STATE_DATE_KEY, todayDateKey());
            selectedLatitude = savedInstanceState.getDouble(STATE_LATITUDE, Double.NaN);
            selectedLongitude = savedInstanceState.getDouble(STATE_LONGITUDE, Double.NaN);
        } else if (args != null) {
            isFound = args.getBoolean(ARG_IS_FOUND, false);
            selectedImageIndex = args.getInt(ARG_IMAGE_INDEX, 0);
            selectedImageUri = args.getString(ARG_IMAGE_URI, "");
            Integer parsed = isEdit ? ItemFilter.parseItemDateKey(args.getString(ARG_DATE, "")) : null;
            selectedDateKey = parsed != null ? parsed : todayDateKey();
            if (args.containsKey(ARG_LATITUDE) && args.containsKey(ARG_LONGITUDE)) {
                selectedLatitude = args.getDouble(ARG_LATITUDE, Double.NaN);
                selectedLongitude = args.getDouble(ARG_LONGITUDE, Double.NaN);
            }
        } else {
            selectedDateKey = todayDateKey();
        }

        TextView tvTitle = view.findViewById(R.id.tvItemEditorTitle);
        pillStatusLost = view.findViewById(R.id.pillStatusLost);
        pillStatusFound = view.findViewById(R.id.pillStatusFound);
        EditText etName = view.findViewById(R.id.etItemName);
        etCity = view.findViewById(R.id.etItemCity);
        EditText etPlace = view.findViewById(R.id.etItemPlace);
        tvItemMapLocationLabel = view.findViewById(R.id.tvItemMapLocationLabel);
        tvItemMapPinSummary = view.findViewById(R.id.tvItemMapPinSummary);
        btnItemChooseOnMap = view.findViewById(R.id.btnItemChooseOnMap);
        btnItemClearMapPin = view.findViewById(R.id.btnItemClearMapPin);
        tvItemMapPinError = view.findViewById(R.id.tvItemMapPinError);
        tvItemDate = view.findViewById(R.id.tvItemDate);
        EditText etDescription = view.findViewById(R.id.etItemDescription);
        EditText etContactName = view.findViewById(R.id.etItemContactName);
        EditText etContactPhone = view.findViewById(R.id.etItemContactPhone);
        Button btnCancel = view.findViewById(R.id.btnCancelItem);
        Button btnSave = view.findViewById(R.id.btnSaveItem);

        tvTitle.setText(isEdit ? R.string.item_editor_title_edit : R.string.item_editor_title_create);
        btnSave.setText(isEdit ? R.string.item_editor_save : R.string.item_editor_create);

        setupPhotoPicker(view);
        updateStatusPillsUI();
        updateDateLabel();
        updateMapLocationUI();

        if (savedInstanceState == null) {
            if (isEdit && args != null) {
                etName.setText(args.getString(ARG_NAME, ""));
                etDescription.setText(args.getString(ARG_DESCRIPTION, ""));
                etContactName.setText(args.getString(ARG_CONTACT_NAME, ""));
                etContactPhone.setText(args.getString(ARG_CONTACT_PHONE, ""));
                prefillLocation(args.getString(ARG_LOCATION, ""), etCity, etPlace);
            } else {
                User user = UserSession.getInstance(requireContext()).getLoggedInUser();
                if (user != null) {
                    if (!TextUtils.isEmpty(user.getDisplayName())) {
                        etContactName.setText(user.getDisplayName());
                    }
                    if (!TextUtils.isEmpty(user.getPhone())) {
                        etContactPhone.setText(user.getPhone());
                    }
                    if (!TextUtils.isEmpty(user.getCity())) {
                        etCity.setText(user.getCity().trim());
                    }
                }
            }
        }

        pillStatusLost.setOnClickListener(v -> {
            isFound = false;
            updateStatusPillsUI();
            updateMapLocationUI();
        });

        pillStatusFound.setOnClickListener(v -> {
            isFound = true;
            updateStatusPillsUI();
            updateMapLocationUI();
        });

        btnItemChooseOnMap.setOnClickListener(v -> openMapLocationPicker());
        btnItemClearMapPin.setOnClickListener(v -> {
            selectedLatitude = Double.NaN;
            selectedLongitude = Double.NaN;
            updateMapLocationUI();
        });

        tvItemDate.setOnClickListener(v -> showDatePicker());
        btnCancel.setOnClickListener(v -> dismiss());

        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String place = etPlace.getText().toString().trim();
            String description = etDescription.getText().toString().trim();
            String contactName = etContactName.getText().toString().trim();
            String contactPhone = etContactPhone.getText().toString().trim();
            String city = etCity.getText().toString().trim();

            if (TextUtils.isEmpty(name)) {
                etName.setError(getString(R.string.item_editor_error_name_required));
                etName.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(city)) {
                etCity.setError(getString(R.string.item_editor_error_city_required));
                etCity.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(place)) {
                etPlace.setError(getString(R.string.item_editor_error_place_required));
                etPlace.requestFocus();
                return;
            }
            if (!hasSelectedPin()) {
                tvItemMapPinError.setText(R.string.item_editor_error_map_pin_required);
                tvItemMapPinError.setVisibility(View.VISIBLE);
                btnItemChooseOnMap.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(description)) {
                etDescription.setError(getString(R.string.item_editor_error_description_required));
                etDescription.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(contactName)) {
                etContactName.setError(getString(R.string.item_editor_error_contact_required));
                etContactName.requestFocus();
                return;
            }

            String location = place.isEmpty() ? city : city + " – " + place;
            String dateStr = ItemFilter.formatDateKey(selectedDateKey);
            int imageResId = Item.imageResIdForIndex(selectedImageIndex);

            ItemManager repo = ItemManager.getInstance(requireContext());
            User currentUser = UserSession.getInstance(requireContext()).getLoggedInUser();
            String currentUserId = currentUser != null ? currentUser.getUserId() : "";
            String resultItemId;
            if (isEdit) {
                Item updated = new Item(
                        editingItemId,
                        name,
                        imageResId,
                        location,
                        isFound,
                        description,
                        dateStr,
                        contactName,
                        contactPhone,
                        selectedImageUri,
                        selectedLatitude,
                        selectedLongitude,
                        editingCreatorUserId
                );
                if (!repo.updateItem(updated, currentUserId)) {
                    Toast.makeText(requireContext(), R.string.details_edit_not_allowed, Toast.LENGTH_SHORT).show();
                    dismiss();
                    return;
                }
                resultItemId = editingItemId;
                Toast.makeText(requireContext(), R.string.item_updated, Toast.LENGTH_SHORT).show();
            } else {
                Item created = repo.addItem(
                        name,
                        imageResId,
                        location,
                        isFound,
                        description,
                        dateStr,
                        contactName,
                        contactPhone,
                        selectedImageUri,
                        selectedLatitude,
                        selectedLongitude,
                        currentUserId
                );
                resultItemId = created.getId();
                Toast.makeText(requireContext(), R.string.item_created, Toast.LENGTH_SHORT).show();
            }

            Bundle result = new Bundle();
            result.putString(RESULT_ITEM_ID, resultItemId);
            result.putBoolean(RESULT_IS_EDIT, isEdit);
            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
            dismiss();
        });

        return new AlertDialog.Builder(requireContext())
                .setView(view)
                .create();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        photoPicker.saveInstanceState(outState);
        outState.putBoolean(STATE_IS_FOUND, isFound);
        outState.putInt(STATE_IMAGE_INDEX, selectedImageIndex);
        outState.putString(STATE_IMAGE_URI, selectedImageUri);
        outState.putInt(STATE_DATE_KEY, selectedDateKey);
        outState.putDouble(STATE_LATITUDE, selectedLatitude);
        outState.putDouble(STATE_LONGITUDE, selectedLongitude);
    }

    private boolean hasSelectedPin() {
        return !Double.isNaN(selectedLatitude)
                && !Double.isNaN(selectedLongitude)
                && Double.isFinite(selectedLatitude)
                && Double.isFinite(selectedLongitude);
    }

    private void openMapLocationPicker() {
        Double initLat = null;
        Double initLng = null;
        String initLabel = null;
        boolean exact = false;

        if (hasSelectedPin()) {
            initLat = selectedLatitude;
            initLng = selectedLongitude;
            initLabel = ItemLocationResolver.findNearestCityLabel(selectedLatitude, selectedLongitude, 15.0);
            exact = true;
        } else if (etCity != null) {
            String typedCity = etCity.getText().toString().trim();
            ItemLocationResolver.Coordinates cityCoords = ItemLocationResolver.getCityCoordinates(typedCity);
            if (cityCoords != null) {
                initLat = cityCoords.latitude;
                initLng = cityCoords.longitude;
                initLabel = typedCity;
            }
        }

        MapLocationPickerDialogFragment.newPointPickerInstance(initLat, initLng, initLabel, isFound, exact)
                .show(getChildFragmentManager(), "ItemMapPickerDialog");
    }

    private void updateMapLocationUI() {
        if (tvItemMapLocationLabel != null) {
            tvItemMapLocationLabel.setText(
                    isFound ? R.string.item_editor_label_map_found : R.string.item_editor_label_map_lost
            );
        }
        if (hasSelectedPin()) {
            String nearest = ItemLocationResolver.findNearestCityLabel(selectedLatitude, selectedLongitude, 15.0);
            if (nearest != null) {
                tvItemMapPinSummary.setText(getString(
                        R.string.item_editor_map_pinned_with_city,
                        nearest,
                        selectedLatitude,
                        selectedLongitude
                ));
            } else {
                tvItemMapPinSummary.setText(getString(
                        R.string.item_editor_map_pinned_coords,
                        selectedLatitude,
                        selectedLongitude
                ));
            }
            tvItemMapPinSummary.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            btnItemChooseOnMap.setText(R.string.item_editor_map_change);
            btnItemClearMapPin.setVisibility(View.VISIBLE);
            tvItemMapPinError.setVisibility(View.GONE);
        } else {
            tvItemMapPinSummary.setText(R.string.item_editor_map_not_selected);
            tvItemMapPinSummary.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_hint));
            btnItemChooseOnMap.setText(R.string.item_editor_map_choose);
            btnItemClearMapPin.setVisibility(View.GONE);
        }
    }

    private void setupPhotoPicker(@NonNull View view) {
        ivPhotoPreview = view.findViewById(R.id.ivItemPhotoPreview);
        ivPhotoPreview.setClipToOutline(true);

        view.findViewById(R.id.btnItemPickGallery).setOnClickListener(v -> photoPicker.launchGallery());
        view.findViewById(R.id.btnItemTakePhoto).setOnClickListener(v -> photoPicker.launchCamera());

        btnUseNoPicture = view.findViewById(R.id.btnItemUseNoPicture);
        btnUseNoPicture.setOnClickListener(v -> {
            selectedImageIndex = 0;
            selectedImageUri = "";
            updatePhotoSelectionUI();
        });
        updatePhotoSelectionUI();
    }

    private void updatePhotoSelectionUI() {
        boolean hasCustom = !TextUtils.isEmpty(selectedImageUri);
        if (btnUseNoPicture != null) {
            btnUseNoPicture.setBackgroundResource(
                    !hasCustom ? R.drawable.bg_filter_pill_selected : R.drawable.bg_button_secondary
            );
        }
        if (ivPhotoPreview != null) {
            ImageStorageHelper.loadImageIntoView(
                    ivPhotoPreview,
                    selectedImageUri,
                    R.drawable.ic_no_picture
            );
        }
    }

    private void updateStatusPillsUI() {
        int unselectedText = ContextCompat.getColor(requireContext(), R.color.text_secondary);
        if (isFound) {
            pillStatusFound.setBackgroundResource(R.drawable.bg_badge_found);
            pillStatusFound.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_found_text));
            pillStatusLost.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillStatusLost.setTextColor(unselectedText);
        } else {
            pillStatusLost.setBackgroundResource(R.drawable.bg_badge_lost);
            pillStatusLost.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_lost_text));
            pillStatusFound.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillStatusFound.setTextColor(unselectedText);
        }
    }

    private void showDatePicker() {
        int year = selectedDateKey / 10000;
        int month1Based = (selectedDateKey / 100) % 100;
        int day = selectedDateKey % 100;

        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (picker, pickedYear, pickedMonthZeroBased, pickedDay) -> {
                    selectedDateKey = ItemFilter.toDateKey(pickedYear, pickedMonthZeroBased + 1, pickedDay);
                    updateDateLabel();
                },
                year,
                month1Based - 1,
                day
        );
        dialog.show();
    }

    private void updateDateLabel() {
        tvItemDate.setText(ItemFilter.formatDateKey(selectedDateKey));
    }

    private static int todayDateKey() {
        Calendar cal = Calendar.getInstance();
        return ItemFilter.toDateKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
        );
    }

    private static void prefillLocation(
            @Nullable String location,
            @NonNull EditText etCity,
            @NonNull EditText etPlace
    ) {
        if (location == null || location.trim().isEmpty()) {
            return;
        }
        String trimmed = location.trim();
        int sepIndex = trimmed.indexOf(" – ");
        if (sepIndex < 0) {
            sepIndex = trimmed.indexOf(" - ");
        }
        if (sepIndex >= 0) {
            etCity.setText(trimmed.substring(0, sepIndex).trim());
            etPlace.setText(trimmed.substring(sepIndex + 3).trim());
            return;
        }
        if (ItemLocationResolver.getCityCoordinates(trimmed) != null) {
            etCity.setText(trimmed);
            etPlace.setText("");
            return;
        }
        etPlace.setText(trimmed);
    }
}
