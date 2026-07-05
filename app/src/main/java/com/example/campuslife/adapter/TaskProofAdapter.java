package com.example.campuslife.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.R;

import java.util.ArrayList;
import java.util.List;

public class TaskProofAdapter extends RecyclerView.Adapter<TaskProofAdapter.ProofViewHolder> {

    public interface Listener {
        void onPreview(int position, ArrayList<String> urls);
        void onRemove(int position);
    }

    private final List<String> proofUrls = new ArrayList<>();
    private Listener listener;
    private boolean editable;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setEditable(boolean editable) {
        this.editable = editable;
        notifyDataSetChanged();
    }

    public void submit(List<String> urls) {
        proofUrls.clear();
        if (urls != null) {
            proofUrls.addAll(urls);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProofViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task_proof, parent, false);
        return new ProofViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProofViewHolder holder, int position) {
        String url = proofUrls.get(position);
        if (url != null && url.contains("localhost")) {
            url = url.replace("localhost", "10.0.2.2");
        }

        Glide.with(holder.itemView.getContext())
                .load(url)
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .into(holder.imgProof);

        holder.btnRemove.setVisibility(editable ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPreview(position, new ArrayList<>(proofUrls));
            }
        });

        holder.btnRemove.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRemove(position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return proofUrls.size();
    }

    static class ProofViewHolder extends RecyclerView.ViewHolder {
        private final ImageView imgProof;
        private final ImageView btnRemove;

        ProofViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProof = itemView.findViewById(R.id.imgProof);
            btnRemove = itemView.findViewById(R.id.btnRemoveProof);
        }
    }
}
