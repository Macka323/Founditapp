package com.example.foundit;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foundit.data.ItemManager;
import com.example.foundit.data.UserSession;
import com.example.foundit.data.model.Item;
import com.example.foundit.data.model.User;

import java.util.ArrayList;
import java.util.List;

/**
 * Simplified home dashboard displaying a greeting header, personal item counts,
 * a primary report action, and recent reports.
 */
public class HomeFragment extends Fragment {

    private static final int FEED_PREVIEW_LIMIT = 5;

    private ImageView ivAvatar;
    private TextView tvGreeting;
    private TextView tvFoundCount;
    private TextView tvLostCount;
    private TextView tvFeedEmpty;
    private RecyclerView rvFeed;
    private myAdapter feedAdapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ivAvatar = view.findViewById(R.id.ivHomeAvatar);
        tvGreeting = view.findViewById(R.id.tvHomeGreeting);
        tvFoundCount = view.findViewById(R.id.tvHomeFoundCount);
        tvLostCount = view.findViewById(R.id.tvHomeLostCount);
        tvFeedEmpty = view.findViewById(R.id.tvHomeFeedEmpty);
        rvFeed = view.findViewById(R.id.rvHomeFeed);

        ivAvatar.setClipToOutline(true);

        view.findViewById(R.id.homeHeaderRow).setOnClickListener(v -> navigateTo(new MyProfileFragment()));
        view.findViewById(R.id.cardFoundStat).setOnClickListener(v ->
                navigateTo(MyItemsFragment.newInstance(ItemFilter.TypeFilter.FOUND)));
        view.findViewById(R.id.cardLostStat).setOnClickListener(v ->
                navigateTo(MyItemsFragment.newInstance(ItemFilter.TypeFilter.LOST)));
        view.findViewById(R.id.btnHomeReport).setOnClickListener(v ->
                ItemEditorDialogFragment.newCreateInstance(false)
                        .show(getChildFragmentManager(), "ReportItemDialog")
        );
        view.findViewById(R.id.tvHomeSeeAll).setOnClickListener(v -> navigateTo(new SearchFragment()));

        rvFeed.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvFeed.setNestedScrollingEnabled(false);
        feedAdapter = new myAdapter(new ArrayList<>(), R.layout.my_row, requireContext());
        rvFeed.setAdapter(feedAdapter);

        getChildFragmentManager().setFragmentResultListener(
                ItemEditorDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> refreshData()
        );

        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    private void refreshData() {
        if (getContext() == null || feedAdapter == null) {
            return;
        }
        ItemManager repo = ItemManager.getInstance(requireContext());
        User user = UserSession.getInstance(requireContext()).getLoggedInUser();
        bindUserHeader(user, ivAvatar, tvGreeting);

        String currentUserId = user != null ? user.getUserId() : null;
        List<Item> myItems = ItemFilter.filter(repo.getItemsByCreator(currentUserId), null);
        int myFoundCount = 0;
        int myLostCount = 0;
        for (Item item : myItems) {
            if (item.isFound()) {
                myFoundCount++;
            } else {
                myLostCount++;
            }
        }
        tvFoundCount.setText(String.valueOf(myFoundCount));
        tvLostCount.setText(String.valueOf(myLostCount));

        List<Item> recent = ItemFilter.filter(repo.getAllItems(), null);
        List<Item> preview = new ArrayList<>();
        for (int i = 0; i < Math.min(FEED_PREVIEW_LIMIT, recent.size()); i++) {
            preview.add(recent.get(i));
        }
        feedAdapter.updateItems(preview);

        if (preview.isEmpty()) {
            rvFeed.setVisibility(View.GONE);
            tvFeedEmpty.setVisibility(View.VISIBLE);
            tvFeedEmpty.setText(R.string.home_recent_empty);
        } else {
            rvFeed.setVisibility(View.VISIBLE);
            tvFeedEmpty.setVisibility(View.GONE);
        }
    }

    private void bindUserHeader(
            @Nullable User user,
            ImageView ivAvatar,
            TextView tvGreeting
    ) {
        String displayName = user != null && !TextUtils.isEmpty(user.getDisplayName())
                ? user.getDisplayName()
                : getString(R.string.home_default_user);
        String firstName = displayName.split("\\s+")[0];
        tvGreeting.setText(getString(R.string.home_greeting_user, firstName));

        int avatarIdx = user != null ? user.getAvatarIndex() : 0;
        String avatarUri = user != null ? user.getAvatarUri() : "";
        ImageStorageHelper.loadAvatarIntoView(ivAvatar, avatarUri, avatarIdx, 10);
    }

    private void navigateTo(Fragment fragment) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateToFragment(fragment);
        }
    }
}
