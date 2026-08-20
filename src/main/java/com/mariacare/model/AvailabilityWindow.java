package com.mariacare.model;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record AvailabilityWindow(String days, int startMinutes, int endMinutes) {

    private static final Pattern PATTERN =
            Pattern.compile("(.+?)\\s+(\\d{1,2}):(\\d{2})-(\\d{1,2}):(\\d{2})");

    public static AvailabilityWindow parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return new AvailabilityWindow("", 0, 24 * 60);
        }
        Matcher matcher = PATTERN.matcher(raw.trim());
        if (!matcher.matches()) {
            return new AvailabilityWindow(raw, 0, 24 * 60);
        }
        int start = Integer.parseInt(matcher.group(2)) * 60 + Integer.parseInt(matcher.group(3));
        int end = Integer.parseInt(matcher.group(4)) * 60 + Integer.parseInt(matcher.group(5));
        return new AvailabilityWindow(matcher.group(1).trim(), start, end);
    }

    public static Integer parseClock(String hhmm) {
        if (hhmm == null || hhmm.isBlank()) {
            return null;
        }
        String[] parts = hhmm.trim().split(":");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Time must be HH:mm");
        }
        int hours = Integer.parseInt(parts[0]);
        int minutes = Integer.parseInt(parts[1]);
        return hours * 60 + minutes;
    }

    public boolean overlaps(Integer fromMinutes, Integer toMinutes) {
        if (fromMinutes == null && toMinutes == null) {
            return true;
        }
        int queryFrom = fromMinutes != null ? fromMinutes : 0;
        int queryTo = toMinutes != null ? toMinutes : 24 * 60;
        return startMinutes < queryTo && endMinutes > queryFrom;
    }
}
