package com.example.campuslife.adapter;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.databinding.ItemApprovalBinding;
import com.example.campuslife.entity.preparation.ExpenseDto;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

public class ApprovalAdapter extends RecyclerView.Adapter<ApprovalAdapter.VH> {

    private final List<ExpenseDto> items = new ArrayList<>();
    private final BiConsumer<Long, Boolean> onDecision;

    public ApprovalAdapter(BiConsumer<Long, Boolean> onDecision) {
        this.onDecision = onDecision;
    }

    public static class VH extends RecyclerView.ViewHolder {
        private final ItemApprovalBinding b;

        public VH(ItemApprovalBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemApprovalBinding binding = ItemApprovalBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new VH(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ExpenseDto item = items.get(position);

        holder.b.tvAmount.setText(formatMoney(item != null ? item.getAmount() : null));
        holder.b.tvName.setText(safe(item != null ? item.getCreatedByName() : null, "Chưa có người gửi"));
        holder.b.tvSource.setText(safe(item != null ? item.getCategoryName() : null, "Chưa có danh mục"));
        holder.b.tvDep.setText(safe(item != null ? item.getDescription() : null, "Chưa có mô tả"));

        String status = item != null ? item.getStatus() : null;
        holder.b.tvStatus.setText(mapStatus(status));
        bindStatusStyle(holder, status);

        bindEvidence(holder, item != null ? item.getEvidenceUrl() : null);

        holder.b.btnApprove.setOnClickListener(v -> {
            if (item != null && item.getId() != null) {
                onDecision.accept(item.getId(), true);
            }
        });

        holder.b.btnReject.setOnClickListener(v -> {
            if (item != null && item.getId() != null) {
                onDecision.accept(item.getId(), false);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void setItems(List<ExpenseDto> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    private void bindEvidence(VH holder, String evidence) {
        if (evidence == null || evidence.trim().isEmpty()) {
            holder.b.tvEvidence.setText("Không có minh chứng");
            holder.b.tvEvidence.setEnabled(false);
            holder.b.tvEvidence.setIconTintResource(R.color.finance_text_secondary);
            holder.b.tvEvidence.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.finance_text_secondary));
            holder.b.tvEvidence.setStrokeColorResource(R.color.finance_border);
            holder.b.tvEvidence.setOnClickListener(null);
            return;
        }

        holder.b.tvEvidence.setText("Xem minh chứng");
        holder.b.tvEvidence.setEnabled(true);
        holder.b.tvEvidence.setIconTintResource(R.color.finance_primary);
        holder.b.tvEvidence.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.finance_primary));
        holder.b.tvEvidence.setStrokeColorResource(R.color.finance_border);
        holder.b.tvEvidence.setOnClickListener(v -> {
            String url = buildUrl(evidence);
            if (url != null) {
                showImage(holder.b.getRoot().getContext(), url);
            }
        });
    }

    private void bindStatusStyle(VH holder, String status) {
        if (status == null) {
            holder.b.tvStatus.setBackgroundResource(R.drawable.bg_finance_status_cancelled);
            holder.b.tvStatus.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.finance_status_cancelled_text));
            return;
        }

        switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "PENDING_LEADER":
                holder.b.tvStatus.setBackgroundResource(R.drawable.bg_finance_status_pending_leader);
                holder.b.tvStatus.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.finance_status_leader_text));
                break;
            case "PENDING_ADMIN":
                holder.b.tvStatus.setBackgroundResource(R.drawable.bg_finance_status_pending_admin);
                holder.b.tvStatus.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.finance_status_admin_text));
                break;
            case "APPROVED":
                holder.b.tvStatus.setBackgroundResource(R.drawable.bg_finance_status_approved);
                holder.b.tvStatus.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.finance_status_approved_text));
                break;
            case "REJECTED":
                holder.b.tvStatus.setBackgroundResource(R.drawable.bg_finance_status_rejected);
                holder.b.tvStatus.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.finance_status_rejected_text));
                break;
            default:
                holder.b.tvStatus.setBackgroundResource(R.drawable.bg_finance_status_cancelled);
                holder.b.tvStatus.setTextColor(ContextCompat.getColor(holder.b.getRoot().getContext(), R.color.finance_status_cancelled_text));
                break;
        }
    }

    private String mapStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            return "Không rõ";
        }

        switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "PENDING_LEADER":
                return "Chờ Leader";
            case "PENDING_ADMIN":
                return "Chờ Admin";
            case "APPROVED":
                return "Đã duyệt";
            case "REJECTED":
                return "Từ chối";
            default:
                return status;
        }
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) {
            return "0 ₫";
        }

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');

        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(amount) + " ₫";
    }

    private String safe(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private void showImage(Context context, String url) {
        ImageView imageView = new ImageView(context);
        imageView.setAdjustViewBounds(true);
        int padding = (int) (16 * context.getResources().getDisplayMetrics().density);
        imageView.setPadding(padding, padding, padding, padding);
        Glide.with(context).load(url).into(imageView);

        new AlertDialog.Builder(context)
                .setView(imageView)
                .setPositiveButton("Đóng", (dialog, which) -> dialog.dismiss())
                .setNeutralButton("Mở ngoài", (dialog, which) -> {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    context.startActivity(intent);
                })
                .show();
    }

    private String buildUrl(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }

        String url = raw.replace("http://localhost:8080", "http://10.0.2.2:8080")
                .replace("https://localhost:8080", "http://10.0.2.2:8080");

        if (url.startsWith("http")) {
            return url;
        }

        String base = BuildConfig.BASE_URL;
        if (!base.endsWith("/")) {
            base += "/";
        }
        if (url.startsWith("/")) {
            url = url.substring(1);
        }
        return base + url;
    }
}
