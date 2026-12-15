package com.example.foundit;

import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foundit.data.ItemManager;
import com.example.foundit.data.model.Item;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * Search and filter screen for lost and found item listings.
 */
public class SearchFragment extends Fragment {

    private static final String STATE_QUERY = "state_query";
    private static final String STATE_TYPE = "state_type";
    private static final String STATE_HAS_LOCATION = "state_has_location";
    private static final String STATE_LOC_LAT = "state_loc_lat";
    private static final String STATE_LOC_LNG = "state_loc_lng";
    private static final String STATE_LOC_RADIUS = "state_loc_radius";
    private static final String STATE_LOC_LABEL = "state_loc_label";
    private static final String STATE_SORT_INDEX = "state_sort_index";
    private static final String STATE_FROM_DATE = "state_from_date";
    private static final String STATE_TO_DATE = "state_to_date";
    private static final String STATE_FILTERS_EXPANDED = "state_filters_expanded";

    private List<Item> allItems = new ArrayList<>();
    private RecyclerView mRecyclerView;
    private myAdapter mAdapter;

    private EditText etSearchQuery;
    private TextView btnClearQuery;
    private TextView btnToggleFilters;
    private CardView cardFilters;
    private TextView pillTypeAll;
    private TextView pillTypeFound;
    private TextView pillTypeLost;
    private TextView btnChooseLocation;
    private TextView tvClearLocation;
    private Spinner sortSpinner;
    private TextView tvClearDates;
    private TextView tvDateFrom;
    private TextView tvDateTo;
    private TextView tvResultsCount;
    private TextView tvResetFilters;
    private LinearLayout emptyState;

    private String currentQuery = "";
    private ItemFilter.TypeFilter selectedType = ItemFilter.TypeFilter.ALL;
    @Nullable
    private Double selectedLat = null;
    @Nullable
    private Double selectedLng = null;
    @Nullable
    private Double selectedRadiusKm = null;
    @Nullable
    private String selectedLocationLabel = null;
    private int selectedSortIndex = 0;
    @Nullable
    private Integer fromDateKey = null;
    @Nullable
    private Integer toDateKey = null;
    private boolean filtersExpanded = true;

    public SearchFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        allItems = ItemManager.getInstance(requireContext()).getAllItems();
        View view = inflater.inflate(R.layout.fragment_search, container, false);

        bindViews(view);
        restoreState(savedInstanceState);
        setupRecyclerView();
        setupSpinners();
        setupListeners();
        syncUiFromState();
        applyFilters();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getContext() != null && mAdapter != null) {
            allItems = ItemManager.getInstance(requireContext()).getAllItems();
            applyFilters();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_QUERY, currentQuery);
        outState.putString(STATE_TYPE, selectedType.name());
        boolean hasLocation = selectedLat != null && selectedLng != null && selectedRadiusKm != null;
        outState.putBoolean(STATE_HAS_LOCATION, hasLocation);
        if (hasLocation) {
            outState.putDouble(STATE_LOC_LAT, selectedLat);
            outState.putDouble(STATE_LOC_LNG, selectedLng);
            outState.putDouble(STATE_LOC_RADIUS, selectedRadiusKm);
            outState.putString(STATE_LOC_LABEL, selectedLocationLabel);
        }
        outState.putInt(STATE_SORT_INDEX, selectedSortIndex);
        if (fromDateKey != null) {
            outState.putInt(STATE_FROM_DATE, fromDateKey);
        }
        if (toDateKey != null) {
            outState.putInt(STATE_TO_DATE, toDateKey);
        }
        outState.putBoolean(STATE_FILTERS_EXPANDED, filtersExpanded);
    }

    private void bindViews(@NonNull View view) {
        mRecyclerView = view.findViewById(R.id.list);
        etSearchQuery = view.findViewById(R.id.etSearchQuery);
        btnClearQuery = view.findViewById(R.id.btnClearQuery);
        btnToggleFilters = view.findViewById(R.id.btnToggleFilters);
        cardFilters = view.findViewById(R.id.cardFilters);
        pillTypeAll = view.findViewById(R.id.pillTypeAll);
        pillTypeFound = view.findViewById(R.id.pillTypeFound);
        pillTypeLost = view.findViewById(R.id.pillTypeLost);
        btnChooseLocation = view.findViewById(R.id.btnChooseLocation);
        tvClearLocation = view.findViewById(R.id.tvClearLocation);
        sortSpinner = view.findViewById(R.id.sort_spinner);
        tvClearDates = view.findViewById(R.id.tvClearDates);
        tvDateFrom = view.findViewById(R.id.tvDateFrom);
        tvDateTo = view.findViewById(R.id.tvDateTo);
        tvResultsCount = view.findViewById(R.id.tvResultsCount);
        tvResetFilters = view.findViewById(R.id.tvResetFilters);
        emptyState = view.findViewById(R.id.emptyState);
        Button btnEmptyReset = view.findViewById(R.id.btnEmptyReset);
        btnEmptyReset.setOnClickListener(v -> resetAllFilters());
    }

    private void restoreState(@Nullable Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return;
        }
        currentQuery = savedInstanceState.getString(STATE_QUERY, "");
        String typeName = savedInstanceState.getString(STATE_TYPE, ItemFilter.TypeFilter.ALL.name());
        try {
            selectedType = ItemFilter.TypeFilter.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            selectedType = ItemFilter.TypeFilter.ALL;
        }
        if (savedInstanceState.getBoolean(STATE_HAS_LOCATION, false)) {
            selectedLat = savedInstanceState.getDouble(STATE_LOC_LAT);
            selectedLng = savedInstanceState.getDouble(STATE_LOC_LNG);
            selectedRadiusKm = savedInstanceState.getDouble(STATE_LOC_RADIUS);
            selectedLocationLabel = savedInstanceState.getString(STATE_LOC_LABEL);
        } else {
            selectedLat = null;
            selectedLng = null;
            selectedRadiusKm = null;
            selectedLocationLabel = null;
        }
        selectedSortIndex = savedInstanceState.getInt(STATE_SORT_INDEX, 0);
        fromDateKey = savedInstanceState.containsKey(STATE_FROM_DATE)
                ? savedInstanceState.getInt(STATE_FROM_DATE)
                : null;
        toDateKey = savedInstanceState.containsKey(STATE_TO_DATE)
                ? savedInstanceState.getInt(STATE_TO_DATE)
                : null;
        filtersExpanded = savedInstanceState.getBoolean(STATE_FILTERS_EXPANDED, true);
    }

    private void setupRecyclerView() {
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerView.setItemAnimator(new DefaultItemAnimator());
        mAdapter = new myAdapter(allItems, R.layout.my_row, getContext());
        mRecyclerView.setAdapter(mAdapter);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        getChildFragmentManager().setFragmentResultListener(
                MapLocationPickerDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    if (result.getBoolean(MapLocationPickerDialogFragment.RESULT_CLEARED, false)) {
                        selectedLat = null;
                        selectedLng = null;
                        selectedRadiusKm = null;
                        selectedLocationLabel = null;
                    } else {
                        selectedLat = result.getDouble(MapLocationPickerDialogFragment.RESULT_LAT);
                        selectedLng = result.getDouble(MapLocationPickerDialogFragment.RESULT_LNG);
                        selectedRadiusKm = result.getDouble(MapLocationPickerDialogFragment.RESULT_RADIUS_KM);
                        selectedLocationLabel = result.getString(MapLocationPickerDialogFragment.RESULT_LABEL);
                    }
                    updateLocationButtonUI();
                    applyFilters();
                }
        );
    }

    private void setupSpinners() {
        List<String> sortOptions = Arrays.asList(
                getString(R.string.search_sort_newest),
                getString(R.string.search_sort_oldest),
                getString(R.string.search_sort_name)
        );
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(
                requireContext(),
                R.layout.spinner_item_dark,
                sortOptions
        );
        sortAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item_dark);
        sortSpinner.setAdapter(sortAdapter);
        if (selectedSortIndex >= 0 && selectedSortIndex < sortOptions.size()) {
            sortSpinner.setSelection(selectedSortIndex, false);
        }
    }

    private void setupListeners() {
        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString() : "";
                btnClearQuery.setVisibility(currentQuery.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        etSearchQuery.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard(v);
                applyFilters();
                return true;
            }
            return false;
        });

        btnClearQuery.setOnClickListener(v -> etSearchQuery.setText(""));

        btnToggleFilters.setOnClickListener(v -> {
            filtersExpanded = !filtersExpanded;
            cardFilters.setVisibility(filtersExpanded ? View.VISIBLE : View.GONE);
        });

        pillTypeAll.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.ALL));
        pillTypeFound.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.FOUND));
        pillTypeLost.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.LOST));

        btnChooseLocation.setOnClickListener(v ->
                MapLocationPickerDialogFragment.newInstance(
                        selectedLat,
                        selectedLng,
                        selectedRadiusKm,
                        selectedLocationLabel
                ).show(getChildFragmentManager(), "MapLocationPickerDialog")
        );

        tvClearLocation.setOnClickListener(v -> {
            selectedLat = null;
            selectedLng = null;
            selectedRadiusKm = null;
            selectedLocationLabel = null;
            updateLocationButtonUI();
            applyFilters();
        });

        sortSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (selectedSortIndex != position) {
                    selectedSortIndex = position;
                    applyFilters();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        tvDateFrom.setOnClickListener(v -> showDatePicker(true));
        tvDateTo.setOnClickListener(v -> showDatePicker(false));
        tvClearDates.setOnClickListener(v -> {
            fromDateKey = null;
            toDateKey = null;
            updateDateLabels();
            applyFilters();
        });

        tvResetFilters.setOnClickListener(v -> resetAllFilters());
    }

    private void syncUiFromState() {
        if (!currentQuery.equals(etSearchQuery.getText().toString())) {
            etSearchQuery.setText(currentQuery);
            etSearchQuery.setSelection(currentQuery.length());
        }
        btnClearQuery.setVisibility(currentQuery.isEmpty() ? View.GONE : View.VISIBLE);
        cardFilters.setVisibility(filtersExpanded ? View.VISIBLE : View.GONE);
        updateTypePillsUI();
        updateLocationButtonUI();
        updateDateLabels();
    }

    private void updateLocationButtonUI() {
        if (selectedLat != null && selectedLng != null && selectedRadiusKm != null) {
            String label = selectedLocationLabel != null && !selectedLocationLabel.trim().isEmpty()
                    ? selectedLocationLabel
                    : getString(R.string.search_label_location);
            int radiusInt = (int) Math.round(selectedRadiusKm);
            btnChooseLocation.setText(getString(R.string.search_location_selected_format, label, radiusInt));
            btnChooseLocation.setTextColor(ContextCompat.getColor(requireContext(), R.color.teal_200));
            tvClearLocation.setVisibility(View.VISIBLE);
        } else {
            btnChooseLocation.setText(R.string.search_location_choose);
            btnChooseLocation.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            tvClearLocation.setVisibility(View.GONE);
        }
    }

    private void selectType(@NonNull ItemFilter.TypeFilter type) {
        if (selectedType == type) {
            return;
        }
        selectedType = type;
        updateTypePillsUI();
        applyFilters();
    }

    private void updateTypePillsUI() {
        int unselectedText = ContextCompat.getColor(requireContext(), R.color.text_secondary);

        if (selectedType == ItemFilter.TypeFilter.ALL) {
            pillTypeAll.setBackgroundResource(R.drawable.bg_filter_pill_selected);
            pillTypeAll.setTextColor(ContextCompat.getColor(requireContext(), R.color.purple_200));
        } else {
            pillTypeAll.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillTypeAll.setTextColor(unselectedText);
        }

        if (selectedType == ItemFilter.TypeFilter.FOUND) {
            pillTypeFound.setBackgroundResource(R.drawable.bg_badge_found);
            pillTypeFound.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_found_text));
        } else {
            pillTypeFound.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillTypeFound.setTextColor(unselectedText);
        }

        if (selectedType == ItemFilter.TypeFilter.LOST) {
            pillTypeLost.setBackgroundResource(R.drawable.bg_badge_lost);
            pillTypeLost.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_lost_text));
        } else {
            pillTypeLost.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillTypeLost.setTextColor(unselectedText);
        }
    }

    private void showDatePicker(boolean isFrom) {
        Integer initialKey = isFrom ? fromDateKey : toDateKey;
        Calendar cal = Calendar.getInstance();
        if (initialKey != null) {
            int year = initialKey / 10000;
            int month1Based = (initialKey / 100) % 100;
            int day = initialKey % 100;
            cal.set(year, month1Based - 1, day);
        }

        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (picker, year, monthZeroBased, dayOfMonth) -> {
                    int pickedKey = ItemFilter.toDateKey(year, monthZeroBased + 1, dayOfMonth);
                    if (isFrom) {
                        fromDateKey = pickedKey;
                        if (toDateKey != null && fromDateKey > toDateKey) {
                            toDateKey = fromDateKey;
                        }
                    } else {
                        toDateKey = pickedKey;
                        if (fromDateKey != null && toDateKey < fromDateKey) {
                            fromDateKey = toDateKey;
                        }
                    }
                    updateDateLabels();
                    applyFilters();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void updateDateLabels() {
        tvDateFrom.setText(fromDateKey != null ? ItemFilter.formatDateKey(fromDateKey) : "");
        tvDateTo.setText(toDateKey != null ? ItemFilter.formatDateKey(toDateKey) : "");
        boolean hasDates = fromDateKey != null || toDateKey != null;
        tvClearDates.setVisibility(hasDates ? View.VISIBLE : View.GONE);
    }

    private void resetAllFilters() {
        currentQuery = "";
        selectedType = ItemFilter.TypeFilter.ALL;
        selectedLat = null;
        selectedLng = null;
        selectedRadiusKm = null;
        selectedLocationLabel = null;
        selectedSortIndex = 0;
        fromDateKey = null;
        toDateKey = null;

        etSearchQuery.setText("");
        sortSpinner.setSelection(0, false);
        updateTypePillsUI();
        updateLocationButtonUI();
        updateDateLabels();
        applyFilters();
    }

    private void applyFilters() {
        ItemFilter.SortOrder sortOrder = ItemFilter.SortOrder.DATE_DESC;
        if (selectedSortIndex == 1) {
            sortOrder = ItemFilter.SortOrder.DATE_ASC;
        } else if (selectedSortIndex == 2) {
            sortOrder = ItemFilter.SortOrder.NAME_ASC;
        }

        ItemFilter.Criteria criteria = new ItemFilter.Criteria(
                currentQuery,
                selectedType,
                null,
                fromDateKey,
                toDateKey,
                sortOrder,
                selectedLat,
                selectedLng,
                selectedRadiusKm
        );

        List<Item> filtered = ItemFilter.filter(allItems, criteria);
        mAdapter.updateItems(filtered);

        tvResultsCount.setText(getString(R.string.search_results_count, filtered.size(), allItems.size()));

        int activeCount = ItemFilter.countActiveFilters(criteria);
        boolean hasAnyCriteria = activeCount > 0 || !currentQuery.trim().isEmpty();
        tvResetFilters.setVisibility(hasAnyCriteria ? View.VISIBLE : View.GONE);

        if (filtered.isEmpty()) {
            mRecyclerView.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            mRecyclerView.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);
        }
    }

    private void hideKeyboard(@NonNull View view) {
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }
}
