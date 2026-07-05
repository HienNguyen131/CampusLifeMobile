package com.example.campuslife.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.entity.ActivityRegistrationResponse;
import com.google.android.material.card.MaterialCardView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.DayViewHolder> {

    private final List<LocalDate> days;
    private final Map<String, List<ActivityRegistrationResponse>> eventMap;
    private final OnDayClickListener listener;
    private final LocalDate currentMonth;
    private LocalDate selectedDate;

    public interface OnDayClickListener {
        void onDayClick(LocalDate date, List<ActivityRegistrationResponse> events);
    }

    public CalendarAdapter(List<LocalDate> days,
                           Map<String, List<ActivityRegistrationResponse>> eventMap,
                           LocalDate currentMonth,
                           LocalDate selectedDate,
                           OnDayClickListener listener) {
        this.days = days;
        this.eventMap = eventMap;
        this.currentMonth = currentMonth;
        this.selectedDate = selectedDate;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.calendar_day_item, parent, false);
        return new DayViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        LocalDate date = days.get(position);

        holder.txtDayNumber.setText(String.valueOf(date.getDayOfMonth()));

        String key = date.toString();
        boolean hasEvents = eventMap.containsKey(key);
        boolean isSelected = date.equals(selectedDate);
        boolean isToday = date.equals(LocalDate.now());
        boolean isCurrentMonth = date.getMonth().equals(currentMonth.getMonth())
                && date.getYear() == currentMonth.getYear();

        holder.eventIndicator.setVisibility(hasEvents ? View.VISIBLE : View.GONE);
        holder.itemView.setAlpha(isCurrentMonth ? 1f : 0.42f);

        int cardColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_card_bg);
        int dayTextColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_title_text);
        int indicatorColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_accent);

        if (isSelected) {
            cardColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_accent);
            dayTextColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.white);
            indicatorColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.white);
        } else if (isToday) {
            cardColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_accent_soft);
            dayTextColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_header_title);
            indicatorColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.feed_accent);
        }

        holder.cardDay.setCardBackgroundColor(cardColor);
        holder.txtDayNumber.setTextColor(dayTextColor);
        holder.eventIndicator.setBackgroundTintList(ColorStateList.valueOf(indicatorColor));

        holder.itemView.setOnClickListener(v -> {
            selectedDate = date;
            notifyDataSetChanged();
            v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(70)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(110).start())
                    .start();
            List<ActivityRegistrationResponse> events = eventMap.getOrDefault(key, new ArrayList<>());
            listener.onDayClick(date, events);
        });
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardDay;
        TextView txtDayNumber;
        View eventIndicator;

        public DayViewHolder(@NonNull View itemView) {
            super(itemView);
            cardDay = itemView.findViewById(R.id.cardDay);
            txtDayNumber = itemView.findViewById(R.id.txtDayNumber);
            eventIndicator = itemView.findViewById(R.id.eventIndicator);
        }
    }
}
