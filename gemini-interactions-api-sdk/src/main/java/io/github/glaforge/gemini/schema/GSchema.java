/*
 * Copyright 2026 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.glaforge.gemini.schema;

import com.fasterxml.jackson.annotation.JsonClassDescription;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.OptBoolean;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Main entry point for defining Gemini JSON Schemas.
 * <p>
 * Provides static factory methods to create schemas fluently.
 * <p>
 * Example:
 * <pre>{@code
 * import static io.github.glaforge.gemini.schema.GSchema.*;
 *
 * Schema schema = obj()
 *     .str("name")
 *     .integer("age")
 *     .req("name");
 *
 * String json = GSchema.toJson(schema);
 * }</pre>
 */
public class GSchema {
    /** Private constructor to prevent instantiation. */
    private GSchema() {}
    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    // Factory methods

    /**
     * Creates a new string schema.
     * @return a new string schema.
     */
    public static StringSchema str() {
        return new StringSchema();
    }

    /**
     * Creates a new number schema.
     * @return a new number schema.
     */
    public static NumberSchema num() {
        return new NumberSchema();
    }

    /**
     * Creates a new integer schema.
     * @return a new integer schema.
     */
    public static NumberSchema integer() {
        return new NumberSchema().integer();
    }

    /**
     * Creates a new boolean schema.
     * @return a new boolean schema.
     */
    public static BooleanSchema bool() {
        return new BooleanSchema();
    }

    /**
     * Creates a new object schema.
     * @return a new object schema.
     */
    public static ObjectSchema obj() {
        return new ObjectSchema();
    }

    /**
     * Creates a new array schema.
     * @return a new array schema.
     */
    public static ArraySchema arr() {
        return new ArraySchema();
    }

    /**
     * Convert a schema to a JSON string.
     * @param schema The schema to convert.
     * @return The JSON string.
     */
    public static String toJson(Schema schema) {
        try {
            return MAPPER.writeValueAsString(schema.toMap());
        } catch (JacksonException e) {
            throw new RuntimeException("Failed to generate JSON schema", e);
        }
    }

    /**
     * Parse a JSON schema string back into a Schema object.
     * @param json The JSON schema string.
     * @return The Schema object.
     */
    @SuppressWarnings("unchecked")
    public static Schema fromJson(String json) {
        try {
            Map<String, Object> map = MAPPER.readValue(json, Map.class);
            return parseSchema(map);
        } catch (JacksonException e) {
            throw new RuntimeException("Failed to parse JSON schema", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static Schema parseSchema(Map<String, Object> map) {
        Object typeObj = map.get("type");
        String type = null;
        boolean nullable = false;

        if (typeObj instanceof String) {
            type = (String) typeObj;
        } else if (typeObj instanceof List) {
            List<String> types = (List<String>) typeObj;
            if (types.contains("null")) {
                nullable = true;
                for (String t : types) {
                    if (!"null".equals(t)) {
                        type = t;
                        break;
                    }
                }
            } else {
                type = types.get(0); // Fallback
            }
        }

        if (type == null) {
            throw new IllegalArgumentException("Schema type not found or unsupported: " + map);
        }

        Schema schema = null;
        switch (type) {
            case "string":
                schema = parseString(map);
                break;
            case "number":
            case "integer":
                schema = parseNumber(map, type);
                break;
            case "boolean":
                schema = new BooleanSchema();
                break;
            case "object":
                schema = parseObject(map);
                break;
            case "array":
                schema = parseArray(map);
                break;
            default:
                throw new IllegalArgumentException("Unsupported type: " + type);
        }

        if (nullable) {
            schema.nullable();
        }

        if (map.containsKey("description")) {
            schema.desc((String) map.get("description"));
        }
        if (map.containsKey("title")) {
            schema.title((String) map.get("title"));
        }

        return schema;
    }

    @SuppressWarnings("unchecked")
    private static StringSchema parseString(Map<String, Object> map) {
        StringSchema s = new StringSchema();
        if (map.containsKey("enum")) {
            List<String> enums = (List<String>) map.get("enum");
            s.enumValues(enums.toArray(new String[0]));
        }
        if (map.containsKey("format")) {
            s.format((String) map.get("format"));
        }
        return s;
    }

    @SuppressWarnings("unchecked")
    private static NumberSchema parseNumber(Map<String, Object> map, String type) {
        NumberSchema s = new NumberSchema();
        if ("integer".equals(type)) {
            s.integer();
        }
        if (map.containsKey("enum")) {
            List<Number> enums = (List<Number>) map.get("enum");
            double[] values = new double[enums.size()];
            for (int i = 0; i < enums.size(); i++) {
                values[i] = enums.get(i).doubleValue();
            }
            s.enumValues(values);
        }
        if (map.containsKey("minimum")) {
            s.min(((Number) map.get("minimum")).doubleValue());
        }
        if (map.containsKey("maximum")) {
            s.max(((Number) map.get("maximum")).doubleValue());
        }
        return s;
    }

    @SuppressWarnings("unchecked")
    private static ObjectSchema parseObject(Map<String, Object> map) {
        ObjectSchema s = new ObjectSchema();
        if (map.containsKey("properties")) {
            Map<String, Object> props = (Map<String, Object>) map.get("properties");
            for (Map.Entry<String, Object> entry : props.entrySet()) {
                s.prop(entry.getKey(), parseSchema((Map<String, Object>) entry.getValue()));
            }
        }
        if (map.containsKey("required")) {
            List<String> req = (List<String>) map.get("required");
            s.req(req.toArray(new String[0]));
        }
        if (map.containsKey("additionalProperties")) {
            Object ap = map.get("additionalProperties");
            if (ap instanceof Boolean) {
                s.addProps((Boolean) ap);
            } else if (ap instanceof Map) {
                s.addProps(parseSchema((Map<String, Object>) ap));
            }
        }
        return s;
    }

    @SuppressWarnings("unchecked")
    private static ArraySchema parseArray(Map<String, Object> map) {
        ArraySchema s = new ArraySchema();
        if (map.containsKey("items")) {
            s.items(parseSchema((Map<String, Object>) map.get("items")));
        }
        if (map.containsKey("prefixItems")) {
            List<Map<String, Object>> prefixItemsList = (List<Map<String, Object>>) map.get("prefixItems");
            Schema[] schemas = new Schema[prefixItemsList.size()];
            for (int i = 0; i < prefixItemsList.size(); i++) {
                schemas[i] = parseSchema(prefixItemsList.get(i));
            }
            s.prefixItems(schemas);
        }
        if (map.containsKey("minItems")) {
            s.minItems(((Number) map.get("minItems")).intValue());
        }
        if (map.containsKey("maxItems")) {
            s.maxItems(((Number) map.get("maxItems")).intValue());
        }
        return s;
    }
    /**
     * Generate a Schema from a Java Class (record, POJO, enum, array, or primitive).
     * <p>
     * Supports both SDK schema annotations ({@link Description}, {@link JsonSchema}) and
     * Jackson annotations ({@link JsonProperty}, {@link JsonPropertyDescription},
     * {@link JsonClassDescription}, {@link JsonIgnore}, {@link JsonIgnoreProperties},
     * and {@link JsonPropertyOrder}) on types, fields, record components, getter methods,
     * and enum constants.
     * <p>
     * Properties are optional by default and are added to {@code required} only when explicitly
     * marked via {@link JsonSchema#required()}, {@link JsonProperty#required()}, or
     * {@link JsonProperty#isRequired()}.
     *
     * @param clazz The class to generate schema from.
     * @return The generated Schema.
     */
    public static Schema fromClass(Class<?> clazz) {
        return fromType(clazz);
    }

    private static Schema fromType(Type type) {
        if (type instanceof Class<?>) {
            Class<?> clazz = (Class<?>) type;
            if (clazz == String.class) {
                return str();
            } else if (clazz == int.class || clazz == Integer.class ||
                       clazz == long.class || clazz == Long.class ||
                       clazz == short.class || clazz == Short.class ||
                       clazz == byte.class || clazz == Byte.class) {
                return integer();
            } else if (clazz == double.class || clazz == Double.class ||
                       clazz == float.class || clazz == Float.class) {
                return num();
            } else if (clazz == boolean.class || clazz == Boolean.class) {
                return bool();
            } else if (clazz.isEnum()) {
                return fromEnum(clazz);
            } else if (clazz.isArray()) {
                return arr().items(fromType(clazz.getComponentType()));
            } else {
                return fromObjectClass(clazz);
            }
        } else if (type instanceof ParameterizedType) {
            ParameterizedType pt = (ParameterizedType) type;
            Type rawType = pt.getRawType();
            if (rawType instanceof Class && Collection.class.isAssignableFrom((Class<?>) rawType)) {
                Type arg = pt.getActualTypeArguments()[0];
                return arr().items(fromType(arg));
            }
        }
        // Fallback or unknown
        return str().desc("Unknown type: " + type.getTypeName());
    }

    private static Schema fromEnum(Class<?> clazz) {
        Object[] constants = clazz.getEnumConstants();
        List<String> names = new ArrayList<>();
        if (constants != null) {
            for (Object constant : constants) {
                Field enumField = findEnumConstantField(clazz, (Enum<?>) constant);
                if (enumField != null) {
                    List<AnnotatedElement> elements = List.of(enumField);
                    if (isIgnored(elements)) {
                        continue;
                    }
                    String customName = resolveCustomName(elements);
                    if (customName != null) {
                        names.add(customName);
                        continue;
                    }
                }
                names.add(constant.toString());
            }
        }
        StringSchema schema = str().enumValues(names.toArray(new String[0]));
        applyTypeAnnotations(schema, clazz);
        return schema;
    }

    private static Field findEnumConstantField(Class<?> enumClass, Enum<?> constant) {
        try {
            return enumClass.getField(constant.name());
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    private static Schema fromObjectClass(Class<?> clazz) {
        Set<String> ignoredProperties = collectIgnoredProperties(clazz);
        List<PropertyEntry> entries = new ArrayList<>();

        if (clazz.isRecord()) {
            for (RecordComponent component : clazz.getRecordComponents()) {
                String javaName = component.getName();
                Field field = findDeclaredField(clazz, javaName);
                Method accessor = component.getAccessor();

                List<AnnotatedElement> elements = new ArrayList<>(3);
                if (field != null) {
                    elements.add(field);
                }
                elements.add(component);
                if (accessor != null) {
                    elements.add(accessor);
                }

                PropertyEntry entry = buildPropertyEntry(javaName, component.getGenericType(), elements, ignoredProperties);
                if (entry != null) {
                    entries.add(entry);
                }
            }
        } else {
            Set<String> seenJavaNames = new HashSet<>();
            Class<?> current = clazz;
            while (current != null && current != Object.class) {
                for (Field field : current.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                        continue;
                    }
                    String javaName = field.getName();
                    if (!seenJavaNames.add(javaName)) {
                        continue;
                    }

                    Method getter = findGetter(clazz, current, field);
                    List<AnnotatedElement> elements = new ArrayList<>(2);
                    elements.add(field);
                    if (getter != null) {
                        elements.add(getter);
                    }

                    PropertyEntry entry = buildPropertyEntry(javaName, field.getGenericType(), elements, ignoredProperties);
                    if (entry != null) {
                        entries.add(entry);
                    }
                }
                current = current.getSuperclass();
            }
        }

        List<PropertyEntry> orderedEntries = applyPropertyOrder(clazz, entries);

        ObjectSchema schema = obj();
        for (PropertyEntry entry : orderedEntries) {
            schema.prop(entry.jsonName(), entry.schema());
            if (entry.required()) {
                schema.req(entry.jsonName());
            }
        }
        applyTypeAnnotations(schema, clazz);
        return schema;
    }

    private static PropertyEntry buildPropertyEntry(
            String javaName,
            Type genericType,
            List<AnnotatedElement> elements,
            Set<String> ignoredProperties) {
        if (isIgnored(elements)) {
            return null;
        }

        String customName = resolveCustomName(elements);
        String jsonName = (customName != null) ? customName : javaName;

        if (ignoredProperties.contains(javaName) || ignoredProperties.contains(jsonName)) {
            return null;
        }

        Schema propSchema = fromType(genericType);
        applyMemberAnnotations(propSchema, elements);
        boolean required = isRequired(elements);

        return new PropertyEntry(javaName, jsonName, propSchema, required);
    }

    private static Field findDeclaredField(Class<?> clazz, String name) {
        try {
            return clazz.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    private record PropertyEntry(String javaName, String jsonName, Schema schema, boolean required) {}

    private static Set<String> collectIgnoredProperties(Class<?> clazz) {
        Set<String> ignored = new HashSet<>();
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            JsonIgnoreProperties annotation = current.getDeclaredAnnotation(JsonIgnoreProperties.class);
            if (annotation != null) {
                for (String name : annotation.value()) {
                    ignored.add(name);
                }
            }
            current = current.getSuperclass();
        }
        return ignored;
    }

    private static List<PropertyEntry> applyPropertyOrder(Class<?> clazz, List<PropertyEntry> entries) {
        JsonPropertyOrder order = findClassAnnotation(clazz, JsonPropertyOrder.class);
        if (order == null) {
            return entries;
        }

        String[] explicitOrder = order.value();
        List<PropertyEntry> remaining = new ArrayList<>(entries);
        List<PropertyEntry> ordered = new ArrayList<>(entries.size());

        if (explicitOrder.length > 0) {
            for (String targetName : explicitOrder) {
                for (int i = 0; i < remaining.size(); i++) {
                    PropertyEntry candidate = remaining.get(i);
                    if (candidate.jsonName().equals(targetName) || candidate.javaName().equals(targetName)) {
                        ordered.add(candidate);
                        remaining.remove(i);
                        break;
                    }
                }
            }
        }

        if (order.alphabetic()) {
            remaining.sort(Comparator.comparing(PropertyEntry::jsonName));
        }
        ordered.addAll(remaining);
        return ordered;
    }

    private static <A extends Annotation> A findClassAnnotation(Class<?> clazz, Class<A> annotationType) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            A annotation = current.getDeclaredAnnotation(annotationType);
            if (annotation != null) {
                return annotation;
            }
            current = current.getSuperclass();
        }
        return null;
    }

    private static Method findGetter(Class<?> concreteClass, Class<?> declaringClass, Field field) {
        String name = field.getName();
        if (name.isEmpty()) {
            return null;
        }
        String capitalized = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        List<String> candidateNames = new ArrayList<>(2);
        candidateNames.add("get" + capitalized);
        if (field.getType() == boolean.class || field.getType() == Boolean.class) {
            candidateNames.add("is" + capitalized);
        }

        for (String methodName : candidateNames) {
            Method method = findDeclaredNoArgMethod(concreteClass, methodName);
            if (method != null) {
                return method;
            }
            if (declaringClass != concreteClass) {
                method = findDeclaredNoArgMethod(declaringClass, methodName);
                if (method != null) {
                    return method;
                }
            }
        }
        return null;
    }

    private static Method findDeclaredNoArgMethod(Class<?> clazz, String methodName) {
        try {
            Method method = clazz.getDeclaredMethod(methodName);
            if (!Modifier.isStatic(method.getModifiers()) && !method.isSynthetic()) {
                return method;
            }
        } catch (NoSuchMethodException e) {
            // Method does not exist on this class
        }
        return null;
    }

    private static <A extends Annotation> A findAnnotation(List<AnnotatedElement> elements, Class<A> annotationType) {
        for (AnnotatedElement element : elements) {
            A annotation = element.getAnnotation(annotationType);
            if (annotation != null) {
                return annotation;
            }
        }
        return null;
    }

    private static boolean isIgnored(List<AnnotatedElement> elements) {
        JsonSchema jsonSchema = findAnnotation(elements, JsonSchema.class);
        if (jsonSchema != null && jsonSchema.ignore()) {
            return true;
        }
        JsonIgnore jsonIgnore = findAnnotation(elements, JsonIgnore.class);
        return jsonIgnore != null && jsonIgnore.value();
    }

    private static String resolveCustomName(List<AnnotatedElement> elements) {
        JsonSchema jsonSchema = findAnnotation(elements, JsonSchema.class);
        if (jsonSchema != null && !jsonSchema.name().isEmpty()) {
            return jsonSchema.name();
        }
        JsonProperty jsonProperty = findAnnotation(elements, JsonProperty.class);
        if (jsonProperty != null
                && !jsonProperty.value().isEmpty()
                && !JsonProperty.USE_DEFAULT_NAME.equals(jsonProperty.value())) {
            return jsonProperty.value();
        }
        return null;
    }

    private static boolean isRequired(List<AnnotatedElement> elements) {
        JsonSchema jsonSchema = findAnnotation(elements, JsonSchema.class);
        if (jsonSchema != null && jsonSchema.required()) {
            return true;
        }
        JsonProperty jsonProperty = findAnnotation(elements, JsonProperty.class);
        if (jsonProperty != null) {
            OptBoolean optRequired = jsonProperty.isRequired();
            if (optRequired == OptBoolean.TRUE) {
                return true;
            }
            if (optRequired == OptBoolean.DEFAULT && jsonProperty.required()) {
                return true;
            }
        }
        return false;
    }

    private static void applyTypeAnnotations(Schema schema, Class<?> clazz) {
        JsonClassDescription classDesc = clazz.getAnnotation(JsonClassDescription.class);
        if (classDesc != null && !classDesc.value().isEmpty()) {
            schema.desc(classDesc.value());
        }
        Description description = clazz.getAnnotation(Description.class);
        if (description != null && !description.value().isEmpty()) {
            schema.desc(description.value());
        }
        JsonSchema jsonSchema = clazz.getAnnotation(JsonSchema.class);
        if (jsonSchema != null) {
            applyJsonSchema(schema, jsonSchema);
        }
    }

    private static void applyMemberAnnotations(Schema schema, List<AnnotatedElement> elements) {
        JsonPropertyDescription propDesc = findAnnotation(elements, JsonPropertyDescription.class);
        if (propDesc != null && !propDesc.value().isEmpty()) {
            schema.desc(propDesc.value());
        }
        Description description = findAnnotation(elements, Description.class);
        if (description != null && !description.value().isEmpty()) {
            schema.desc(description.value());
        }
        JsonSchema jsonSchema = findAnnotation(elements, JsonSchema.class);
        if (jsonSchema != null) {
            applyJsonSchema(schema, jsonSchema);
        }
    }

    private static void applyJsonSchema(Schema schema, JsonSchema js) {
        if (!js.title().isEmpty()) {
            schema.title(js.title());
        }
        if (!js.description().isEmpty()) {
            schema.desc(js.description());
        }
        if (js.nullable()) {
            schema.nullable();
        }

        if (schema instanceof StringSchema stringSchema) {
            if (!js.format().isEmpty()) {
                stringSchema.format(js.format());
            }
            if (js.enumValues().length > 0) {
                stringSchema.enumValues(js.enumValues());
            }
        } else if (schema instanceof NumberSchema numberSchema) {
            if (!Double.isNaN(js.min())) {
                numberSchema.min(js.min());
            }
            if (!Double.isNaN(js.max())) {
                numberSchema.max(js.max());
            }
            if (js.enumValues().length > 0) {
                double[] values = new double[js.enumValues().length];
                for (int i = 0; i < js.enumValues().length; i++) {
                    try {
                        values[i] = Double.parseDouble(js.enumValues()[i]);
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException(
                                "Invalid numeric enum value '" + js.enumValues()[i] + "' in @JsonSchema", e);
                    }
                }
                numberSchema.enumValues(values);
            }
        } else if (schema instanceof ArraySchema arraySchema) {
            if (js.minItems() >= 0) {
                arraySchema.minItems(js.minItems());
            }
            if (js.maxItems() >= 0) {
                arraySchema.maxItems(js.maxItems());
            }
        } else if (schema instanceof ObjectSchema objectSchema) {
            if (js.additionalProperties() == JsonSchema.AdditionalProperties.TRUE) {
                objectSchema.addProps(true);
            } else if (js.additionalProperties() == JsonSchema.AdditionalProperties.FALSE) {
                objectSchema.addProps(false);
            }
        }
    }
}
