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

import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.SpeakerConfig;
import io.github.glaforge.gemini.interactions.model.Config.SpeechConfig;
import io.github.glaforge.gemini.interactions.model.Config.TextNormalization;
import io.github.glaforge.gemini.interactions.model.Content.AudioContent;
import io.github.glaforge.gemini.interactions.model.Content.DocumentContent;
import io.github.glaforge.gemini.interactions.model.Content.ImageContent;
import io.github.glaforge.gemini.interactions.model.Content.Resolution;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.Content.VideoContent;
import io.github.glaforge.gemini.interactions.model.CreateEnvironmentRequest;
import io.github.glaforge.gemini.interactions.model.CredentialReference;
import io.github.glaforge.gemini.interactions.model.Environment;
import io.github.glaforge.gemini.interactions.model.EnvironmentMode;
import io.github.glaforge.gemini.interactions.model.Events;
import io.github.glaforge.gemini.interactions.model.Events.DeltaType;
import io.github.glaforge.gemini.interactions.model.Events.FunctionResultDelta;
import io.github.glaforge.gemini.interactions.model.Events.McpServerToolResultDelta;
import io.github.glaforge.gemini.interactions.model.Events.StepDelta;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Step;
import io.github.glaforge.gemini.interactions.model.Step.FunctionResultStep;
import io.github.glaforge.gemini.interactions.model.Step.McpServerToolResultStep;
import io.github.glaforge.gemini.interactions.model.Tool.Function;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests verifying OpenAPI contract updates synced on Nov 30:
 * {@code CreateEnvironmentRequest.env}, {@code SpeakerConfig.text_normalization},
 * rich multimodal/{@code Function} tool result arrays, and optional {@code input} on {@code ModelInteractionParams}.
 */
class OpenApiUpdateNov30Test {

    private final ObjectMapper mapper = JsonMapper.builder().build();
    private MockWebServer mockServer;
    private GeminiInteractionsClient client;

    @BeforeEach
    void setUp() throws IOException {
        mockServer = new MockWebServer();
        mockServer.start();
        String baseUrl = mockServer.url("").toString();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        client = GeminiInteractionsClient.builder()
            .baseUrl(baseUrl)
            .apiKey("test-api-key")
            .build();
    }

    @AfterEach
    void tearDown() throws IOException {
        mockServer.shutdown();
    }

    @Test
    void testCreateEnvironmentRequestWithEnvAndCredentials() throws Exception {
        CreateEnvironmentRequest req = CreateEnvironmentRequest.builder()
            .mode(EnvironmentMode.ON_DEMAND)
            .env("DEBUG", "true")
            .envCredential("GH_TOKEN", "cred_123")
            .build();

        String json = mapper.writeValueAsString(req);
        JsonNode node = mapper.readTree(json);
        assertEquals("on_demand", node.get("mode").asText());
        assertEquals("true", node.get("env").get("DEBUG").asText());
        assertEquals("cred_123", node.get("env").get("GH_TOKEN").get("credential").asText());

        CreateEnvironmentRequest parsed = mapper.readValue(json, CreateEnvironmentRequest.class);
        assertNotNull(parsed.env());
        assertEquals("true", parsed.env().get("DEBUG"));

        // Verify map overload and CredentialReference
        CreateEnvironmentRequest mapReq = CreateEnvironmentRequest.builder()
            .env(Map.of("API_KEY", CredentialReference.of("cred_api")))
            .build();
        JsonNode mapNode = mapper.readTree(mapper.writeValueAsString(mapReq));
        assertEquals("cred_api", mapNode.get("env").get("API_KEY").get("credential").asText());

        // Verify backward-compatible 6-arg constructor omits env
        CreateEnvironmentRequest legacy = new CreateEnvironmentRequest(
            null, null, null, EnvironmentMode.ON_DEMAND, null, null
        );
        assertNull(legacy.env());
        assertFalse(mapper.readTree(mapper.writeValueAsString(legacy)).has("env"));

        // Verify client.createEnvironment sends env over HTTP
        mockServer.enqueue(new MockResponse()
            .setResponseCode(200)
            .addHeader("Content-Type", "application/json")
            .setBody("{\"id\":\"env_with_vars\",\"status\":\"active\",\"mode\":\"on_demand\"}"));

        Environment created = client.createEnvironment(req);
        assertEquals("env_with_vars", created.id());
        RecordedRequest httpReq = mockServer.takeRequest();
        JsonNode sentBody = mapper.readTree(httpReq.getBody().readUtf8());
        assertEquals("true", sentBody.get("env").get("DEBUG").asText());
        assertEquals("cred_123", sentBody.get("env").get("GH_TOKEN").get("credential").asText());
    }

    @Test
    void testSpeakerConfigTextNormalization() {
        SpeakerConfig multiSpeaker = SpeakerConfig.builder()
            .speakers(
                new SpeechConfig("Puck", "en-US", "Joe"),
                new SpeechConfig("Kore", "en-US", "Jane")
            )
            .mode("conversational")
            .textNormalization(TextNormalization.ENABLED)
            .build();

        GenerationConfig config = GenerationConfig.builder()
            .speechConfig(multiSpeaker)
            .build();

        String json = mapper.writeValueAsString(config);
        JsonNode node = mapper.readTree(json);
        JsonNode speechNode = node.get("structured_speech_config");
        assertEquals("conversational", speechNode.get("mode").asText());
        assertEquals("enabled", speechNode.get("text_normalization").asText());
        assertEquals(2, speechNode.get("speakers").size());

        GenerationConfig parsed = mapper.readValue(json, GenerationConfig.class);
        assertNotNull(parsed.speechConfig());
        assertTrue(parsed.speechConfig().isMultiSpeaker());
        assertEquals(TextNormalization.ENABLED, parsed.speechConfig().multiSpeakerConfig().textNormalization());
        assertEquals("conversational", parsed.speechConfig().multiSpeakerConfig().mode());
        assertEquals(2, parsed.speechConfig().multiSpeakerConfig().speakers().size());

        // SpeakerConfig with ONLY text_normalization (no speakers field) must still deserialize as SpeakerConfig
        SpeakerConfig normOnly = new SpeakerConfig(TextNormalization.DISABLED);
        GenerationConfig normOnlyConfig = GenerationConfig.builder()
            .speechConfig(normOnly)
            .build();

        String normOnlyJson = mapper.writeValueAsString(normOnlyConfig);
        JsonNode normOnlyNode = mapper.readTree(normOnlyJson);
        assertEquals("disabled", normOnlyNode.get("structured_speech_config").get("text_normalization").asText());
        assertFalse(normOnlyNode.get("structured_speech_config").has("speakers"));

        GenerationConfig parsedNormOnly = mapper.readValue(normOnlyJson, GenerationConfig.class);
        assertTrue(parsedNormOnly.speechConfig().isMultiSpeaker());
        assertEquals(TextNormalization.DISABLED, parsedNormOnly.speechConfig().multiSpeakerConfig().textNormalization());
        assertNull(parsedNormOnly.speechConfig().multiSpeakerConfig().speakers());

        // AUTO value and backward-compatible constructors omit text_normalization when unset
        SpeakerConfig autoConfig = new SpeakerConfig(List.of(new SpeechConfig("Kore", "en-US")), TextNormalization.AUTO);
        assertEquals("auto", mapper.readTree(mapper.writeValueAsString(autoConfig)).get("text_normalization").asText());

        SpeakerConfig legacyConversational = SpeakerConfig.conversational(new SpeechConfig("Puck", "en-US", "Host"));
        assertNull(legacyConversational.textNormalization());
        assertFalse(mapper.readTree(mapper.writeValueAsString(legacyConversational)).has("text_normalization"));
    }

    @Test
    void testRichToolResultArrayDeserialization() {
        List<Object> richItems = List.of(
            new TextContent("Summary text"),
            new ImageContent("https://example.com/chart.png", "image/png"),
            new AudioContent("https://example.com/clip.mp3", "audio/mpeg"),
            new DocumentContent("https://example.com/report.pdf", DocumentContent.APPLICATION_PDF),
            new VideoContent("video", null, "https://example.com/demo.mp4", "video/mp4", Resolution.MEDIUM),
            Function.builder()
                .name("dynamic_tool")
                .description("Dynamically discovered tool.")
                .parameters(Map.of("type", "object"))
                .build()
        );

        FunctionResultStep fnStep = new FunctionResultStep("function_result", "call_1", "fetch_media", false, richItems);
        String fnJson = mapper.writeValueAsString(fnStep);
        Step parsedFnStep = mapper.readValue(fnJson, Step.class);
        FunctionResultStep deserializedFn = assertInstanceOf(FunctionResultStep.class, parsedFnStep);
        List<?> fnResultList = assertInstanceOf(List.class, deserializedFn.result());
        assertEquals(6, fnResultList.size());
        assertEquals("Summary text", assertInstanceOf(TextContent.class, fnResultList.get(0)).text());
        assertEquals("https://example.com/chart.png", assertInstanceOf(ImageContent.class, fnResultList.get(1)).uri());
        assertEquals("https://example.com/clip.mp3", assertInstanceOf(AudioContent.class, fnResultList.get(2)).uri());
        assertEquals("https://example.com/report.pdf", assertInstanceOf(DocumentContent.class, fnResultList.get(3)).uri());
        assertEquals("https://example.com/demo.mp4", assertInstanceOf(VideoContent.class, fnResultList.get(4)).uri());
        assertEquals("dynamic_tool", assertInstanceOf(Function.class, fnResultList.get(5)).name());

        McpServerToolResultStep mcpStep = new McpServerToolResultStep(
            "mcp_server_tool_result", "mcp_1", "get_assets", "media_mcp", richItems
        );
        String mcpJson = mapper.writeValueAsString(mcpStep);
        McpServerToolResultStep deserializedMcp = assertInstanceOf(
            McpServerToolResultStep.class,
            mapper.readValue(mcpJson, Step.class)
        );
        List<?> mcpResultList = assertInstanceOf(List.class, deserializedMcp.result());
        assertEquals(6, mcpResultList.size());
        assertInstanceOf(AudioContent.class, mcpResultList.get(2));
        assertInstanceOf(DocumentContent.class, mcpResultList.get(3));
        assertInstanceOf(VideoContent.class, mcpResultList.get(4));
        assertInstanceOf(Function.class, mcpResultList.get(5));

        // Streaming deltas
        String deltaSse = """
            event: step.delta
            data: {"event_type":"step.delta","index":0,"delta":{"type":"function_result","call_id":"c1","name":"t1","result":[{"type":"audio","uri":"https://example.com/a.wav","mime_type":"audio/wav"},{"type":"function","name":"extra_fn","description":"Extra"}]}}

            event: step.delta
            data: {"event_type":"step.delta","index":1,"delta":{"type":"mcp_server_tool_result","call_id":"m1","name":"t2","server_name":"srv","result":[{"type":"document","uri":"https://example.com/d.pdf","mime_type":"application/pdf"},{"type":"video","uri":"https://example.com/v.mp4","mime_type":"video/mp4"}]}}

            event: done
            data: [DONE]
            """;

        mockServer.enqueue(new MockResponse()
            .setResponseCode(200)
            .addHeader("Content-Type", "text/event-stream")
            .setBody(deltaSse));

        List<Events> events = client.stream(
            ModelInteractionParams.builder()
                .model(ModelOption.GEMINI_4_NEON)
                .stream(true)
                .input("test")
                .build()
        ).toList();

        assertEquals(2, events.size());
        FunctionResultDelta fnDelta = assertInstanceOf(
            FunctionResultDelta.class,
            assertInstanceOf(StepDelta.class, events.get(0)).delta()
        );
        assertEquals(DeltaType.FUNCTION_RESULT, fnDelta.type());
        List<?> fnDeltaList = assertInstanceOf(List.class, fnDelta.result());
        assertInstanceOf(AudioContent.class, fnDeltaList.get(0));
        assertInstanceOf(Function.class, fnDeltaList.get(1));

        McpServerToolResultDelta mcpDelta = assertInstanceOf(
            McpServerToolResultDelta.class,
            assertInstanceOf(StepDelta.class, events.get(1)).delta()
        );
        assertEquals(DeltaType.MCP_SERVER_TOOL_RESULT, mcpDelta.type());
        List<?> mcpDeltaList = assertInstanceOf(List.class, mcpDelta.result());
        assertInstanceOf(DocumentContent.class, mcpDeltaList.get(0));
        assertInstanceOf(VideoContent.class, mcpDeltaList.get(1));

        // String and Map results remain preserved
        FunctionResultStep strStep = assertInstanceOf(
            FunctionResultStep.class,
            mapper.readValue(
                mapper.writeValueAsString(new FunctionResultStep("function_result", "c2", "ping", false, "pong")),
                Step.class
            )
        );
        assertEquals("pong", strStep.result());

        FunctionResultStep mapStep = assertInstanceOf(
            FunctionResultStep.class,
            mapper.readValue(
                mapper.writeValueAsString(new FunctionResultStep("function_result", "c3", "weather", false, Map.of("temp", 22))),
                Step.class
            )
        );
        Map<?, ?> resultMap = assertInstanceOf(Map.class, mapStep.result());
        assertEquals(22, ((Number) resultMap.get("temp")).intValue());
    }

    @Test
    void testModelInteractionParamsWithoutInput() {
        ModelInteractionParams resumeParams = ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_4_NEON)
            .continuationToken("opaque_continuation_tok")
            .build();

        assertNull(resumeParams.input());
        String json = mapper.writeValueAsString(resumeParams);
        JsonNode node = mapper.readTree(json);
        assertEquals("gemini-4-neon", node.get("model").asText());
        assertEquals("opaque_continuation_tok", node.get("continuation_token").asText());
        assertFalse(node.has("input"));

        ModelInteractionParams parsed = mapper.readValue(json, ModelInteractionParams.class);
        assertEquals(ModelOption.GEMINI_4_NEON, parsed.model());
        assertEquals("opaque_continuation_tok", parsed.continuationToken());
        assertNull(parsed.input());
    }
}
