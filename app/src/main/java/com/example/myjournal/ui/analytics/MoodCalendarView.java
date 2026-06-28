package com.example.myjournal.ui.analytics;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class MoodCalendarView extends View {

    private Paint cellPaint;
    private Paint textPaint;
    private Paint headerPaint;

    private Map<String, String> moodData = new HashMap<>();
    private int year;
    private int month;

    private static final String[] DAY_LABELS = {"S", "M", "T", "W", "T", "F", "S"};
    private static final int CELL_PADDING_DP = 3;
    private float cellPadding;

    public MoodCalendarView(Context context) {
        super(context);
        init();
    }

    public MoodCalendarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MoodCalendarView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        cellPadding = CELL_PADDING_DP * getResources().getDisplayMetrics().density;

        cellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#2F3A30"));
        textPaint.setTextAlign(Paint.Align.CENTER);

        headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerPaint.setColor(Color.parseColor("#999999"));
        headerPaint.setTextAlign(Paint.Align.CENTER);

        Calendar calendar = Calendar.getInstance();
        year = calendar.get(Calendar.YEAR);
        month = calendar.get(Calendar.MONTH);
    }

    public void setMonthData(int year, int month, Map<String, String> moodData) {
        this.year = year;
        this.month = month;
        this.moodData = moodData != null ? moodData : new HashMap<>();
        invalidate();
        requestLayout();
    }

    private int getMoodColor(String mood) {
        if (mood == null) return Color.parseColor("#F0F0F0");
        switch (mood.toLowerCase()) {
            case "happy":    return Color.parseColor("#FFD700");
            case "calm":     return Color.parseColor("#87CEEB");
            case "sad":      return Color.parseColor("#A0AEC0");
            case "anxious":  return Color.parseColor("#FC8181");
            case "excited":  return Color.parseColor("#F6AD55");
            case "grateful": return Color.parseColor("#9AE6B4");
            case "neutral":  return Color.parseColor("#CBD5E0");
            default:         return Color.parseColor("#F0F0F0");
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width == 0) width = 700;

        float cellSize = (width - cellPadding * 16) / 7f;
        float headerHeight = cellSize * 0.7f + cellPadding * 2;

        Calendar cal = Calendar.getInstance();
        cal.set(year, month, 1);
        int firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1;
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int rows = (int) Math.ceil((firstDayOfWeek + daysInMonth) / 7.0);

        int height = (int) (headerHeight + rows * (cellSize + cellPadding) + cellPadding * 2);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        float cellSize = (width - cellPadding * 16) / 7f;
        float headerHeight = cellSize * 0.7f + cellPadding * 2;

        // Draw day-of-week headers
        headerPaint.setTextSize(cellSize * 0.38f);
        for (int i = 0; i < 7; i++) {
            float cx = cellPadding + i * (cellSize + cellPadding) + cellSize / 2f;
            float cy = headerHeight * 0.7f;
            canvas.drawText(DAY_LABELS[i], cx, cy, headerPaint);
        }

        // Get first day info
        Calendar cal = Calendar.getInstance();
        cal.set(year, month, 1);
        int firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1; // 0=Sun
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        textPaint.setTextSize(cellSize * 0.38f);

        for (int day = 1; day <= daysInMonth; day++) {
            int position = firstDayOfWeek + day - 1;
            int row = position / 7;
            int col = position % 7;

            float left = cellPadding + col * (cellSize + cellPadding);
            float top = headerHeight + cellPadding + row * (cellSize + cellPadding);
            float right = left + cellSize;
            float bottom = top + cellSize;

            String dateKey = String.format("%04d-%02d-%02d", year, month + 1, day);
            String mood = moodData.get(dateKey);

            cellPaint.setColor(getMoodColor(mood));
            RectF rect = new RectF(left, top, right, bottom);
            float cornerRadius = cellSize * 0.2f;
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, cellPaint);

            // Draw day number
            float textX = left + cellSize / 2f;
            float textY = top + cellSize / 2f - (textPaint.descent() + textPaint.ascent()) / 2f;

            if (mood != null) {
                textPaint.setColor(Color.parseColor("#2F3A30"));
            } else {
                textPaint.setColor(Color.parseColor("#AAAAAA"));
            }
            canvas.drawText(String.valueOf(day), textX, textY, textPaint);
        }
    }
}
