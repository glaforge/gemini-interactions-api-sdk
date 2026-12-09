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

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation for customizing JSON Schema generation when using {@link GSchema#fromClass(Class)}.
 * <p>
 * Can be placed on classes, records, enums, enum constants, fields, record components,
 * or getter methods to specify schema metadata and validation constraints.
 * <p>
 * Example:
 * <pre>{@code
 * @JsonSchema(
 *     title = "Recipe",
 *     description = "A cooking recipe",
 *     additionalProperties = JsonSchema.AdditionalProperties.FALSE
 * )
 * public record Recipe(
 *     @JsonSchema(name = "recipe_name", description = "The title of the recipe", required = true)
 *     String name,
 *     @JsonSchema(description = "Number of servings", min = 1, max = 20, required = true)
 *     int servings,
 *     @JsonSchema(description = "List of ingredients", minItems = 1, maxItems = 15)
 *     List<String> ingredients,
 *     @JsonSchema(description = "Creation timestamp", format = "date-time", nullable = true)
 *     String createdAt
 * ) {}
 * }</pre>
 *
 * @see Description
 * @see GSchema#fromClass(Class)
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.METHOD})
public @interface JsonSchema {

    /**
     * Custom property name in the generated JSON Schema (or custom value when placed on an enum constant).
     * When empty, falls back to Jackson's {@code @JsonProperty} value or the Java member name.
     *
     * @return the custom property or enum constant name, or empty string to use the default.
     */
    String name() default "";

    /**
     * The JSON Schema {@code title}.
     *
     * @return the schema title, or empty string if unset.
     */
    String title() default "";

    /**
     * The JSON Schema {@code description}.
     * Takes precedence over {@link Description} and Jackson's {@code @JsonPropertyDescription}
     * / {@code @JsonClassDescription} when non-empty.
     *
     * @return the schema description, or empty string if unset.
     */
    String description() default "";

    /**
     * Whether this property should be listed in the enclosing object's {@code required} array.
     *
     * @return {@code true} to mark the property as required.
     */
    boolean required() default false;

    /**
     * Whether this schema allows {@code null} values (serializes {@code type} as {@code ["<type>", "null"]}).
     *
     * @return {@code true} to mark the schema as nullable.
     */
    boolean nullable() default false;

    /**
     * Whether this field, property, or enum constant should be excluded from the generated schema.
     *
     * @return {@code true} to omit this member from the schema.
     */
    boolean ignore() default false;

    /**
     * String format constraint (for example, {@code "date-time"}, {@code "date"}, or {@code "time"}).
     * Applies to string schemas.
     *
     * @return the string format, or empty string if unset.
     */
    String format() default "";

    /**
     * Allowed enum values for string or numeric schemas.
     * For numeric schemas, each entry is parsed as a {@code double}.
     *
     * @return the allowed values, or an empty array if unset.
     */
    String[] enumValues() default {};

    /**
     * Minimum allowed value for number or integer schemas.
     * Leave as {@link Double#NaN} to omit the {@code minimum} constraint.
     *
     * @return the minimum value, or {@link Double#NaN} if unset.
     */
    double min() default Double.NaN;

    /**
     * Maximum allowed value for number or integer schemas.
     * Leave as {@link Double#NaN} to omit the {@code maximum} constraint.
     *
     * @return the maximum value, or {@link Double#NaN} if unset.
     */
    double max() default Double.NaN;

    /**
     * Minimum number of items for array schemas.
     * Negative values omit the {@code minItems} constraint.
     *
     * @return the minimum item count, or {@code -1} if unset.
     */
    int minItems() default -1;

    /**
     * Maximum number of items for array schemas.
     * Negative values omit the {@code maxItems} constraint.
     *
     * @return the maximum item count, or {@code -1} if unset.
     */
    int maxItems() default -1;

    /**
     * Controls the {@code additionalProperties} setting on object schemas.
     *
     * @return the {@code additionalProperties} setting, or {@link AdditionalProperties#UNSET} to omit it.
     */
    AdditionalProperties additionalProperties() default AdditionalProperties.UNSET;

    /**
     * Tri-state option for configuring {@code additionalProperties} on an object schema.
     */
    enum AdditionalProperties {
        /** Do not emit {@code additionalProperties} in the generated schema. */
        UNSET,
        /** Emit {@code "additionalProperties": true}. */
        TRUE,
        /** Emit {@code "additionalProperties": false}. */
        FALSE
    }
}
