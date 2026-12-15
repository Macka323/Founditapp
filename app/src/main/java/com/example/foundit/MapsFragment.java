package com.example.foundit;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.foundit.data.ItemManager;
import com.example.foundit.data.model.Item;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Interactive map view displaying lost and found items as color-coded pins
 * with status filtering, pin preview cards, and navigation to item details.
 */
public class MapsFragment extends Fragment {

    private static final String ARG_FOCUS_ITEM_ID = "arg_focus_item_id";
    private static final LatLng NORTH_MACEDONIA_CENTER = new LatLng(41.6086, 21.7453);

    private GoogleMap googleMap;
    private ItemFilter.TypeFilter selectedType = ItemFilter.TypeFilter.ALL;
    private List<Item> allItems = new ArrayList<>();
    @Nullable
    private Item selectedItem;
    @Nullable
    private String pendingFocusItemId;
    private final Map<String, Marker> markersByItemId = new HashMap<>();
    private boolean hasAppliedInitialCamera = false;

    private TextView pillMapAll;
    private TextView pillMapFound;
    private TextView pillMapLost;
    private CardView cardMapSelectedItem;
    private ImageView ivMapItemImage;
    private TextView tvMapItemBadge;
    private TextView tvMapItemDate;
    private TextView tvMapItemName;
    private TextView tvMapItemLocation;
    private Button btnMapViewDetails;

    public MapsFragment() {
        // Required empty public constructor
    }

    public static MapsFragment newInstance(@Nullable String focusItemId) {
        MapsFragment fragment = new MapsFragment();
        if (!TextUtils.isEmpty(focusItemId)) {
            Bundle args = new Bundle();
            args.putString(ARG_FOCUS_ITEM_ID, focusItemId);
            fragment.setArguments(args);
        }
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            pendingFocusItemId = getArguments().getString(ARG_FOCUS_ITEM_ID);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_maps, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        pillMapAll = view.findViewById(R.id.pillMapAll);
        pillMapFound = view.findViewById(R.id.pillMapFound);
        pillMapLost = view.findViewById(R.id.pillMapLost);
        ImageButton btnMapFitAll = view.findViewById(R.id.btnMapFitAll);
        ImageButton btnMapAddItem = view.findViewById(R.id.btnMapAddItem);

        cardMapSelectedItem = view.findViewById(R.id.cardMapSelectedItem);
        ivMapItemImage = view.findViewById(R.id.ivMapItemImage);
        ivMapItemImage.setClipToOutline(true);
        tvMapItemBadge = view.findViewById(R.id.tvMapItemBadge);
        tvMapItemDate = view.findViewById(R.id.tvMapItemDate);
        tvMapItemName = view.findViewById(R.id.tvMapItemName);
        tvMapItemLocation = view.findViewById(R.id.tvMapItemLocation);
        btnMapViewDetails = view.findViewById(R.id.btnMapViewDetails);
        TextView btnMapClosePreview = view.findViewById(R.id.btnMapClosePreview);

        pillMapAll.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.ALL));
        pillMapFound.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.FOUND));
        pillMapLost.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.LOST));

        btnMapFitAll.setOnClickListener(v -> fitCameraToVisiblePins(true));
        btnMapAddItem.setOnClickListener(v -> {
            boolean defaultIsFound = selectedType == ItemFilter.TypeFilter.FOUND;
            ItemEditorDialogFragment.newCreateInstance(defaultIsFound)
                    .show(getChildFragmentManager(), "MapAddItemDialog");
        });

        btnMapClosePreview.setOnClickListener(v -> hideSelectedItemCard());
        btnMapViewDetails.setOnClickListener(v -> {
            if (selectedItem != null && getContext() != null) {
                startActivity(DetailsActivity.createIntent(requireContext(), selectedItem));
            }
        });

        getChildFragmentManager().setFragmentResultListener(
                ItemEditorDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    String newId = result.getString(ItemEditorDialogFragment.RESULT_ITEM_ID);
                    if (!TextUtils.isEmpty(newId)) {
                        pendingFocusItemId = newId;
                    }
                    reloadAndRenderPins(true);
                }
        );

        SupportMapFragment mapFragment =
                (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this::onMapReady);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (googleMap != null) {
            reloadAndRenderPins(false);
        }
    }

    private void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        ThemeManager.applyMapStyle(requireContext(), map);
        map.getUiSettings().setZoomControlsEnabled(true);
        map.getUiSettings().setCompassEnabled(true);
        map.getUiSettings().setMapToolbarEnabled(false);

        map.setOnMarkerClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof Item) {
                showSelectedItemCard((Item) tag);
            }
            return false;
        });

        map.setOnInfoWindowClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof Item && getContext() != null) {
                startActivity(DetailsActivity.createIntent(requireContext(), (Item) tag));
            }
        });

        map.setOnMapClickListener(latLng -> hideSelectedItemCard());

        map.setOnMapLoadedCallback(() -> {
            if (!hasAppliedInitialCamera && pendingFocusItemId == null) {
                fitCameraToVisiblePins(false);
                hasAppliedInitialCamera = true;
            }
        });

        reloadAndRenderPins(true);
    }

    private void selectType(@NonNull ItemFilter.TypeFilter type) {
        if (selectedType == type) {
            return;
        }
        selectedType = type;
        renderMarkers(false);
    }

    private void reloadAndRenderPins(boolean adjustCamera) {
        if (getContext() == null) {
            return;
        }
        allItems = ItemManager.getInstance(requireContext()).getAllItems();
        renderMarkers(adjustCamera);
    }

    private void renderMarkers(boolean adjustCamera) {
        updateFilterPillsUI();
        if (googleMap == null) {
            return;
        }

        googleMap.clear();
        markersByItemId.clear();

        List<Item> visibleItems = getVisibleItems();
        for (Item item : visibleItems) {
            ItemLocationResolver.Coordinates coords = ItemLocationResolver.resolveForItem(item);
            LatLng latLng = new LatLng(coords.latitude, coords.longitude);
            float hue = item.isFound() ? 174f : BitmapDescriptorFactory.HUE_RED;
            String statusLabel = getString(item.isFound() ? R.string.item_badge_found : R.string.item_badge_lost);
            String snippet = TextUtils.isEmpty(item.getLocation())
                    ? statusLabel
                    : statusLabel + " · " + item.getLocation();

            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title(item.getName())
                    .snippet(snippet)
                    .icon(BitmapDescriptorFactory.defaultMarker(hue)));
            if (marker != null) {
                marker.setTag(item);
                markersByItemId.put(item.getId(), marker);
            }
        }

        if (pendingFocusItemId != null && markersByItemId.containsKey(pendingFocusItemId)) {
            Marker targetMarker = markersByItemId.get(pendingFocusItemId);
            pendingFocusItemId = null;
            if (targetMarker != null) {
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(targetMarker.getPosition(), 15f));
                targetMarker.showInfoWindow();
                Object tag = targetMarker.getTag();
                if (tag instanceof Item) {
                    showSelectedItemCard((Item) tag);
                }
                hasAppliedInitialCamera = true;
                return;
            }
        }

        if (selectedItem != null) {
            Marker stillVisible = markersByItemId.get(selectedItem.getId());
            if (stillVisible == null) {
                hideSelectedItemCard();
            } else if (stillVisible.getTag() instanceof Item) {
                showSelectedItemCard((Item) stillVisible.getTag());
            }
        }

        if (adjustCamera) {
            fitCameraToVisiblePins(false);
        }
    }

    @NonNull
    private List<Item> getVisibleItems() {
        List<Item> result = new ArrayList<>();
        for (Item item : allItems) {
            if (selectedType == ItemFilter.TypeFilter.ALL
                    || (selectedType == ItemFilter.TypeFilter.FOUND && item.isFound())
                    || (selectedType == ItemFilter.TypeFilter.LOST && !item.isFound())) {
                result.add(item);
            }
        }
        return result;
    }

    private void fitCameraToVisiblePins(boolean animate) {
        if (googleMap == null) {
            return;
        }
        if (markersByItemId.isEmpty()) {
            if (animate) {
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(NORTH_MACEDONIA_CENTER, 8f));
            } else {
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(NORTH_MACEDONIA_CENTER, 8f));
            }
            return;
        }
        if (markersByItemId.size() == 1) {
            Marker only = markersByItemId.values().iterator().next();
            if (animate) {
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(only.getPosition(), 14f));
            } else {
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(only.getPosition(), 14f));
            }
            return;
        }

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        for (Marker marker : markersByItemId.values()) {
            builder.include(marker.getPosition());
        }
        LatLngBounds bounds = builder.build();
        View mapView = getView() != null ? getView().findViewById(R.id.map) : null;
        int paddingPx = (int) (72 * getResources().getDisplayMetrics().density);

        if (mapView != null && mapView.getWidth() > 0 && mapView.getHeight() > 0) {
            try {
                if (animate) {
                    googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx));
                } else {
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx));
                }
                hasAppliedInitialCamera = true;
                return;
            } catch (IllegalStateException ignored) {
                // Fall through to center zoom if map view is not yet laid out.
            }
        }

        if (animate) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(bounds.getCenter(), 8.5f));
        } else {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(bounds.getCenter(), 8.5f));
        }
    }

    private void updateFilterPillsUI() {
        if (getContext() == null) {
            return;
        }
        int totalCount = allItems.size();
        int foundCount = 0;
        for (Item item : allItems) {
            if (item.isFound()) {
                foundCount++;
            }
        }
        int lostCount = totalCount - foundCount;

        pillMapAll.setText(getString(R.string.map_filter_all, totalCount));
        pillMapFound.setText(getString(R.string.map_filter_found, foundCount));
        pillMapLost.setText(getString(R.string.map_filter_lost, lostCount));

        int unselectedText = ContextCompat.getColor(requireContext(), R.color.text_secondary);

        if (selectedType == ItemFilter.TypeFilter.ALL) {
            pillMapAll.setBackgroundResource(R.drawable.bg_filter_pill_selected);
            pillMapAll.setTextColor(ContextCompat.getColor(requireContext(), R.color.purple_200));
        } else {
            pillMapAll.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillMapAll.setTextColor(unselectedText);
        }

        if (selectedType == ItemFilter.TypeFilter.FOUND) {
            pillMapFound.setBackgroundResource(R.drawable.bg_badge_found);
            pillMapFound.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_found_text));
        } else {
            pillMapFound.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillMapFound.setTextColor(unselectedText);
        }

        if (selectedType == ItemFilter.TypeFilter.LOST) {
            pillMapLost.setBackgroundResource(R.drawable.bg_badge_lost);
            pillMapLost.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_lost_text));
        } else {
            pillMapLost.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillMapLost.setTextColor(unselectedText);
        }
    }

    private void showSelectedItemCard(@NonNull Item item) {
        selectedItem = item;
        if (getContext() == null) {
            return;
        }
        ImageStorageHelper.loadImageIntoView(ivMapItemImage, item.getImageUri(), item.getImageResId());
        tvMapItemName.setText(item.getName());
        tvMapItemDate.setText(item.getDate());
        tvMapItemLocation.setText(item.getLocation());

        if (item.isFound()) {
            tvMapItemBadge.setText(R.string.item_badge_found);
            tvMapItemBadge.setBackgroundResource(R.drawable.bg_badge_found);
            tvMapItemBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_found_text));
        } else {
            tvMapItemBadge.setText(R.string.item_badge_lost);
            tvMapItemBadge.setBackgroundResource(R.drawable.bg_badge_lost);
            tvMapItemBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_lost_text));
        }

        cardMapSelectedItem.setVisibility(View.VISIBLE);
    }

    private void hideSelectedItemCard() {
        selectedItem = null;
        if (cardMapSelectedItem != null) {
            cardMapSelectedItem.setVisibility(View.GONE);
        }
    }
}
