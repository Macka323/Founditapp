package com.example.foundit;

import android.content.Context;
import androidx.core.content.ContextCompat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foundit.data.model.Item;

import java.util.ArrayList;
import java.util.List;

public class myAdapter extends RecyclerView.Adapter<myAdapter.ViewHolder> {

    private final List<Item> myList;
    private final int rowLayout;
    private final Context mContext;

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public final TextView myName;
        public final ImageView pic;
        public final TextView statusBadge;
        public final TextView dateText;
        public final TextView locationText;

        public ViewHolder(View itemView) {
            super(itemView);
            myName = itemView.findViewById(R.id.Name);
            pic = itemView.findViewById(R.id.picture);
            statusBadge = itemView.findViewById(R.id.itemStatusBadge);
            dateText = itemView.findViewById(R.id.itemDate);
            locationText = itemView.findViewById(R.id.itemLocation);
        }
    }

    public myAdapter(List<Item> myList, int rowLayout, Context context) {
        this.myList = myList != null ? new ArrayList<>(myList) : new ArrayList<>();
        this.rowLayout = rowLayout;
        this.mContext = context;
    }

    public void updateItems(List<Item> newItems) {
        myList.clear();
        if (newItems != null) {
            myList.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int viewType) {
        View v = LayoutInflater.from(viewGroup.getContext()).inflate(rowLayout, viewGroup, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder viewHolder, int position) {
        Item item = myList.get(position);
        viewHolder.myName.setText(item.getName());
        ImageStorageHelper.loadImageIntoView(viewHolder.pic, item.getImageUri(), item.getImageResId());
        viewHolder.dateText.setText(item.getDate());

        if (item.isFound()) {
            viewHolder.statusBadge.setText(R.string.item_badge_found);
            viewHolder.statusBadge.setBackgroundResource(R.drawable.bg_badge_found);
            viewHolder.statusBadge.setTextColor(ContextCompat.getColor(viewHolder.itemView.getContext(), R.color.badge_found_text));
            viewHolder.locationText.setText(mContext.getString(R.string.item_found_at, item.getLocation()));
        } else {
            viewHolder.statusBadge.setText(R.string.item_badge_lost);
            viewHolder.statusBadge.setBackgroundResource(R.drawable.bg_badge_lost);
            viewHolder.statusBadge.setTextColor(ContextCompat.getColor(viewHolder.itemView.getContext(), R.color.badge_lost_text));
            viewHolder.locationText.setText(mContext.getString(R.string.item_lost_at, item.getLocation()));
        }

        viewHolder.itemView.setOnClickListener(v ->
                mContext.startActivity(DetailsActivity.createIntent(mContext, item))
        );
    }

    @Override
    public int getItemCount() {
        return myList.size();
    }
}
