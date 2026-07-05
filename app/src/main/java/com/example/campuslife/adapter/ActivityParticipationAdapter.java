package com.example.campuslife.adapter;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.entity.ActivityParticipationResponse;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ActivityParticipationAdapter
        extends RecyclerView.Adapter<ActivityParticipationAdapter.ParticipationViewHolder> {

    private final List<ActivityParticipationResponse> list;

    public ActivityParticipationAdapter(List<ActivityParticipationResponse> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ParticipationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_participation_record, parent, false);

        return new ParticipationViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ParticipationViewHolder holder, int position) {

        ActivityParticipationResponse item = list.get(position);

        holder.tvScore.setText(item.getPointsEarned() + " pts");

        holder.tvType.setText(item.getActivityType());
        applyTypeStyle(item.getActivityType(), holder.tvType);

        holder.tvTitle.setText(item.getActivityName());

        holder.tvDate.setText(formatDate(item.getDate()));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ParticipationViewHolder extends RecyclerView.ViewHolder {

        TextView tvScore, tvType, tvTitle, tvDate;

        public ParticipationViewHolder(@NonNull View itemView) {
            super(itemView);

            tvScore = itemView.findViewById(R.id.tvScore);
            tvType = itemView.findViewById(R.id.tvType);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }


    private String formatDate(String isoDate) {
        if (isoDate == null) return "";

        try {
            // Parse
            Date date = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSS").parse(isoDate);

            // Output type: dd/MM/yyyy HH:mm
            return new SimpleDateFormat("dd/MM/yyyy HH:mm").format(date);

        } catch (ParseException e) {
            return isoDate;  // fallback
        }
    }


    private void applyTypeStyle(String type, TextView tvType) {
        if (type == null) {
            tvType.setBackgroundResource(R.drawable.bg_detail_status_neutral);
            tvType.setTextColor(ContextCompat.getColor(tvType.getContext(), R.color.detail_status_neutral_text));
            tvType.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(tvType.getContext(), R.color.detail_status_neutral_bg)
            ));
            return;
        }

        switch (type) {
            case "MINIGAME":
                tvType.setBackgroundResource(R.drawable.bg_detail_status_neutral);
                tvType.setTextColor(ContextCompat.getColor(tvType.getContext(), R.color.detail_status_upcoming_text));
                tvType.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(tvType.getContext(), R.color.detail_status_upcoming_bg)
                ));
                break;

            case "SUKIEN":
                tvType.setBackgroundResource(R.drawable.bg_detail_status_neutral);
                tvType.setTextColor(ContextCompat.getColor(tvType.getContext(), R.color.detail_status_open_text));
                tvType.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(tvType.getContext(), R.color.detail_status_open_bg)
                ));
                break;

            case "HOC_TAP":
                tvType.setBackgroundResource(R.drawable.bg_detail_status_neutral);
                tvType.setTextColor(ContextCompat.getColor(tvType.getContext(), R.color.detail_remaining_chip_text));
                tvType.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(tvType.getContext(), R.color.detail_remaining_chip_bg)
                ));
                break;

            default:
                tvType.setBackgroundResource(R.drawable.bg_detail_status_neutral);
                tvType.setTextColor(ContextCompat.getColor(tvType.getContext(), R.color.detail_status_neutral_text));
                tvType.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(tvType.getContext(), R.color.detail_status_neutral_bg)
                ));
        }
    }
}
