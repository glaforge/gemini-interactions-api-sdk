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

import io.github.glaforge.gemini.interactions.model.Agent;
import io.github.glaforge.gemini.interactions.model.AgentTemplate;
import io.github.glaforge.gemini.interactions.model.AgentTool;
import io.github.glaforge.gemini.interactions.model.CacheControl;
import io.github.glaforge.gemini.interactions.model.Config.AntigravityAgentConfig;
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Content.WordInfo;
import io.github.glaforge.gemini.interactions.model.EnvironmentConfig;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ListAgentTemplatesResponse;
import io.github.glaforge.gemini.interactions.model.ListAgentsResponse;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.RequestCacheControl;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the December 14 OpenAPI specification updates:
 * {@link ModelOption#GEMINI_TRANSCRIBE_1}, {@link WordInfo#languageCode()},
 * {@link GenerationConfig#streamFunctionCallArguments()}, {@link CacheControl} / {@link RequestCacheControl},
 * {@link Agent} updates ({@code environment}, {@code environmentId}, {@code template}, {@code updateAgent},
 * {@code listAgents} template filter), and {@link AgentTemplate} CRUD operations.
 */
class OpenApiUpdateDec14Test {

    private ObjectMapper mapper;
    private MockWebServer mockServer;
    private GeminiInteractionsClient client;

    @BeforeEach
    void setUp() throws IOException {
        mapper = JsonMapper.builder().build();
        mockServer = new MockWebServer();
        mockServer.start();
        client = GeminiInteractionsClient.builder()
            .apiKey("test-api-key")
            .baseUrl(mockServer.url("/").toString().replaceAll("/$", ""))
            .build();
    }

    @AfterEach
    void tearDown() throws IOException {
        mockServer.shutdown();
    }

    @Test
    void testGeminiTranscribe1Constant() {
        assertEquals("gemini-transcribe-1", ModelOption.GEMINI_TRANSCRIBE_1);
    }

    @Test
    void testWordInfoLanguageCodeAndBackwardCompatibleConstructor() throws Exception {
        WordInfo word = new WordInfo("word_info", 0, 4, "0.1s", "0.4s", "Hola", "spk_1", "es");
        String json = mapper.writeValueAsString(word);
        JsonNode root = mapper.readTree(json);
        assertEquals("word_info", root.get("type").asString());
        assertEquals("es", root.get("language_code").asString());

        WordInfo parsed = mapper.readValue(json, WordInfo.class);
        assertEquals("es", parsed.languageCode());
        assertEquals("spk_1", parsed.speaker());
        assertEquals("Hola", parsed.text());

        WordInfo legacy = new WordInfo("word_info", 0, 5, "0s", "0.5s", "Hello", "spk_1");
        assertNull(legacy.languageCode());
    }

    @Test
    void testGenerationConfigStreamFunctionCallArguments() throws Exception {
        GenerationConfig config = GenerationConfig.builder()
            .streamFunctionCallArguments(true)
            .build();

        String json = mapper.writeValueAsString(config);
        JsonNode root = mapper.readTree(json);
        assertTrue(root.get("stream_function_call_arguments").asBoolean());

        GenerationConfig parsed = mapper.readValue(json, GenerationConfig.class);
        assertEquals(Boolean.TRUE, parsed.streamFunctionCallArguments());
    }

    @Test
    void testCacheControlStringAndObjectRoundTrip() throws Exception {
        ModelInteractionParams stringForm = ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_3_8_FLASH)
            .input("Hello")
            .cacheControlOff()
            .build();

        String stringJson = mapper.writeValueAsString(stringForm);
        JsonNode stringRoot = mapper.readTree(stringJson);
        assertEquals("off", stringRoot.get("cache_control").asString());

        ModelInteractionParams parsedString = mapper.readValue(stringJson, ModelInteractionParams.class);
        assertNotNull(parsedString.cacheControl());
        assertTrue(parsedString.cacheControl().isMode());
        assertFalse(parsedString.cacheControl().isConfig());
        assertEquals("off", parsedString.cacheControl().mode());

        ModelInteractionParams objectForm = ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_3_8_FLASH)
            .input("Hello")
            .cacheControl(RequestCacheControl.off())
            .build();

        String objectJson = mapper.writeValueAsString(objectForm);
        JsonNode objectRoot = mapper.readTree(objectJson);
        assertEquals("off", objectRoot.get("cache_control").get("mode").asString());

        ModelInteractionParams parsedObject = mapper.readValue(objectJson, ModelInteractionParams.class);
        assertNotNull(parsedObject.cacheControl());
        assertTrue(parsedObject.cacheControl().isConfig());
        assertFalse(parsedObject.cacheControl().isMode());
        assertEquals(RequestCacheControl.Mode.OFF, parsedObject.cacheControl().config().mode());

        Interaction interactionString = mapper.readValue("""
            {"id":"int_1","status":"completed","cache_control":"off"}
            """, Interaction.class);
        assertTrue(interactionString.cacheControl().isMode());
        assertEquals("off", interactionString.cacheControl().mode());

        Interaction interactionObject = mapper.readValue("""
            {"id":"int_2","status":"completed","cache_control":{"mode":"off"}}
            """, Interaction.class);
        assertTrue(interactionObject.cacheControl().isConfig());
        assertEquals(RequestCacheControl.Mode.OFF, interactionObject.cacheControl().config().mode());
    }

    @Test
    void testAgentNewFieldsAndUpdateAndListWithTemplate() throws Exception {
        Agent agent = Agent.builder()
            .id("my-video-agent")
            .description("Video helper")
            .baseAgent(ModelOption.ANTIGRAVITY_PREVIEW_09_2026)
            .environment(EnvironmentConfig.builder().network("none").build())
            .template("video-agent@v1")
            .build();

        String json = mapper.writeValueAsString(agent);
        JsonNode root = mapper.readTree(json);
        assertEquals("video-agent@v1", root.get("template").asString());
        assertEquals("none", root.get("environment").get("network").asString());

        mockServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("""
                {
                  "id": "my-video-agent",
                  "description": "Updated description",
                  "base_agent": "antigravity-preview-09-2026",
                  "environment_id": "env_999",
                  "template": "video-agent@latest"
                }
                """));

        Agent updated = client.updateAgent(
            "my-video-agent",
            Agent.builder().description("Updated description").template("video-agent@latest").build(),
            "description,template"
        );
        assertEquals("my-video-agent", updated.id());
        assertEquals("Updated description", updated.description());
        assertEquals("env_999", updated.environmentId());
        assertEquals("video-agent@latest", updated.template());

        RecordedRequest patchReq = mockServer.takeRequest();
        assertEquals("PATCH", patchReq.getMethod());
        assertEquals("/v1beta/agents/my-video-agent?update_mask=description%2Ctemplate", patchReq.getPath());

        mockServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("""
                {
                  "agents": [
                    {
                      "id": "agent-from-tpl",
                      "template": "video-agent@v1",
                      "environment_id": "env_123"
                    }
                  ],
                  "next_page_token": "next-1"
                }
                """));

        ListAgentsResponse listed = client.listAgents(10, "tok-0", "projects/p/locations/us", "video-agent@v1");
        assertEquals(1, listed.agents().size());
        assertEquals("video-agent@v1", listed.agents().get(0).template());
        assertEquals("env_123", listed.agents().get(0).environmentId());

        RecordedRequest listReq = mockServer.takeRequest();
        assertEquals("GET", listReq.getMethod());
        assertEquals("/v1beta/agents?page_size=10&page_token=tok-0&parent=projects%2Fp%2Flocations%2Fus&template=video-agent%40v1", listReq.getPath());
    }

    @Test
    void testAgentTemplateCrudOperations() throws Exception {
        mockServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("""
                {
                  "id": "video-agent@v1",
                  "base_agent": "antigravity-preview-09-2026",
                  "system_instruction": "Process videos",
                  "description": "Video template",
                  "create_time": "2026-12-14T10:00:00Z"
                }
                """));

        AgentTemplate toCreate = AgentTemplate.builder()
            .id("video-agent")
            .baseAgent(ModelOption.ANTIGRAVITY_PREVIEW_09_2026)
            .systemInstruction("Process videos")
            .environment(EnvironmentConfig.builder().network("none").build())
            .tools(new AgentTool.CodeExecution())
            .description("Video template")
            .agentConfig(AntigravityAgentConfig.builder().maxTotalTokens(50000L).build())
            .fromAgent("existing-agent")
            .build();

        AgentTemplate created = client.createAgentTemplate(toCreate);
        assertEquals("video-agent@v1", created.id());
        assertEquals(Instant.parse("2026-12-14T10:00:00Z"), created.createTime());

        RecordedRequest createReq = mockServer.takeRequest();
        assertEquals("POST", createReq.getMethod());
        assertEquals("/v1beta/agents/templates", createReq.getPath());
        JsonNode createBody = mapper.readTree(createReq.getBody().readUtf8());
        assertEquals("existing-agent", createBody.get("from_agent").asString());
        assertEquals("none", createBody.get("environment").get("network").asString());

        mockServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("""
                {"id": "video-agent@v1", "description": "Video template"}
                """));
        AgentTemplate fetched = client.getAgentTemplate("video-agent@v1");
        assertEquals("video-agent@v1", fetched.id());
        RecordedRequest getReq = mockServer.takeRequest();
        assertEquals("GET", getReq.getMethod());
        assertEquals("/v1beta/agents/templates/video-agent@v1", getReq.getPath());

        mockServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("""
                {
                  "agent_templates": [
                    {"id": "video-agent@v1", "description": "Video template"}
                  ],
                  "next_page_token": "tpl-next"
                }
                """));
        ListAgentTemplatesResponse listResp = client.listAgentTemplates(20, "tpl-start");
        assertEquals(1, listResp.agentTemplates().size());
        assertEquals("video-agent@v1", listResp.agentTemplates().get(0).id());
        assertEquals("tpl-next", listResp.nextPageToken());
        RecordedRequest listReq = mockServer.takeRequest();
        assertEquals("GET", listReq.getMethod());
        assertEquals("/v1beta/agents/templates?page_size=20&page_token=tpl-start", listReq.getPath());

        mockServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("""
                {"id": "video-agent@v2", "system_instruction": "Updated instruction"}
                """));
        AgentTemplate updated = client.updateAgentTemplate(
            "video-agent",
            AgentTemplate.builder().systemInstruction("Updated instruction").build(),
            "system_instruction"
        );
        assertEquals("video-agent@v2", updated.id());
        assertEquals("Updated instruction", updated.systemInstruction());
        RecordedRequest patchReq = mockServer.takeRequest();
        assertEquals("PATCH", patchReq.getMethod());
        assertEquals("/v1beta/agents/templates/video-agent?update_mask=system_instruction", patchReq.getPath());

        mockServer.enqueue(new MockResponse().setResponseCode(204));
        client.deleteAgentTemplate("video-agent");
        RecordedRequest deleteReq = mockServer.takeRequest();
        assertEquals("DELETE", deleteReq.getMethod());
        assertEquals("/v1beta/agents/templates/video-agent", deleteReq.getPath());
    }
}
