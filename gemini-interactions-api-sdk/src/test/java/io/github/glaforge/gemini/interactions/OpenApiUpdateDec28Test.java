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

package io.github.glaforge.gemini.interactions;

import io.github.glaforge.gemini.interactions.model.Answer;
import io.github.glaforge.gemini.interactions.model.Content;
import io.github.glaforge.gemini.interactions.model.Content.Resolution;
import io.github.glaforge.gemini.interactions.model.Content.VideoContent;
import io.github.glaforge.gemini.interactions.model.Decision;
import io.github.glaforge.gemini.interactions.model.DecisionParams;
import io.github.glaforge.gemini.interactions.model.MediaProcessingConfiguration;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the December 28 OpenAPI specification updates:
 * {@link ModelOption#LYRIA_4}, {@link ModelOption#GEMINI_DECISION_2},
 * {@link MediaProcessingConfiguration#auto()} / {@link VideoContent} {@code "auto"} processing mode,
 * and updated {@link Answer} probability/confidence semantics.
 */
class OpenApiUpdateDec28Test {

    private final ObjectMapper mapper = JsonMapper.builder().build();

    @Test
    void testNewModelOptionConstantsAndActiveStatus() throws Exception {
        assertEquals("lyria-4", ModelOption.LYRIA_4);
        assertEquals("lyria-3.5", ModelOption.LYRIA_3_5);
        assertEquals("gemini-decision-2", ModelOption.GEMINI_DECISION_2);
        assertEquals("gemini-decision-1", ModelOption.GEMINI_DECISION_1);

        for (String fieldName : List.of("LYRIA_4", "LYRIA_3_5", "GEMINI_DECISION_2", "GEMINI_DECISION_1")) {
            Field field = ModelOption.class.getField(fieldName);
            assertFalse(
                field.isAnnotationPresent(Deprecated.class),
                "Expected ModelOption." + fieldName + " not to be @Deprecated"
            );
        }
    }

    @Test
    void testMediaProcessingConfigurationPresetsAndVideoAutoRoundTrip() throws Exception {
        MediaProcessingConfiguration staticCfg = MediaProcessingConfiguration.staticMode();
        assertTrue(staticCfg.isPreset());
        assertFalse(staticCfg.isCustom());
        assertEquals("static", staticCfg.preset());

        MediaProcessingConfiguration agenticCfg = MediaProcessingConfiguration.agentic();
        assertTrue(agenticCfg.isPreset());
        assertEquals("agentic", agenticCfg.preset());

        MediaProcessingConfiguration autoCfg = MediaProcessingConfiguration.auto();
        assertTrue(autoCfg.isPreset());
        assertFalse(autoCfg.isCustom());
        assertEquals("auto", autoCfg.preset());

        VideoContent video = new VideoContent(
            "video",
            null,
            "https://www.youtube.com/watch?v=9hE5-98ZeCg",
            "video/mp4",
            "auto_clip",
            Resolution.MEDIUM,
            MediaProcessingConfiguration.auto()
        );

        String json = mapper.writeValueAsString(video);
        JsonNode root = mapper.readTree(json);
        assertEquals("video", root.get("type").asString());
        assertEquals("auto", root.get("processing").asString());
        assertEquals("auto_clip", root.get("name").asString());

        Content parsed = mapper.readValue(json, Content.class);
        VideoContent parsedVideo = assertInstanceOf(VideoContent.class, parsed);
        assertNotNull(parsedVideo.processing());
        assertTrue(parsedVideo.processing().isPreset());
        assertEquals("auto", parsedVideo.processing().preset());
    }

    @Test
    void testDecisionParamsDefaultsToDecision2AndAllowsOverride() throws Exception {
        DecisionParams defaultParams = DecisionParams.builder()
            .input("Customer requests a refund.")
            .noul("is_refund", "Is this a refund request?")
            .build();
        assertEquals(ModelOption.GEMINI_DECISION_2, defaultParams.model());

        JsonNode defaultJson = mapper.readTree(mapper.writeValueAsString(defaultParams));
        assertEquals("gemini-decision-2", defaultJson.get("model").asString());

        DecisionParams explicitV1 = DecisionParams.builder()
            .model(ModelOption.GEMINI_DECISION_1)
            .input("Customer requests a refund.")
            .noul("is_refund", "Is this a refund request?")
            .build();
        assertEquals(ModelOption.GEMINI_DECISION_1, explicitV1.model());
    }

    @Test
    void testDecisionAnswerBoundaryProbabilitiesAndScoreConfidence() throws Exception {
        String json = """
            {
              "answers": {
                "certain_yes": { "type": "noul", "noul": 1.0, "confidence": 1.0 },
                "certain_no": { "type": "noul", "noul": 0.0, "confidence": 1.0 },
                "urgency": {
                  "type": "score",
                  "score": 1.9,
                  "legend": {
                    "0": "Routine inquiry, standard SLA.",
                    "1": "Time-sensitive issue needing same-day follow-up.",
                    "2": "Immediate escalation required for active production impact."
                  },
                  "probabilities": { "0": 0.01, "1": 0.08, "2": 0.91 },
                  "confidence": 0.82
                }
              }
            }
            """;

        Decision decision = mapper.readValue(json, Decision.class);

        Answer.NoulAnswer yes = decision.noulAnswer("certain_yes");
        assertNotNull(yes);
        assertEquals(1.0, yes.noul(), 1e-6);
        assertEquals(1.0, yes.yesProbability(), 1e-6);
        assertEquals(0.0, yes.noProbability(), 1e-6);
        assertEquals(1.0, yes.confidence(), 1e-6);

        Answer.NoulAnswer no = decision.noulAnswer("certain_no");
        assertNotNull(no);
        assertEquals(0.0, no.noul(), 1e-6);
        assertEquals(0.0, no.yesProbability(), 1e-6);
        assertEquals(1.0, no.noProbability(), 1e-6);
        assertEquals(1.0, no.confidence(), 1e-6);

        Answer.ScoreAnswer urgency = decision.scoreAnswer("urgency");
        assertNotNull(urgency);
        assertEquals(1.9, urgency.score(), 1e-6);
        assertEquals(0.82, urgency.confidence(), 1e-6);
        assertEquals("2", urgency.topLevelKey());
    }
}
