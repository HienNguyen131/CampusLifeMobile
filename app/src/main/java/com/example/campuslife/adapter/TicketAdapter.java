package com.example.campuslife.adapter;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.activity.TicketDetailActivity;
import com.example.campuslife.entity.ActivityRegistrationResponse;
import com.google.android.material.button.MaterialButton;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.TicketViewHolder> {

    private List<ActivityRegistrationResponse> tickets;

    public TicketAdapter(List<ActivityRegistrationResponse> tickets) {
        this.tickets = tickets;
    }

    public void updateData(List<ActivityRegistrationResponse> newData) {
        this.tickets = newData;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TicketViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ticket, parent, false);
        return new TicketViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TicketViewHolder holder, int position) {
        ActivityRegistrationResponse t = tickets.get(position);

        holder.tvTitle.setText(t.getActivityName());
        holder.tvDate.setText(fmtDateOnly(
                t.getActivityStartDate() != null ? t.getActivityStartDate() : t.getRegisteredDate()
        ));
        holder.tvLocation.setText(t.getActivityLocation());

        String scoreType = t.getScoreType();
        applyScoreTypeStyle(holder, scoreType);
        applyStatusStyle(holder, t.getStatus());

        if (t.isImportant()) {
            holder.flagImport.setText(R.string.ticketcode_badge_important);
            holder.flagImport.setVisibility(View.VISIBLE);
            holder.flagImport.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_remaining_chip_text));
            holder.flagImport.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_remaining_chip_bg)
            ));
        } else if (t.isMandatoryForFacultyStudents()) {
            holder.flagImport.setText(R.string.ticketcode_badge_mandatory);
            holder.flagImport.setVisibility(View.VISIBLE);
            holder.flagImport.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_status_open_text));
            holder.flagImport.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.detail_status_open_bg)
            ));
        } else {
            holder.flagImport.setVisibility(View.GONE);
        }


        holder.btnDetail.setOnClickListener(v -> {
            Intent i = new Intent(v.getContext(), TicketDetailActivity.class);
            i.putExtra("registration_id", t.getId());
            v.getContext().startActivity(i);
        });


    }

    @Override
    public int getItemCount() {
        return tickets.size();
    }

    private void applyScoreTypeStyle(@NonNull TicketViewHolder holder, String scoreType) {
        String label;
        int backgroundColor;
        int textColor;

        if (scoreType == null) {
            label = holder.itemView.getContext().getString(R.string.ticketcode_score_general);
            backgroundColor = R.color.feed_category_bg;
            textColor = R.color.feed_category_text;
        } else {
            switch (scoreType) {
                case "REN_LUYEN":
                    label = holder.itemView.getContext().getString(R.string.home_category_training);
                    backgroundColor = R.color.feed_category_bg;
                    textColor = R.color.feed_category_text;
                    break;
                case "CONG_TAC_XA_HOI":
                    label = holder.itemView.getContext().getString(R.string.home_category_social);
                    backgroundColor = R.color.detail_remaining_chip_bg;
                    textColor = R.color.detail_remaining_chip_text;
                    break;
                default:
                    label = holder.itemView.getContext().getString(R.string.home_category_business);
                    backgroundColor = R.color.detail_status_upcoming_bg;
                    textColor = R.color.detail_status_upcoming_text;
                    break;
            }
        }

        holder.flagCate.setText(label);
        holder.flagCate.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), textColor));
        holder.flagCate.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), backgroundColor)
        ));
    }

    private void applyStatusStyle(@NonNull TicketViewHolder holder, String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        String label = status == null
                ? holder.itemView.getContext().getString(R.string.ticketcode_status_unknown)
                : status;
        int backgroundColor = R.color.detail_status_neutral_bg;
        int textColor = R.color.detail_status_neutral_text;

        switch (normalized) {
            case "APPROVED":
                label = holder.itemView.getContext().getString(R.string.ticketcode_status_approved);
                backgroundColor = R.color.detail_status_upcoming_bg;
                textColor = R.color.detail_status_upcoming_text;
                break;
            case "ATTENDED":
                label = holder.itemView.getContext().getString(R.string.ticketcode_status_attended);
                backgroundColor = R.color.detail_status_open_bg;
                textColor = R.color.detail_status_open_text;
                break;
            case "CANCELLED":
            case "CANCELED":
                label = holder.itemView.getContext().getString(R.string.ticketcode_status_canceled);
                backgroundColor = R.color.detail_status_closed_bg;
                textColor = R.color.detail_status_closed_text;
                break;
        }

        holder.tvStatus.setText(label);
        holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), textColor));
        holder.tvStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), backgroundColor)
        ));
    }

    private String fmtDateOnly(String isoDateTime) {
        if (isoDateTime == null || isoDateTime.trim().isEmpty()) {
            return "";
        }

        String normalized = isoDateTime.trim().replace(" ", "T");
        try {
            LocalDateTime dt = LocalDateTime.parse(normalized);
            return dt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
        catch (Exception ignored) { }

        try {
            return OffsetDateTime.parse(normalized).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
        catch (Exception ignored) { }

        try {
            return ZonedDateTime.parse(normalized).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
        catch (Exception ignored) { }

        try {
            return LocalDate.parse(normalized).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
        catch (Exception ignored) { }

        return isoDateTime;
    }

    static class TicketViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate, tvStatus, tvLocation;
        MaterialButton flagCate, flagImport, btnDetail;

        public TicketViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            flagCate = itemView.findViewById(R.id.flagCate);
            flagImport = itemView.findViewById(R.id.flagImport);
            btnDetail = itemView.findViewById(R.id.btnDetail);

        }
    }
}

