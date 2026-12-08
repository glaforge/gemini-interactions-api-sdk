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

import io.github.glaforge.gemini.interactions.model.Config;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;

/**
 * Custom Jackson deserializer for {@link Config.ResponseFormat} supporting both single format
 * objects and arrays of multiple response formats (e.g. text + image).
 */
public class ResponseFormatDeserializer extends ValueDeserializer<Config.ResponseFormat> {

    /**
     * Default constructor.
     */
    public ResponseFormatDeserializer() {
        super();
    }

    @Override
    public Config.ResponseFormat deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
        if (p.currentToken() == JsonToken.START_ARRAY) {
            JsonNode arrayNode = ctxt.readTree(p);
            List<Config.ResponseFormat> formats = new ArrayList<>();
            for (JsonNode element : arrayNode) {
                formats.add(deserializeSingle(element, ctxt));
            }
            return new Config.ResponseFormatList(formats);
        }

        JsonNode node = ctxt.readTree(p);
        return deserializeSingle(node, ctxt);
    }

    private Config.ResponseFormat deserializeSingle(JsonNode node, DeserializationContext ctxt) throws JacksonException {
        String type = node.path("type").asString("");
        return switch (type) {
            case "text" -> ctxt.readTreeAsValue(node, Config.TextResponseFormat.class);
            case "image" -> ctxt.readTreeAsValue(node, Config.ImageResponseFormat.class);
            case "audio" -> ctxt.readTreeAsValue(node, Config.AudioResponseFormat.class);
            case "video" -> ctxt.readTreeAsValue(node, Config.VideoResponseFormat.class);
            default -> ctxt.reportInputMismatch(
                Config.ResponseFormat.class,
                "Unknown response_format type: '%s'",
                type
            );
        };
    }
}
