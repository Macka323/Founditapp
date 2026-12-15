package com.example.foundit;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dialog allowing the user to pick a search location and radius on Google Maps.
 */
public class MapLocationPickerDialogFragment extends DialogFragment implements OnMapReadyCallback {

    public static final String REQUEST_KEY = "map_location_picker_request";
    public static final String RESULT_CLEARED = "result_cleared";
    public static final String RESULT_LAT = "result_lat";
    public static final String RESULT_LNG = "result_lng";
    public static final String RESULT_RADIUS_KM = "result_radius_km";
    public static final String RESULT_LABEL = "result_label";

    private static final String ARG_LAT = "arg_lat";
    private static final String ARG_LNG = "arg_lng";
    private static final String ARG_RADIUS_KM = "arg_radius_km";
    private static final String ARG_LABEL = "arg_label";
    private static final String ARG_POINT_ONLY = "arg_point_only";
    private static final String ARG_IS_FOUND = "arg_is_found";
    private static final String ARG_HAS_EXACT_PIN = "arg_has_exact_pin";

    private static final String STATE_LAT = "state_lat";
    private static final String STATE_LNG = "state_lng";
    private static final String STATE_RADIUS_KM = "state_radius_km";
    private static final String STATE_LABEL = "state_label";

    private static final double DEFAULT_LAT = 41.9981;
    private static final double DEFAULT_LNG = 21.4254;
    private static final int DEFAULT_RADIUS_KM = 10;
    private static final String DEFAULT_LABEL = "Skopje";
    private static final String MAP_TAG = "search_area_map_fragment";

    private double selectedLat = DEFAULT_LAT;
    private double selectedLng = DEFAULT_LNG;
    private int selectedRadiusKm = DEFAULT_RADIUS_KM;
    private String selectedLabel = DEFAULT_LABEL;
    private boolean pointOnly = false;
    private boolean isFoundMode = false;
    private boolean hasExactPin = false;

    private GoogleMap googleMap;
    private Marker marker;
    private Circle circle;

    private TextView tvRadiusValue;
    private TextView tvSummary;
    private SeekBar seekRadius;
    private final List<TextView> cityChips = new ArrayList<>();

    public static MapLocationPickerDialogFragment newInstance(
            @Nullable Double lat,
            @Nullable Double lng,
            @Nullable Double radiusKm,
            @Nullable String label
    ) {
        MapLocationPickerDialogFragment fragment = new MapLocationPickerDialogFragment();
        Bundle args = new Bundle();
        if (lat != null && lng != null) {
            args.putDouble(ARG_LAT, lat);
            args.putDouble(ARG_LNG, lng);
        }
        if (radiusKm != null) {
            args.putInt(ARG_RADIUS_KM, Math.max(1, Math.min(100, (int) Math.round(radiusKm))));
        }
        if (!TextUtils.isEmpty(label)) {
            args.putString(ARG_LABEL, label);
        }
        fragment.setArguments(args);
        return fragment;
    }

    public static MapLocationPickerDialogFragment newPointPickerInstance(
            @Nullable Double lat,
            @Nullable Double lng,
            @Nullable String label,
            boolean isFound,
            boolean hasExactPin
    ) {
        MapLocationPickerDialogFragment fragment = new MapLocationPickerDialogFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_POINT_ONLY, true);
        args.putBoolean(ARG_IS_FOUND, isFound);
        args.putBoolean(ARG_HAS_EXACT_PIN, hasExactPin);
        if (lat != null && lng != null) {
            args.putDouble(ARG_LAT, lat);
            args.putDouble(ARG_LNG, lng);
        }
        if (!TextUtils.isEmpty(label)) {
            args.putString(ARG_LABEL, label);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.dialog_map_location_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        restoreSelection(savedInstanceState);

        TextView tvTitle = view.findViewById(R.id.tvMapPickerTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvMapPickerSubtitle);
        View radiusHeaderContainer = view.findViewById(R.id.radiusHeaderContainer);
        tvRadiusValue = view.findViewById(R.id.tvRadiusValue);
        tvSummary = view.findViewById(R.id.tvMapPickerSummary);
        seekRadius = view.findViewById(R.id.seekRadius);
        LinearLayout chipsContainer = view.findViewById(R.id.cityChipsContainer);
        Button btnClear = view.findViewById(R.id.btnClearArea);
        Button btnCancel = view.findViewById(R.id.btnCancelArea);
        Button btnApply = view.findViewById(R.id.btnApplyArea);

        setupCityChips(chipsContainer);

        if (pointOnly) {
            tvTitle.setText(isFoundMode ? R.string.item_map_picker_title_found : R.string.item_map_picker_title_lost);
            tvSubtitle.setText(R.string.item_map_picker_subtitle);
            btnApply.setText(R.string.item_map_picker_confirm);
            radiusHeaderContainer.setVisibility(View.GONE);
            seekRadius.setVisibility(View.GONE);
        } else {
            seekRadius.setProgress(Math.max(0, Math.min(99, selectedRadiusKm - 1)));
            seekRadius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    selectedRadiusKm = progress + 1;
                    updateRadiusAndSummaryUI();
                    if (circle != null) {
                        circle.setRadius(selectedRadiusKm * 1000.0);
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });
        }

        updateRadiusAndSummaryUI();
        updateChipHighlights();

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentByTag(MAP_TAG);
        if (mapFragment == null) {
            mapFragment = SupportMapFragment.newInstance();
            getChildFragmentManager()
                    .beginTransaction()
                    .replace(R.id.mapContainer, mapFragment, MAP_TAG)
                    .commit();
        }
        mapFragment.getMapAsync(this);

        btnCancel.setOnClickListener(v -> dismiss());

        btnClear.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putBoolean(RESULT_CLEARED, true);
            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
            dismiss();
        });

        btnApply.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putBoolean(RESULT_CLEARED, false);
            result.putDouble(RESULT_LAT, selectedLat);
            result.putDouble(RESULT_LNG, selectedLng);
            result.putDouble(RESULT_RADIUS_KM, (double) selectedRadiusKm);
            result.putString(RESULT_LABEL, selectedLabel);
            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
            dismiss();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            Window window = dialog.getWindow();
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putDouble(STATE_LAT, selectedLat);
        outState.putDouble(STATE_LNG, selectedLng);
        outState.putInt(STATE_RADIUS_KM, selectedRadiusKm);
        outState.putString(STATE_LABEL, selectedLabel);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        ThemeManager.applyMapStyle(requireContext(), googleMap);
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        LatLng initial = new LatLng(selectedLat, selectedLng);

        marker = googleMap.addMarker(new MarkerOptions()
                .position(initial)
                .draggable(true)
                .title(selectedLabel));

        if (!pointOnly) {
            circle = googleMap.addCircle(new CircleOptions()
                    .center(initial)
                    .radius(selectedRadiusKm * 1000.0)
                    .strokeColor(ContextCompat.getColor(requireContext(), R.color.map_circle_stroke))
                    .strokeWidth(4f)
                    .fillColor(ContextCompat.getColor(requireContext(), R.color.map_circle_fill)));
        }

        float initialZoom = pointOnly ? (hasExactPin ? 14.5f : 12.0f) : 10.5f;
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(initial, initialZoom));

        googleMap.setOnMapClickListener(latLng -> updateSelectedPosition(latLng, null, true));

        googleMap.setOnMarkerDragListener(new GoogleMap.OnMarkerDragListener() {
            @Override
            public void onMarkerDragStart(@NonNull Marker m) {
            }

            @Override
            public void onMarkerDrag(@NonNull Marker m) {
                if (circle != null) {
                    circle.setCenter(m.getPosition());
                }
            }

            @Override
            public void onMarkerDragEnd(@NonNull Marker m) {
                updateSelectedPosition(m.getPosition(), null, false);
            }
        });
    }

    private void restoreSelection(@Nullable Bundle savedInstanceState) {
        Bundle args = getArguments();
        if (args != null) {
            pointOnly = args.getBoolean(ARG_POINT_ONLY, false);
            isFoundMode = args.getBoolean(ARG_IS_FOUND, false);
            hasExactPin = args.getBoolean(ARG_HAS_EXACT_PIN, false);
        }
        if (savedInstanceState != null) {
            selectedLat = savedInstanceState.getDouble(STATE_LAT, DEFAULT_LAT);
            selectedLng = savedInstanceState.getDouble(STATE_LNG, DEFAULT_LNG);
            selectedRadiusKm = savedInstanceState.getInt(STATE_RADIUS_KM, DEFAULT_RADIUS_KM);
            selectedLabel = savedInstanceState.getString(STATE_LABEL, DEFAULT_LABEL);
            return;
        }
        if (args != null) {
            selectedLat = args.getDouble(ARG_LAT, DEFAULT_LAT);
            selectedLng = args.getDouble(ARG_LNG, DEFAULT_LNG);
            selectedRadiusKm = args.getInt(ARG_RADIUS_KM, DEFAULT_RADIUS_KM);
            selectedLabel = args.getString(ARG_LABEL, DEFAULT_LABEL);
        }
    }

    private void setupCityChips(@NonNull LinearLayout container) {
        container.removeAllViews();
        cityChips.clear();
        String[] cities = getResources().getStringArray(R.array.mk_cities_array);
        float density = getResources().getDisplayMetrics().density;
        int hPad = Math.round(12 * density);
        int vPad = Math.round(6 * density);
        int marginEnd = Math.round(6 * density);

        for (String city : cities) {
            TextView chip = new TextView(requireContext());
            chip.setText(city);
            chip.setTextSize(12f);
            chip.setPadding(hPad, vPad, hPad, vPad);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.setMarginEnd(marginEnd);
            chip.setLayoutParams(params);
            chip.setOnClickListener(v -> {
                ItemLocationResolver.Coordinates coords = ItemLocationResolver.getCityCoordinates(city);
                if (coords != null) {
                    updateSelectedPosition(new LatLng(coords.latitude, coords.longitude), city, true);
                }
            });
            container.addView(chip);
            cityChips.add(chip);
        }
    }

    private void updateSelectedPosition(
            @NonNull LatLng latLng,
            @Nullable String explicitLabel,
            boolean animateCamera
    ) {
        selectedLat = latLng.latitude;
        selectedLng = latLng.longitude;

        if (!TextUtils.isEmpty(explicitLabel)) {
            selectedLabel = explicitLabel;
        } else {
            String nearest = ItemLocationResolver.findNearestCityLabel(selectedLat, selectedLng, 15.0);
            selectedLabel = nearest != null
                    ? nearest
                    : String.format(Locale.US, "%.3f, %.3f", selectedLat, selectedLng);
        }

        if (marker != null) {
            marker.setPosition(latLng);
            marker.setTitle(selectedLabel);
        }
        if (circle != null) {
            circle.setCenter(latLng);
        }
        if (googleMap != null && animateCamera) {
            float zoom;
            if (pointOnly) {
                zoom = !TextUtils.isEmpty(explicitLabel)
                        ? 12.0f
                        : Math.max(googleMap.getCameraPosition().zoom, 13.0f);
            } else {
                zoom = 10.5f;
            }
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, zoom));
        }

        updateRadiusAndSummaryUI();
        updateChipHighlights();
    }

    private void updateRadiusAndSummaryUI() {
        if (pointOnly) {
            String nearest = ItemLocationResolver.findNearestCityLabel(selectedLat, selectedLng, 15.0);
            if (nearest != null) {
                tvSummary.setText(getString(
                        R.string.item_map_picker_summary_with_city,
                        nearest,
                        selectedLat,
                        selectedLng
                ));
            } else {
                tvSummary.setText(getString(
                        R.string.item_map_picker_summary_coords,
                        selectedLat,
                        selectedLng
                ));
            }
            return;
        }
        tvRadiusValue.setText(getString(R.string.map_picker_radius_value, selectedRadiusKm));
        tvSummary.setText(getString(R.string.map_picker_summary_format, selectedLabel, selectedRadiusKm));
    }

    private void updateChipHighlights() {
        int selectedColor = ContextCompat.getColor(requireContext(), R.color.purple_200);
        int unselectedColor = ContextCompat.getColor(requireContext(), R.color.text_secondary);
        for (TextView chip : cityChips) {
            boolean isSelected = chip.getText().toString().equalsIgnoreCase(selectedLabel);
            chip.setBackgroundResource(isSelected
                    ? R.drawable.bg_filter_pill_selected
                    : R.drawable.bg_filter_pill_unselected);
            chip.setTextColor(isSelected ? selectedColor : unselectedColor);
        }
    }
}
