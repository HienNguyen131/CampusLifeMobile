package com.example.campuslife.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.entity.ArticleCommentResponse;

import java.util.List;
import java.util.Locale;

public class ArticleCommentAdapter extends RecyclerView.Adapter<ArticleCommentAdapter.CommentViewHolder> {
    private final List<ArticleCommentResponse> comments;

    public ArticleCommentAdapter(List<ArticleCommentResponse> comments) {
        this.comments = comments;
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_article_comment, parent, false);
        return new CommentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        ArticleCommentResponse comment = comments.get(position);
        String author = comment.getDisplayName();
        if (author == null || author.trim().isEmpty()) {
            author = holder.itemView.getContext().getString(R.string.feed_detail_anonymous);
        }

        String content = comment.getContentText();
        String time = formatDate(comment.getCreatedAt());

        holder.tvAuthor.setText(author);
        holder.tvContent.setText(
                content == null || content.trim().isEmpty()
                        ? holder.itemView.getContext().getString(R.string.feed_detail_no_comment_content)
                        : content.trim()
        );
        holder.tvTime.setText(time);
        holder.tvTime.setVisibility(time.isEmpty() ? View.GONE : View.VISIBLE);
        holder.tvAvatar.setText(buildAvatarText(author));
    }

    @Override
    public int getItemCount() {
        return comments.size();
    }

    private String buildAvatarText(String author) {
        if (author == null || author.trim().isEmpty()) {
            return "?";
        }
        return author.trim().substring(0, 1).toUpperCase(Locale.getDefault());
    }

    private String formatDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return "";
        }

        String normalized = dateStr.trim().replace("Z", "");
        String[] parts = normalized.split("T");
        if (parts.length == 0) {
            return normalized;
        }

        String[] dateParts = parts[0].split("-");
        String date = parts[0];
        if (dateParts.length == 3) {
            date = dateParts[2] + "/" + dateParts[1] + "/" + dateParts[0];
        }

        if (parts.length < 2 || parts[1].isEmpty()) {
            return date;
        }

        String time = parts[1];
        int plusIndex = time.indexOf('+');
        if (plusIndex > 0) {
            time = time.substring(0, plusIndex);
        }
        int dotIndex = time.indexOf('.');
        if (dotIndex > 0) {
            time = time.substring(0, dotIndex);
        }
        if (time.length() >= 5) {
            time = time.substring(0, 5);
        }

        return time.isEmpty() ? date : date + " " + time;
    }

    static class CommentViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvAvatar;
        private final TextView tvAuthor;
        private final TextView tvTime;
        private final TextView tvContent;

        CommentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tvCommentAvatar);
            tvAuthor = itemView.findViewById(R.id.tvCommentAuthor);
            tvTime = itemView.findViewById(R.id.tvCommentTime);
            tvContent = itemView.findViewById(R.id.tvCommentContent);
        }
    }
}
