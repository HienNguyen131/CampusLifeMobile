package com.example.campuslife.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.item.OnboardingItem;


import java.util.List;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder> {

    private final List<OnboardingItem> items;

    public OnboardingAdapter(List<OnboardingItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public OnboardingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_onboarding, parent, false);
        return new OnboardingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OnboardingViewHolder holder, int position) {
        OnboardingItem item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.image.setImageResource(item.getImageRes());
        holder.badgeText.setText(item.getBadgeText());
        holder.badgeText.setTextColor(item.getAccentColor());
        holder.titleMain.setText(item.getTitleMain());
        holder.titleHighlight.setText(item.getTitleHighlight());
        holder.titleHighlight.setTextColor(item.getAccentColor());
        holder.desc.setText(item.getDescription());
        holder.progressText.setText(String.format("%02d / %02d", position + 1, getItemCount()));

        holder.listContainer.removeAllViews();
        for (String text : item.getBullets()) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(context, 8), 0, 0);

            View dot = new View(context);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(context, 8), dp(context, 8));
            dotParams.topMargin = dp(context, 6);
            dot.setLayoutParams(dotParams);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(item.getAccentColor());
            dot.setBackground(dotBg);

            TextView tv = new TextView(context);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            );
            textParams.setMarginStart(dp(context, 12));
            tv.setLayoutParams(textParams);
            tv.setText(text);
            tv.setTextSize(14);
            tv.setLineSpacing(0f, 1.15f);
            tv.setTextColor(ContextCompat.getColor(context, R.color.text_dark));

            row.addView(dot);
            row.addView(tv);
            holder.listContainer.addView(row);
        }
    }


    @Override
    public int getItemCount() {
        return items.size();
    }

    private int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static class OnboardingViewHolder extends RecyclerView.ViewHolder {

        ImageView image;
        TextView badgeText, titleMain, titleHighlight, desc, progressText;
        LinearLayout listContainer;

        public OnboardingViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.imageOnboarding);
            badgeText = itemView.findViewById(R.id.badgeText);
            titleMain = itemView.findViewById(R.id.titleOnboarding);
            titleHighlight = itemView.findViewById(R.id.titleHighlight);
            desc = itemView.findViewById(R.id.descOnboarding);
            listContainer = itemView.findViewById(R.id.listContainer);
            progressText = itemView.findViewById(R.id.progressText);

        }
    }
}
