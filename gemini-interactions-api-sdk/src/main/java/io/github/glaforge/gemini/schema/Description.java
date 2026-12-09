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
 * Shorthand annotation for specifying a JSON Schema {@code description} on a type,
 * field, record component, or getter method when generating schemas with
 * {@link GSchema#fromClass(Class)}.
 * <p>
 * Example:
 * <pre>{@code
 * @Description("A cooking recipe")
 * public record Recipe(
 *     @Description("The name of the recipe")
 *     String name,
 *     @Description("List of required ingredients")
 *     List<String> ingredients
 * ) {}
 * }</pre>
 * <p>
 * For additional schema constraints (such as {@code required}, {@code nullable},
 * {@code min}/{@code max}, {@code format}, or custom property names), use {@link JsonSchema}.
 *
 * @see JsonSchema
 * @see GSchema#fromClass(Class)
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.METHOD})
public @interface Description {

    /**
     * The JSON Schema description text.
     *
     * @return the description text.
     */
    String value();
}
