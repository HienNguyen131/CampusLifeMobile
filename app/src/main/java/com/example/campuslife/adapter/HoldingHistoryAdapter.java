package com.example.campuslife.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.entity.preparation.AdvanceHistoryDto;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HoldingHistoryAdapter extends RecyclerView.Adapter<HoldingHistoryAdapter.ViewHolder> {

    private final Context context;
    private final List<AdvanceHistoryDto> items = new ArrayList<>();

    public HoldingHistoryAdapter(Context context) {
        this.context = context;
    }

    public void setItems(List<AdvanceHistoryDto> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_holding_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AdvanceHistoryDto item = items.get(position);

        holder.tvMemberName.setText(safe(item.getStudentName(), "Chưa có thành viên"));
        holder.tvSource.setText(safe(item.getCategoryName(), "Chưa có nguồn quỹ"));
        holder.tvAmount.setText(formatMoney(item.getAmount()));
        holder.tvRemaining.setText(formatMoney(item.getRemainingAmount()));
        holder.tvStatus.setText(mapStatus(item.getStatus()));
        holder.tvTime.setText(formatDateTime(item.getCreatedAt()));

        bindStatusStyle(holder.tvStatus, item.getStatus());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvAmount;
        private final TextView tvStatus;
        private final TextView tvMemberName;
        private final TextView tvSource;
        private final TextView tvRemaining;
        private final TextView tvTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvMemberName = itemView.findViewById(R.id.tvMemberName);
            tvSource = itemView.findViewById(R.id.tvSource);
            tvRemaining = itemView.findViewById(R.id.tvRemaining);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
    }

    private String safe(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private String formatMoney(Double amount) {
        if (amount == null) {
            return "0 đ";
        }

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');

        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(amount) + " đ";
    }

    private String formatDateTime(String isoDateTime) {
        if (isoDateTime == null || isoDateTime.trim().isEmpty()) {
            return "";
        }

        try {
            SimpleDateFormat inputFormat;
            if (isoDateTime.contains(".")) {
                inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSS", Locale.getDefault());
            } else {
                inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            }

            SimpleDateFormat outputFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            return outputFormat.format(inputFormat.parse(isoDateTime));
        } catch (Exception e) {
            return isoDateTime;
        }
    }

    private String mapStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            return "Không rõ";
        }

        switch (status.trim().toUpperCase()) {
            case "REQUESTED":
            case "PENDING":
                return "Đang chờ";
            case "HOLDING":
            case "APPROVED":
                return "Đã duyệt";
            case "SETTLED":
            case "COMPLETED":
                return "Hoàn tất";
            case "REJECTED":
                return "Từ chối";
            case "CANCELLED":
            case "CANCELED":
                return "Đã hủy";
            default:
                return status;
        }
    }

    private void bindStatusStyle(TextView tvStatus, String status) {
        if (status == null) {
            tvStatus.setBackgroundResource(R.drawable.bg_finance_status_cancelled);
            tvStatus.setTextColor(ContextCompat.getColor(tvStatus.getContext(), R.color.finance_status_cancelled_text));
            return;
        }

        switch (status.trim().toUpperCase()) {
            case "REQUESTED":
            case "PENDING":
                tvStatus.setBackgroundResource(R.drawable.bg_finance_status_pending_leader);
                tvStatus.setTextColor(ContextCompat.getColor(tvStatus.getContext(), R.color.finance_status_leader_text));
                break;
            case "HOLDING":
            case "APPROVED":
                tvStatus.setBackgroundResource(R.drawable.bg_finance_status_approved);
                tvStatus.setTextColor(ContextCompat.getColor(tvStatus.getContext(), R.color.finance_status_approved_text));
                break;
            case "SETTLED":
            case "COMPLETED":
                tvStatus.setBackgroundResource(R.drawable.bg_finance_status_completed);
                tvStatus.setTextColor(ContextCompat.getColor(tvStatus.getContext(), R.color.finance_status_completed_text));
                break;
            case "REJECTED":
                tvStatus.setBackgroundResource(R.drawable.bg_finance_status_rejected);
                tvStatus.setTextColor(ContextCompat.getColor(tvStatus.getContext(), R.color.finance_status_rejected_text));
                break;
            case "CANCELLED":
            case "CANCELED":
                tvStatus.setBackgroundResource(R.drawable.bg_finance_status_cancelled);
                tvStatus.setTextColor(ContextCompat.getColor(tvStatus.getContext(), R.color.finance_status_cancelled_text));
                break;
            default:
                tvStatus.setBackgroundResource(R.drawable.bg_finance_status_cancelled);
                tvStatus.setTextColor(ContextCompat.getColor(tvStatus.getContext(), R.color.finance_status_cancelled_text));
                break;
        }
    }
}
