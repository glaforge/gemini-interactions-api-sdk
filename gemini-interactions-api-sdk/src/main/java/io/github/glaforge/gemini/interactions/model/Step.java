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

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.github.glaforge.gemini.interactions.model.deserializer.ToolResultDeserializer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * Represents a step in an interaction.
 */
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXISTING_PROPERTY,
    property = "type",
    visible = true,
    defaultImpl = Step.UnknownStep.class
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = Step.SystemInputStep.class, name = "system_input"),
    @JsonSubTypes.Type(value = Step.UserInputStep.class, name = "user_input"),
    @JsonSubTypes.Type(value = Step.ModelOutputStep.class, name = "model_output"),
    @JsonSubTypes.Type(value = Step.ThoughtStep.class, name = "thought"),
    @JsonSubTypes.Type(value = Step.FunctionCallStep.class, name = "function_call"),
    @JsonSubTypes.Type(value = Step.FunctionResultStep.class, name = "function_result"),
    @JsonSubTypes.Type(value = Step.CodeExecutionCallStep.class, name = "code_execution_call"),
    @JsonSubTypes.Type(value = Step.CodeExecutionResultStep.class, name = "code_execution_result"),
    @JsonSubTypes.Type(value = Step.UrlContextCallStep.class, name = "url_context_call"),
    @JsonSubTypes.Type(value = Step.UrlContextResultStep.class, name = "url_context_result"),
    @JsonSubTypes.Type(value = Step.GoogleSearchCallStep.class, name = "google_search_call"),
    @JsonSubTypes.Type(value = Step.GoogleSearchResultStep.class, name = "google_search_result"),
    @JsonSubTypes.Type(value = Step.McpServerToolCallStep.class, name = "mcp_server_tool_call"),
    @JsonSubTypes.Type(value = Step.McpServerToolResultStep.class, name = "mcp_server_tool_result"),
    @JsonSubTypes.Type(value = Step.FileSearchCallStep.class, name = "file_search_call"),
    @JsonSubTypes.Type(value = Step.FileSearchResultStep.class, name = "file_search_result"),
    @JsonSubTypes.Type(value = Step.GoogleMapsCallStep.class, name = "google_maps_call"),
    @JsonSubTypes.Type(value = Step.GoogleMapsResultStep.class, name = "google_maps_result"),
    @JsonSubTypes.Type(value = Step.ProcessingCallStep.class, name = "processing_call"),
    @JsonSubTypes.Type(value = Step.ProcessingResultStep.class, name = "processing_result"),
    @JsonSubTypes.Type(value = Step.ToolSearchCallStep.class, name = "tool_search_call"),
    @JsonSubTypes.Type(value = Step.ToolSearchResultStep.class, name = "tool_search_result"),
    @JsonSubTypes.Type(value = Step.RetrievalCallStep.class, name = "retrieval_call"),
    @JsonSubTypes.Type(value = Step.RetrievalResultStep.class, name = "retrieval_result")
})
public sealed interface Step permits
    Step.SystemInputStep,
    Step.UserInputStep,
    Step.ModelOutputStep,
    Step.ThoughtStep,
    Step.FunctionCallStep,
    Step.FunctionResultStep,
    Step.CodeExecutionCallStep,
    Step.CodeExecutionResultStep,
    Step.UrlContextCallStep,
    Step.UrlContextResultStep,
    Step.GoogleSearchCallStep,
    Step.GoogleSearchResultStep,
    Step.McpServerToolCallStep,
    Step.McpServerToolResultStep,
    Step.FileSearchCallStep,
    Step.FileSearchResultStep,
    Step.GoogleMapsCallStep,
    Step.GoogleMapsResultStep,
    Step.ProcessingCallStep,
    Step.ProcessingResultStep,
    Step.ToolSearchCallStep,
    Step.ToolSearchResultStep,
    Step.RetrievalCallStep,
    Step.RetrievalResultStep,
    Step.UnknownStep {

    /**
     * Gets the type.
     * @return the type.
     */
    String type();

    // --- Input / Output Steps ---

    /**
     * SystemInputStep for mid-conversation system instructions and dynamic tool updates
     * ({@code "system_input"}).
     * <p>
     * Place one {@code SystemInputStep} directly before a {@link UserInputStep} in an interaction's
     * step input list (while keeping top-level {@code system_instruction} and {@code tools} unchanged)
     * to inject mid-session instructions or update available function tools without invalidating
     * the prompt cache. When both {@code removedTools} and {@code addedTools} are present,
     * {@code removedTools} are processed before {@code addedTools}.
     *
     * @param type         The step type ({@code "system_input"}).
     * @param content      Optional list of content parts (e.g. {@link Content.TextContent}) with system instructions.
     * @param addedTools   Optional list of tools (currently {@link Tool.Function}) to add mid-session.
     * @param removedTools Optional list of tool references (e.g. {@link Tool.Function#reference(String)}) to remove mid-session.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record SystemInputStep(
        String type,
        List<Content> content,
        @JsonProperty("added_tools") List<Tool> addedTools,
        @JsonProperty("removed_tools") List<Tool> removedTools
    ) implements Step {
        /** Compact constructor defaulting {@code type} to {@code "system_input"}. */
        public SystemInputStep {
            if (type == null) {
                type = "system_input";
            }
        }

        /**
         * Creates a {@link SystemInputStep} with a single text instruction.
         *
         * @param text The mid-conversation system instruction text.
         * @return A new SystemInputStep.
         */
        public static SystemInputStep of(String text) {
            return new SystemInputStep("system_input", List.of(new Content.TextContent(text)), null, null);
        }

        /**
         * Creates a {@link SystemInputStep} with the given content parts.
         *
         * @param content The list of content parts.
         * @return A new SystemInputStep.
         */
        public static SystemInputStep of(List<Content> content) {
            return new SystemInputStep("system_input", content, null, null);
        }

        /**
         * Returns a new builder for {@link SystemInputStep}.
         *
         * @return A new builder.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link SystemInputStep}. */
        public static class Builder {
            private String type = "system_input";
            private List<Content> content;
            private List<Tool> addedTools;
            private List<Tool> removedTools;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets the step type (defaults to {@code "system_input"}).
             *
             * @param type The step type.
             * @return This builder.
             */
            public Builder type(String type) {
                this.type = type;
                return this;
            }

            /**
             * Sets a single text system instruction as the step content.
             *
             * @param text The instruction text.
             * @return This builder.
             */
            public Builder content(String text) {
                this.content = text != null ? List.of(new Content.TextContent(text)) : null;
                return this;
            }

            /**
             * Sets the list of content parts for this system input step.
             *
             * @param content The content parts.
             * @return This builder.
             */
            public Builder content(List<Content> content) {
                this.content = content != null ? List.copyOf(content) : null;
                return this;
            }

            /**
             * Sets the content parts for this system input step.
             *
             * @param content The content parts.
             * @return This builder.
             */
            public Builder content(Content... content) {
                this.content = content != null ? List.of(content) : null;
                return this;
            }

            /**
             * Sets the list of tools to add mid-conversation.
             *
             * @param addedTools The tools to add.
             * @return This builder.
             */
            public Builder addedTools(List<Tool> addedTools) {
                this.addedTools = addedTools != null ? new ArrayList<>(addedTools) : null;
                return this;
            }

            /**
             * Sets the tools to add mid-conversation.
             *
             * @param addedTools The tools to add.
             * @return This builder.
             */
            public Builder addedTools(Tool... addedTools) {
                this.addedTools = addedTools != null ? new ArrayList<>(List.of(addedTools)) : null;
                return this;
            }

            /**
             * Appends a single tool to {@code addedTools}.
             *
             * @param tool The tool to add.
             * @return This builder.
             */
            public Builder addTool(Tool tool) {
                if (this.addedTools == null) {
                    this.addedTools = new ArrayList<>();
                }
                this.addedTools.add(tool);
                return this;
            }

            /**
             * Sets the list of tools to remove mid-conversation.
             *
             * @param removedTools The tool references to remove.
             * @return This builder.
             */
            public Builder removedTools(List<Tool> removedTools) {
                this.removedTools = removedTools != null ? new ArrayList<>(removedTools) : null;
                return this;
            }

            /**
             * Sets the tools to remove mid-conversation.
             *
             * @param removedTools The tool references to remove.
             * @return This builder.
             */
            public Builder removedTools(Tool... removedTools) {
                this.removedTools = removedTools != null ? new ArrayList<>(List.of(removedTools)) : null;
                return this;
            }

            /**
             * Appends a single tool reference to {@code removedTools}.
             *
             * @param tool The tool reference to remove.
             * @return This builder.
             */
            public Builder removeTool(Tool tool) {
                if (this.removedTools == null) {
                    this.removedTools = new ArrayList<>();
                }
                this.removedTools.add(tool);
                return this;
            }

            /**
             * Appends a function tool reference by name ({@code {"type": "function", "name": functionName}})
             * to {@code removedTools}.
             *
             * @param functionName The name of the function tool to remove.
             * @return This builder.
             */
            public Builder removeFunction(String functionName) {
                return removeTool(Tool.Function.reference(functionName));
            }

            /**
             * Builds the {@link SystemInputStep}.
             *
             * @return A new SystemInputStep instance.
             */
            public SystemInputStep build() {
                return new SystemInputStep(
                    type,
                    content,
                    addedTools != null ? List.copyOf(addedTools) : null,
                    removedTools != null ? List.copyOf(removedTools) : null
                );
            }
        }
    }

    /**
     * UserInputStep.
     *
     * @param type type parameter.
     * @param content content parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UserInputStep(
        String type,
        List<Content> content
    ) implements Step {
        /** Compact constructor defaulting {@code type} to {@code "user_input"}. */
        public UserInputStep {
            if (type == null) {
                type = "user_input";
            }
        }

        /**
         * Creates a {@link UserInputStep} with a single text content part.
         *
         * @param text The user message text.
         * @return A new UserInputStep.
         */
        public static UserInputStep of(String text) {
            return new UserInputStep("user_input", List.of(new Content.TextContent(text)));
        }

        /**
         * Creates a {@link UserInputStep} with the given content parts.
         *
         * @param content The content parts.
         * @return A new UserInputStep.
         */
        public static UserInputStep of(List<Content> content) {
            return new UserInputStep("user_input", content);
        }

        /**
         * Creates a {@link UserInputStep} with the given content parts.
         *
         * @param content The content parts.
         * @return A new UserInputStep.
         */
        public static UserInputStep of(Content... content) {
            return new UserInputStep("user_input", List.of(content));
        }
    }

    /**
     * ModelOutputStep.
     *
     * @param type type parameter.
     * @param content content parameter.
     * @param error error parameter (deprecated in favor of Interaction.errors).
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ModelOutputStep(
        String type,
        List<Content> content,
        @Deprecated Status error
    ) implements Step {
        /**
         * Creates a ModelOutputStep without the deprecated error field.
         *
         * @param type    The step type ("model_output").
         * @param content The output content list.
         */
        public ModelOutputStep(String type, List<Content> content) {
            this(type, content, null);
        }
    }

    // --- Thinking ---

    /**
     * ThoughtStep.
     *
     * @param type type parameter.
     * @param signature signature parameter.
     * @param summary summary parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ThoughtStep(
        String type,
        String signature,
        List<Content> summary
    ) implements Step {}

    // --- Function Calling ---

    /**
     * FunctionCallStep.
     *
     * @param type type parameter.
     * @param id id parameter.
     * @param name name parameter.
     * @param arguments arguments parameter.
     * @param signature signature parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FunctionCallStep(
        String type,
        String id,
        String name,
        Map<String, Object> arguments,
        String signature
    ) implements Step {}

    /**
     * FunctionResultStep.
     *
     * @param type    type parameter.
     * @param callId  callId parameter.
     * @param name    name parameter.
     * @param isError isError parameter.
     * @param result  result parameter: a {@link String}, a JSON object ({@link Map}), or a {@link List}
     *                of multimodal {@link Content} items ({@link Content.TextContent},
     *                {@link Content.ImageContent}, {@link Content.AudioContent},
     *                {@link Content.DocumentContent}, {@link Content.VideoContent}) and/or
     *                {@link Tool.Function} definitions.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FunctionResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        String name,
        @JsonProperty("is_error") Boolean isError,
        @JsonDeserialize(using = ToolResultDeserializer.class) Object result
    ) implements Step {}

    // --- Code Execution ---

    /**
     * CodeExecutionCallStep.
     *
     * @param type type parameter.
     * @param id id parameter.
     * @param arguments arguments parameter.
     * @param signature signature parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record CodeExecutionCallStep(
        String type,
        String id,
        CodeExecutionCallArguments arguments,
        String signature
    ) implements Step {}

    /**
     * CodeExecutionCallArguments.
     *
     * @param language language parameter ("python" or "bash").
     * @param code code parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record CodeExecutionCallArguments(
        String language, // e.g. "python", "bash"
        String code
    ) {}

    /**
     * CodeExecutionResultStep.
     *
     * @param type type parameter.
     * @param callId callId parameter.
     * @param result result parameter (either plain text or a list of multimodal Content parts).
     * @param isError isError parameter.
     * @param signature signature parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record CodeExecutionResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        CodeExecutionResult result,
        @JsonProperty("is_error") Boolean isError,
        String signature
    ) implements Step {
        /**
         * Creates a CodeExecutionResultStep with a plain text result.
         *
         * @param type      The step type ("code_execution_result").
         * @param callId    The call ID matching the code execution call.
         * @param result    The plain text output of the code execution.
         * @param isError   Whether the execution resulted in an error.
         * @param signature A signature hash for backend validation.
         */
        public CodeExecutionResultStep(
            String type,
            String callId,
            String result,
            Boolean isError,
            String signature
        ) {
            this(type, callId, CodeExecutionResult.of(result), isError, signature);
        }

        /**
         * Creates a CodeExecutionResultStep with a list of multimodal content parts.
         *
         * @param type      The step type ("code_execution_result").
         * @param callId    The call ID matching the code execution call.
         * @param result    The list of multimodal content parts produced by the code execution.
         * @param isError   Whether the execution resulted in an error.
         * @param signature A signature hash for backend validation.
         */
        public CodeExecutionResultStep(
            String type,
            String callId,
            List<Content> result,
            Boolean isError,
            String signature
        ) {
            this(type, callId, CodeExecutionResult.of(result), isError, signature);
        }

        /**
         * Returns the result as a plain text string if it is text-based, or null otherwise.
         *
         * @return The plain text output, or null.
         */
        public String resultText() {
            return result != null ? result.text() : null;
        }

        /**
         * Returns the result as a list of multimodal content parts if it is content-based, or null otherwise.
         *
         * @return The list of multimodal content parts, or null.
         */
        public List<Content> resultContents() {
            return result != null ? result.contents() : null;
        }
    }

    // --- URL Context ---

    /**
     * UrlContextCallStep.
     *
     * @param type type parameter.
     * @param id id parameter.
     * @param arguments arguments parameter.
     * @param signature signature parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UrlContextCallStep(
        String type,
        String id,
        UrlContextCallArguments arguments,
        String signature
    ) implements Step {}

    /**
     * UrlContextCallArguments.
     *
     * @param urls urls parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UrlContextCallArguments(
        List<String> urls
    ) {}

    /**
     * UrlContextResultStep.
     *
     * @param type type parameter.
     * @param callId callId parameter.
     * @param signature signature parameter.
     * @param result result parameter.
     * @param isError isError parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UrlContextResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        String signature,
        List<UrlContextResult> result,
        @JsonProperty("is_error") Boolean isError
    ) implements Step {}

    /**
     * UrlContextResult.
     *
     * @param url url parameter.
     * @param status status parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UrlContextResult(
        String url,
        Content.UrlContextStatus status
    ) {}

    // --- Google Search ---

    /**
     * GoogleSearchCallStep.
     *
     * @param type       The step type ("google_search_call").
     * @param id         A unique ID for this specific tool call.
     * @param arguments  The arguments to pass to Google Search.
     * @param searchType The type of search grounding enabled ("web_search" or "image_search").
     * @param signature  A signature hash for backend validation.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleSearchCallStep(
        String type,
        String id,
        GoogleSearchCallArguments arguments,
        @JsonProperty("search_type") String searchType,
        String signature
    ) implements Step {
        /**
         * Backward-compatible constructor without searchType and signature.
         *
         * @param type      The step type.
         * @param id        The call ID.
         * @param arguments The search arguments.
         */
        public GoogleSearchCallStep(String type, String id, GoogleSearchCallArguments arguments) {
            this(type, id, arguments, null, null);
        }
    }

    /**
     * GoogleSearchCallArguments.
     *
     * @param queries queries parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleSearchCallArguments(
        List<String> queries
    ) {}

    /**
     * GoogleSearchResultStep.
     *
     * @param type type parameter.
     * @param callId callId parameter.
     * @param signature signature parameter.
     * @param result result parameter.
     * @param isError isError parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleSearchResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        String signature,
        List<GoogleSearchResult> result,
        @JsonProperty("is_error") Boolean isError
    ) implements Step {}

    /**
     * GoogleSearchResult.
     *
     * @param url               The result URL.
     * @param title             The result title.
     * @param renderedContent   Rendered content or snippet.
     * @param searchSuggestions Web content snippet that can be embedded in a web page or an app webview.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleSearchResult(
        String url,
        String title,
        @JsonProperty("rendered_content") @JsonAlias("snippet") String renderedContent,
        @JsonProperty("search_suggestions") String searchSuggestions
    ) {
        /**
         * Backward-compatible constructor without searchSuggestions.
         *
         * @param url             The result URL.
         * @param title           The result title.
         * @param renderedContent The rendered content.
         */
        public GoogleSearchResult(String url, String title, String renderedContent) {
            this(url, title, renderedContent, null);
        }
    }

    // --- MCP Server ---

    /**
     * McpServerToolCallStep.
     *
     * @param type type parameter.
     * @param id id parameter.
     * @param name name parameter.
     * @param serverName serverName parameter.
     * @param arguments arguments parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record McpServerToolCallStep(
        String type,
        String id,
        String name,
        @JsonProperty("server_name") String serverName,
        Map<String, Object> arguments
    ) implements Step {}

    /**
     * McpServerToolResultStep.
     *
     * @param type       type parameter.
     * @param callId     callId parameter.
     * @param name       name parameter.
     * @param serverName serverName parameter.
     * @param result     result parameter: a {@link String}, a JSON object ({@link Map}), or a {@link List}
     *                   of multimodal {@link Content} items ({@link Content.TextContent},
     *                   {@link Content.ImageContent}, {@link Content.AudioContent},
     *                   {@link Content.DocumentContent}, {@link Content.VideoContent}) and/or
     *                   {@link Tool.Function} definitions.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record McpServerToolResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        String name,
        @JsonProperty("server_name") String serverName,
        @JsonDeserialize(using = ToolResultDeserializer.class) Object result
    ) implements Step {}

    // --- File Search ---

    /**
     * FileSearchCallStep.
     *
     * @param type type parameter.
     * @param id id parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FileSearchCallStep(
        String type,
        String id
    ) implements Step {}

    /**
     * FileSearchResultStep.
     *
     * @param type type parameter.
     * @param result result parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FileSearchResultStep(
        String type,
        List<FileSearchResult> result
    ) implements Step {}

    /**
     * FileSearchResult.
     *
     * @param title title parameter.
     * @param text text parameter.
     * @param fileSearchStore fileSearchStore parameter.
     * @param customMetadata customMetadata parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FileSearchResult(
        String title,
        String text,
        @JsonProperty("file_search_store") String fileSearchStore,
        @JsonProperty("custom_metadata") List<Map<String, Object>> customMetadata
    ) {}

    // --- Google Maps ---

    /**
     * GoogleMapsCallStep.
     *
     * @param type type parameter.
     * @param id id parameter.
     * @param arguments arguments parameter.
     * @param signature signature parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleMapsCallStep(
        String type,
        String id,
        GoogleMapsCallArguments arguments,
        String signature
    ) implements Step {}

    /**
     * GoogleMapsCallArguments.
     *
     * @param queries queries parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleMapsCallArguments(
        List<String> queries
    ) {}

    /**
     * GoogleMapsResultStep.
     *
     * @param type type parameter.
     * @param callId callId parameter.
     * @param signature signature parameter.
     * @param result result parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleMapsResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        String signature,
        List<GoogleMapsResult> result
    ) implements Step {}

    /**
     * GoogleMapsResult.
     *
     * @param places places parameter.
     * @param widgetContextToken widgetContextToken parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleMapsResult(
        List<Places> places,
        @JsonProperty("widget_context_token") String widgetContextToken
    ) {}

    /**
     * Places.
     *
     * @param placeId placeId parameter.
     * @param name name parameter.
     * @param url url parameter.
     * @param reviewSnippets reviewSnippets parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Places(
        @JsonProperty("place_id") String placeId,
        String name,
        String url,
        @JsonProperty("review_snippets") List<Content.ReviewSnippet> reviewSnippets
    ) {}

    // --- Media Processing (Agentic Video Understanding) ---

    /**
     * ProcessingCallStep.
     *
     * @param type type parameter ("processing_call").
     * @param id id parameter.
     * @param signature signature parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProcessingCallStep(
        String type,
        String id,
        String signature
    ) implements Step {
        /** Compact constructor providing default type. */
        public ProcessingCallStep {
            if (type == null) {
                type = "processing_call";
            }
        }
    }

    /**
     * ProcessingResultStep.
     *
     * @param type type parameter ("processing_result").
     * @param callId callId parameter.
     * @param signature signature parameter.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProcessingResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        String signature
    ) implements Step {
        /** Compact constructor providing default type. */
        public ProcessingResultStep {
            if (type == null) {
                type = "processing_result";
            }
        }
    }

    // --- Tool Search (Tool Retrieval) ---

    /**
     * Arguments for a server-side tool search call.
     *
     * @param functionNames List of deferred function names to load explicitly.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ToolSearchCallArguments(
        @JsonProperty("function_names") List<String> functionNames
    ) {}

    /**
     * Tool search call step emitted during server-side tool retrieval.
     * <p>
     * In stateless multi-turn conversations ({@code store=false}), pass this step back unchanged
     * (including its {@code signature}) in the conversation history.
     *
     * @param type      The step type ({@code "tool_search_call"}).
     * @param id        Unique ID for this specific tool search call.
     * @param arguments Arguments specifying which deferred functions to load.
     * @param signature Opaque signature hash for backend context validation.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ToolSearchCallStep(
        String type,
        String id,
        ToolSearchCallArguments arguments,
        String signature
    ) implements Step {
        /** Compact constructor defaulting {@code type} to {@code "tool_search_call"}. */
        public ToolSearchCallStep {
            if (type == null) {
                type = "tool_search_call";
            }
        }
    }

    /**
     * Tool search result step containing the resolved schemas for deferred tools.
     * <p>
     * In stateless multi-turn conversations ({@code store=false}), pass this step back unchanged
     * (including its {@code signature}) in the conversation history.
     *
     * @param type      The step type ({@code "tool_search_result"}).
     * @param callId    ID matching the {@link ToolSearchCallStep#id()}.
     * @param result    The retrieved {@link Tool.Function} definitions.
     * @param signature Opaque signature hash for backend context validation.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ToolSearchResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        List<Tool.Function> result,
        String signature
    ) implements Step {
        /** Compact constructor defaulting {@code type} to {@code "tool_search_result"}. */
        public ToolSearchResultStep {
            if (type == null) {
                type = "tool_search_result";
            }
        }
    }

    // --- Retrieval ---

    /**
     * RetrievalCallStep.
     *
     * @param type type parameter.
     * @param id id parameter.
     * @param arguments arguments parameter.
     * @param retrievalType retrievalType parameter.
     * @param signature signature parameter.
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    record RetrievalCallStep(
        String type,
        String id,
        RetrievalStepArguments arguments,
        @JsonProperty("retrieval_type") String retrievalType,
        String signature
    ) implements Step {}

    /**
     * RetrievalResultStep.
     *
     * @param type type parameter.
     * @param callId callId parameter.
     * @param isError isError parameter.
     * @param signature signature parameter.
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    record RetrievalResultStep(
        String type,
        @JsonProperty("call_id") String callId,
        @JsonProperty("is_error") Boolean isError,
        String signature
    ) implements Step {}

    /**
     * Fallback step representation for unknown or newly introduced step types.
     *
     * @param type The step type identifier.
     * @param raw  Raw unrecognized properties in the step payload.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UnknownStep(
        String type,
        @JsonAnySetter
        @JsonAnyGetter
        Map<String, Object> raw
    ) implements Step {
        /**
         * Creates an UnknownStep.
         *
         * @param type The step type identifier.
         * @param raw  Raw unrecognized properties in the step payload.
         */
        public UnknownStep {
            if (raw == null) {
                raw = new HashMap<>();
            }
        }
    }
}
