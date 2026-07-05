package com.example.campuslife.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.databinding.ItemMemberBinding;
import com.example.campuslife.entity.PreparationTaskMemberDto;

import java.util.ArrayList;
import java.util.List;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.VH> {

    public interface ActionListener {
        void onToggleLeader(PreparationTaskMemberDto member);
        void onRemoveMember(PreparationTaskMemberDto member);
    }

    private final List<PreparationTaskMemberDto> items = new ArrayList<>();
    private boolean editable = false;
    private ActionListener actionListener;

    public static class VH extends RecyclerView.ViewHolder {
        ItemMemberBinding b;

        VH(ItemMemberBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMemberBinding b = ItemMemberBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        PreparationTaskMemberDto member = items.get(position);

        String studentId = safe(String.valueOf(member != null ? member.getStudentId() : null));
        String studentName = safe(member != null ? member.getStudentName() : null);
        String role = member != null && member.getRole() != null ? member.getRole() : "";

        holder.b.tvName.setText(studentName);
        holder.b.tvid.setText("Mã: " + studentId);
        holder.b.tvRole.setText(formatRole(role));

        holder.b.layoutMemberActions.setVisibility(editable ? View.VISIBLE : View.GONE);
        holder.b.btnToggleLeader.setText(
                "LEADER".equalsIgnoreCase(role) ? "Gỡ trưởng nhóm" : "Giao trưởng nhóm"
        );

        holder.b.btnToggleLeader.setOnClickListener(v -> {
            if (actionListener != null && member != null) {
                actionListener.onToggleLeader(member);
            }
        });

        holder.b.btnRemoveMember.setOnClickListener(v -> {
            if (actionListener != null && member != null) {
                actionListener.onRemoveMember(member);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String safe(String s) {
        return s != null ? s : "";
    }

    private String formatRole(String role) {
        if ("LEADER".equalsIgnoreCase(role)) {
            return "TRƯỞNG NHÓM";
        }
        if ("MEMBER".equalsIgnoreCase(role)) {
            return "THÀNH VIÊN";
        }
        if (role == null || role.trim().isEmpty()) {
            return "THÀNH VIÊN";
        }
        return role;
    }

    public void setItems(List<PreparationTaskMemberDto> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    public void setEditable(boolean editable) {
        this.editable = editable;
        notifyDataSetChanged();
    }

    public void setActionListener(ActionListener actionListener) {
        this.actionListener = actionListener;
    }
}
