package com.om.assignmentapp.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.om.assignmentapp.R;
import com.om.assignmentapp.model.Stop;

import java.util.ArrayList;
import java.util.List;

public class StopsAdapter extends RecyclerView.Adapter<StopsAdapter.VH> {

    public interface OnItemClick { void onClick(Stop stop); }

    private List<Stop> list = new ArrayList<>();
    private final OnItemClick listener;

    public StopsAdapter(List<Stop> list, OnItemClick listener) {
        this.list = list != null ? list : new ArrayList<>();
        this.listener = listener;
    }

    public void updateList(List<Stop> updated) {
        this.list = updated != null ? updated : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_stop, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Stop s = list.get(pos);
        h.tvName.setText(s.getName() != null ? s.getName() : "");
        h.tvType.setText(s.getType() != null ? s.getType().toUpperCase() : "UNKNOWN");
        h.tvDistance.setText(s.getDistanceText() != null ? s.getDistanceText() : "");

        if ("metro".equalsIgnoreCase(s.getType())) h.ivIcon.setImageResource(R.drawable.ic_metro);
        else h.ivIcon.setImageResource(R.drawable.ic_bus);

        h.itemView.setOnClickListener(v -> { if (listener != null) listener.onClick(s); });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvName, tvType, tvDistance;
        VH(View v) {
            super(v);
            ivIcon = v.findViewById(R.id.iv_icon);
            tvName = v.findViewById(R.id.tv_name);
            tvType = v.findViewById(R.id.tv_type);
            tvDistance = v.findViewById(R.id.tv_distance);
        }
    }
}
