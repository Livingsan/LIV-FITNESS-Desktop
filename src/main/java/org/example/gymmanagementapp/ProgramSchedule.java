package org.example.gymmanagementapp;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;

/**
 * Represents a single weekly schedule slot within a Program.
 * Contains day of week (e.g. "Monday"), start time, end time, and optional slot-specific capacity.
 */
public class ProgramSchedule {

    private String dayOfWeek;   // e.g. "Monday", "Tuesday", etc.
    private String startTime;   // e.g. "06:00 PM" or "18:00"
    private String endTime;     // e.g. "07:00 PM" or "19:00"
    private int capacity;       // slot-specific capacity, defaults to 15 or parent capacity

    public ProgramSchedule() {
        this("Monday", "06:00 PM", "07:00 PM", 15);
    }

    public ProgramSchedule(String dayOfWeek, String startTime, String endTime) {
        this(dayOfWeek, startTime, endTime, 15);
    }

    public ProgramSchedule(String dayOfWeek, String startTime, String endTime, int capacity) {
        this.dayOfWeek = dayOfWeek != null ? dayOfWeek.trim() : "Monday";
        this.startTime = startTime != null ? startTime.trim() : "06:00 PM";
        this.endTime = endTime != null ? endTime.trim() : "07:00 PM";
        this.capacity = capacity > 0 ? capacity : 15;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(String dayOfWeek) {
        this.dayOfWeek = dayOfWeek != null ? dayOfWeek.trim() : "Monday";
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime != null ? startTime.trim() : "06:00 PM";
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime != null ? endTime.trim() : "07:00 PM";
    }

    public int getCapacity() {
        return capacity > 0 ? capacity : 15;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity > 0 ? capacity : 15;
    }

    /**
     * Formats slot as "06:00 PM - 07:00 PM".
     */
    public String getTimeRange() {
        return (startTime != null ? startTime : "") + " - " + (endTime != null ? endTime : "");
    }

    /**
     * Formats schedule as "Monday 06:00 PM - 07:00 PM".
     */
    public String getFormatted() {
        return getDayOfWeek() + " " + getTimeRange();
    }

    /**
     * Parse standard 12-hour (with colon or dot) or 24-hour time string into LocalTime.
     */
    public static LocalTime parseTime(String timeStr) {
        if (timeStr == null || timeStr.isBlank()) return null;
        String cleaned = timeStr.trim().toUpperCase(Locale.ENGLISH);

        // Normalize dots used as time separators (e.g. "8.00 AM" -> "8:00 AM", "08.00" -> "08:00")
        if (cleaned.contains(".") && (cleaned.contains("AM") || cleaned.contains("PM") || cleaned.matches(".*\\d+\\.\\d+.*"))) {
            cleaned = cleaned.replace('.', ':');
        }

        // Try common formats
        String[] patterns = {
                "hh:mm a", "h:mm a", "hh:mma", "h:mma",
                "HH:mm", "H:mm", "HH:mm:ss"
        };
        for (String pattern : patterns) {
            try {
                return LocalTime.parse(cleaned, DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH));
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    /**
     * Formats a time string into canonical 12-hour "hh:mm a" format (e.g., "08:00 AM").
     */
    public static String formatCanonicalTime(String timeStr) {
        LocalTime parsed = parseTime(timeStr);
        if (parsed != null) {
            return parsed.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH));
        }
        return timeStr != null ? timeStr.trim() : "";
    }

    /**
     * Validates that start time is strictly before end time.
     */
    public boolean isValidTimeRange() {
        LocalTime start = parseTime(startTime);
        LocalTime end = parseTime(endTime);
        if (start == null || end == null) return false;
        return start.isBefore(end);
    }

    /**
     * Checks if this schedule overlaps with another schedule on the same weekday.
     */
    public boolean overlapsWith(ProgramSchedule other) {
        if (other == null) return false;
        if (!this.dayOfWeek.equalsIgnoreCase(other.dayOfWeek)) return false;

        LocalTime s1 = parseTime(this.startTime);
        LocalTime e1 = parseTime(this.endTime);
        LocalTime s2 = parseTime(other.startTime);
        LocalTime e2 = parseTime(other.endTime);

        if (s1 == null || e1 == null || s2 == null || e2 == null) {
            return this.getTimeRange().equalsIgnoreCase(other.getTimeRange());
        }

        // Exact match or strict interval overlap: [s1, e1) and [s2, e2) overlap if s1 < e2 && s2 < e1
        return s1.isBefore(e2) && s2.isBefore(e1);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProgramSchedule that = (ProgramSchedule) o;
        if (!dayOfWeek.equalsIgnoreCase(that.dayOfWeek)) return false;
        LocalTime s1 = parseTime(this.startTime);
        LocalTime e1 = parseTime(this.endTime);
        LocalTime s2 = parseTime(that.startTime);
        LocalTime e2 = parseTime(that.endTime);
        if (s1 != null && e1 != null && s2 != null && e2 != null) {
            return s1.equals(s2) && e1.equals(e2);
        }
        return getTimeRange().equalsIgnoreCase(that.getTimeRange());
    }

    @Override
    public int hashCode() {
        LocalTime s = parseTime(this.startTime);
        LocalTime e = parseTime(this.endTime);
        if (s != null && e != null) {
            return Objects.hash(dayOfWeek.toLowerCase(Locale.ENGLISH), s, e);
        }
        return Objects.hash(dayOfWeek.toLowerCase(Locale.ENGLISH), getTimeRange().toLowerCase(Locale.ENGLISH));
    }

    @Override
    public String toString() {
        return getFormatted();
    }
}
