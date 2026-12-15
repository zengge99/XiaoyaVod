package com.github.catvod.bean;

import com.github.catvod.net.OkHttp;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.HashMap;
import java.util.Map;

public class DoubanParser {

    private static final HashMap<String, DoubanInfo> doubanCache = new HashMap<>();

    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36";

    public static DoubanInfo getDoubanInfo(String id, DoubanInfo info) {
        if (id == null || id.isEmpty()) {
            return info;
        }

        DoubanInfo cached = doubanCache.get(id);
        if (cached != null) {
            return cached;
        }

        try {
            JsonObject subject = fetch("movie", id);
            if (isEmpty(subject)) {
                subject = fetch("tv", id);
            }
            if (subject == null) {
                return info;
            }

            String year = getString(subject, "year");
            String region = joinPrimitive(subject, "countries");
            String type = joinPrimitive(subject, "genres");
            String rating = getRating(subject);
            if (rating == null) {
                rating = info.getRating();
            }

            info.setPlot(getString(subject, "intro"));
            info.setYear(year.isEmpty() ? info.getYear() : year);
            info.setRegion(region.isEmpty() ? info.getRegion() : region);
            info.setActors(joinName(subject, "actors"));
            info.setDirector(joinName(subject, "directors"));
            info.setType(type.isEmpty() ? info.getType() : type);
            info.setRating(rating);

            doubanCache.put(id, info);
            return info;
        } catch (Exception e) {
            return info;
        }
    }

    private static JsonObject fetch(String kind, String id) {
        String url = "https://m.douban.com/rexxar/api/v2/" + kind + "/" + id;
        Map<String, String> header = new HashMap<>();
        header.put("User-Agent", UA);
        header.put("Referer", "https://m.douban.com/" + kind + "/subject/" + id + "/");
        try {
            String body = OkHttp.string(url, header);
            if (body == null || body.trim().isEmpty()) {
                return null;
            }
            JsonElement element = JsonParser.parseString(body);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean isEmpty(JsonObject subject) {
        return subject == null || getString(subject, "title").isEmpty();
    }

    private static String getString(JsonObject subject, String key) {
        if (subject == null || !subject.has(key)) {
            return "";
        }
        JsonElement element = subject.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : "";
    }

    private static String joinPrimitive(JsonObject subject, String key) {
        if (subject == null || !subject.has(key) || !subject.get(key).isJsonArray()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (JsonElement element : subject.getAsJsonArray(key)) {
            if (element.isJsonPrimitive()) {
                if (builder.length() > 0) builder.append("/");
                builder.append(element.getAsString());
            }
        }
        return builder.toString();
    }

    private static String joinName(JsonObject subject, String key) {
        if (subject == null || !subject.has(key) || !subject.get(key).isJsonArray()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (JsonElement element : subject.getAsJsonArray(key)) {
            if (element.isJsonObject()) {
                String name = getString(element.getAsJsonObject(), "name");
                if (!name.isEmpty()) {
                    if (builder.length() > 0) builder.append("/");
                    builder.append(name);
                }
            }
        }
        return builder.toString();
    }

    private static String getRating(JsonObject subject) {
        if (subject == null || !subject.has("rating") || !subject.get("rating").isJsonObject()) {
            return null;
        }
        JsonObject rating = subject.getAsJsonObject("rating");
        if (!rating.has("value") || rating.get("value").isJsonNull()) {
            return null;
        }
        JsonElement value = rating.get("value");
        if (!value.isJsonPrimitive()) {
            return null;
        }
        try {
            if (value.getAsDouble() == 0d) {
                return null;
            }
        } catch (Exception ignored) {
        }
        return value.getAsString();
    }
}
