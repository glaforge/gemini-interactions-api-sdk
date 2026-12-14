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

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import io.github.glaforge.gemini.interactions.model.Agent;
import io.github.glaforge.gemini.interactions.model.AgentTemplate;
import io.github.glaforge.gemini.interactions.model.Decision;
import io.github.glaforge.gemini.interactions.model.DecisionParams;
import io.github.glaforge.gemini.interactions.model.Events;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams;
import io.github.glaforge.gemini.interactions.model.ListAgentTemplatesResponse;
import io.github.glaforge.gemini.interactions.model.ListAgentsResponse;
import io.github.glaforge.gemini.interactions.model.ListWebhooksResponse;
import io.github.glaforge.gemini.interactions.model.PingWebhookResponse;
import io.github.glaforge.gemini.interactions.model.RotateSigningSecretRequest;
import io.github.glaforge.gemini.interactions.model.RotateSigningSecretResponse;
import io.github.glaforge.gemini.interactions.model.Webhook;
import io.github.glaforge.gemini.interactions.model.WebhookUpdate;
import io.github.glaforge.gemini.interactions.model.Trigger;
import io.github.glaforge.gemini.interactions.model.TriggerCreateParams;
import io.github.glaforge.gemini.interactions.model.TriggerUpdate;
import io.github.glaforge.gemini.interactions.model.ListTriggersResponse;
import io.github.glaforge.gemini.interactions.model.ListTriggerExecutionsResponse;
import io.github.glaforge.gemini.interactions.model.TriggerExecution;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.DeserializationFeature;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Base class for handling Gemini Interactions API requests in an {@link HttpHandler}.
 * <p>
 * Subclasses must implement the abstract methods to provide the actual logic for
 * creating, retrieving, deleting, and cancelling interactions, as well as streaming events.
 */
public abstract class InteractionsHandler implements HttpHandler {
    /** Default constructor for InteractionsHandler. */
    protected InteractionsHandler() {}

    private static final ObjectMapper objectMapper = JsonMapper.builder()
        .changeDefaultPropertyInclusion(incl -> incl.withValueInclusion(JsonInclude.Include.NON_NULL))
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .build();

    // /v1beta/interactions/{id}
    private static final Pattern INTERACTION_ID_PATTERN = Pattern.compile(".*/interactions/([^/]+)$");
    // /v1beta/interactions/{id}/cancel
    private static final Pattern CANCEL_PATTERN = Pattern.compile(".*/interactions/([^/]+)/cancel$");
    // /v1beta/webhooks/{id}
    private static final Pattern WEBHOOK_ID_PATTERN = Pattern.compile(".*/webhooks/([^/:]+)$");
    // /v1beta/webhooks/{id}:ping
    private static final Pattern PING_WEBHOOK_PATTERN = Pattern.compile(".*/webhooks/([^/]+):ping$");
    // /v1beta/webhooks/{id}:rotateSigningSecret
    private static final Pattern ROTATE_SECRET_PATTERN = Pattern.compile(".*/webhooks/([^/]+):rotateSigningSecret$");
    // /v1beta/agents/templates/{id}
    private static final Pattern AGENT_TEMPLATE_ID_PATTERN = Pattern.compile(".*/agents/templates/([^/]+)$");
    // /v1beta/agents/{id}
    private static final Pattern AGENT_ID_PATTERN = Pattern.compile(".*/agents/([^/]+)$");
    // /v1beta/triggers/{id}
    private static final Pattern TRIGGER_ID_PATTERN = Pattern.compile(".*/triggers/([^/]+)$");
    // /v1beta/triggers/{id}/executions
    private static final Pattern TRIGGER_EXECUTIONS_PATTERN = Pattern.compile(".*/triggers/([^/]+)/executions$");
    // /v1beta/files/environment-{id}:download
    private static final Pattern ENVIRONMENT_DOWNLOAD_PATTERN = Pattern.compile(".*/files/environment-([^/:]+):download$");

    private static Map<String, String> parseQueryParams(String rawQuery) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, String> params = new HashMap<>();
        for (String param : rawQuery.split("&")) {
            int idx = param.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(param.substring(0, idx), StandardCharsets.UTF_8);
                String value = URLDecoder.decode(param.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(key, value);
            } else if (!param.isEmpty()) {
                params.put(URLDecoder.decode(param, StandardCharsets.UTF_8), "");
            }
        }
        return params;
    }

    private static Integer parsePageSize(Map<String, String> params) {
        String val = params.get("page_size");
        return (val != null && !val.isEmpty()) ? Integer.valueOf(val) : null;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        try {
            if (path.endsWith("/interactions") && method.equalsIgnoreCase("POST")) {
                // Check for streaming
                Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
                if ("sse".equals(params.get("alt")) || "true".equals(params.get("stream"))) {
                    handleStream(exchange);
                } else {
                    handleCreate(exchange);
                }
            } else {
                Matcher downloadMatcher = ENVIRONMENT_DOWNLOAD_PATTERN.matcher(path);
                if (downloadMatcher.matches() && method.equalsIgnoreCase("GET")) {
                    handleDownloadEnvironment(exchange, downloadMatcher.group(1));
                    return;
                }

                Matcher cancelMatcher = CANCEL_PATTERN.matcher(path);
                if (cancelMatcher.matches() && method.equalsIgnoreCase("POST")) {
                    handleCancel(exchange, cancelMatcher.group(1));
                    return;
                }

                Matcher idMatcher = INTERACTION_ID_PATTERN.matcher(path);
                if (idMatcher.matches()) {
                    String id = idMatcher.group(1);
                    if (method.equalsIgnoreCase("GET")) {
                        handleGet(exchange, id);
                    } else if (method.equalsIgnoreCase("DELETE")) {
                        handleDelete(exchange, id);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                // Webhooks routing
                if (path.endsWith("/webhooks")) {
                    if (method.equalsIgnoreCase("POST")) {
                        handleCreateWebhook(exchange);
                    } else if (method.equalsIgnoreCase("GET")) {
                        handleListWebhooks(exchange);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                Matcher webhookIdMatcher = WEBHOOK_ID_PATTERN.matcher(path);
                if (webhookIdMatcher.matches()) {
                    String id = webhookIdMatcher.group(1);
                    if (method.equalsIgnoreCase("GET")) {
                        handleGetWebhook(exchange, id);
                    } else if (method.equalsIgnoreCase("PATCH")) {
                        handleUpdateWebhook(exchange, id);
                    } else if (method.equalsIgnoreCase("DELETE")) {
                        handleDeleteWebhook(exchange, id);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                Matcher pingMatcher = PING_WEBHOOK_PATTERN.matcher(path);
                if (pingMatcher.matches() && method.equalsIgnoreCase("POST")) {
                    handlePingWebhook(exchange, pingMatcher.group(1));
                    return;
                }

                Matcher rotateMatcher = ROTATE_SECRET_PATTERN.matcher(path);
                if (rotateMatcher.matches() && method.equalsIgnoreCase("POST")) {
                    handleRotateSigningSecret(exchange, rotateMatcher.group(1));
                    return;
                }

                // Agent Templates routing (must be checked before AGENT_ID_PATTERN)
                if (path.endsWith("/agents/templates")) {
                    if (method.equalsIgnoreCase("POST")) {
                        handleCreateAgentTemplate(exchange);
                    } else if (method.equalsIgnoreCase("GET")) {
                        handleListAgentTemplates(exchange);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                Matcher agentTemplateIdMatcher = AGENT_TEMPLATE_ID_PATTERN.matcher(path);
                if (agentTemplateIdMatcher.matches()) {
                    String id = agentTemplateIdMatcher.group(1);
                    if (method.equalsIgnoreCase("GET")) {
                        handleGetAgentTemplate(exchange, id);
                    } else if (method.equalsIgnoreCase("PATCH")) {
                        handleUpdateAgentTemplate(exchange, id);
                    } else if (method.equalsIgnoreCase("DELETE")) {
                        handleDeleteAgentTemplate(exchange, id);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                // Agents routing
                if (path.endsWith("/agents")) {
                    if (method.equalsIgnoreCase("POST")) {
                        handleCreateAgent(exchange);
                    } else if (method.equalsIgnoreCase("GET")) {
                        handleListAgents(exchange);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                Matcher agentIdMatcher = AGENT_ID_PATTERN.matcher(path);
                if (agentIdMatcher.matches()) {
                    String id = agentIdMatcher.group(1);
                    if (method.equalsIgnoreCase("GET")) {
                        handleGetAgent(exchange, id);
                    } else if (method.equalsIgnoreCase("PATCH")) {
                        handleUpdateAgent(exchange, id);
                    } else if (method.equalsIgnoreCase("DELETE")) {
                        handleDeleteAgent(exchange, id);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                // Triggers routing
                if (path.endsWith("/triggers")) {
                    if (method.equalsIgnoreCase("POST")) {
                        handleCreateTrigger(exchange);
                    } else if (method.equalsIgnoreCase("GET")) {
                        handleListTriggers(exchange);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                Matcher triggerExecutionsMatcher = TRIGGER_EXECUTIONS_PATTERN.matcher(path);
                if (triggerExecutionsMatcher.matches()) {
                    String triggerId = triggerExecutionsMatcher.group(1);
                    if (method.equalsIgnoreCase("GET")) {
                        handleListTriggerExecutions(exchange, triggerId);
                    } else if (method.equalsIgnoreCase("POST")) {
                        handleRunTrigger(exchange, triggerId);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                Matcher triggerIdMatcher = TRIGGER_ID_PATTERN.matcher(path);
                if (triggerIdMatcher.matches()) {
                    String id = triggerIdMatcher.group(1);
                    if (method.equalsIgnoreCase("GET")) {
                        handleGetTrigger(exchange, id);
                    } else if (method.equalsIgnoreCase("PATCH")) {
                        handleUpdateTrigger(exchange, id);
                    } else if (method.equalsIgnoreCase("DELETE")) {
                        handleDeleteTrigger(exchange, id);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                // Decisions routing
                if (path.endsWith("/decisions")) {
                    if (method.equalsIgnoreCase("POST")) {
                        handleCreateDecision(exchange);
                    } else {
                        sendResponse(exchange, 405, "Method Not Allowed");
                    }
                    return;
                }

                sendResponse(exchange, 404, "Not Found");
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500, "Internal Server Error: " + e.getMessage());
        }
    }

    private void handleCreate(HttpExchange exchange) throws IOException {
        try {
            JsonNode node = objectMapper.readTree(exchange.getRequestBody());
            InteractionParams.Request request;
            if (node.has("agent")) {
                request = objectMapper.treeToValue(node, InteractionParams.AgentInteractionParams.class);
            } else {
                request = objectMapper.treeToValue(node, InteractionParams.ModelInteractionParams.class);
            }

            Interaction interaction = create(request);
            sendResponse(exchange, 200, interaction);
        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleStream(HttpExchange exchange) throws IOException {
        try {
            JsonNode node = objectMapper.readTree(exchange.getRequestBody());
            InteractionParams.Request request;
            if (node.has("agent")) {
                request = objectMapper.treeToValue(node, InteractionParams.AgentInteractionParams.class);
            } else {
                request = objectMapper.treeToValue(node, InteractionParams.ModelInteractionParams.class);
            }

            writeSseStream(exchange, stream(request));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void writeSseStream(HttpExchange exchange, Stream<Events> eventsStream) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.sendResponseHeaders(200, 0);

        try (Stream<Events> events = eventsStream;
             OutputStream os = exchange.getResponseBody()) {
            events.forEach(event -> {
                try {
                    String json = objectMapper.writeValueAsString(event);
                    os.write(("data: " + json + "\n\n").getBytes(StandardCharsets.UTF_8));
                    os.flush();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            os.write("data: [DONE]\n\n".getBytes(StandardCharsets.UTF_8));
            os.flush();
        }
    }

    private void handleGet(HttpExchange exchange, String id) throws IOException {
        try {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
            boolean includeInput = "true".equals(params.get("include_input"));
            if ("true".equals(params.get("stream")) || "sse".equals(params.get("alt"))) {
                String lastEventId = params.get("last_event_id");
                writeSseStream(exchange, stream(id, lastEventId, includeInput));
                return;
            }
            Interaction interaction = get(id, includeInput);
            if (interaction != null) {
                sendResponse(exchange, 200, interaction);
            } else {
                sendResponse(exchange, 404, "Interaction not found");
            }
        } catch (Exception e) {
             sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleDelete(HttpExchange exchange, String id) throws IOException {
        try {
            delete(id);
            // No content
            exchange.sendResponseHeaders(204, -1);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleCancel(HttpExchange exchange, String id) throws IOException {
        try {
            Interaction interaction = cancel(id);
            sendResponse(exchange, 200, interaction);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleCreateWebhook(HttpExchange exchange) throws IOException {
        try {
            Webhook webhook = objectMapper.readValue(exchange.getRequestBody(), Webhook.class);
            Webhook created = createWebhook(webhook);
            sendResponse(exchange, 200, created);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleListWebhooks(HttpExchange exchange) throws IOException {
        try {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
            ListWebhooksResponse response = listWebhooks(parsePageSize(params), params.get("page_token"));
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleGetWebhook(HttpExchange exchange, String id) throws IOException {
        try {
            Webhook webhook = getWebhook(id);
            if (webhook != null) {
                sendResponse(exchange, 200, webhook);
            } else {
                sendResponse(exchange, 404, "Webhook not found");
            }
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleUpdateWebhook(HttpExchange exchange, String id) throws IOException {
        try {
            WebhookUpdate update = objectMapper.readValue(exchange.getRequestBody(), WebhookUpdate.class);
            Webhook updated = updateWebhook(id, update);
            sendResponse(exchange, 200, updated);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleDeleteWebhook(HttpExchange exchange, String id) throws IOException {
        try {
            deleteWebhook(id);
            exchange.sendResponseHeaders(204, -1);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handlePingWebhook(HttpExchange exchange, String id) throws IOException {
        try {
            PingWebhookResponse response = pingWebhook(id);
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleRotateSigningSecret(HttpExchange exchange, String id) throws IOException {
        try {
            RotateSigningSecretRequest request = objectMapper.readValue(exchange.getRequestBody(), RotateSigningSecretRequest.class);
            RotateSigningSecretResponse response = rotateSigningSecret(id, request);
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleCreateAgent(HttpExchange exchange) throws IOException {
        try {
            Agent agent = objectMapper.readValue(exchange.getRequestBody(), Agent.class);
            Agent created = createAgent(agent);
            sendResponse(exchange, 200, created);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleListAgents(HttpExchange exchange) throws IOException {
        try {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
            ListAgentsResponse response = listAgents(parsePageSize(params), params.get("page_token"), params.get("template"));
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleGetAgent(HttpExchange exchange, String id) throws IOException {
        try {
            Agent agent = getAgent(id);
            if (agent != null) {
                sendResponse(exchange, 200, agent);
            } else {
                sendResponse(exchange, 404, "Agent not found");
            }
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleUpdateAgent(HttpExchange exchange, String id) throws IOException {
        try {
            Agent agent = objectMapper.readValue(exchange.getRequestBody(), Agent.class);
            Agent updated = updateAgent(id, agent);
            sendResponse(exchange, 200, updated);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleDeleteAgent(HttpExchange exchange, String id) throws IOException {
        try {
            deleteAgent(id);
            exchange.sendResponseHeaders(204, -1);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleCreateAgentTemplate(HttpExchange exchange) throws IOException {
        try {
            AgentTemplate template = objectMapper.readValue(exchange.getRequestBody(), AgentTemplate.class);
            AgentTemplate created = createAgentTemplate(template);
            sendResponse(exchange, 200, created);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleListAgentTemplates(HttpExchange exchange) throws IOException {
        try {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
            ListAgentTemplatesResponse response = listAgentTemplates(parsePageSize(params), params.get("page_token"));
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleGetAgentTemplate(HttpExchange exchange, String id) throws IOException {
        try {
            AgentTemplate template = getAgentTemplate(id);
            if (template != null) {
                sendResponse(exchange, 200, template);
            } else {
                sendResponse(exchange, 404, "AgentTemplate not found");
            }
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleUpdateAgentTemplate(HttpExchange exchange, String id) throws IOException {
        try {
            AgentTemplate template = objectMapper.readValue(exchange.getRequestBody(), AgentTemplate.class);
            AgentTemplate updated = updateAgentTemplate(id, template);
            sendResponse(exchange, 200, updated);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleDeleteAgentTemplate(HttpExchange exchange, String id) throws IOException {
        try {
            deleteAgentTemplate(id);
            exchange.sendResponseHeaders(204, -1);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleCreateTrigger(HttpExchange exchange) throws IOException {
        try {
            TriggerCreateParams params = objectMapper.readValue(exchange.getRequestBody(), TriggerCreateParams.class);
            Trigger created = createTrigger(params);
            sendResponse(exchange, 200, created);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleGetTrigger(HttpExchange exchange, String id) throws IOException {
        try {
            Trigger trigger = getTrigger(id);
            if (trigger != null) {
                sendResponse(exchange, 200, trigger);
            } else {
                sendResponse(exchange, 404, "Trigger not found");
            }
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleListTriggers(HttpExchange exchange) throws IOException {
        try {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
            ListTriggersResponse response = listTriggers(params.get("filter"), parsePageSize(params), params.get("page_token"));
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleUpdateTrigger(HttpExchange exchange, String id) throws IOException {
        try {
            TriggerUpdate update = objectMapper.readValue(exchange.getRequestBody(), TriggerUpdate.class);
            Trigger updated = updateTrigger(id, update);
            sendResponse(exchange, 200, updated);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void handleDeleteTrigger(HttpExchange exchange, String id) throws IOException {
        try {
            deleteTrigger(id);
            exchange.sendResponseHeaders(204, -1);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleListTriggerExecutions(HttpExchange exchange, String triggerId) throws IOException {
        try {
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
            ListTriggerExecutionsResponse response = listTriggerExecutions(triggerId, parsePageSize(params), params.get("page_token"));
            sendResponse(exchange, 200, response);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleRunTrigger(HttpExchange exchange, String triggerId) throws IOException {
        try {
            TriggerExecution execution = runTrigger(triggerId);
            sendResponse(exchange, 200, execution);
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    private void handleCreateDecision(HttpExchange exchange) throws IOException {
        try {
            DecisionParams params = objectMapper.readValue(exchange.getRequestBody(), DecisionParams.class);
            Decision decision = createDecision(params);
            sendResponse(exchange, 200, decision);
        } catch (Exception e) {
            sendResponse(exchange, 400, "Invalid Request: " + e.getMessage());
        }
    }

    private void sendResponse(HttpExchange exchange, int statusCode, Object body) throws IOException {
        String jsonResponse = "";
        if (body instanceof String) {
            jsonResponse = (String) body;
        } else {
            jsonResponse = objectMapper.writeValueAsString(body);
        }

        byte[] responseBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }

    // --- Abstract methods to be implemented by the user ---

    /**
     * Creates a new interaction.
     * @param request The interaction request parameters.
     * @return The created Interaction.
     */
    public abstract Interaction create(InteractionParams.Request request);

    /**
     * Retrieves an interaction by ID.
     * @param id The interaction ID.
     * @return The Interaction, or null if not found.
     */
    public abstract Interaction get(String id);

    /**
     * Retrieves an interaction by ID, optionally including the original input.
     * @param id The interaction ID.
     * @param includeInput Whether to include the input in the response.
     * @return The Interaction, or null if not found.
     */
    public Interaction get(String id, boolean includeInput) {
        return get(id);
    }

    /**
     * Deletes an interaction by ID.
     * @param id The interaction ID.
     */
    public abstract void delete(String id);

    /**
     * Cancels an interaction by ID.
     * @param id The interaction ID.
     * @return The updated Interaction.
     */
    public abstract Interaction cancel(String id);

    /**
     * Returns a stream of events for an interaction request.
     * @param request The interaction request parameters.
     * @return A stream of Events.
     */
    public abstract Stream<Events> stream(InteractionParams.Request request);

    /**
     * Returns a stream of events for an existing interaction by ID, optionally resuming after {@code lastEventId}.
     * @param id The interaction ID.
     * @param lastEventId Optional event ID from the last received event to resume the stream.
     * @return A stream of Events.
     */
    public Stream<Events> stream(String id, String lastEventId) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Returns a stream of events for an existing interaction by ID, optionally resuming after {@code lastEventId}
     * and optionally including the original input.
     * @param id The interaction ID.
     * @param lastEventId Optional event ID from the last received event to resume the stream.
     * @param includeInput Whether to include the original input in the stream.
     * @return A stream of Events.
     */
    public Stream<Events> stream(String id, String lastEventId, boolean includeInput) {
        return stream(id, lastEventId);
    }

    // --- Webhook abstract methods ---

    /**
     * Creates a new webhook.
     * @param webhook The webhook to create.
     * @return The created Webhook.
     */
    public Webhook createWebhook(Webhook webhook) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Retrieves a webhook by ID.
     * @param id The webhook ID.
     * @return The Webhook, or null if not found.
     */
    public Webhook getWebhook(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Lists webhooks.
     * @param pageSize  The maximum number of webhooks to return.
     * @param pageToken A page token.
     * @return The ListWebhooksResponse.
     */
    public ListWebhooksResponse listWebhooks(Integer pageSize, String pageToken) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Updates a webhook.
     * @param id     The webhook ID.
     * @param update The webhook update payload.
     * @return The updated Webhook.
     */
    public Webhook updateWebhook(String id, WebhookUpdate update) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Deletes a webhook by ID.
     * @param id The webhook ID.
     */
    public void deleteWebhook(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Pings a webhook to verify it is working.
     * @param id The webhook ID.
     * @return The PingWebhookResponse.
     */
    public PingWebhookResponse pingWebhook(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Rotates the signing secret for a webhook.
     * @param id      The webhook ID.
     * @param request The rotation request payload.
     * @return The RotateSigningSecretResponse.
     */
    public RotateSigningSecretResponse rotateSigningSecret(String id, RotateSigningSecretRequest request) {
        throw new UnsupportedOperationException("Not implemented");
    }

    // --- Agent methods ---

    /**
     * Creates a new custom Agent.
     * @param agent The agent to create.
     * @return The created Agent.
     */
    public Agent createAgent(Agent agent) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Retrieves a custom Agent by ID.
     * @param id The agent ID.
     * @return The Agent, or null if not found.
     */
    public Agent getAgent(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Lists custom Agents.
     * @param pageSize  The maximum number of agents to return.
     * @param pageToken A page token.
     * @return The ListAgentsResponse.
     */
    public ListAgentsResponse listAgents(Integer pageSize, String pageToken) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Lists custom Agents with an optional template filter.
     * @param pageSize  The maximum number of agents to return.
     * @param pageToken A page token.
     * @param template  Optional template filter.
     * @return The ListAgentsResponse.
     */
    public ListAgentsResponse listAgents(Integer pageSize, String pageToken, String template) {
        return listAgents(pageSize, pageToken);
    }

    /**
     * Updates an existing custom Agent.
     * @param id    The agent ID.
     * @param agent The updated agent definition.
     * @return The updated Agent.
     */
    public Agent updateAgent(String id, Agent agent) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Deletes a custom Agent by ID.
     * @param id The agent ID.
     */
    public void deleteAgent(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    // --- Agent Template methods ---

    /**
     * Creates a new AgentTemplate.
     * @param template The agent template to create.
     * @return The created AgentTemplate.
     */
    public AgentTemplate createAgentTemplate(AgentTemplate template) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Retrieves a specific AgentTemplate by ID.
     * @param id The agent template ID.
     * @return The AgentTemplate, or null if not found.
     */
    public AgentTemplate getAgentTemplate(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Lists AgentTemplates.
     * @param pageSize  The maximum number of agent templates to return.
     * @param pageToken A page token.
     * @return The ListAgentTemplatesResponse.
     */
    public ListAgentTemplatesResponse listAgentTemplates(Integer pageSize, String pageToken) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Updates an existing AgentTemplate by creating a new immutable version.
     * @param id       The agent template ID.
     * @param template The updated agent template definition.
     * @return The updated AgentTemplate.
     */
    public AgentTemplate updateAgentTemplate(String id, AgentTemplate template) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Deletes an AgentTemplate and all its versions.
     * @param id The agent template ID.
     */
    public void deleteAgentTemplate(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    private void handleDownloadEnvironment(HttpExchange exchange, String id) throws IOException {
        try {
            byte[] tarContent = downloadEnvironment(id);
            if (tarContent != null) {
                exchange.getResponseHeaders().set("Content-Type", "application/x-tar");
                exchange.sendResponseHeaders(200, tarContent.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(tarContent);
                }
            } else {
                sendResponse(exchange, 404, "Environment not found");
            }
        } catch (Exception e) {
            sendResponse(exchange, 500, "Error: " + e.getMessage());
        }
    }

    /**
     * Downloads the sandbox environment for a given interaction.
     * @param id The interaction ID.
     * @return The environment TAR content.
     */
    public byte[] downloadEnvironment(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    // --- Trigger methods ---

    /**
     * Creates a new Trigger.
     * @param params The trigger creation parameters.
     * @return The created Trigger.
     */
    public Trigger createTrigger(TriggerCreateParams params) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Retrieves a Trigger by ID.
     * @param id The trigger ID.
     * @return The Trigger, or null if not found.
     */
    public Trigger getTrigger(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Lists Triggers.
     * @param pageSize  The maximum number of triggers to return.
     * @param pageToken A page token.
     * @return The ListTriggersResponse.
     */
    public ListTriggersResponse listTriggers(Integer pageSize, String pageToken) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Lists Triggers with optional filter expression.
     * @param filter    Optional filter expression.
     * @param pageSize  The maximum number of triggers to return.
     * @param pageToken A page token.
     * @return The ListTriggersResponse.
     */
    public ListTriggersResponse listTriggers(String filter, Integer pageSize, String pageToken) {
        return listTriggers(pageSize, pageToken);
    }

    /**
     * Updates a Trigger.
     * @param id     The trigger ID.
     * @param update The trigger update payload.
     * @return The updated Trigger.
     */
    public Trigger updateTrigger(String id, TriggerUpdate update) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Deletes a Trigger by ID.
     * @param id The trigger ID.
     */
    public void deleteTrigger(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Manually triggers an execution of a Trigger immediately.
     * @param triggerId The trigger ID.
     * @return The created TriggerExecution.
     */
    public TriggerExecution runTrigger(String triggerId) {
        throw new UnsupportedOperationException("Not implemented");
    }

    /**
     * Lists Trigger Executions.
     * @param triggerId The trigger ID.
     * @param pageSize  The maximum number of executions to return.
     * @param pageToken A page token.
     * @return The ListTriggerExecutionsResponse.
     */
    public ListTriggerExecutionsResponse listTriggerExecutions(String triggerId, Integer pageSize, String pageToken) {
        throw new UnsupportedOperationException("Not implemented");
    }

    // --- Decision methods ---

    /**
     * Evaluates structured decision questions against a shared input.
     * @param params The decision request parameters.
     * @return The evaluated Decision response.
     */
    public Decision createDecision(DecisionParams params) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
