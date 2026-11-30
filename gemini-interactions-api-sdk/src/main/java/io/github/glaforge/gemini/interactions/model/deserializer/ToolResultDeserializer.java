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

package io.github.glaforge.gemini.interactions.model.deserializer;

import io.github.glaforge.gemini.interactions.model.Content;
import io.github.glaforge.gemini.interactions.model.Tool;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;

/**
 * Custom Jackson deserializer for polymorphic tool result payloads
 * ({@code FunctionResultStep}, {@code McpServerToolResultStep}, and their streaming deltas),
 * supporting {@link String}, JSON objects ({@link Map}), and arrays of multimodal
 * {@link Content} items or {@link Tool.Function} definitions.
 */
public class ToolResultDeserializer extends ValueDeserializer<Object> {

    private static final Set<String> CONTENT_TYPES = Set.of(
        "text", "image", "audio", "document", "video", "thought"
    );

    /** Default constructor. */
    public ToolResultDeserializer() {
        super();
    }

    @Override
    public Object deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
        JsonNode node = ctxt.readTree(p);
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isArray()) {
            List<Object> items = new ArrayList<>();
            for (JsonNode element : node) {
                items.add(deserializeArrayElement(element, ctxt));
            }
            return items;
        }
        if (node.isObject()) {
            return ctxt.readTreeAsValue(node, Map.class);
        }
        return ctxt.readTreeAsValue(node, Object.class);
    }

    private Object deserializeArrayElement(JsonNode element, DeserializationContext ctxt) throws JacksonException {
        if (element != null && element.isObject() && element.has("type")) {
            String type = element.get("type").asText();
            if ("function".equals(type)) {
                return ctxt.readTreeAsValue(element, Tool.Function.class);
            }
            if (CONTENT_TYPES.contains(type)) {
                return ctxt.readTreeAsValue(element, Content.class);
            }
        }
        return ctxt.readTreeAsValue(element, Object.class);
    }
}
