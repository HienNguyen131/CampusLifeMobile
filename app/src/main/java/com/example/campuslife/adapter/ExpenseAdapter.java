package com.example.campuslife.adapter;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.databinding.ItemExpenseBinding;
import com.example.campuslife.entity.preparation.ExpenseDto;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.VH> {

    private final List<ExpenseDto> items = new ArrayList<>();

    public void submit(List<ExpenseDto> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemExpenseBinding b;

        VH(ItemExpenseBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemExpenseBinding binding = ItemExpenseBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new VH(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ExpenseDto item = items.get(position);
        if (item == null) {
            return;
        }

        holder.b.tvName.setText(safe(item.getCreatedByName(), "Kh\u00f4ng r\u00f5"));
        holder.b.tvDescription.setText(safe(item.getDescription(), "Ch\u01b0a c\u00f3 m\u00f4 t\u1ea3"));
        holder.b.tvSource.setText(safe(item.getCategoryName(), "Ch\u01b0a ch\u1ecdn danh m\u1ee5c"));
        holder.b.tvAmount.setText(formatMoney(item.getAmount() != null ? item.getAmount().toString() : null));
        holder.b.tvCreated.setText(fmtDateOnly(item.getCreatedAt()));

        bindStatus(holder, item.getStatus());
        bindEvidence(holder, item.getEvidenceUrl());
    }

    private void bindStatus(@NonNull VH holder, String status) {
        int backgroundRes = R.drawable.bg_finance_status_cancelled;
        int textColorRes = R.color.finance_status_cancelled_text;
        String label = "Kh\u00f4ng x\u00e1c \u0111\u1ecbnh";

        if (status != null) {
            String normalized = status.trim().toUpperCase(Locale.ROOT);
            switch (normalized) {
                case "APPROVED":
                    backgroundRes = R.drawable.bg_finance_status_approved;
                    textColorRes = R.color.finance_status_approved_text;
                    label = "\u0110\u00e3 duy\u1ec7t";
                    break;
                case "PENDING_LEADER":
                    backgroundRes = R.drawable.bg_finance_status_pending_leader;
                    textColorRes = R.color.finance_status_leader_text;
                    label = "Ch\u1edd Leader";
                    break;
                case "PENDING_ADMIN":
                    backgroundRes = R.drawable.bg_finance_status_pending_leader;
                    textColorRes = R.color.finance_status_leader_text;
                    label = "Ch\u1edd x\u1eed l\u00fd";
                    break;
                case "REJECTED":
                    backgroundRes = R.drawable.bg_finance_status_rejected;
                    textColorRes = R.color.finance_status_rejected_text;
                    label = "T\u1eeb ch\u1ed1i";
                    break;
                case "CANCELLED":
                    backgroundRes = R.drawable.bg_finance_status_cancelled;
                    textColorRes = R.color.finance_status_cancelled_text;
                    label = "\u0110\u00e3 h\u1ee7y";
                    break;
                default:
                    backgroundRes = R.drawable.bg_finance_status_cancelled;
                    textColorRes = R.color.finance_status_cancelled_text;
                    label = safe(status, "Kh\u00f4ng x\u00e1c \u0111\u1ecbnh");
                    break;
            }
        }

        holder.b.tvStatus.setText(label);
        holder.b.tvStatus.setBackgroundResource(backgroundRes);
        holder.b.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), textColorRes));
    }

    private void bindEvidence(@NonNull VH holder, String evidenceUrl) {
        if (evidenceUrl == null || evidenceUrl.trim().isEmpty()) {
            holder.b.tvEvidence.setText("Ch\u01b0a c\u00f3");
            holder.b.tvEvidence.setEnabled(false);
            holder.b.tvEvidence.setStrokeColor(ColorStateList.valueOf(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.finance_border)
            ));
            holder.b.tvEvidence.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.finance_text_secondary));
            holder.b.tvEvidence.setIconTint(ColorStateList.valueOf(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.finance_text_secondary)
            ));
            holder.b.tvEvidence.setOnClickListener(null);
            return;
        }

        holder.b.tvEvidence.setText("Xem minh ch\u1ee9ng");
        holder.b.tvEvidence.setEnabled(true);
        holder.b.tvEvidence.setStrokeColor(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), R.color.finance_border)
        ));
        holder.b.tvEvidence.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.finance_primary));
        holder.b.tvEvidence.setIconTint(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), R.color.finance_primary)
        ));
        holder.b.tvEvidence.setOnClickListener(v -> {
            String url = buildUrl(evidenceUrl);
            if (url != null) {
                showImage(holder.itemView.getContext(), url);
            }
        });
    }

    private void showImage(Context context, String url) {
        ImageView imageView = new ImageView(context);
        imageView.setAdjustViewBounds(true);
        int padding = (int) (16 * context.getResources().getDisplayMetrics().density);
        imageView.setPadding(padding, padding, padding, padding);
        Glide.with(context).load(url).into(imageView);

        new AlertDialog.Builder(context)
                .setView(imageView)
                .setPositiveButton("\u0110\u00f3ng", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private String buildUrl(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }

        String url = raw.replace("http://localhost:8080", "http://10.0.2.2:8080");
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

    private String fmtDateOnly(String isoDateTime) {
        if (isoDateTime == null) {
            return "-";
        }

        try {
            LocalDateTime dateTime = LocalDateTime.parse(isoDateTime);
            return dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        } catch (Exception e) {
            return isoDateTime;
        }
    }

    private String formatMoney(String amount) {
        if (amount == null || amount.trim().isEmpty()) {
            return "-";
        }

        try {
            BigDecimal value = new BigDecimal(amount);
            return NumberFormat.getCurrencyInstance(new Locale("vi", "VN")).format(value);
        } catch (Exception ex) {
            return amount;
        }
    }

    private String safe(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
