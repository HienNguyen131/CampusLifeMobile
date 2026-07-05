package com.example.campuslife.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.databinding.ItemTaskOrganizerCandidateBinding;
import com.example.campuslife.entity.preparation.OrganizerDto;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TaskOrganizerAdapter extends RecyclerView.Adapter<TaskOrganizerAdapter.VH> {

    public interface Listener {
        void onAddOrganizer(OrganizerDto organizer);
    }

    private final List<OrganizerDto> items = new ArrayList<>();
    private final Set<Long> existingMemberIds = new HashSet<>();
    private Listener listener;

    static class VH extends RecyclerView.ViewHolder {
        ItemTaskOrganizerCandidateBinding b;

        VH(ItemTaskOrganizerCandidateBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTaskOrganizerCandidateBinding binding = ItemTaskOrganizerCandidateBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new VH(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        OrganizerDto organizer = items.get(position);
        Long studentId = organizer != null ? organizer.getStudentId() : null;
        boolean existed = studentId != null && existingMemberIds.contains(studentId);

        holder.b.tvCandidateName.setText(organizer != null ? organizer.getFullName() : "");

        StringBuilder meta = new StringBuilder("Ban tổ chức");
        if (organizer != null && organizer.isPrepSupervisor()) {
            meta.append(" | Giám sát");
        }
        if (existed) {
            meta.append(" | Đã có trong công việc");
        }
        holder.b.tvCandidateMeta.setText(meta.toString());

        holder.b.btnAddCandidate.setEnabled(!existed);
        holder.b.btnAddCandidate.setAlpha(existed ? 0.6f : 1f);
        holder.b.btnAddCandidate.setText(existed ? "Đã thêm" : "Thêm");
        holder.b.btnAddCandidate.setOnClickListener(v -> {
            if (!existed && listener != null && organizer != null) {
                listener.onAddOrganizer(organizer);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void setItems(List<OrganizerDto> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    public void setExistingMemberIds(Set<Long> memberIds) {
        existingMemberIds.clear();
        if (memberIds != null) {
            existingMemberIds.addAll(memberIds);
        }
        notifyDataSetChanged();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }
}
