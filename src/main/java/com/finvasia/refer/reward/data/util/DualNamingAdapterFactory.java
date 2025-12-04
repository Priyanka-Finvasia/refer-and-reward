package com.finvasia.refer.reward.data.util;
import com.google.gson.*;
import com.google.gson.internal.bind.ReflectiveTypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.util.HashMap;
import java.util.Map;

public class DualNamingAdapterFactory implements TypeAdapterFactory {

    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
        // Get the default adapter Gson would use
        TypeAdapter<T> delegate = gson.getDelegateAdapter(this, type);

        // Only apply to objects
        if (!(delegate instanceof ReflectiveTypeAdapterFactory.Adapter)) {
            return delegate;
        }

        return new TypeAdapter<T>() {
            @Override
            public void write(JsonWriter out, T value) throws java.io.IOException {
                delegate.write(out, value);
            }

            @Override
            public T read(JsonReader in) throws java.io.IOException {
                JsonObject jsonObject = JsonParser.parseReader(in).getAsJsonObject();
                Map<String, JsonElement> elements = new HashMap<>();

                // Copy all keys
                for (Map.Entry<String, JsonElement> entry : jsonObject.entrySet()) {
                    elements.put(entry.getKey(), entry.getValue());
                }

                // Try to add camelCase alternatives for snake_case
                Map<String, JsonElement> dualMap = new HashMap<>(elements);
                for (String key : elements.keySet()) {
                    if (key.contains("_")) {
                        String camelCase = toCamelCase(key);
                        if (!elements.containsKey(camelCase)) {
                            dualMap.put(camelCase, elements.get(key));
                        }
                    } else {
                        String snakeCase = toSnakeCase(key);
                        if (!elements.containsKey(snakeCase)) {
                            dualMap.put(snakeCase, elements.get(key));
                        }
                    }
                }

                JsonObject merged = new JsonObject();
                dualMap.forEach(merged::add);

                // Deserialize merged object
                return delegate.fromJsonTree(merged);
            }
        };
    }

    private String toCamelCase(String snake) {
        StringBuilder result = new StringBuilder();
        boolean upperNext = false;
        for (char c : snake.toCharArray()) {
            if (c == '_') {
                upperNext = true;
            } else if (upperNext) {
                result.append(Character.toUpperCase(c));
                upperNext = false;
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    private String toSnakeCase(String camel) {
        StringBuilder result = new StringBuilder();
        for (char c : camel.toCharArray()) {
            if (Character.isUpperCase(c)) {
                result.append('_').append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
