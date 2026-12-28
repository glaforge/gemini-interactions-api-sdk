/*
 * Copyright 2025 Google LLC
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
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents the Interaction resource.
 *
 * @param id                    The unique identifier for the interaction.
 * @param model                 The model used for the interaction.
 * @param agent                 The agent used for the interaction.
 * @param agentConfig           The agent configuration.
 * @param created               Creation timestamp.
 * @param updated               Last update timestamp.
 * @param status                The status of the interaction.
 * @param steps                 List of steps.
 * @param usage                 Token usage details.
 * @param previousInteractionId ID of the previous interaction in the conversation.
 * @param environmentId         ID of the environment.
 * @param cachedContent         URI of the cached content used (deprecated).
 * @param safetySettings        The safety settings to apply.
 * @param errors                Diagnostic faults or platform errors recorded on the interaction.
 * @param continuationToken     Opaque token to resume a long decode when status is REQUIRES_CONTINUATION or INCOMPLETE.
 * @param maxTotalTokens        Max total tokens for the agent run.
 * @param webhookConfig         Optional webhook configuration for receiving notifications when the interaction completes.
 * @param labels                User-defined metadata labels for the interaction.
 * @param cacheControl          Request-level prefix caching controls for this turn (write-only in the OpenAPI schema; set via {@link InteractionParams.ModelInteractionParams} and not returned in server responses).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Interaction(
    String id,
    String model,
    String agent,
    @JsonProperty("agent_config") Config.AgentConfig agentConfig,
    Instant created,
    Instant updated,
    Status status,
    List<Step> steps,
    Usage usage,
    @JsonProperty("previous_interaction_id") String previousInteractionId,
    @JsonProperty("environment_id") String environmentId,
    @Deprecated @JsonProperty("cached_content") String cachedContent,
    @JsonProperty("safety_settings") List<SafetySetting> safetySettings,
    List<Events.Error> errors,
    @JsonProperty("continuation_token") String continuationToken,
    @JsonProperty("max_total_tokens") String maxTotalTokens,
    @JsonProperty("webhook_config") WebhookConfig webhookConfig,
    Map<String, String> labels,
    @JsonProperty("cache_control") CacheControl cacheControl
) {
    /**
     * Backward-compatible constructor without {@code cacheControl}.
     *
     * @param id                    The unique identifier for the interaction.
     * @param model                 The model used for the interaction.
     * @param agent                 The agent used for the interaction.
     * @param agentConfig           The agent configuration.
     * @param created               Creation timestamp.
     * @param updated               Last update timestamp.
     * @param status                The status of the interaction.
     * @param steps                 List of steps.
     * @param usage                 Token usage details.
     * @param previousInteractionId ID of the previous interaction in the conversation.
     * @param environmentId         ID of the environment.
     * @param cachedContent         URI of the cached content used.
     * @param safetySettings        The safety settings to apply.
     * @param errors                Diagnostic faults or platform errors recorded on the interaction.
     * @param continuationToken     Opaque token to resume a long decode.
     * @param maxTotalTokens        Max total tokens for the agent run.
     * @param webhookConfig         Webhook configuration.
     * @param labels                User-defined metadata labels.
     */
    public Interaction(
        String id,
        String model,
        String agent,
        Config.AgentConfig agentConfig,
        Instant created,
        Instant updated,
        Status status,
        List<Step> steps,
        Usage usage,
        String previousInteractionId,
        String environmentId,
        String cachedContent,
        List<SafetySetting> safetySettings,
        List<Events.Error> errors,
        String continuationToken,
        String maxTotalTokens,
        WebhookConfig webhookConfig,
        Map<String, String> labels
    ) {
        this(id, model, agent, agentConfig, created, updated, status, steps, usage, previousInteractionId, environmentId, cachedContent, safetySettings, errors, continuationToken, maxTotalTokens, webhookConfig, labels, null);
    }

    /**
     * Backward-compatible constructor without maxTotalTokens, webhookConfig, labels, or cacheControl.
     *
     * @param id                    The unique identifier for the interaction.
     * @param model                 The model used for the interaction.
     * @param agent                 The agent used for the interaction.
     * @param agentConfig           The agent configuration.
     * @param created               Creation timestamp.
     * @param updated               Last update timestamp.
     * @param status                The status of the interaction.
     * @param steps                 List of steps.
     * @param usage                 Token usage details.
     * @param previousInteractionId ID of the previous interaction in the conversation.
     * @param environmentId         ID of the environment.
     * @param cachedContent         URI of the cached content used.
     * @param safetySettings        The safety settings to apply.
     * @param errors                Diagnostic faults or platform errors recorded on the interaction.
     * @param continuationToken     Opaque token to resume a long decode.
     */
    public Interaction(
        String id,
        String model,
        String agent,
        Config.AgentConfig agentConfig,
        Instant created,
        Instant updated,
        Status status,
        List<Step> steps,
        Usage usage,
        String previousInteractionId,
        String environmentId,
        String cachedContent,
        List<SafetySetting> safetySettings,
        List<Events.Error> errors,
        String continuationToken
    ) {
        this(id, model, agent, agentConfig, created, updated, status, steps, usage, previousInteractionId, environmentId, cachedContent, safetySettings, errors, continuationToken, null, null, null, null);
    }

    /**
     * Backward-compatible constructor without continuationToken.
     *
     * @param id                    The unique identifier for the interaction.
     * @param model                 The model used for the interaction.
     * @param agent                 The agent used for the interaction.
     * @param agentConfig           The agent configuration.
     * @param created               Creation timestamp.
     * @param updated               Last update timestamp.
     * @param status                The status of the interaction.
     * @param steps                 List of steps.
     * @param usage                 Token usage details.
     * @param previousInteractionId ID of the previous interaction in the conversation.
     * @param environmentId         ID of the environment.
     * @param cachedContent         URI of the cached content used.
     * @param safetySettings        The safety settings to apply.
     * @param errors                Diagnostic faults or platform errors recorded on the interaction.
     */
    public Interaction(
        String id,
        String model,
        String agent,
        Config.AgentConfig agentConfig,
        Instant created,
        Instant updated,
        Status status,
        List<Step> steps,
        Usage usage,
        String previousInteractionId,
        String environmentId,
        String cachedContent,
        List<SafetySetting> safetySettings,
        List<Events.Error> errors
    ) {
        this(id, model, agent, agentConfig, created, updated, status, steps, usage, previousInteractionId, environmentId, cachedContent, safetySettings, errors, null, null, null, null, null);
    }

    /**
     * Backward-compatible constructor without errors or continuationToken.
     *
     * @param id                    The unique identifier for the interaction.
     * @param model                 The model used for the interaction.
     * @param agent                 The agent used for the interaction.
     * @param agentConfig           The agent configuration.
     * @param created               Creation timestamp.
     * @param updated               Last update timestamp.
     * @param status                The status of the interaction.
     * @param steps                 List of steps.
     * @param usage                 Token usage details.
     * @param previousInteractionId ID of the previous interaction in the conversation.
     * @param environmentId         ID of the environment.
     * @param cachedContent         URI of the cached content used.
     * @param safetySettings        The safety settings to apply.
     */
    public Interaction(
        String id,
        String model,
        String agent,
        Config.AgentConfig agentConfig,
        Instant created,
        Instant updated,
        Status status,
        List<Step> steps,
        Usage usage,
        String previousInteractionId,
        String environmentId,
        String cachedContent,
        List<SafetySetting> safetySettings
    ) {
        this(id, model, agent, agentConfig, created, updated, status, steps, usage, previousInteractionId, environmentId, cachedContent, safetySettings, null, null, null, null, null, null);
    }

    /**
     * Extracts the concatenated text from the last consecutive model output steps
     * (including across multi-hop Long Decode steps that may have interleaved thought steps).
     *
     * @return The output text, or null if not found.
     */
    public String outputText() {
        if (steps == null || steps.isEmpty()) {
            return null;
        }

        StringBuilder textBuilder = new StringBuilder();
        boolean done = false;

        for (int i = steps.size() - 1; i >= 0; i--) {
            Step step = steps.get(i);
            if (done) break;

            if (step instanceof Step.ModelOutputStep modelOutputStep) {
                if (modelOutputStep.content() != null) {
                    for (int j = modelOutputStep.content().size() - 1; j >= 0; j--) {
                        Content content = modelOutputStep.content().get(j);
                        if (content instanceof Content.TextContent textContent) {
                            textBuilder.insert(0, textContent.text());
                        } else {
                            done = true;
                            break;
                        }
                    }
                }
            } else if (step instanceof Step.ThoughtStep) {
                // Skip interleaved thought steps during multi-hop Long Decode
                continue;
            } else {
                break;
            }
        }

        String result = textBuilder.toString();
        return result.isEmpty() ? null : result;
    }

    /**
     * Extracts the last image generated by the model in response to the current request.
     *
     * @return The image content, or null if not found.
     */
    public Content.ImageContent outputImage() {
        if (steps == null || steps.isEmpty()) return null;
        for (int i = steps.size() - 1; i >= 0; i--) {
            Step step = steps.get(i);
            if (step instanceof Step.UserInputStep || step instanceof Step.SystemInputStep) break;
            if (step instanceof Step.ModelOutputStep modelOutputStep && modelOutputStep.content() != null) {
                for (int j = modelOutputStep.content().size() - 1; j >= 0; j--) {
                    Content content = modelOutputStep.content().get(j);
                    if (content instanceof Content.ImageContent imageContent) {
                        return imageContent;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Extracts all images generated by the model in response to the current request in output order
     * (useful for multi-layer decomposition and layered SVG + PNG preview responses).
     *
     * @return An unmodifiable list of generated {@link Content.ImageContent} items (empty if none).
     */
    public List<Content.ImageContent> outputImages() {
        if (steps == null || steps.isEmpty()) return List.of();
        List<Content.ImageContent> images = new ArrayList<>();
        for (int i = steps.size() - 1; i >= 0; i--) {
            Step step = steps.get(i);
            if (step instanceof Step.UserInputStep || step instanceof Step.SystemInputStep) break;
            if (step instanceof Step.ModelOutputStep modelOutputStep && modelOutputStep.content() != null) {
                for (int j = modelOutputStep.content().size() - 1; j >= 0; j--) {
                    Content content = modelOutputStep.content().get(j);
                    if (content instanceof Content.ImageContent imageContent) {
                        images.add(imageContent);
                    }
                }
            }
        }
        Collections.reverse(images);
        return List.copyOf(images);
    }

    /**
     * Extracts the layered SVG image ({@code image/svg+xml}) generated by the model in response to
     * the current request, if present (e.g. when using {@link Config.ImageConfig#svgLayering()}).
     *
     * @return The SVG {@link Content.ImageContent}, or null if not found.
     */
    public Content.ImageContent outputSvg() {
        for (Content.ImageContent image : outputImages()) {
            if (image.isSvg()) {
                return image;
            }
        }
        return null;
    }

    /**
     * Extracts the last audio generated by the model in response to the current request.
     *
     * @return The audio content, or null if not found.
     */
    public Content.AudioContent outputAudio() {
        if (steps == null || steps.isEmpty()) return null;
        for (int i = steps.size() - 1; i >= 0; i--) {
            Step step = steps.get(i);
            if (step instanceof Step.UserInputStep || step instanceof Step.SystemInputStep) break;
            if (step instanceof Step.ModelOutputStep modelOutputStep && modelOutputStep.content() != null) {
                for (int j = modelOutputStep.content().size() - 1; j >= 0; j--) {
                    Content content = modelOutputStep.content().get(j);
                    if (content instanceof Content.AudioContent audioContent) {
                        return audioContent;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Extracts the last video generated by the model in response to the current request.
     *
     * @return The video content, or null if not found.
     */
    public Content.VideoContent outputVideo() {
        if (steps == null || steps.isEmpty()) return null;
        for (int i = steps.size() - 1; i >= 0; i--) {
            Step step = steps.get(i);
            if (step instanceof Step.UserInputStep || step instanceof Step.SystemInputStep) break;
            if (step instanceof Step.ModelOutputStep modelOutputStep && modelOutputStep.content() != null) {
                for (int j = modelOutputStep.content().size() - 1; j >= 0; j--) {
                    Content content = modelOutputStep.content().get(j);
                    if (content instanceof Content.VideoContent videoContent) {
                        return videoContent;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Represents a single turn in an interaction.
     *
     * @param role    The role of the participant.
     * @param content The type-safe content of the turn (text string or list of content parts).
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Turn(
        Role role,
        TurnContent content
    ) {
        /**
         * Creates a Turn with a string text content.
         *
         * @param role The role.
         * @param text The text content.
         */
        public Turn(Role role, String text) {
            this(role, text != null ? TurnContent.of(text) : null);
        }

        /**
         * Creates a Turn with a list of content parts.
         *
         * @param role  The role.
         * @param parts The content parts.
         */
        public Turn(Role role, List<Content> parts) {
            this(role, parts != null ? TurnContent.of(parts) : null);
        }

        /**
         * Creates a Turn with content parts.
         *
         * @param role  The role.
         * @param parts The content parts.
         */
        public Turn(Role role, Content... parts) {
            this(role, parts != null ? TurnContent.of(parts) : null);
        }

        /**
         * Backward-compatible constructor accepting Object content.
         *
         * @param role    The role.
         * @param content The content object (String, Content, or List&lt;Content&gt;).
         */
        public Turn(Role role, Object content) {
            this(role, content != null ? TurnContent.of(content) : null);
        }

        /**
         * Returns the text of the turn, if text-based.
         *
         * @return The text content, or null if parts-based.
         */
        public String text() {
            return content != null ? content.text() : null;
        }

        /**
         * Returns the content parts of the turn, if parts-based.
         *
         * @return The parts list, or null if text-based.
         */
        public List<Content> parts() {
            return content != null ? content.parts() : null;
        }

        /**
         * Creates a user turn with text.
         *
         * @param text The text.
         * @return A user Turn.
         */
        public static Turn user(String text) {
            return new Turn(Role.USER, text);
        }

        /**
         * Creates a user turn with content parts.
         *
         * @param parts The content parts.
         * @return A user Turn.
         */
        public static Turn user(Content... parts) {
            return new Turn(Role.USER, parts);
        }

        /**
         * Creates a user turn with a list of content parts.
         *
         * @param parts The list of content parts.
         * @return A user Turn.
         */
        public static Turn user(List<Content> parts) {
            return new Turn(Role.USER, parts);
        }

        /**
         * Creates a model turn with text.
         *
         * @param text The text.
         * @return A model Turn.
         */
        public static Turn model(String text) {
            return new Turn(Role.MODEL, text);
        }

        /**
         * Creates a model turn with content parts.
         *
         * @param parts The content parts.
         * @return A model Turn.
         */
        public static Turn model(Content... parts) {
            return new Turn(Role.MODEL, parts);
        }

        /**
         * Creates a model turn with a list of content parts.
         *
         * @param parts The list of content parts.
         * @return A model Turn.
         */
        public static Turn model(List<Content> parts) {
            return new Turn(Role.MODEL, parts);
        }
    }

    /**
     * Token usage details.
     *
     * @param totalInputTokens        Total input tokens.
     * @param initialInputTokens      Number of input tokens used in the first turn of this interaction.
     * @param inputTokensByModality   Input tokens broken down by modality.
     * @param totalCachedTokens       Total cached tokens.
     * @param cachedTokensByModality  Cached tokens broken down by modality.
     * @param totalOutputTokens       Total output tokens.
     * @param outputTokensByModality  Output tokens broken down by modality.
     * @param totalToolUseTokens      Total tool use tokens.
     * @param toolUseTokensByModality Tool use tokens broken down by modality.
     * @param totalThoughtTokens      Total thought (reasoning) tokens.
     * @param totalTokens             Total tokens.
     * @param groundingToolCount      Grounding tool counts.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Usage(
        @JsonProperty("total_input_tokens") Integer totalInputTokens,
        @JsonProperty("initial_input_tokens") Integer initialInputTokens,
        @JsonProperty("input_tokens_by_modality") List<ModalityTokens> inputTokensByModality,
        @JsonProperty("total_cached_tokens") Integer totalCachedTokens,
        @JsonProperty("cached_tokens_by_modality") List<ModalityTokens> cachedTokensByModality,
        @JsonProperty("total_output_tokens") Integer totalOutputTokens,
        @JsonProperty("output_tokens_by_modality") List<ModalityTokens> outputTokensByModality,
        @JsonProperty("total_tool_use_tokens") Integer totalToolUseTokens,
        @JsonProperty("tool_use_tokens_by_modality") List<ModalityTokens> toolUseTokensByModality,
        @JsonProperty("total_thought_tokens") Integer totalThoughtTokens,
        @JsonProperty("total_tokens") Integer totalTokens,
        @JsonProperty("grounding_tool_count") List<GroundingToolCount> groundingToolCount
    ) {
        /**
         * Backward-compatible constructor without initialInputTokens.
         *
         * @param totalInputTokens        Total input tokens.
         * @param inputTokensByModality   Input tokens broken down by modality.
         * @param totalCachedTokens       Total cached tokens.
         * @param cachedTokensByModality  Cached tokens broken down by modality.
         * @param totalOutputTokens       Total output tokens.
         * @param outputTokensByModality  Output tokens broken down by modality.
         * @param totalToolUseTokens      Total tool use tokens.
         * @param toolUseTokensByModality Tool use tokens broken down by modality.
         * @param totalThoughtTokens      Total thought (reasoning) tokens.
         * @param totalTokens             Total tokens.
         * @param groundingToolCount      Grounding tool counts.
         */
        public Usage(
            Integer totalInputTokens,
            List<ModalityTokens> inputTokensByModality,
            Integer totalCachedTokens,
            List<ModalityTokens> cachedTokensByModality,
            Integer totalOutputTokens,
            List<ModalityTokens> outputTokensByModality,
            Integer totalToolUseTokens,
            List<ModalityTokens> toolUseTokensByModality,
            Integer totalThoughtTokens,
            Integer totalTokens,
            List<GroundingToolCount> groundingToolCount
        ) {
            this(totalInputTokens, null, inputTokensByModality, totalCachedTokens, cachedTokensByModality, totalOutputTokens, outputTokensByModality, totalToolUseTokens, toolUseTokensByModality, totalThoughtTokens, totalTokens, groundingToolCount);
        }
    }

    /**
     * Tokens broken down by modality.
     *
     * @param modality The modality.
     * @param tokens   The number of tokens.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ModalityTokens(
        Modality modality,
        Integer tokens
    ) {}

    /**
     * Grounding tool count.
     *
     * @param count The number of grounding tool counts.
     * @param type  The grounding tool type associated with the count ("google_search", "google_maps").
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GroundingToolCount(
        Integer count,
        String type
    ) {}

    /**
     * Interaction modalities.
     */
    public enum Modality {
        /** Text modality. */
        @JsonProperty("text") TEXT,
        /** Image modality. */
        @JsonProperty("image") IMAGE,
        /** Audio modality. */
        @JsonProperty("audio") AUDIO,
        /** Video modality. */
        @JsonProperty("video") VIDEO
    }

    /**
     * Interaction status.
     */
    public enum Status {
        /** Interaction queued for execution (deprecated). */
        @Deprecated
        @JsonProperty("queued") QUEUED,
        /** Interaction in progress. */
        @JsonProperty("in_progress") IN_PROGRESS,
        /** Interaction requires user action. */
        @JsonProperty("requires_action") REQUIRES_ACTION,
        /** Interaction completed successfully. */
        @JsonProperty("completed") COMPLETED,
        /** Interaction failed. */
        @JsonProperty("failed") FAILED,
        /** Interaction cancelled. */
        @JsonProperty("cancelled") CANCELLED,
        /** Interaction incomplete. */
        @JsonProperty("incomplete") INCOMPLETE,
        /** Interaction budget exceeded (deprecated in favor of INCOMPLETE). */
        @Deprecated
        @JsonProperty("budget_exceeded") BUDGET_EXCEEDED,
        /** The interaction requires at least one more request using continuation_token to be completed. */
        @JsonProperty("requires_continuation") REQUIRES_CONTINUATION;
        
        /**
         * Checks whether the status represents a finished (terminal) state.
         *
         * @return true if the status is COMPLETED, FAILED, CANCELLED, INCOMPLETE, or BUDGET_EXCEEDED.
         */
        public boolean isFinished() {
            return this == COMPLETED || this == FAILED || this == CANCELLED || this == INCOMPLETE || this == BUDGET_EXCEEDED;
        }

        /**
         * Checks whether the status represents an incomplete state (e.g. token budget limit reached).
         *
         * @return true if INCOMPLETE.
         */
        public boolean isIncomplete() {
            return this == INCOMPLETE;
        }

        /**
         * Checks whether the status requires a continuation request using {@link #continuationToken()}.
         *
         * @return true if REQUIRES_CONTINUATION.
         */
        public boolean requiresContinuation() {
            return this == REQUIRES_CONTINUATION;
        }

        /**
         * Checks whether the status represents a successfully completed state.
         *
         * @return true if COMPLETED.
         */
        public boolean isCompleted() {
            return this == COMPLETED;
        }

        /**
         * Checks whether the status represents a failed state.
         *
         * @return true if FAILED.
         */
        public boolean isFailed() {
            return this == FAILED;
        }
    }

    /**
     * Interaction participant role.
     */
    public enum Role {
        /** User role. */
        @JsonProperty("user") USER,
        /** Model role. */
        @JsonProperty("model") MODEL,
        /** Agent role. */
        @JsonProperty("agent") AGENT
    }

    /**
     * Returns a new builder for Interaction.
     * @return a new builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for Interaction.
     */
    public static class Builder {
        private String id;
        private String model;
        private String agent;
        private Config.AgentConfig agentConfig;
        private Instant created;
        private Instant updated;
        private Status status;
        private List<Step> steps;
        private Usage usage;
        private String previousInteractionId;
        private String environmentId;
        private String cachedContent;
        private List<SafetySetting> safetySettings;
        private List<Events.Error> errors;
        private String continuationToken;
        private String maxTotalTokens;
        private WebhookConfig webhookConfig;
        private Map<String, String> labels;
        private CacheControl cacheControl;

        /** Creates a new Builder. */
        public Builder() {}

        /**
         * Sets the ID.
         * @param id the id.
         * @return this builder.
         */
        public Builder id(String id) { this.id = id; return this; }

        /**
         * Sets the model.
         * @param model the model.
         * @return this builder.
         */
        public Builder model(String model) { this.model = model; return this; }

        /**
         * Sets the agent.
         * @param agent the agent.
         * @return this builder.
         */
        public Builder agent(String agent) { this.agent = agent; return this; }

        /**
         * Sets the agent config.
         * @param agentConfig the agent config.
         * @return this builder.
         */
        public Builder agentConfig(Config.AgentConfig agentConfig) { this.agentConfig = agentConfig; return this; }

        /**
         * Sets the created time.
         * @param created the created time.
         * @return this builder.
         */
        public Builder created(Instant created) { this.created = created; return this; }

        /**
         * Sets the updated time.
         * @param updated the updated time.
         * @return this builder.
         */
        public Builder updated(Instant updated) { this.updated = updated; return this; }

        /**
         * Sets the status.
         * @param status the status.
         * @return this builder.
         */
        public Builder status(Status status) { this.status = status; return this; }

        /**
         * Sets the steps.
         * @param steps the steps.
         * @return this builder.
         */
        public Builder steps(List<Step> steps) { this.steps = steps; return this; }

        /**
         * Sets the usage.
         * @param usage the usage.
         * @return this builder.
         */
        public Builder usage(Usage usage) { this.usage = usage; return this; }

        /**
         * Sets the previous interaction ID.
         * @param previousInteractionId the ID.
         * @return this builder.
         */
        public Builder previousInteractionId(String previousInteractionId) { this.previousInteractionId = previousInteractionId; return this; }

        /**
         * Sets the environment ID.
         * @param environmentId the environment ID.
         * @return this builder.
         */
        public Builder environmentId(String environmentId) { this.environmentId = environmentId; return this; }

        /**
         * Sets the cached content.
         * @param cachedContent the cached content.
         * @return this builder.
         * @deprecated Deprecated in the Gemini Interactions API.
         */
        @Deprecated
        public Builder cachedContent(String cachedContent) { this.cachedContent = cachedContent; return this; }

        /**
         * Sets the safety settings.
         * @param safetySettings the safety settings.
         * @return this builder.
         */
        public Builder safetySettings(List<SafetySetting> safetySettings) { this.safetySettings = safetySettings; return this; }

        /**
         * Sets the errors.
         * @param errors the list of diagnostic errors.
         * @return this builder.
         */
        public Builder errors(List<Events.Error> errors) { this.errors = errors; return this; }

        /**
         * Sets the continuation token.
         * @param continuationToken the continuation token.
         * @return this builder.
         */
        public Builder continuationToken(String continuationToken) { this.continuationToken = continuationToken; return this; }

        /**
         * Sets the max total tokens.
         * @param maxTotalTokens the max total tokens.
         * @return this builder.
         */
        public Builder maxTotalTokens(String maxTotalTokens) { this.maxTotalTokens = maxTotalTokens; return this; }

        /**
         * Sets the webhook configuration.
         * @param webhookConfig the webhook configuration.
         * @return this builder.
         */
        public Builder webhookConfig(WebhookConfig webhookConfig) { this.webhookConfig = webhookConfig; return this; }

        /**
         * Sets the labels map.
         * @param labels the labels map.
         * @return this builder.
         */
        public Builder labels(Map<String, String> labels) { this.labels = labels; return this; }

        /**
         * Adds a single label key-value pair.
         * @param key the label key.
         * @param value the label value.
         * @return this builder.
         */
        public Builder label(String key, String value) {
            if (this.labels == null) {
                this.labels = new HashMap<>();
            }
            this.labels.put(key, value);
            return this;
        }

        /**
         * Sets request-level prefix caching controls.
         * @param cacheControl the cache control configuration.
         * @return this builder.
         */
        public Builder cacheControl(CacheControl cacheControl) { this.cacheControl = cacheControl; return this; }

        /**
         * Sets request-level prefix caching controls from a {@link RequestCacheControl}.
         * @param cacheControl the structured cache control configuration.
         * @return this builder.
         */
        public Builder cacheControl(RequestCacheControl cacheControl) {
            this.cacheControl = cacheControl != null ? CacheControl.of(cacheControl) : null;
            return this;
        }

        /**
         * Sets request-level prefix caching controls from a mode string (e.g. {@code "off"}).
         * @param mode the cache control mode string.
         * @return this builder.
         */
        public Builder cacheControl(String mode) {
            this.cacheControl = mode != null ? CacheControl.of(mode) : null;
            return this;
        }

        /**
         * Builds the Interaction.
         * @return the new Interaction.
         */
        public Interaction build() {
            return new Interaction(id, model, agent, agentConfig, created, updated, status, steps, usage, previousInteractionId, environmentId, cachedContent, safetySettings, errors, continuationToken, maxTotalTokens, webhookConfig, labels, cacheControl);
        }
    }
}
