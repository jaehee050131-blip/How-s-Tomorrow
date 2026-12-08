package com.oss.project.link;

import com.oss.project.model.City;
import com.oss.project.model.WeatherCondition;
import com.oss.project.model.WeatherForecast;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

public final class WeatherLink {
    
    // The sender's message is optional and short (issue #34).
    public static final int MAX_MESSAGE_LENGTH = 40;
    
    private static final String MESSAGE_KEY = "msg";
    
    private WeatherLink() {
    }
    
    public static String create(WeatherForecast forecast) {
        return "/view"
            + "?city=" + forecast.city().getCode()
            + "&date=" + forecast.date()
            + "&weather=" + forecast.condition().getCode()
            + "&min=" + forecast.minTemp()
            + "&max=" + forecast.maxTemp();
    }
    
    // Same link as create(forecast), plus the message when there is one.
    public static String create(WeatherForecast forecast, String message) {
        String link = create(forecast);
        String text = normalizeMessage(message);
        if (text.isEmpty()) {
            return link;
        }
        // URLEncoder turns &, =, # and Korean text into %XX, so they cannot break the link.
        return link + "&" + MESSAGE_KEY + "=" + URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
    
    public static WeatherForecast read(Map<String, String> values) {
        City city = City.fromCode(required(values, "city"));
        LocalDate date = parseDate(required(values, "date"));
        WeatherCondition condition = WeatherCondition.fromCode(required(values, "weather"));
        int minTemp = Integer.parseInt(required(values, "min"));
        int maxTemp = Integer.parseInt(required(values, "max"));
        return new WeatherForecast(date, city, condition, minTemp, maxTemp);
    }
    
    // The message is optional: a link without one is still a valid link.
    // A hand-edited link with a too-long message is cut, not rejected.
    public static String readMessage(Map<String, String> values) {
        String text = normalizeMessage(values.get(MESSAGE_KEY));
        if (isTooLong(text)) {
            int end = text.offsetByCodePoints(0, MAX_MESSAGE_LENGTH);
            return text.substring(0, end).trim();
        }
        return text;
    }
    
    public static boolean isTooLong(String text) {
        return text.codePointCount(0, text.length()) > MAX_MESSAGE_LENGTH;
    }
    
    // One line, no control characters, no spaces at the ends.
    public static String normalizeMessage(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("\\s+", " ")
            .replaceAll("\\p{Cntrl}", "")
            .trim();
    }
    
    private static String required(Map<String, String> values, String name) {
        String value = values.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing link value: " + name);
        }
        return value;
    }
    
    private static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date in link: " + text, e);
        }
    }
}
