package com.example.foundit;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foundit.data.ItemManager;
import com.example.foundit.data.model.Item;

import java.util.List;

public class FoundItemsFragment extends Fragment {

    private myAdapter mAdapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_found_items, container, false);

        RecyclerView recyclerView = view.findViewById(R.id.list);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setItemAnimator(new DefaultItemAnimator());
        List<Item> values = ItemManager.getInstance(requireContext()).getItemsByStatus(true);
        mAdapter = new myAdapter(values, R.layout.my_row, getContext());
        recyclerView.setAdapter(mAdapter);

        getChildFragmentManager().setFragmentResultListener(
                ItemEditorDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> refreshItems()
        );

        view.findViewById(R.id.btnAddFoundItem).setOnClickListener(v ->
                ItemEditorDialogFragment.newCreateInstance(true)
                        .show(getChildFragmentManager(), "AddFoundItemDialog")
        );

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshItems();
    }

    private void refreshItems() {
        if (mAdapter != null && getContext() != null) {
            mAdapter.updateItems(ItemManager.getInstance(requireContext()).getItemsByStatus(true));
        }
    }
}
