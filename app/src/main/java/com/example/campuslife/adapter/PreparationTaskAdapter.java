package com.example.campuslife.adapter;

import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.activity.ExpenseActivity;
import com.example.campuslife.activity.TaskDetailActivity;
import com.example.campuslife.databinding.ItemPreparationTaskBinding;
import com.example.campuslife.entity.preparation.PreparationTaskDto;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PreparationTaskAdapter extends RecyclerView.Adapter<PreparationTaskAdapter.VH> {

    public interface Listener {
        void onAction(PreparationTaskDto task, String newStatus);
    }

    private static final int LIMIT = 6;

    private final List<PreparationTaskDto> items = new ArrayList<>();
    private final long myStudentId;
    private final Listener listener;
    private final boolean supervisorManageMode;
    private final long activityId;
    private boolean isExpanded = false;

    public PreparationTaskAdapter(
            long activityId,
            long myStudentId,
            boolean supervisorManageMode,
            Listener listener) {
        this.activityId = activityId;
        this.myStudentId = myStudentId;
        this.supervisorManageMode = supervisorManageMode;
        this.listener = listener;
    }

    public void submit(List<PreparationTaskDto> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemPreparationTaskBinding b;

        VH(ItemPreparationTaskBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPreparationTaskBinding binding = ItemPreparationTaskBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        PreparationTaskDto task = items.get(position);
        String status = task != null && task.getStatus() != null ? task.getStatus() : "";

        holder.b.tvTitle.setText(safe(task != null ? task.getTitle() : null));
        holder.b.tvDesc.setVisibility(View.GONE);
        holder.b.tvMeta.setText("H\u1ea1n: " + fmtDisplayDate(task != null ? task.getDeadline() : null));
        bindRoleBadge(holder, task);

        bindStatusBadge(holder, status);
        bindActions(holder, task);
    }

    private void bindActions(@NonNull VH holder, PreparationTaskDto task) {
        boolean canOpenFinance = task != null && task.isFinancial() && !supervisorManageMode;
        holder.b.btnMoneyAction.setVisibility(canOpenFinance ? View.VISIBLE : View.GONE);

        View.OnClickListener moneyClickListener = v -> {
            if (!canOpenFinance || task == null) {
                return;
            }
            Intent intent = new Intent(v.getContext(), ExpenseActivity.class);
            intent.putExtra("activityId", activityId);
            intent.putExtra("task_id", task.getId());
            Log.d("DEBUG", "SEND studentId = " + myStudentId);
            intent.putExtra("studentId", myStudentId);
            intent.putExtra("start_tab", ExpenseActivity.TAB_HOLDING);
            v.getContext().startActivity(intent);
        };

        View.OnClickListener detailClickListener = v -> {
            if (task == null) {
                return;
            }
            Intent intent = new Intent(v.getContext(), TaskDetailActivity.class);
            intent.putExtra("task_id", task.getId());
            intent.putExtra("supervisor_manage_mode", supervisorManageMode);
            v.getContext().startActivity(intent);
        };

        holder.b.btnMoneyAction.setOnClickListener(moneyClickListener);
        holder.b.icMoney.setOnClickListener(moneyClickListener);
        holder.b.btnDetailAction.setOnClickListener(detailClickListener);
        holder.b.icDetail.setOnClickListener(detailClickListener);
    }

    private void bindStatusBadge(@NonNull VH holder, String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);

        switch (normalized) {
            case "COMPLETED":
                holder.b.tvStatusBadge.setText("Ho\u00e0n th\u00e0nh");
                holder.b.tvStatusBadge.setBackgroundResource(R.drawable.bg_preparation_status_completed);
                holder.b.tvStatusBadge.setTextColor(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_status_open_text)
                );
                break;

            case "ACCEPTED":
            case "IN_PROGRESS":
                holder.b.tvStatusBadge.setText("\u0110ang l\u00e0m");
                holder.b.tvStatusBadge.setBackgroundResource(R.drawable.bg_preparation_status_accepted);
                holder.b.tvStatusBadge.setTextColor(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_status_reviewed_text)
                );
                break;

            case "COMPLETION_REQUESTED":
            case "PENDING_APPROVAL":
                holder.b.tvStatusBadge.setText("Ch\u1edd duy\u1ec7t");
                holder.b.tvStatusBadge.setBackgroundResource(R.drawable.bg_preparation_status_pending);
                holder.b.tvStatusBadge.setTextColor(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_status_pending_text)
                );
                break;

            case "REJECTED":
                holder.b.tvStatusBadge.setText("T\u1eeb ch\u1ed1i");
                holder.b.tvStatusBadge.setBackgroundResource(R.drawable.bg_preparation_status_rejected);
                holder.b.tvStatusBadge.setTextColor(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_status_closed_text)
                );
                break;

            case "PENDING":
            default:
                holder.b.tvStatusBadge.setText("\u0110ang ch\u1edd");
                holder.b.tvStatusBadge.setBackgroundResource(R.drawable.bg_preparation_status_pending);
                holder.b.tvStatusBadge.setTextColor(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_status_pending_text)
                );
                break;
        }
    }

    private String fmtDateOnly(String isoDateTime) {
        if (isoDateTime == null) {
            return "-";
        }
        try {
            LocalDateTime dateTime = LocalDateTime.parse(isoDateTime);
            return dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception e) {
            return isoDateTime;
        }
    }

    private String fmtDisplayDate(String isoDateTime) {
        if (isoDateTime == null) {
            return "-";
        }
        try {
            LocalDateTime dateTime = LocalDateTime.parse(isoDateTime);
            return dateTime.format(DateTimeFormatter.ofPattern("dd/MM", Locale.getDefault()));
        } catch (Exception e) {
            return fmtDateOnly(isoDateTime);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private void bindRoleBadge(@NonNull VH holder, PreparationTaskDto task) {
        String normalized = task == null ? "" : safe(task.getRole()).toUpperCase(Locale.ROOT);

        holder.b.tvRoleBadge.setText(formatRole(task));

        if ("LEADER".equals(normalized) || "OWNER".equals(normalized)) {
            holder.b.tvRoleBadge.setBackgroundResource(R.drawable.bg_preparation_role_chip_leader);
            holder.b.tvRoleBadge.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_detail_assist_text)
            );
            return;
        }

        if (task != null && task.getOwnerId() != null && task.getOwnerId() == myStudentId) {
            holder.b.tvRoleBadge.setBackgroundResource(R.drawable.bg_preparation_role_chip_leader);
            holder.b.tvRoleBadge.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_detail_assist_text)
            );
            return;
        }

        holder.b.tvRoleBadge.setBackgroundResource(R.drawable.bg_preparation_role_chip_member);
        holder.b.tvRoleBadge.setTextColor(
                ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_status_neutral_text)
        );
    }

    private String formatRole(PreparationTaskDto task) {
        if (task == null) {
            return "Th\u00e0nh vi\u00ean";
        }

        String normalized = safe(task.getRole()).toUpperCase(Locale.ROOT);
        switch (normalized) {
            case "OWNER":
                return "Ph\u1ee5 tr\u00e1ch";
            case "LEADER":
                return "Tr\u01b0\u1edfng nh\u00f3m";
            case "MEMBER":
                return "Th\u00e0nh vi\u00ean";
            default:
                if (task.getOwnerId() != null && task.getOwnerId() == myStudentId) {
                    return "Ph\u1ee5 tr\u00e1ch";
                }
                return "Th\u00e0nh vi\u00ean";
        }
    }

    @Override
    public int getItemCount() {
        return isExpanded ? items.size() : Math.min(items.size(), LIMIT);
    }

    public void setExpanded(boolean expanded) {
        this.isExpanded = expanded;
        notifyDataSetChanged();
    }

    public boolean isExpanded() {
        return isExpanded;
    }

    public boolean canExpand() {
        return items.size() > LIMIT;
    }
}
