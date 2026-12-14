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

package io.github.glaforge.gemini.interactions.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.glaforge.gemini.interactions.model.deserializer.CacheControlDeserializer;
import io.github.glaforge.gemini.interactions.model.deserializer.CacheControlSerializer;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;

/**
 * Type-safe configuration for request-level prefix caching controls, representing either
 * a mode string (e.g. {@code "off"}) or a {@link RequestCacheControl} object.
 *
 * @param mode   The cache control mode string (e.g. {@code "off"}), or null if configured via config.
 * @param config The structured {@link RequestCacheControl} object, or null if using a mode string.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonSerialize(using = CacheControlSerializer.class)
@JsonDeserialize(using = CacheControlDeserializer.class)
public record CacheControl(
    String mode,
    RequestCacheControl config
) {
    /**
     * Creates a {@link CacheControl} with a mode string (e.g. {@code "off"}).
     *
     * @param mode The cache control mode string.
     * @return A CacheControl instance.
     */
    public static CacheControl of(String mode) {
        return new CacheControl(mode, null);
    }

    /**
     * Creates a {@link CacheControl} with a structured {@link RequestCacheControl}.
     *
     * @param config The structured cache control configuration.
     * @return A CacheControl instance.
     */
    public static CacheControl of(RequestCacheControl config) {
        return new CacheControl(null, config);
    }

    /**
     * Creates a {@link CacheControl} from an arbitrary object ({@link CacheControl}, {@link String},
     * {@link RequestCacheControl}, or {@link RequestCacheControl.Mode}).
     *
     * @param cacheControl The cache control object.
     * @return A CacheControl instance, or null if input is null.
     */
    public static CacheControl of(Object cacheControl) {
        if (cacheControl == null) {
            return null;
        }
        if (cacheControl instanceof CacheControl cc) {
            return cc;
        }
        if (cacheControl instanceof String s) {
            return of(s);
        }
        if (cacheControl instanceof RequestCacheControl rcc) {
            return of(rcc);
        }
        if (cacheControl instanceof RequestCacheControl.Mode m) {
            return of(new RequestCacheControl(m));
        }
        throw new IllegalArgumentException("Unsupported cache control type: " + cacheControl.getClass());
    }

    /**
     * Creates a {@link CacheControl} disabling cache writes for this turn ({@code "off"}).
     *
     * @return A CacheControl with mode {@code "off"}.
     */
    public static CacheControl off() {
        return of("off");
    }

    /**
     * Returns true if this cache control is represented as a simple mode string.
     *
     * @return true if mode is non-null.
     */
    public boolean isMode() {
        return mode != null;
    }

    /**
     * Returns true if this cache control is represented as a structured {@link RequestCacheControl}.
     *
     * @return true if config is non-null.
     */
    public boolean isConfig() {
        return config != null;
    }

    /**
     * Returns the underlying value (either {@link String} mode or {@link RequestCacheControl} config).
     *
     * @return The underlying value.
     */
    public Object value() {
        return mode != null ? mode : config;
    }
}
