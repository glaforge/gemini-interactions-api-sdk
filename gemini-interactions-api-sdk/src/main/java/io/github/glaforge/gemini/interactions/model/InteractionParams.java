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

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.glaforge.gemini.interactions.model.deserializer.InteractionRequestDeserializer;
import io.github.glaforge.gemini.schema.Schema;
import tools.jackson.databind.annotation.JsonDeserialize;

import static io.github.glaforge.gemini.schema.GSchema.fromJson;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Request parameters for creating interactions.
 */
public class InteractionParams {

    /** Private constructor to prevent instantiation. */
    private InteractionParams() {}

    /**
     * Service tier for the interaction.
     */
    public enum ServiceTier {
        /** Flex service tier. */
        @JsonProperty("flex") FLEX,
        /** Standard service tier. */
        @JsonProperty("standard") STANDARD,
        /** Priority service tier. */
        @JsonProperty("priority") PRIORITY,
        /** Deferred service tier (deprecated). */
        @Deprecated
        @JsonProperty("deferred") DEFERRED
    }

    /**
     * Common interface for all interaction requests.
     */
    @JsonDeserialize(using = InteractionRequestDeserializer.class)
    public sealed interface Request permits ModelInteractionParams, AgentInteractionParams {
        /**
         * Returns whether the response should be streamed.
         * @return whether the response should be streamed.
         */
        Boolean stream();

        /**
         * Returns the interaction input payload.
         * @return the interaction input.
         */
        InteractionInput input();
    }

    /**
     * Parameters for creating a model interaction.
     *
     * @param model                 The model to use (e.g., "gemini-2.5-flash").
     * @param input                 Optional type-safe input content (text, contents, turns, or steps); may be omitted when resuming via {@code continuationToken}.
     * @param generationConfig      Configuration for generation.
     * @param tools                 List of tools available for the interaction.
     * @param stream                Whether to stream the response.
     * @param store                 Whether to store the interaction.
     * @param background            Whether to run in background.
     * @param systemInstruction     System instruction for the model.
     * @param responseModalities    Requested response modalities.
     * @param responseFormat        Requested response format (JSON Schema).
     * @param previousInteractionId ID of the previous interaction to continue.
     * @param serviceTier           The service tier for the interaction.
     * @param cachedContent         The cached content to use (deprecated).
     * @param safetySettings        The safety settings to apply.
     * @param continuationToken     Opaque token to resume a long decode from the latest checkpoint.
     * @param environment           The environment configuration or ID for the interaction.
     * @param webhookConfig         Webhook configuration for receiving completion notifications.
     * @param labels                User-defined metadata labels for the interaction.
     * @param cacheControl          Request-level prefix caching controls for this turn.
     */
    @JsonDeserialize
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ModelInteractionParams(
        String model,
        InteractionInput input,
        @JsonProperty("generation_config") Config.GenerationConfig generationConfig,
        List<Tool> tools,
        Boolean stream,
        Boolean store,
        Boolean background,
        @JsonProperty("system_instruction") String systemInstruction,
        @Deprecated @JsonProperty("response_modalities") List<Interaction.Modality> responseModalities,
        @JsonProperty("response_format") Config.ResponseFormat responseFormat,
        @JsonProperty("previous_interaction_id") String previousInteractionId,
        @JsonProperty("service_tier") ServiceTier serviceTier,
        @Deprecated @JsonProperty("cached_content") String cachedContent,
        @JsonProperty("safety_settings") List<SafetySetting> safetySettings,
        @JsonProperty("continuation_token") String continuationToken,
        BaseEnvironment environment,
        @JsonProperty("webhook_config") WebhookConfig webhookConfig,
        Map<String, String> labels,
        @JsonProperty("cache_control") CacheControl cacheControl
    ) implements Request {

        /**
         * Backward-compatible constructor without {@code cacheControl}.
         *
         * @param model                 The model.
         * @param input                 The input.
         * @param generationConfig      The generation config.
         * @param tools                 The tools.
         * @param stream                Whether to stream.
         * @param store                 Whether to store.
         * @param background            Whether background.
         * @param systemInstruction     The system instruction.
         * @param responseModalities    The response modalities.
         * @param responseFormat        The response format.
         * @param previousInteractionId The previous interaction id.
         * @param serviceTier           The service tier.
         * @param cachedContent         The cached content.
         * @param safetySettings        The safety settings.
         * @param continuationToken     The continuation token.
         * @param environment           The environment configuration or ID.
         * @param webhookConfig         The webhook configuration.
         * @param labels                The labels map.
         */
        public ModelInteractionParams(
            String model,
            InteractionInput input,
            Config.GenerationConfig generationConfig,
            List<Tool> tools,
            Boolean stream,
            Boolean store,
            Boolean background,
            String systemInstruction,
            List<Interaction.Modality> responseModalities,
            Config.ResponseFormat responseFormat,
            String previousInteractionId,
            ServiceTier serviceTier,
            String cachedContent,
            List<SafetySetting> safetySettings,
            String continuationToken,
            BaseEnvironment environment,
            WebhookConfig webhookConfig,
            Map<String, String> labels
        ) {
            this(model, input, generationConfig, tools, stream, store, background,
                systemInstruction, responseModalities, responseFormat,
                previousInteractionId, serviceTier, cachedContent, safetySettings, continuationToken,
                environment, webhookConfig, labels, null);
        }

        /**
         * Backward-compatible constructor without environment, webhookConfig, labels, or cacheControl.
         *
         * @param model                 The model.
         * @param input                 The input.
         * @param generationConfig      The generation config.
         * @param tools                 The tools.
         * @param stream                Whether to stream.
         * @param store                 Whether to store.
         * @param background            Whether background.
         * @param systemInstruction     The system instruction.
         * @param responseModalities    The response modalities.
         * @param responseFormat        The response format.
         * @param previousInteractionId The previous interaction id.
         * @param serviceTier           The service tier.
         * @param cachedContent         The cached content.
         * @param safetySettings        The safety settings.
         * @param continuationToken     The continuation token.
         */
        public ModelInteractionParams(
            String model,
            InteractionInput input,
            Config.GenerationConfig generationConfig,
            List<Tool> tools,
            Boolean stream,
            Boolean store,
            Boolean background,
            String systemInstruction,
            List<Interaction.Modality> responseModalities,
            Config.ResponseFormat responseFormat,
            String previousInteractionId,
            ServiceTier serviceTier,
            String cachedContent,
            List<SafetySetting> safetySettings,
            String continuationToken
        ) {
            this(model, input, generationConfig, tools, stream, store, background,
                systemInstruction, responseModalities, responseFormat,
                previousInteractionId, serviceTier, cachedContent, safetySettings, continuationToken,
                null, null, null, null);
        }

        /**
         * Backward-compatible constructor without continuationToken.
         *
         * @param model                 The model.
         * @param input                 The input.
         * @param generationConfig      The generation config.
         * @param tools                 The tools.
         * @param stream                Whether to stream.
         * @param store                 Whether to store.
         * @param background            Whether background.
         * @param systemInstruction     The system instruction.
         * @param responseModalities    The response modalities.
         * @param responseFormat        The response format.
         * @param previousInteractionId The previous interaction id.
         * @param serviceTier           The service tier.
         * @param cachedContent         The cached content.
         * @param safetySettings        The safety settings.
         */
        public ModelInteractionParams(
            String model,
            InteractionInput input,
            Config.GenerationConfig generationConfig,
            List<Tool> tools,
            Boolean stream,
            Boolean store,
            Boolean background,
            String systemInstruction,
            List<Interaction.Modality> responseModalities,
            Config.ResponseFormat responseFormat,
            String previousInteractionId,
            ServiceTier serviceTier,
            String cachedContent,
            List<SafetySetting> safetySettings
        ) {
            this(model, input, generationConfig, tools, stream, store, background,
                systemInstruction, responseModalities, responseFormat,
                previousInteractionId, serviceTier, cachedContent, safetySettings, null,
                null, null, null, null);
        }

        /**
         * Backward-compatible constructor accepting Object input.
         *
         * @param model                 The model.
         * @param input                 The input object.
         * @param generationConfig      The generation config.
         * @param tools                 The tools.
         * @param stream                Whether to stream.
         * @param store                 Whether to store.
         * @param background            Whether background.
         * @param systemInstruction     The system instruction.
         * @param responseModalities    The response modalities.
         * @param responseFormat        The response format.
         * @param previousInteractionId The previous interaction id.
         * @param serviceTier           The service tier.
         * @param cachedContent         The cached content.
         * @param safetySettings        The safety settings.
         */
        public ModelInteractionParams(
            String model,
            Object input,
            Config.GenerationConfig generationConfig,
            List<Tool> tools,
            Boolean stream,
            Boolean store,
            Boolean background,
            String systemInstruction,
            List<Interaction.Modality> responseModalities,
            Config.ResponseFormat responseFormat,
            String previousInteractionId,
            ServiceTier serviceTier,
            String cachedContent,
            List<SafetySetting> safetySettings
        ) {
            this(model, input != null ? InteractionInput.of(input) : null, generationConfig, tools,
                stream, store, background, systemInstruction, responseModalities, responseFormat,
                previousInteractionId, serviceTier, cachedContent, safetySettings, null,
                null, null, null, null);
        }

        /**
         * Returns a new builder for model interaction parameters.
         * @return a new builder for model interaction parameters.
         */
        public static Builder builder() { return new Builder(); }
        /** Builder for CreateModelInteractionParams. */
        public static class Builder {
            /** Creates a new Builder. */
            public Builder() {}
            private String model;
            private InteractionInput input;
            private Config.GenerationConfig generationConfig;
            private List<Tool> tools;
            private Boolean stream;
            private Boolean store;
            private Boolean background;
            private String systemInstruction;
            private List<Interaction.Modality> responseModalities;
            private Config.ResponseFormat responseFormat;
            private String previousInteractionId;
            private ServiceTier serviceTier;

            private String cachedContent;
            private List<SafetySetting> safetySettings;
            private String continuationToken;
            private BaseEnvironment environment;
            private WebhookConfig webhookConfig;
            private Map<String, String> labels;
            private CacheControl cacheControl;

            /**
              * Sets the model.
              *
              * @param model The model to use.
              * @return This builder.
              */
            public Builder model(String model) { this.model = model; return this; }

            /**
             * Sets the input content as an InteractionInput.
             *
             * @param input The input.
             * @return This builder.
             */
            public Builder input(InteractionInput input) { this.input = input; return this; }

            /**
             * Sets the input content as a string.
             *
             * @param text The input text.
             * @return This builder.
             */
            public Builder input(String text) { this.input = text != null ? InteractionInput.of(text) : null; return this; }

            /**
             * Sets the input content as a list of Content objects.
             *
             * @param content The input content.
             * @return This builder.
             */
            public Builder input(Content... content) { this.input = content != null ? InteractionInput.ofContents(content) : null; return this; }

            /**
             * Sets the input content as a list of Content objects.
             *
             * @param content The input content.
             * @return This builder.
             */
            public Builder inputContents(List<Content> content) { this.input = content != null ? InteractionInput.ofContents(content) : null; return this; }
            /**
             * Sets the input using one or more Steps.
             *
             * @param steps The input steps.
             * @return This builder.
             */
            public Builder input(Step... steps) { this.input = steps != null ? InteractionInput.ofSteps(steps) : null; return this; }
            /**
             * Sets the input using a list of Steps.
             *
             * @param steps The input steps.
             * @return This builder.
             */
            public Builder inputSteps(List<Step> steps) { this.input = steps != null ? InteractionInput.ofSteps(steps) : null; return this; }

            /**
             * Sets the input content as a list of Turns (multi-turn history).
             *
             * @param turns The input turns.
             * @return This builder.
             */
            public Builder input(Interaction.Turn... turns) { this.input = turns != null ? InteractionInput.ofTurns(turns) : null; return this; }

            /**
             * Sets the input content as a list of Turns (multi-turn history).
             *
             * @param turns The input turns.
             * @return This builder.
             */
            public Builder inputTurns(List<Interaction.Turn> turns) { this.input = turns != null ? InteractionInput.ofTurns(turns) : null; return this; }

            /**
             * Sets the input content from an arbitrary object.
             *
             * @param input The input object.
             * @return This builder.
             */
            public Builder input(Object input) { this.input = input != null ? InteractionInput.of(input) : null; return this; }

            /**
             * Sets the generation config.
             *
             * @param generationConfig The generation configuration.
             * @return This builder.
             */
            public Builder generationConfig(Config.GenerationConfig generationConfig) { this.generationConfig = generationConfig; return this; }

            /**
             * Sets the tools.
             *
             * @param tools The tools.
             * @return This builder.
             */
            public Builder tools(Tool... tools) { this.tools = List.of(tools); return this; }

            /**
             * Sets the tools.
             *
             * @param tools The list of tools.
             * @return This builder.
             */
            public Builder tools(List<Tool> tools) { this.tools = tools; return this; }

            /**
             * Sets the stream flag.
             *
             * @param stream Whether to stream the response.
             * @return This builder.
             */
            public Builder stream(Boolean stream) { this.stream = stream; return this; }

            /**
             * Sets the store flag.
             *
             * @param store Whether to store the interaction.
             * @return This builder.
             */
            public Builder store(Boolean store) { this.store = store; return this; }

            /**
             * Sets the background flag.
             *
             * @param background Whether to run in background.
             * @return This builder.
             */
            public Builder background(Boolean background) { this.background = background; return this; }

            /**
             * Sets the system instruction.
             *
             * @param systemInstruction The system instruction.
             * @return This builder.
             */
            public Builder systemInstruction(String systemInstruction) { this.systemInstruction = systemInstruction; return this; }

            /**
             * Sets the response modalities.
             *
             * @param responseModalities The response modalities.
             * @return This builder.
             * @deprecated Deprecated in the Gemini Interactions API.
             */
            @Deprecated
            public Builder responseModalities(Interaction.Modality... responseModalities) { this.responseModalities = List.of(responseModalities); return this; }

            /**
             * Sets the response modalities.
             *
             * @param responseModalities The response modalities.
             * @return This builder.
             * @deprecated Deprecated in the Gemini Interactions API.
             */
            @Deprecated
            public Builder responseModalities(List<Interaction.Modality> responseModalities) { this.responseModalities = responseModalities; return this; }

            /**
             * Sets the response format.
             *
             * @param responseFormat The response format.
             * @return This builder.
             */
            public Builder responseFormat(Config.ResponseFormat responseFormat) {
                this.responseFormat = responseFormat;
                return this;
            }

            /**
             * Sets multiple response formats (e.g. requesting both text and image outputs).
             *
             * @param responseFormats The list of response formats.
             * @return This builder.
             */
            public Builder responseFormat(List<Config.ResponseFormat> responseFormats) {
                this.responseFormat = responseFormats != null ? new Config.ResponseFormatList(responseFormats) : null;
                return this;
            }

            /**
             * Sets multiple response formats (e.g. requesting both text and image outputs).
             *
             * @param responseFormats The response formats.
             * @return This builder.
             */
            public Builder responseFormat(Config.ResponseFormat... responseFormats) {
                this.responseFormat = responseFormats != null ? Config.ResponseFormatList.of(responseFormats) : null;
                return this;
            }

            /**
             * Sets the response format using a Map representing a JSON schema.
             *
             * @param responseFormat The schema as a Map.
             * @return This builder.
             */
            public Builder responseFormat(Map<String, Object> responseFormat) {
                this.responseFormat = new Config.TextResponseFormat("text", "application/json", responseFormat);
                return this;
            }

            /**
             * Sets the response format using a Schema object.
             *
             * @param responseFormat The schema object.
             * @return This builder.
             */
            public Builder responseFormat(Schema responseFormat) {
                this.responseFormat = new Config.TextResponseFormat("text", "application/json", responseFormat.toMap());
                return this;
            }

            /**
             * Sets the response format from a JSON string representation.
             *
             * @param responseFormat The JSON string schema.
             * @return This builder.
             */
            public Builder responseFormat(String responseFormat) {
                try {
                    Map<String, Object> map = io.github.glaforge.gemini.schema.GSchema.fromJson(responseFormat).toMap();
                    this.responseFormat = new Config.TextResponseFormat("text", "application/json", map);
                } catch (Exception e) {
                    throw new IllegalArgumentException("Invalid JSON for responseFormat", e);
                }
                return this;
            }

            /**
             * Sets the previous interaction ID.
             *
             * @param previousInteractionId The previous interaction ID.
             * @return This builder.
             */
            public Builder previousInteractionId(String previousInteractionId) { this.previousInteractionId = previousInteractionId; return this; }

            /**
             * Sets the service tier.
             *
             * @param serviceTier The service tier.
             * @return This builder.
             */
            public Builder serviceTier(ServiceTier serviceTier) { this.serviceTier = serviceTier; return this; }

            /**
             * Sets the cached content format identifier.
             *
             * @param cachedContent The cached content formatted path.
             * @return This builder.
             * @deprecated Deprecated in the Gemini Interactions API.
             */
            @Deprecated
            public Builder cachedContent(String cachedContent) { this.cachedContent = cachedContent; return this; }

            /**
             * Sets safety settings.
             *
             * @param safetySettings The safety settings.
             * @return This builder.
             */
            public Builder safetySettings(List<SafetySetting> safetySettings) { this.safetySettings = safetySettings; return this; }

            /**
             * Sets the continuation token to resume a long decode.
             *
             * @param continuationToken The continuation token.
             * @return This builder.
             */
            public Builder continuationToken(String continuationToken) { this.continuationToken = continuationToken; return this; }

            /**
             * Sets the environment using a BaseEnvironment.
             *
             * @param environment The base environment configuration.
             * @return This builder.
             */
            public Builder environment(BaseEnvironment environment) { this.environment = environment; return this; }

            /**
             * Sets the environment using a preset name or existing environment ID string (e.g. "remote" or "env_abc123").
             *
             * @param environment The environment name or ID.
             * @return This builder.
             */
            public Builder environment(String environment) { this.environment = environment != null ? BaseEnvironment.of(environment) : null; return this; }

            /**
             * Sets the environment using an EnvironmentConfig.
             *
             * @param environment The custom environment configuration.
             * @return This builder.
             */
            public Builder environment(EnvironmentConfig environment) { this.environment = environment != null ? BaseEnvironment.of(environment) : null; return this; }

            /**
             * Sets the environment using an arbitrary object.
             *
             * @param environment The environment object.
             * @return This builder.
             */
            public Builder environment(Object environment) { this.environment = environment != null ? BaseEnvironment.of(environment) : null; return this; }

            /**
             * Sets the webhook configuration.
             *
             * @param webhookConfig The webhook configuration.
             * @return This builder.
             */
            public Builder webhookConfig(WebhookConfig webhookConfig) { this.webhookConfig = webhookConfig; return this; }

            /**
             * Sets the user-defined metadata labels map.
             *
             * @param labels The labels map.
             * @return This builder.
             */
            public Builder labels(Map<String, String> labels) { this.labels = labels; return this; }

            /**
             * Adds a single user-defined metadata label key-value pair.
             *
             * @param key   The label key.
             * @param value The label value.
             * @return This builder.
             */
            public Builder label(String key, String value) {
                if (this.labels == null) {
                    this.labels = new HashMap<>();
                }
                this.labels.put(key, value);
                return this;
            }

            /**
             * Sets request-level prefix caching controls for this turn.
             *
             * @param cacheControl The cache control configuration.
             * @return This builder.
             */
            public Builder cacheControl(CacheControl cacheControl) {
                this.cacheControl = cacheControl;
                return this;
            }

            /**
             * Sets request-level prefix caching controls using a structured {@link RequestCacheControl}.
             *
             * @param cacheControl The structured cache control configuration.
             * @return This builder.
             */
            public Builder cacheControl(RequestCacheControl cacheControl) {
                this.cacheControl = cacheControl != null ? CacheControl.of(cacheControl) : null;
                return this;
            }

            /**
             * Sets request-level prefix caching controls using a mode string (e.g. {@code "off"}).
             *
             * @param mode The cache control mode string.
             * @return This builder.
             */
            public Builder cacheControl(String mode) {
                this.cacheControl = mode != null ? CacheControl.of(mode) : null;
                return this;
            }

            /**
             * Disables all cache writes for this turn while still allowing cached-read lookups.
             *
             * @return This builder.
             */
            public Builder cacheControlOff() {
                this.cacheControl = CacheControl.off();
                return this;
            }

            /**
             * Builds the CreateModelInteractionParams.
             *
             * @return The CreateModelInteractionParams parameters.
             */
            public ModelInteractionParams build() {
                return new ModelInteractionParams(model, input, generationConfig, tools, stream, store, background, systemInstruction, responseModalities, responseFormat, previousInteractionId, serviceTier, cachedContent, safetySettings, continuationToken, environment, webhookConfig, labels, cacheControl);
            }
        }
    }

    /**
     * Parameters for creating an agent interaction.
     *
     * @param agent                 The agent to use.
     * @param input                 The input content.
     * @param environment           The environment to use.
     * @param agentConfig           Configuration for the agent.
     * @param generationConfig      Configuration for generation.
     * @param tools                 List of tools available.
     * @param stream                Whether to stream the response.
     * @param store                 Whether to store the interaction.
     * @param background            Whether to run in background.
     * @param systemInstruction     System instruction.
     * @param responseModalities    Requested response modalities.
     * @param responseFormat        Requested response format.
     * @param previousInteractionId ID of the previous interaction.
     * @param serviceTier           The service tier for the interaction.
     * @param safetySettings        The safety settings to apply.
     * @param continuationToken     Opaque token to resume a long decode from the latest checkpoint.
     * @param webhookConfig         Webhook configuration for receiving completion notifications.
     * @param labels                User-defined metadata labels for the interaction.
     */
    @JsonDeserialize
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AgentInteractionParams(
        String agent,
        InteractionInput input,
        BaseEnvironment environment,
        @JsonProperty("agent_config") Config.AgentConfig agentConfig,
        @JsonProperty("generation_config") Config.GenerationConfig generationConfig,
        List<Tool> tools,
        Boolean stream,
        Boolean store,
        Boolean background,
        @JsonProperty("system_instruction") String systemInstruction,
        @Deprecated @JsonProperty("response_modalities") List<Interaction.Modality> responseModalities,
        @JsonProperty("response_format") Config.ResponseFormat responseFormat,
        @JsonProperty("previous_interaction_id") String previousInteractionId,
        @JsonProperty("service_tier") ServiceTier serviceTier,
        @JsonProperty("safety_settings") List<SafetySetting> safetySettings,
        @JsonProperty("continuation_token") String continuationToken,
        @JsonProperty("webhook_config") WebhookConfig webhookConfig,
        Map<String, String> labels
    ) implements Request {

        /**
         * Backward-compatible constructor without webhookConfig or labels.
         *
         * @param agent                 The agent name.
         * @param input                 The input.
         * @param environment           The environment.
         * @param agentConfig           The agent config.
         * @param generationConfig      The generation config.
         * @param tools                 The tools.
         * @param stream                Whether to stream.
         * @param store                 Whether to store.
         * @param background            Whether background.
         * @param systemInstruction     The system instruction.
         * @param responseModalities    The response modalities.
         * @param responseFormat        The response format.
         * @param previousInteractionId The previous interaction id.
         * @param serviceTier           The service tier.
         * @param safetySettings        The safety settings.
         * @param continuationToken     The continuation token.
         */
        public AgentInteractionParams(
            String agent,
            InteractionInput input,
            BaseEnvironment environment,
            Config.AgentConfig agentConfig,
            Config.GenerationConfig generationConfig,
            List<Tool> tools,
            Boolean stream,
            Boolean store,
            Boolean background,
            String systemInstruction,
            List<Interaction.Modality> responseModalities,
            Config.ResponseFormat responseFormat,
            String previousInteractionId,
            ServiceTier serviceTier,
            List<SafetySetting> safetySettings,
            String continuationToken
        ) {
            this(agent, input, environment, agentConfig, generationConfig, tools, stream, store,
                background, systemInstruction, responseModalities, responseFormat,
                previousInteractionId, serviceTier, safetySettings, continuationToken, null, null);
        }

        /**
         * Backward-compatible constructor without continuationToken.
         *
         * @param agent                 The agent name.
         * @param input                 The input.
         * @param environment           The environment.
         * @param agentConfig           The agent config.
         * @param generationConfig      The generation config.
         * @param tools                 The tools.
         * @param stream                Whether to stream.
         * @param store                 Whether to store.
         * @param background            Whether background.
         * @param systemInstruction     The system instruction.
         * @param responseModalities    The response modalities.
         * @param responseFormat        The response format.
         * @param previousInteractionId The previous interaction id.
         * @param serviceTier           The service tier.
         * @param safetySettings        The safety settings.
         */
        public AgentInteractionParams(
            String agent,
            InteractionInput input,
            BaseEnvironment environment,
            Config.AgentConfig agentConfig,
            Config.GenerationConfig generationConfig,
            List<Tool> tools,
            Boolean stream,
            Boolean store,
            Boolean background,
            String systemInstruction,
            List<Interaction.Modality> responseModalities,
            Config.ResponseFormat responseFormat,
            String previousInteractionId,
            ServiceTier serviceTier,
            List<SafetySetting> safetySettings
        ) {
            this(agent, input, environment, agentConfig, generationConfig, tools, stream, store,
                background, systemInstruction, responseModalities, responseFormat,
                previousInteractionId, serviceTier, safetySettings, null, null, null);
        }

        /**
         * Backward-compatible constructor accepting Object input and Object environment.
         *
         * @param agent                 The agent name.
         * @param input                 The input object.
         * @param environment           The environment object.
         * @param agentConfig           The agent config.
         * @param generationConfig      The generation config.
         * @param tools                 The tools.
         * @param stream                Whether to stream.
         * @param store                 Whether to store.
         * @param background            Whether background.
         * @param systemInstruction     The system instruction.
         * @param responseModalities    The response modalities.
         * @param responseFormat        The response format.
         * @param previousInteractionId The previous interaction id.
         * @param serviceTier           The service tier.
         * @param safetySettings        The safety settings.
         */
        public AgentInteractionParams(
            String agent,
            Object input,
            Object environment,
            Config.AgentConfig agentConfig,
            Config.GenerationConfig generationConfig,
            List<Tool> tools,
            Boolean stream,
            Boolean store,
            Boolean background,
            String systemInstruction,
            List<Interaction.Modality> responseModalities,
            Config.ResponseFormat responseFormat,
            String previousInteractionId,
            ServiceTier serviceTier,
            List<SafetySetting> safetySettings
        ) {
            this(agent, input != null ? InteractionInput.of(input) : null,
                environment != null ? BaseEnvironment.of(environment) : null,
                agentConfig, generationConfig, tools, stream, store, background,
                systemInstruction, responseModalities, responseFormat,
                previousInteractionId, serviceTier, safetySettings, null, null, null);
        }

        /**
         * Returns a new builder for agent interaction parameters.
         * @return a new builder for agent interaction parameters.
         */
        public static Builder builder() { return new Builder(); }

        /** Builder for CreateAgentInteractionParams. */
        public static class Builder {
            /** Creates a new Builder. */
            public Builder() {}
            private String agent;
            private InteractionInput input;
            private BaseEnvironment environment;
            private Config.AgentConfig agentConfig;
            private Config.GenerationConfig generationConfig;
            private List<Tool> tools;
            private Boolean stream;
            private Boolean store;
            private Boolean background;
            private String systemInstruction;
            private List<Interaction.Modality> responseModalities;
            private Config.ResponseFormat responseFormat;
            private String previousInteractionId;
            private ServiceTier serviceTier;

            private List<SafetySetting> safetySettings;
            private String continuationToken;
            private WebhookConfig webhookConfig;
            private Map<String, String> labels;

            /**
             * Sets the agent.
             *
             * @param agent The agent name.
             * @return This builder.
             */
            public Builder agent(String agent) { this.agent = agent; return this; }

            /**
             * Sets the input content as an InteractionInput.
             *
             * @param input The input.
             * @return This builder.
             */
            public Builder input(InteractionInput input) { this.input = input; return this; }

            /**
             * Sets the input content as a string.
             *
             * @param text The input text.
             * @return This builder.
             */
            public Builder input(String text) { this.input = text != null ? InteractionInput.of(text) : null; return this; }

            /**
             * Sets the input content as a list of Content objects.
             *
             * @param content The input content.
             * @return This builder.
             */
            public Builder input(Content... content) { this.input = content != null ? InteractionInput.ofContents(content) : null; return this; }

            /**
             * Sets the input content as a list of Content objects.
             *
             * @param content The input content.
             * @return This builder.
             */
            public Builder inputContents(List<Content> content) { this.input = content != null ? InteractionInput.ofContents(content) : null; return this; }
            /**
             * Sets the input using one or more Steps.
             *
             * @param steps The input steps.
             * @return This builder.
             */
            public Builder input(Step... steps) { this.input = steps != null ? InteractionInput.ofSteps(steps) : null; return this; }
            /**
             * Sets the input using a list of Steps.
             *
             * @param steps The input steps.
             * @return This builder.
             */
            public Builder inputSteps(List<Step> steps) { this.input = steps != null ? InteractionInput.ofSteps(steps) : null; return this; }

            /**
             * Sets the input content as a list of Turns (multi-turn history).
             *
             * @param turns The input turns.
             * @return This builder.
             */
            public Builder input(Interaction.Turn... turns) { this.input = turns != null ? InteractionInput.ofTurns(turns) : null; return this; }

             /**
             * Sets the input content as a list of Turns (multi-turn history).
             *
             * @param turns The input turns.
             * @return This builder.
             */
            public Builder inputTurns(List<Interaction.Turn> turns) { this.input = turns != null ? InteractionInput.ofTurns(turns) : null; return this; }

            /**
             * Sets the input content from an arbitrary object.
             *
             * @param input The input object.
             * @return This builder.
             */
            public Builder input(Object input) { this.input = input != null ? InteractionInput.of(input) : null; return this; }

            /**
             * Sets the environment using a BaseEnvironment.
             *
             * @param environment The base environment configuration.
             * @return This builder.
             */
            public Builder environment(BaseEnvironment environment) { this.environment = environment; return this; }

            /**
             * Sets the environment using a preset name or existing environment ID string (e.g. "remote" or "env_abc123").
             *
             * @param environment The environment name or ID.
             * @return This builder.
             */
            public Builder environment(String environment) { this.environment = environment != null ? BaseEnvironment.of(environment) : null; return this; }

            /**
             * Sets the environment using an EnvironmentConfig.
             *
             * @param environment The custom environment configuration.
             * @return This builder.
             */
            public Builder environment(EnvironmentConfig environment) { this.environment = environment != null ? BaseEnvironment.of(environment) : null; return this; }

            /**
             * Sets the environment using an arbitrary object.
             *
             * @param environment The environment object.
             * @return This builder.
             */
            public Builder environment(Object environment) { this.environment = environment != null ? BaseEnvironment.of(environment) : null; return this; }

            /**
             * Sets the agent configuration.
             *
             * @param agentConfig The agent configuration.
             * @return This builder.
             */
            public Builder agentConfig(Config.AgentConfig agentConfig) { this.agentConfig = agentConfig; return this; }

            /**
             * Sets the generation config.
             *
             * @param generationConfig The generation configuration.
             * @return This builder.
             */
            public Builder generationConfig(Config.GenerationConfig generationConfig) { this.generationConfig = generationConfig; return this; }
            /**
             * Sets the tools.
             *
             * @param tools The tools.
             * @return This builder.
             */
            public Builder tools(Tool... tools) { this.tools = List.of(tools); return this; }

            /**
             * Sets the tools.
             *
             * @param tools The list of tools.
             * @return This builder.
             */
            public Builder tools(List<Tool> tools) { this.tools = tools; return this; }

            /**
             * Sets the stream flag.
             *
             * @param stream Whether to stream the response.
             * @return This builder.
             */
            public Builder stream(Boolean stream) { this.stream = stream; return this; }

            /**
             * Sets the store flag.
             *
             * @param store Whether to store the interaction.
             * @return This builder.
             */
            public Builder store(Boolean store) { this.store = store; return this; }

            /**
             * Sets the background flag.
             *
             * @param background Whether to run in background.
             * @return This builder.
             */
            public Builder background(Boolean background) { this.background = background; return this; }

            /**
             * Sets the system instruction.
             *
             * @param systemInstruction The system instruction.
             * @return This builder.
             */
            public Builder systemInstruction(String systemInstruction) { this.systemInstruction = systemInstruction; return this; }

            /**
             * Sets the response modalities.
             *
             * @param responseModalities The response modalities.
             * @return This builder.
             * @deprecated Deprecated in the Gemini Interactions API.
             */
            @Deprecated
            public Builder responseModalities(Interaction.Modality... responseModalities) { this.responseModalities = List.of(responseModalities); return this; }

            /**
             * Sets the response modalities.
             *
             * @param responseModalities The response modalities.
             * @return This builder.
             * @deprecated Deprecated in the Gemini Interactions API.
             */
            @Deprecated
            public Builder responseModalities(List<Interaction.Modality> responseModalities) { this.responseModalities = responseModalities; return this; }

            /**
             * Sets the response format.
             *
             * @param responseFormat The response format.
             * @return This builder.
             */
            public Builder responseFormat(Config.ResponseFormat responseFormat) {
                this.responseFormat = responseFormat;
                return this;
            }

            /**
             * Sets multiple response formats (e.g. requesting both text and image outputs).
             *
             * @param responseFormats The list of response formats.
             * @return This builder.
             */
            public Builder responseFormat(List<Config.ResponseFormat> responseFormats) {
                this.responseFormat = responseFormats != null ? new Config.ResponseFormatList(responseFormats) : null;
                return this;
            }

            /**
             * Sets multiple response formats (e.g. requesting both text and image outputs).
             *
             * @param responseFormats The response formats.
             * @return This builder.
             */
            public Builder responseFormat(Config.ResponseFormat... responseFormats) {
                this.responseFormat = responseFormats != null ? Config.ResponseFormatList.of(responseFormats) : null;
                return this;
            }

            /**
             * Sets the response format from a map.
             *
             * @param responseFormat The response format map.
             * @return This builder.
             */
            public Builder responseFormat(Map<String, Object> responseFormat) {
                this.responseFormat = new Config.TextResponseFormat("text", "application/json", responseFormat);
                return this;
            }

            /**
             * Sets the response format from a schema.
             *
             * @param responseFormat The response format schema.
             * @return This builder.
             */
            public Builder responseFormat(Schema responseFormat) {
                this.responseFormat = new Config.TextResponseFormat("text", "application/json", responseFormat.toMap());
                return this;
            }

            /**
             * Sets the response format from a JSON string.
             *
             * @param responseFormat The response format JSON string.
             * @return This builder.
             */
            public Builder responseFormat(String responseFormat) {
                this.responseFormat = new Config.TextResponseFormat("text", "application/json", fromJson(responseFormat).toMap());
                return this;
            }

            /**
             * Sets the previous interaction ID.
             *
             * @param previousInteractionId The previous interaction ID.
             * @return This builder.
             */
            public Builder previousInteractionId(String previousInteractionId) { this.previousInteractionId = previousInteractionId; return this; }

            /**
             * Sets the service tier.
             *
             * @param serviceTier The service tier.
             * @return This builder.
             */
            public Builder serviceTier(ServiceTier serviceTier) { this.serviceTier = serviceTier; return this; }




            /**
             * Sets safety settings.
             *
             * @param safetySettings The safety settings.
             * @return This builder.
             */
            public Builder safetySettings(List<SafetySetting> safetySettings) { this.safetySettings = safetySettings; return this; }

            /**
             * Sets the continuation token to resume a long decode.
             *
             * @param continuationToken The continuation token.
             * @return This builder.
             */
            public Builder continuationToken(String continuationToken) { this.continuationToken = continuationToken; return this; }

            /**
             * Sets the webhook configuration.
             *
             * @param webhookConfig The webhook configuration.
             * @return This builder.
             */
            public Builder webhookConfig(WebhookConfig webhookConfig) { this.webhookConfig = webhookConfig; return this; }

            /**
             * Sets the user-defined metadata labels map.
             *
             * @param labels The labels map.
             * @return This builder.
             */
            public Builder labels(Map<String, String> labels) { this.labels = labels; return this; }

            /**
             * Adds a single user-defined metadata label key-value pair.
             *
             * @param key   The label key.
             * @param value The label value.
             * @return This builder.
             */
            public Builder label(String key, String value) {
                if (this.labels == null) {
                    this.labels = new HashMap<>();
                }
                this.labels.put(key, value);
                return this;
            }

            /**
             * Builds the CreateAgentInteractionParams.
             *
             * @return The CreateAgentInteractionParams parameters.
             */
            public AgentInteractionParams build() {
                return new AgentInteractionParams(agent, input, environment, agentConfig, generationConfig, tools, stream, store, background, systemInstruction, responseModalities, responseFormat, previousInteractionId, serviceTier, safetySettings, continuationToken, webhookConfig, labels);
            }
        }
    }
}
