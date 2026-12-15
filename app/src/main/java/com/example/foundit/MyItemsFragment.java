package com.example.foundit;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foundit.data.ItemManager;
import com.example.foundit.data.UserSession;
import com.example.foundit.data.model.Item;
import com.example.foundit.data.model.User;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays the currently logged-in user's own lost and found item reports.
 */
public class MyItemsFragment extends Fragment {

    private static final String ARG_INITIAL_FILTER = "arg_initial_filter";
    private static final String STATE_SELECTED_TYPE = "state_selected_type";

    private RecyclerView mRecyclerView;
    private myAdapter mAdapter;
    private LinearLayout emptyState;
    private TextView pillMyAll;
    private TextView pillMyFound;
    private TextView pillMyLost;

    private ItemFilter.TypeFilter selectedType = ItemFilter.TypeFilter.ALL;

    public MyItemsFragment() {
        // Required empty public constructor
    }

    public static MyItemsFragment newInstance(@NonNull ItemFilter.TypeFilter initialFilter) {
        MyItemsFragment fragment = new MyItemsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_INITIAL_FILTER, initialFilter.name());
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selectedType = parseTypeFilter(savedInstanceState.getString(STATE_SELECTED_TYPE));
        } else if (getArguments() != null) {
            selectedType = parseTypeFilter(getArguments().getString(ARG_INITIAL_FILTER));
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_items, container, false);

        pillMyAll = view.findViewById(R.id.pillMyAll);
        pillMyFound = view.findViewById(R.id.pillMyFound);
        pillMyLost = view.findViewById(R.id.pillMyLost);
        emptyState = view.findViewById(R.id.emptyState);

        mRecyclerView = view.findViewById(R.id.list);
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerView.setItemAnimator(new DefaultItemAnimator());
        mAdapter = new myAdapter(new ArrayList<>(), R.layout.my_row, getContext());
        mRecyclerView.setAdapter(mAdapter);

        pillMyAll.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.ALL));
        pillMyFound.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.FOUND));
        pillMyLost.setOnClickListener(v -> selectType(ItemFilter.TypeFilter.LOST));

        View.OnClickListener openCreateDialog = v ->
                ItemEditorDialogFragment.newCreateInstance(selectedType == ItemFilter.TypeFilter.FOUND)
                        .show(getChildFragmentManager(), "AddMyItemDialog");

        view.findViewById(R.id.btnAddMyItem).setOnClickListener(openCreateDialog);
        Button btnEmptyReport = view.findViewById(R.id.btnMyItemsReport);
        btnEmptyReport.setOnClickListener(openCreateDialog);

        getChildFragmentManager().setFragmentResultListener(
                ItemEditorDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> refreshItems()
        );

        updateFilterPillsUI();
        refreshItems();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshItems();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_TYPE, selectedType.name());
    }

    private void selectType(@NonNull ItemFilter.TypeFilter type) {
        if (selectedType == type) {
            return;
        }
        selectedType = type;
        updateFilterPillsUI();
        refreshItems();
    }

    private void updateFilterPillsUI() {
        if (getContext() == null) {
            return;
        }
        int unselectedText = ContextCompat.getColor(requireContext(), R.color.text_secondary);

        if (selectedType == ItemFilter.TypeFilter.ALL) {
            pillMyAll.setBackgroundResource(R.drawable.bg_filter_pill_selected);
            pillMyAll.setTextColor(ContextCompat.getColor(requireContext(), R.color.purple_200));
        } else {
            pillMyAll.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillMyAll.setTextColor(unselectedText);
        }

        if (selectedType == ItemFilter.TypeFilter.FOUND) {
            pillMyFound.setBackgroundResource(R.drawable.bg_badge_found);
            pillMyFound.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_found_text));
        } else {
            pillMyFound.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillMyFound.setTextColor(unselectedText);
        }

        if (selectedType == ItemFilter.TypeFilter.LOST) {
            pillMyLost.setBackgroundResource(R.drawable.bg_badge_lost);
            pillMyLost.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_lost_text));
        } else {
            pillMyLost.setBackgroundResource(R.drawable.bg_filter_pill_unselected);
            pillMyLost.setTextColor(unselectedText);
        }
    }

    private void refreshItems() {
        if (getContext() == null || mAdapter == null) {
            return;
        }
        User user = UserSession.getInstance(requireContext()).getLoggedInUser();
        String userId = user != null ? user.getUserId() : null;
        List<Item> myItems = ItemManager.getInstance(requireContext()).getItemsByCreator(userId);
        ItemFilter.Criteria criteria = new ItemFilter.Criteria(
                "",
                selectedType,
                null,
                null,
                null,
                ItemFilter.SortOrder.DATE_DESC
        );
        List<Item> filtered = ItemFilter.filter(myItems, criteria);
        mAdapter.updateItems(filtered);

        if (filtered.isEmpty()) {
            mRecyclerView.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            mRecyclerView.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);
        }
    }

    @NonNull
    private static ItemFilter.TypeFilter parseTypeFilter(@Nullable String name) {
        if (name == null) {
            return ItemFilter.TypeFilter.ALL;
        }
        try {
            return ItemFilter.TypeFilter.valueOf(name);
        } catch (IllegalArgumentException e) {
            return ItemFilter.TypeFilter.ALL;
        }
    }
}
