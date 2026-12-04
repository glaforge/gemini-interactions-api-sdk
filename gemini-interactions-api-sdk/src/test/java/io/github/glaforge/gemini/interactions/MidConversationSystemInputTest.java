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

import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionInput;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Step;
import io.github.glaforge.gemini.interactions.model.Step.FunctionCallStep;
import io.github.glaforge.gemini.interactions.model.Step.ModelOutputStep;
import io.github.glaforge.gemini.interactions.model.Step.SystemInputStep;
import io.github.glaforge.gemini.interactions.model.Step.UserInputStep;
import io.github.glaforge.gemini.interactions.model.Tool;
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
 * Unit tests for mid-conversation {@link Step.SystemInputStep} instructions and dynamic tool updates.
 */
class MidConversationSystemInputTest {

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
    void testTextOnlySystemInputSerialization() {
        SystemInputStep step = SystemInputStep.of(
            "A production deployment freeze is now active. Recommend read-only diagnostics."
        );

        String json = mapper.writeValueAsString(step);
        JsonNode node = mapper.readTree(json);

        assertEquals("system_input", node.get("type").asText());
        assertTrue(node.get("content").isArray());
        assertEquals(1, node.get("content").size());
        assertEquals("text", node.get("content").get(0).get("type").asText());
        assertEquals(
            "A production deployment freeze is now active. Recommend read-only diagnostics.",
            node.get("content").get(0).get("text").asText()
        );
        assertFalse(node.has("added_tools"));
        assertFalse(node.has("removed_tools"));

        Step parsed = mapper.readValue(json, Step.class);
        SystemInputStep parsedSystemInput = assertInstanceOf(SystemInputStep.class, parsed);
        assertEquals("system_input", parsedSystemInput.type());
        assertEquals(1, parsedSystemInput.content().size());
        TextContent textContent = assertInstanceOf(TextContent.class, parsedSystemInput.content().getFirst());
        assertEquals(
            "A production deployment freeze is now active. Recommend read-only diagnostics.",
            textContent.text()
        );
        assertNull(parsedSystemInput.addedTools());
        assertNull(parsedSystemInput.removedTools());
    }

    @Test
    void testFunctionReferenceAndToolOnlySystemInput() {
        Function ref = Function.reference("issue_refund");
        String refJson = mapper.writeValueAsString(ref);
        JsonNode refNode = mapper.readTree(refJson);

        assertEquals("function", refNode.get("type").asText());
        assertEquals("issue_refund", refNode.get("name").asText());
        assertFalse(refNode.has("description"));
        assertFalse(refNode.has("parameters"));
        assertFalse(refNode.has("defer_loading"));
        assertFalse(refNode.has("short_description"));

        SystemInputStep toolOnlyStep = SystemInputStep.builder()
            .removeFunction("issue_refund")
            .build();

        String json = mapper.writeValueAsString(toolOnlyStep);
        JsonNode node = mapper.readTree(json);
        assertEquals("system_input", node.get("type").asText());
        assertFalse(node.has("content"));
        assertFalse(node.has("added_tools"));
        assertEquals(1, node.get("removed_tools").size());
        assertEquals("function", node.get("removed_tools").get(0).get("type").asText());
        assertEquals("issue_refund", node.get("removed_tools").get(0).get("name").asText());

        SystemInputStep parsed = assertInstanceOf(SystemInputStep.class, mapper.readValue(json, Step.class));
        assertNull(parsed.content());
        assertNull(parsed.addedTools());
        assertNotNull(parsed.removedTools());
        assertEquals(1, parsed.removedTools().size());
        Function removedFn = assertInstanceOf(Function.class, parsed.removedTools().getFirst());
        assertEquals("issue_refund", removedFn.name());
    }

    @Test
    void testSystemInputWithContentAndToolSwapRequestAndGetDeserialization() throws Exception {
        Function getStoreHours = new Function(
            "get_store_hours",
            "Look up opening hours for a store.",
            Map.of(
                "type", "object",
                "properties", Map.of("store_id", Map.of("type", "string")),
                "required", List.of("store_id")
            )
        );
        Function issueRefund = new Function(
            "issue_refund",
            "Refund an order.",
            Map.of(
                "type", "object",
                "properties", Map.of("order_id", Map.of("type", "string")),
                "required", List.of("order_id")
            )
        );
        Function createEscalation = new Function(
            "create_escalation_ticket",
            "Escalate a billing review issue to support.",
            Map.of(
                "type", "object",
                "properties", Map.of("order_id", Map.of("type", "string")),
                "required", List.of("order_id")
            )
        );

        String postResponseBody = """
            {
              "id": "v1_turn2",
              "object": "interaction",
              "model": "gemini-4-neon",
              "status": "requires_action",
              "steps": [
                {
                  "id": "call_123",
                  "type": "function_call",
                  "name": "create_escalation_ticket",
                  "arguments": {
                    "order_id": "12345"
                  }
                }
              ]
            }
            """;

        String getResponseBody = """
            {
              "id": "v1_turn2",
              "object": "interaction",
              "model": "gemini-4-neon",
              "previous_interaction_id": "v1_turn1",
              "status": "requires_action",
              "steps": [
                {
                  "type": "system_input",
                  "content": [
                    {
                      "type": "text",
                      "text": "This account is under billing review. Explain that refunds are paused and offer to escalate."
                    }
                  ],
                  "removed_tools": [
                    {"type": "function", "name": "issue_refund"}
                  ],
                  "added_tools": [
                    {
                      "type": "function",
                      "name": "create_escalation_ticket",
                      "description": "Escalate a billing review issue to support.",
                      "parameters": {
                        "type": "object",
                        "properties": {"order_id": {"type": "string"}},
                        "required": ["order_id"]
                      }
                    }
                  ]
                },
                {
                  "type": "user_input",
                  "content": [
                    {"type": "text", "text": "Refund order 12345."}
                  ]
                },
                {
                  "id": "call_123",
                  "type": "function_call",
                  "name": "create_escalation_ticket",
                  "arguments": {
                    "order_id": "12345"
                  }
                }
              ],
              "input": [
                {
                  "type": "system_input",
                  "content": [
                    {
                      "type": "text",
                      "text": "This account is under billing review. Explain that refunds are paused and offer to escalate."
                    }
                  ],
                  "removed_tools": [
                    {"type": "function", "name": "issue_refund"}
                  ],
                  "added_tools": [
                    {
                      "type": "function",
                      "name": "create_escalation_ticket",
                      "description": "Escalate a billing review issue to support.",
                      "parameters": {
                        "type": "object",
                        "properties": {"order_id": {"type": "string"}},
                        "required": ["order_id"]
                      }
                    }
                  ]
                },
                {
                  "type": "user_input",
                  "content": [
                    {"type": "text", "text": "Refund order 12345."}
                  ]
                }
              ]
            }
            """;

        mockServer.enqueue(new MockResponse().setResponseCode(200).setBody(postResponseBody));
        mockServer.enqueue(new MockResponse().setResponseCode(200).setBody(getResponseBody));

        ModelInteractionParams params = ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_4_NEON)
            .previousInteractionId("v1_turn1")
            .tools(getStoreHours, issueRefund)
            .input(InteractionInput.ofSteps(
                SystemInputStep.builder()
                    .content("This account is under billing review. Explain that refunds are paused and offer to escalate.")
                    .removeFunction("issue_refund")
                    .addTool(createEscalation)
                    .build(),
                UserInputStep.of("Refund order 12345.")
            ))
            .build();

        Interaction turn2 = client.create(params);
        assertEquals("v1_turn2", turn2.id());
        assertEquals(Interaction.Status.REQUIRES_ACTION, turn2.status());
        FunctionCallStep call = assertInstanceOf(FunctionCallStep.class, turn2.steps().getFirst());
        assertEquals("create_escalation_ticket", call.name());
        assertEquals("12345", call.arguments().get("order_id"));

        RecordedRequest postReq = mockServer.takeRequest();
        JsonNode reqJson = mapper.readTree(postReq.getBody().readUtf8());
        assertEquals("v1_turn1", reqJson.get("previous_interaction_id").asText());
        assertEquals(2, reqJson.get("input").size());
        JsonNode sysNode = reqJson.get("input").get(0);
        assertEquals("system_input", sysNode.get("type").asText());
        assertEquals("issue_refund", sysNode.get("removed_tools").get(0).get("name").asText());
        assertEquals("create_escalation_ticket", sysNode.get("added_tools").get(0).get("name").asText());
        JsonNode userNode = reqJson.get("input").get(1);
        assertEquals("user_input", userNode.get("type").asText());
        assertEquals("Refund order 12345.", userNode.get("content").get(0).get("text").asText());

        Interaction retrieved = client.get("v1_turn2", true);
        assertEquals(3, retrieved.steps().size());
        SystemInputStep retrievedSys = assertInstanceOf(SystemInputStep.class, retrieved.steps().get(0));
        assertEquals(1, retrievedSys.removedTools().size());
        assertEquals("issue_refund", assertInstanceOf(Function.class, retrievedSys.removedTools().getFirst()).name());
        assertEquals(1, retrievedSys.addedTools().size());
        assertEquals("create_escalation_ticket", assertInstanceOf(Function.class, retrievedSys.addedTools().getFirst()).name());

        assertInstanceOf(UserInputStep.class, retrieved.steps().get(1));
        assertInstanceOf(FunctionCallStep.class, retrieved.steps().get(2));

        // Verify InteractionInput deserializes a step array starting with system_input
        InteractionInput parsedInput = mapper.readValue(reqJson.get("input").toString(), InteractionInput.class);
        assertNotNull(parsedInput);
        assertTrue(parsedInput.isSteps());
        assertEquals(2, parsedInput.steps().size());
        assertInstanceOf(SystemInputStep.class, parsedInput.steps().get(0));
        assertInstanceOf(UserInputStep.class, parsedInput.steps().get(1));
    }

    @Test
    void testInteractionOutputTextIgnoresPrecedingSystemInput() {
        Interaction interaction = new Interaction(
            "id-1",
            "gemini-4-neon",
            null,
            null,
            null,
            null,
            Interaction.Status.COMPLETED,
            List.of(
                SystemInputStep.of("Deployment freeze active."),
                UserInputStep.of("Deploy now"),
                new ModelOutputStep("model_output", List.of(new TextContent("Deployment freeze is active.")))
            ),
            null,
            "id-0",
            null,
            null,
            null
        );

        assertEquals("Deployment freeze is active.", interaction.outputText());
        assertNull(interaction.outputImage());
        assertNull(interaction.outputAudio());
        assertNull(interaction.outputVideo());
    }
}
