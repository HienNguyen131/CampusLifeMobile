package com.example.campuslife.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.entity.preparation.AdvanceHistoryDto;

import java.util.List;
import java.util.Locale;

public class AdvanceHistoryAdapter extends RecyclerView.Adapter<AdvanceHistoryAdapter.ViewHolder> {

    private List<AdvanceHistoryDto> items;

    public AdvanceHistoryAdapter(List<AdvanceHistoryDto> items) {
        this.items = items;
    }

    public void setItems(List<AdvanceHistoryDto> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_advance_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AdvanceHistoryDto item = items.get(position);

        holder.tvCategory.setText(item.getCategoryName());
        holder.tvAmount.setText(String.format(Locale.getDefault(), "%,.0fđ", item.getAmount()));
        holder.tvRemaining.setText(
                String.format(Locale.getDefault(), "Remaining: %,.0fđ", item.getRemainingAmount())
        );
        holder.tvStatus.setText(item.getStatus());
    }

    @Override
    public int getItemCount() {
        return items == null ? 0 : items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategory, tvAmount, tvRemaining, tvStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvRemaining = itemView.findViewById(R.id.tvRemaining);
            tvStatus = itemView.findViewById(R.id.tvStatus);
        }
    }
}