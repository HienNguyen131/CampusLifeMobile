package com.example.campuslife.adapter;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.campuslife.R;
import com.example.campuslife.entity.chat.ChatMessage;
import com.example.campuslife.entity.chat.ChatbotActivityOptionResponse;

import java.util.ArrayList;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<ChatMessage> messages = new ArrayList<>();
    private final OnOptionClickListener onOptionClickListener;

    public interface OnOptionClickListener {
        void onOptionClick(ChatbotActivityOptionResponse option);
    }

    public ChatAdapter(OnOptionClickListener onOptionClickListener) {
        this.onOptionClickListener = onOptionClickListener;
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == ChatMessage.USER) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_chat_request, parent, false);
            return new RequestViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_chat_response, parent, false);
            return new ResponseViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage message = messages.get(position);

        if (holder instanceof RequestViewHolder) {

            ((RequestViewHolder) holder).tvRequest.setText(message.getMessage());

        } else if (holder instanceof ResponseViewHolder) {

            ResponseViewHolder responseHolder = (ResponseViewHolder) holder;

            responseHolder.tvResponse.setText(message.getMessage());

            responseHolder.layoutOptions.removeAllViews();

            if (message.getActivityOptions() != null
                    && !message.getActivityOptions().isEmpty()) {

                responseHolder.layoutOptions.setVisibility(View.VISIBLE);

                for (ChatbotActivityOptionResponse option : message.getActivityOptions()) {

                    Context context = holder.itemView.getContext();

                    TextView tvOption = new TextView(context);

                    tvOption.setText(option.getName().trim());
                    tvOption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                    tvOption.setTextColor(ContextCompat.getColor(context, R.color.feed_title_text));
                    tvOption.setSingleLine(false);
                    tvOption.setMaxLines(3);
                    tvOption.setEllipsize(TextUtils.TruncateAt.END);
                    int horizontalPadding = dpToPx(context, 14);
                    int verticalPadding = dpToPx(context, 11);
                    tvOption.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding);
                    tvOption.setBackgroundResource(R.drawable.bg_chat_option);
                    tvOption.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);

                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
                    int verticalMargin = dpToPx(context, 6);
                    params.setMargins(0, verticalMargin, 0, verticalMargin);
                    tvOption.setLayoutParams(params);

                    tvOption.setOnClickListener(v -> {
                        if (onOptionClickListener != null) {
                            onOptionClickListener.onOptionClick(option);
                        }
                    });

                    responseHolder.layoutOptions.addView(tvOption);
                }

            } else {
                responseHolder.layoutOptions.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public void addMessage(ChatMessage message) {
        if (message == null) return;
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    private int dpToPx(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    static class RequestViewHolder extends RecyclerView.ViewHolder {
        TextView tvRequest;

        RequestViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRequest = itemView.findViewById(R.id.tvRequest);
        }
    }

    static class ResponseViewHolder extends RecyclerView.ViewHolder {
        TextView tvResponse;
        LinearLayout layoutOptions;

        ResponseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvResponse = itemView.findViewById(R.id.tvResponse);
            layoutOptions = itemView.findViewById(R.id.layoutOptions);
        }
    }
}
