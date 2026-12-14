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

package io.github.glaforge.gemini.interactions.server;

import com.sun.net.httpserver.HttpServer;
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.Agent;
import io.github.glaforge.gemini.interactions.model.AgentTemplate;
import io.github.glaforge.gemini.interactions.model.Answer;
import io.github.glaforge.gemini.interactions.model.Decision;
import io.github.glaforge.gemini.interactions.model.DecisionParams;
import io.github.glaforge.gemini.interactions.model.Events;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams;
import io.github.glaforge.gemini.interactions.model.ListAgentTemplatesResponse;
import io.github.glaforge.gemini.interactions.model.ListAgentsResponse;
import io.github.glaforge.gemini.interactions.model.ListWebhooksResponse;
import io.github.glaforge.gemini.interactions.model.PingWebhookResponse;
import io.github.glaforge.gemini.interactions.model.ListTriggersResponse;
import io.github.glaforge.gemini.interactions.model.RotateSigningSecretRequest;
import io.github.glaforge.gemini.interactions.model.RotateSigningSecretResponse;
import io.github.glaforge.gemini.interactions.model.Trigger;
import io.github.glaforge.gemini.interactions.model.TriggerExecution;
import io.github.glaforge.gemini.interactions.model.Webhook;
import io.github.glaforge.gemini.interactions.model.WebhookUpdate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Collections;
import java.util.List;
import java.time.Instant;
import java.util.stream.Stream;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class InteractionsServerTest {

    private HttpServer server;
    private int port;
    private GeminiInteractionsClient client;
    private ExecutorService executor;

    @BeforeEach
    void setUp() throws IOException {
        executor = Executors.newSingleThreadExecutor();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.setExecutor(executor);
        port = server.getAddress().getPort();

        // v1beta handling
        server.createContext("/v1beta", new InteractionsHandler() {
            @Override
            public Interaction create(InteractionParams.Request request) {
                return Interaction.builder()
                    .id("interaction-123")
                    .model("gemini-pro")
                    .created(Instant.parse("2025-01-01T00:00:00Z"))
                    .updated(Instant.parse("2025-01-01T00:00:00Z"))
                    .status(Interaction.Status.COMPLETED)
                    .steps(Collections.emptyList())
                    .build();
            }

            @Override
            public Interaction get(String id) {
                 return Interaction.builder()
                    .id(id)
                    .model("gemini-pro")
                    .created(Instant.parse("2025-01-01T00:00:00Z"))
                    .updated(Instant.parse("2025-01-01T00:00:00Z"))
                    .status(Interaction.Status.COMPLETED)
                    .steps(Collections.emptyList())
                    .build();
            }

            @Override
            public void delete(String id) {
                // no-op
            }

            @Override
            public Interaction cancel(String id) {
                 return Interaction.builder()
                    .id(id)
                    .model("gemini-pro")
                    .created(Instant.parse("2025-01-01T00:00:00Z"))
                    .updated(Instant.parse("2025-01-01T00:00:00Z"))
                    .status(Interaction.Status.CANCELLED)
                    .steps(Collections.emptyList())
                    .build();
            }


            @Override
            public Stream<Events> stream(InteractionParams.Request request) {
                return Stream.of(
                    new Events.InteractionCreated(
                        Events.EventType.INTERACTION_CREATED,
                        "evt-1",
                        Interaction.builder()
                            .id("interaction-123")
                            .model("gemini-pro")
                            .created(Instant.parse("2025-01-01T00:00:00Z"))
                            .updated(Instant.parse("2025-01-01T00:00:00Z"))
                            .status(Interaction.Status.IN_PROGRESS)
                            .steps(Collections.emptyList())
                            .build(),
                        null
                    ),
                    new Events.StepDelta(
                        Events.EventType.STEP_DELTA,
                        "evt-2",
                        0,
                        new Events.TextDelta(Events.DeltaType.TEXT, "Hello world", null),
                        null
                    )
                );
            }

            @Override
            public Stream<Events> stream(String id, String lastEventId, boolean includeInput) {
                return Stream.of(
                    new Events.StepDelta(
                        Events.EventType.STEP_DELTA,
                        "evt-2",
                        0,
                        new Events.TextDelta(Events.DeltaType.TEXT, "Resumed " + id + " after " + lastEventId, null),
                        null
                    )
                );
            }

            @Override
            public Webhook createWebhook(Webhook webhook) {
                return new Webhook("wh-1", webhook.name(), webhook.uri(), webhook.subscribedEvents(), Webhook.State.ENABLED, "2025-01-01T00:00:00Z", "2025-01-01T00:00:00Z", Collections.emptyList(), "secret-123");
            }

            @Override
            public Webhook getWebhook(String id) {
                return new Webhook(id, "test", "http://test", Collections.emptyList(), Webhook.State.ENABLED, "2025-01-01T00:00:00Z", "2025-01-01T00:00:00Z", Collections.emptyList(), null);
            }

            @Override
            public ListWebhooksResponse listWebhooks(Integer pageSize, String pageToken) {
                return new ListWebhooksResponse(Collections.singletonList(getWebhook("wh-1")), "next-token");
            }

            @Override
            public Webhook updateWebhook(String id, WebhookUpdate update) {
                return new Webhook(id, update.name(), update.uri(), update.subscribedEvents(), update.state(), "2025-01-01T00:00:00Z", "2025-01-01T00:00:00Z", Collections.emptyList(), null);
            }

            @Override
            public void deleteWebhook(String id) {
                // no-op
            }

            @Override
            public PingWebhookResponse pingWebhook(String id) {
                return new PingWebhookResponse();
            }

            @Override
            public RotateSigningSecretResponse rotateSigningSecret(String id, RotateSigningSecretRequest request) {
                return new RotateSigningSecretResponse("new-secret-123");
            }

            @Override
            public Agent createAgent(Agent agent) {
                return Agent.builder()
                    .id(agent.id())
                    .description(agent.description())
                    .baseAgent(agent.baseAgent())
                    .systemInstruction(agent.systemInstruction())
                    .build();
            }

            @Override
            public Agent getAgent(String id) {
                return Agent.builder()
                    .id(id)
                    .description("Test Description")
                    .baseAgent("antigravity-preview-09-2026")
                    .build();
            }

            @Override
            public ListAgentsResponse listAgents(Integer pageSize, String pageToken, String template) {
                return new ListAgentsResponse(
                    Collections.singletonList(
                        Agent.builder()
                            .id("agent-123")
                            .description("Test Description")
                            .baseAgent("antigravity-preview-09-2026")
                            .template(template)
                            .build()
                    ),
                    "next-token-123"
                );
            }

            @Override
            public Agent updateAgent(String id, Agent agent) {
                return Agent.builder()
                    .id(id)
                    .description(agent.description())
                    .baseAgent(agent.baseAgent())
                    .template(agent.template())
                    .build();
            }

            @Override
            public void deleteAgent(String id) {
                // no-op
            }

            @Override
            public AgentTemplate createAgentTemplate(AgentTemplate template) {
                return AgentTemplate.builder()
                    .id(template.id() + "@v1")
                    .baseAgent(template.baseAgent())
                    .systemInstruction(template.systemInstruction())
                    .description(template.description())
                    .build();
            }

            @Override
            public AgentTemplate getAgentTemplate(String id) {
                return AgentTemplate.builder()
                    .id(id)
                    .baseAgent("antigravity-preview-09-2026")
                    .description("Template Description")
                    .build();
            }

            @Override
            public ListAgentTemplatesResponse listAgentTemplates(Integer pageSize, String pageToken) {
                return new ListAgentTemplatesResponse(
                    Collections.singletonList(getAgentTemplate("video-agent@v1")),
                    "tpl-next-token"
                );
            }

            @Override
            public AgentTemplate updateAgentTemplate(String id, AgentTemplate template) {
                return AgentTemplate.builder()
                    .id(id + "@v2")
                    .systemInstruction(template.systemInstruction())
                    .description(template.description())
                    .build();
            }

            @Override
            public void deleteAgentTemplate(String id) {
                // no-op
            }

            @Override
            public ListTriggersResponse listTriggers(String filter, Integer pageSize, String pageToken) {
                return new ListTriggersResponse(
                    List.of(Trigger.builder().id("trg-1").displayName(filter).build()),
                    pageToken
                );
            }

            @Override
            public TriggerExecution runTrigger(String triggerId) {
                return new TriggerExecution("exec-1", triggerId, null, "int-999", TriggerExecution.Status.IN_PROGRESS, null, Instant.parse("2026-10-14T00:00:00Z"), null, null);
            }

            @Override
            public Decision createDecision(DecisionParams params) {
                return Decision.builder()
                    .answer("is_damaged", new Answer.NoulAnswer(0.95, 0.95))
                    .build();
            }
        });
        server.start();

        client = GeminiInteractionsClient.builder()
            .baseUrl("http://localhost:" + port)
            .apiKey("test-key")
            .build();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
        executor.shutdownNow();
    }

    @Test
    void testCreateInteraction() throws IOException, InterruptedException {
        InteractionParams.Request request = InteractionParams.ModelInteractionParams.builder()
            .model("gemini-pro")
            .input("Hello")
            .build();

        Interaction interaction = client.create(request);
        assertNotNull(interaction);
        assertEquals("interaction-123", interaction.id());
    }

    @Test
    void testGetInteraction() throws IOException, InterruptedException {
        Interaction interaction = client.get("foo-bar");
        assertEquals("foo-bar", interaction.id());
        assertEquals(Interaction.Status.COMPLETED, interaction.status());
    }

    @Test
    void testCancelInteraction() throws IOException, InterruptedException {
        Interaction interaction = client.cancel("foo-bar");
        assertEquals("foo-bar", interaction.id());
        assertEquals(Interaction.Status.CANCELLED, interaction.status());
    }

    @Test
    void testStreamInteraction() throws IOException, InterruptedException {
        InteractionParams.Request request = InteractionParams.ModelInteractionParams.builder()
            .model("gemini-pro")
            .input("Hello")
            .build();

        try (Stream<Events> eventsStream = client.stream(request)) {
            assertNotNull(eventsStream);
            long count = eventsStream.count();
            assertEquals(2, count);
        }
    }

    @Test
    void testStreamExistingInteractionById() {
        try (Stream<Events> eventsStream = client.stream("interaction-123", "evt+1/a=b")) {
            List<Events> events = eventsStream.toList();
            assertEquals(1, events.size());
            Events.StepDelta stepDelta = (Events.StepDelta) events.get(0);
            Events.TextDelta textDelta = (Events.TextDelta) stepDelta.delta();
            assertEquals("Resumed interaction-123 after evt+1/a=b", textDelta.text());
        }
    }

    @Test
    void testCreateWebhook() {
        Webhook webhook = new Webhook(null, "Test Hook", "http://test", Collections.emptyList(), null, null, null, null, null);
        Webhook result = client.createWebhook(webhook);
        assertEquals("wh-1", result.id());
        assertEquals("secret-123", result.newSigningSecret());
    }

    @Test
    void testGetWebhook() {
        Webhook result = client.getWebhook("wh-1");
        assertEquals("wh-1", result.id());
    }

    @Test
    void testListWebhooks() {
        ListWebhooksResponse result = client.listWebhooks(10, null);
        assertEquals(1, result.webhooks().size());
        assertEquals("wh-1", result.webhooks().get(0).id());
        assertEquals("next-token", result.nextPageToken());
    }

    @Test
    void testUpdateWebhook() {
        WebhookUpdate update = new WebhookUpdate("Updated Name", null, null, null);
        Webhook result = client.updateWebhook("wh-1", update);
        assertEquals("wh-1", result.id());
        assertEquals("Updated Name", result.name());
    }

    @Test
    void testDeleteWebhook() {
        client.deleteWebhook("wh-1"); // Should not throw
    }

    @Test
    void testPingWebhook() {
        PingWebhookResponse result = client.pingWebhook("wh-1");
        assertNotNull(result);
    }

    @Test
    void testRotateSigningSecret() {
        RotateSigningSecretResponse result = client.rotateSigningSecret("wh-1", new RotateSigningSecretRequest(RotateSigningSecretRequest.RevocationBehavior.REVOKE_PREVIOUS_SECRETS_AFTER_H24));
        assertEquals("new-secret-123", result.secret());
    }

    @Test
    void testCreateAgent() {
        Agent agent = Agent.builder()
            .id("test-agent")
            .description("A test agent")
            .baseAgent("antigravity-preview-09-2026")
            .systemInstruction("Be helpful")
            .build();
        Agent result = client.createAgent(agent);
        assertEquals("test-agent", result.id());
        assertEquals("A test agent", result.description());
        assertEquals("antigravity-preview-09-2026", result.baseAgent());
        assertEquals("Be helpful", result.systemInstruction());
    }

    @Test
    void testGetAgent() {
        Agent result = client.getAgent("test-agent");
        assertEquals("test-agent", result.id());
        assertEquals("Test Description", result.description());
        assertEquals("antigravity-preview-09-2026", result.baseAgent());
    }

    @Test
    void testListAgents() {
        ListAgentsResponse result = client.listAgents(10, "start-token");
        assertEquals(1, result.agents().size());
        assertEquals("agent-123", result.agents().get(0).id());
        assertEquals("next-token-123", result.nextPageToken());
    }

    @Test
    void testDeleteAgent() {
        client.deleteAgent("test-agent"); // Should not throw
    }

    @Test
    void testUpdateAgentAndListWithTemplate() {
        Agent updated = client.updateAgent(
            "test-agent",
            Agent.builder().description("Updated desc").template("video-agent@v2").build()
        );
        assertEquals("test-agent", updated.id());
        assertEquals("Updated desc", updated.description());
        assertEquals("video-agent@v2", updated.template());

        ListAgentsResponse filtered = client.listAgents(10, "start-token", "video-agent@v1");
        assertEquals(1, filtered.agents().size());
        assertEquals("video-agent@v1", filtered.agents().get(0).template());
    }

    @Test
    void testAgentTemplatesCrud() {
        AgentTemplate created = client.createAgentTemplate(
            AgentTemplate.builder()
                .id("video-agent")
                .baseAgent("antigravity-preview-09-2026")
                .systemInstruction("Process video")
                .description("Video template")
                .build()
        );
        assertEquals("video-agent@v1", created.id());
        assertEquals("Video template", created.description());

        AgentTemplate fetched = client.getAgentTemplate("video-agent@v1");
        assertEquals("video-agent@v1", fetched.id());
        assertEquals("Template Description", fetched.description());

        ListAgentTemplatesResponse list = client.listAgentTemplates(10, null);
        assertEquals(1, list.agentTemplates().size());
        assertEquals("tpl-next-token", list.nextPageToken());

        AgentTemplate updated = client.updateAgentTemplate(
            "video-agent",
            AgentTemplate.builder().systemInstruction("Updated instruction").build()
        );
        assertEquals("video-agent@v2", updated.id());
        assertEquals("Updated instruction", updated.systemInstruction());

        client.deleteAgentTemplate("video-agent"); // Should not throw
    }

    @Test
    void testListTriggersWithFilterAndEncodedPageToken() {
        ListTriggersResponse result = client.listTriggers("status=ACTIVE", 10, "token+with/special=chars");
        assertEquals(1, result.triggers().size());
        assertEquals("status=ACTIVE", result.triggers().get(0).displayName());
        assertEquals("token+with/special=chars", result.nextPageToken());
    }

    @Test
    void testRunTrigger() {
        TriggerExecution exec = client.runTrigger("trg-1");
        assertEquals("exec-1", exec.id());
        assertEquals("trg-1", exec.triggerId());
        assertEquals(TriggerExecution.Status.IN_PROGRESS, exec.status());
    }

    @Test
    void testCreateDecision() {
        DecisionParams params = DecisionParams.builder()
            .input("Cracked screen")
            .noul("is_damaged", "Did the item arrive damaged?")
            .build();
        Decision decision = client.createDecision(params);
        assertNotNull(decision.noulAnswer("is_damaged"));
        assertEquals(0.95, decision.noulAnswer("is_damaged").noul(), 1e-6);
    }
}
