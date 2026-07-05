package com.example.campuslife.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.example.campuslife.R;

import java.util.ArrayList;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;


public class PostImageAdapter extends RecyclerView.Adapter<PostImageAdapter.ImageViewHolder> {

    public interface OnImageClickListener {
        void onImageClick(int position, ArrayList<String> imageUrls);
    }

    private final List<String> imageUrls = new ArrayList<>();
    private OnImageClickListener onImageClickListener;

    public void setData(List<String> images) {
        imageUrls.clear();
        if (images != null) {
            imageUrls.addAll(images);
        }
        notifyDataSetChanged();
    }

    public void setOnImageClickListener(OnImageClickListener onImageClickListener) {
        this.onImageClickListener = onImageClickListener;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post_image_film, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        String url = imageUrls.get(position);

        ViewGroup.LayoutParams params = holder.itemView.getLayoutParams();
        float density = holder.itemView.getResources().getDisplayMetrics().density;
        int screenWidth = holder.itemView.getResources().getDisplayMetrics().widthPixels;
        int horizontalPadding = (int) (48 * density);
        int itemSpacing = (int) (12 * density);

        if (getItemCount() == 1) {
            params.width = screenWidth - horizontalPadding;
        } else if (getItemCount() == 2) {
            params.width = (screenWidth - horizontalPadding - itemSpacing) / 2;
        } else {
            params.width = (int) (220 * density);
        }
        holder.itemView.setLayoutParams(params);

        if (url != null && url.contains("localhost")) {
            url = url.replace("localhost", "10.0.2.2");
        }

        Glide.with(holder.itemView.getContext())
                .load(url)
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .into(holder.imgPostFilm);

        holder.itemView.setOnClickListener(v -> {
            if (onImageClickListener != null) {
                onImageClickListener.onImageClick(position, new ArrayList<>(imageUrls));
            }
        });
    }

    @Override
    public int getItemCount() {
        return imageUrls.size();
    }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageView imgPostFilm;

        public ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            imgPostFilm = itemView.findViewById(R.id.imgPostFilm);
        }
    }
}
