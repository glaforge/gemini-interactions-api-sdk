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
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.github.glaforge.gemini.interactions.model.deserializer.ToolResultDeserializer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * Represents an event in the Server-Sent Events (SSE) stream.
 */
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXISTING_PROPERTY,
    property = "event_type",
    visible = true
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = Events.InteractionCreated.class, name = "interaction.created"),
    @JsonSubTypes.Type(value = Events.InteractionCreated.class, name = "interaction.start"),
    @JsonSubTypes.Type(value = Events.InteractionCompleted.class, name = "interaction.completed"),
    @JsonSubTypes.Type(value = Events.InteractionCompleted.class, name = "interaction.complete"),
    @JsonSubTypes.Type(value = Events.InteractionStatusUpdate.class, name = "interaction.status_update"),
    @JsonSubTypes.Type(value = Events.StepStart.class, name = "step.start"),
    @JsonSubTypes.Type(value = Events.StepDelta.class, name = "step.delta"),
    @JsonSubTypes.Type(value = Events.StepStop.class, name = "step.stop"),
    @JsonSubTypes.Type(value = Events.ContentStart.class, name = "content.start"),
    @JsonSubTypes.Type(value = Events.ContentDelta.class, name = "content.delta"),
    @JsonSubTypes.Type(value = Events.ContentStop.class, name = "content.stop"),
    @JsonSubTypes.Type(value = Events.ErrorEvent.class, name = "error")
})
public sealed interface Events permits
    Events.InteractionCreated,
    Events.InteractionCompleted,
    Events.InteractionStatusUpdate,
    Events.StepStart,
    Events.StepDelta,
    Events.StepStop,
    Events.ContentStart,
    Events.ContentDelta,
    Events.ContentStop,
    Events.ErrorEvent {

    /**
     * Enumeration of all supported event types.
     */
    enum EventType {
        /** Interaction has been created. */
        @JsonProperty("interaction.created")
        @JsonAlias("interaction.start")
        INTERACTION_CREATED("interaction.created"),
        /** Interaction has completed. */
        @JsonProperty("interaction.completed")
        @JsonAlias("interaction.complete")
        INTERACTION_COMPLETED("interaction.completed"),
        /** Interaction status has been updated. */
        @JsonProperty("interaction.status_update")
        INTERACTION_STATUS_UPDATE("interaction.status_update"),
        /** Step generation has started. */
        @JsonProperty("step.start")
        STEP_START("step.start"),
        /** Step delta has been received. */
        @JsonProperty("step.delta")
        STEP_DELTA("step.delta"),
        /** Step generation has stopped. */
        @JsonProperty("step.stop")
        STEP_STOP("step.stop"),
        /** Content generation has started. */
        @JsonProperty("content.start")
        CONTENT_START("content.start"),
        /** Content delta has been received. */
        @JsonProperty("content.delta")
        CONTENT_DELTA("content.delta"),
        /** Content generation has stopped. */
        @JsonProperty("content.stop")
        CONTENT_STOP("content.stop"),
        /** An error occurred. */
        @JsonProperty("error")
        ERROR("error");

        private final String jsonValue;

        EventType(String jsonValue) {
            this.jsonValue = jsonValue;
        }

        /**
         * Returns the JSON string value of the event type.
         * @return the JSON string value of the event type.
         */
        public String getJsonValue() {
            return jsonValue;
        }

        @Override
        public String toString() {
            return jsonValue;
        }
    }

    /**
     * Returns the type of the event.
     * @return the type of the event.
     */
    @JsonProperty("event_type")
    EventType eventType();

    /**
     * Returns the unique event identifier for resumption.
     * @return the unique event identifier for resumption.
     */
    @JsonProperty("event_id")
    String eventId(); // Common to all events for resumption

    /**
     * Event indicating the creation of an interaction.
     *
     * @param eventType   The type of event ("interaction.created").
     * @param eventId     The unique identifier for the event.
     * @param interaction The interaction object.
     * @param metadata    Stream metadata.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record InteractionCreated(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Interaction interaction,
        StreamMetadata metadata
    ) implements Events {}

    /**
     * Event indicating the completion of an interaction.
     *
     * @param eventType   The type of event ("interaction.completed").
     * @param eventId     The unique identifier for the event.
     * @param interaction The interaction object.
     * @param metadata    Stream metadata.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record InteractionCompleted(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Interaction interaction,
        StreamMetadata metadata
    ) implements Events {}

    /**
     * Event indicating a status update for an interaction.
     *
     * @param eventType         The type of event ("interaction.status_update").
     * @param eventId           The unique identifier for the event.
     * @param interactionId     The ID of the interaction.
     * @param status            The new status of the interaction.
     * @param metadata          Stream metadata.
     * @param continuationToken Optional opaque continuation token used to resume decoding from the latest checkpoint.
     * @param usage             Model usage statistics up to this checkpoint.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record InteractionStatusUpdate(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        @JsonProperty("interaction_id") String interactionId,
        String status,
        StreamMetadata metadata,
        @JsonProperty("continuation_token") String continuationToken,
        Interaction.Usage usage
    ) implements Events {
        /**
         * Backward-compatible constructor without continuationToken and usage.
         *
         * @param eventType     The type of event ("interaction.status_update").
         * @param eventId       The unique identifier for the event.
         * @param interactionId The ID of the interaction.
         * @param status        The new status of the interaction.
         * @param metadata      Stream metadata.
         */
        public InteractionStatusUpdate(
            EventType eventType,
            String eventId,
            String interactionId,
            String status,
            StreamMetadata metadata
        ) {
            this(eventType, eventId, interactionId, status, metadata, null, null);
        }
    }

    /**
     * Event indicating the start of a step.
     *
     * @param eventType The type of event ("step.start").
     * @param eventId   The unique identifier for the event.
     * @param index     The index of the step.
     * @param step      The step that is starting.
     * @param metadata  Stream metadata.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record StepStart(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Integer index,
        Step step,
        StreamMetadata metadata
    ) implements Events {}

    /**
     * Event indicating the end of a step.
     *
     * @param eventType The type of event ("step.stop").
     * @param eventId   The unique identifier for the event.
     * @param index     The index of the step.
     * @param metadata  Stream metadata.
     * @param stepUsage Model usage stats for this step.
     * @param usage     Cumulative model usage stats for the interaction.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record StepStop(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Integer index,
        StreamMetadata metadata,
        @JsonProperty("step_usage") Interaction.Usage stepUsage,
        Interaction.Usage usage
    ) implements Events {
        /**
         * Backward-compatible constructor without stepUsage and usage.
         *
         * @param eventType The type of event ("step.stop").
         * @param eventId   The unique identifier for the event.
         * @param index     The index of the step.
         * @param metadata  Stream metadata.
         */
        public StepStop(EventType eventType, String eventId, Integer index, StreamMetadata metadata) {
            this(eventType, eventId, index, metadata, null, null);
        }
    }

    /**
     * Event indicating an error.
     *
     * @param eventType The type of event ("error").
     * @param eventId   The unique identifier for the event.
     * @param error     The error details.
     * @param metadata  Stream metadata.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ErrorEvent(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Error error,
        StreamMetadata metadata
    ) implements Events {}

    /**
     * Error details.
     *
     * @param code    The error code.
     * @param message The error message.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Error(
        String code,
        String message
    ) {}

    /**
     * Metadata for stream events.
     *
     * @param totalUsage Token usage details.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record StreamMetadata(
        @JsonProperty("total_usage") Interaction.Usage totalUsage
    ) {}

    /**
     * Event indicating a delta update for a step.
     *
     * @param eventType The type of event ("step.delta").
     * @param eventId   The unique identifier for the event.
     * @param index     The index of the step.
     * @param delta     The delta update.
     * @param metadata  Stream metadata.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record StepDelta(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Integer index,
        Delta delta,
        StreamMetadata metadata
    ) implements Events {}

    /**
     * Event indicating a delta update for content.
     *
     * @param eventType The type of event ("content.delta").
     * @param eventId   The unique identifier for the event.
     * @param index     The index of the content block.
     * @param delta     The delta update.
     * @param metadata  Stream metadata.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ContentDelta(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Integer index,
        Delta delta,
        StreamMetadata metadata
    ) implements Events {}

    /**
     * Event indicating the start of content.
     *
     * @param eventType The type of event ("content.start").
     * @param eventId   The unique identifier for the event.
     * @param index     The index of the content block.
     * @param content   The content that is starting.
     * @param metadata  Stream metadata.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ContentStart(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Integer index,
        Content content,
        StreamMetadata metadata
    ) implements Events {}

    /**
     * Event indicating the end of content.
     *
     * @param eventType The type of event ("content.stop").
     * @param eventId   The unique identifier for the event.
     * @param index     The index of the content block.
     * @param metadata  Stream metadata.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ContentStop(
        @JsonProperty("event_type") EventType eventType,
        @JsonProperty("event_id") String eventId,
        Integer index,
        StreamMetadata metadata
    ) implements Events {}

    /**
     * Represents a delta update for a content part.
     */
    /**
     * Enumeration of all supported delta types.
     */
    enum DeltaType {
        /** Text content delta. */
        @JsonProperty("text") TEXT("text"),
        /** Image content delta. */
        @JsonProperty("image") IMAGE("image"),
        /** Audio content delta. */
        @JsonProperty("audio") AUDIO("audio"),
        /** Document content delta. */
        @JsonProperty("document") DOCUMENT("document"),
        /** Video content delta. */
        @JsonProperty("video") VIDEO("video"),
        /** Thought summary delta. */
        @JsonProperty("thought_summary") THOUGHT_SUMMARY("thought_summary"),
        /** Thought signature delta. */
        @JsonProperty("thought_signature") THOUGHT_SIGNATURE("thought_signature"),
        /** Function call delta. */
        @JsonProperty("function_call") FUNCTION_CALL("function_call"),
        /** Function result delta. */
        @JsonProperty("function_result") FUNCTION_RESULT("function_result"),
        /** Arguments delta. */
        @JsonProperty("arguments_delta") ARGUMENTS_DELTA("arguments_delta"),
        /** Code execution call delta. */
        @JsonProperty("code_execution_call") CODE_EXECUTION_CALL("code_execution_call"),
        /** Code execution result delta. */
        @JsonProperty("code_execution_result") CODE_EXECUTION_RESULT("code_execution_result"),
        /** URL context call delta. */
        @JsonProperty("url_context_call") URL_CONTEXT_CALL("url_context_call"),
        /** URL context result delta. */
        @JsonProperty("url_context_result") URL_CONTEXT_RESULT("url_context_result"),
        /** Google Search call delta. */
        @JsonProperty("google_search_call") GOOGLE_SEARCH_CALL("google_search_call"),
        /** Google Search result delta. */
        @JsonProperty("google_search_result") GOOGLE_SEARCH_RESULT("google_search_result"),
        /** MCP server tool call delta. */
        @JsonProperty("mcp_server_tool_call") MCP_SERVER_TOOL_CALL("mcp_server_tool_call"),
        /** MCP server tool result delta. */
        @JsonProperty("mcp_server_tool_result") MCP_SERVER_TOOL_RESULT("mcp_server_tool_result"),
        /** File search result delta. */
        @JsonProperty("file_search_result") FILE_SEARCH_RESULT("file_search_result"),
        /** File search call delta. */
        @JsonProperty("file_search_call") FILE_SEARCH_CALL("file_search_call"),
        /** Google Maps call delta. */
        @JsonProperty("google_maps_call") GOOGLE_MAPS_CALL("google_maps_call"),
        /** Google Maps result delta. */
        @JsonProperty("google_maps_result") GOOGLE_MAPS_RESULT("google_maps_result"),
        /** Text annotation delta. */
        @JsonProperty("text_annotation_delta") TEXT_ANNOTATION_DELTA("text_annotation_delta"),
        /** Image annotation delta. */
        @JsonProperty("image_annotation_delta") IMAGE_ANNOTATION_DELTA("image_annotation_delta"),
        /** Processing call delta. */
        @JsonProperty("processing_call") PROCESSING_CALL("processing_call"),
        /** Processing result delta. */
        @JsonProperty("processing_result") PROCESSING_RESULT("processing_result"),
        /** Tool search call delta. */
        @JsonProperty("tool_search_call") TOOL_SEARCH_CALL("tool_search_call"),
        /** Tool search result delta. */
        @JsonProperty("tool_search_result") TOOL_SEARCH_RESULT("tool_search_result"),
        /** Retrieval call delta. */
        @JsonProperty("retrieval_call") RETRIEVAL_CALL("retrieval_call"),
        /** Retrieval result delta. */
        @JsonProperty("retrieval_result") RETRIEVAL_RESULT("retrieval_result");

        private final String jsonValue;

        DeltaType(String jsonValue) {
            this.jsonValue = jsonValue;
        }

        /**
         * Returns the JSON string value of the delta type.
         * @return the JSON string value of the delta type.
         */
        public String getJsonValue() {
            return jsonValue;
        }

        @Override
        public String toString() {
            return jsonValue;
        }
    }

    /**
     * Interface for all delta updates.
     */
    @JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        defaultImpl = UnknownDelta.class,
        visible = true
    )
    @JsonSubTypes({
        @JsonSubTypes.Type(value = TextDelta.class, name = "text"),
        @JsonSubTypes.Type(value = ImageDelta.class, name = "image"),
        @JsonSubTypes.Type(value = AudioDelta.class, name = "audio"),
        @JsonSubTypes.Type(value = DocumentDelta.class, name = "document"),
        @JsonSubTypes.Type(value = VideoDelta.class, name = "video"),
        @JsonSubTypes.Type(value = ThoughtSummaryDelta.class, name = "thought_summary"),
        @JsonSubTypes.Type(value = ThoughtSignatureDelta.class, name = "thought_signature"),
        @JsonSubTypes.Type(value = FunctionCallDelta.class, name = "function_call"),
        @JsonSubTypes.Type(value = FunctionResultDelta.class, name = "function_result"),
        @JsonSubTypes.Type(value = ArgumentsDelta.class, name = "arguments_delta"),
        @JsonSubTypes.Type(value = CodeExecutionCallDelta.class, name = "code_execution_call"),
        @JsonSubTypes.Type(value = CodeExecutionResultDelta.class, name = "code_execution_result"),
        @JsonSubTypes.Type(value = UrlContextCallDelta.class, name = "url_context_call"),
        @JsonSubTypes.Type(value = UrlContextResultDelta.class, name = "url_context_result"),
        @JsonSubTypes.Type(value = GoogleSearchCallDelta.class, name = "google_search_call"),
        @JsonSubTypes.Type(value = GoogleSearchResultDelta.class, name = "google_search_result"),
        @JsonSubTypes.Type(value = McpServerToolCallDelta.class, name = "mcp_server_tool_call"),
        @JsonSubTypes.Type(value = McpServerToolResultDelta.class, name = "mcp_server_tool_result"),
        @JsonSubTypes.Type(value = FileSearchCallDelta.class, name = "file_search_call"),
        @JsonSubTypes.Type(value = FileSearchResultDelta.class, name = "file_search_result"),
        @JsonSubTypes.Type(value = GoogleMapsCallDelta.class, name = "google_maps_call"),
        @JsonSubTypes.Type(value = GoogleMapsResultDelta.class, name = "google_maps_result"),
        @JsonSubTypes.Type(value = TextAnnotationDelta.class, name = "text_annotation_delta"),
        @JsonSubTypes.Type(value = ImageAnnotationDelta.class, name = "image_annotation_delta"),
        @JsonSubTypes.Type(value = ProcessingCallDelta.class, name = "processing_call"),
        @JsonSubTypes.Type(value = ProcessingResultDelta.class, name = "processing_result"),
        @JsonSubTypes.Type(value = ToolSearchCallDelta.class, name = "tool_search_call"),
        @JsonSubTypes.Type(value = ToolSearchResultDelta.class, name = "tool_search_result"),
        @JsonSubTypes.Type(value = RetrievalCallDelta.class, name = "retrieval_call"),
        @JsonSubTypes.Type(value = RetrievalResultDelta.class, name = "retrieval_result")
    })
    sealed interface Delta permits
        TextDelta, ImageDelta, AudioDelta, DocumentDelta, VideoDelta,
        ThoughtSummaryDelta, ThoughtSignatureDelta,
        FunctionCallDelta, FunctionResultDelta, ArgumentsDelta,
        CodeExecutionCallDelta, CodeExecutionResultDelta,
        UrlContextCallDelta, UrlContextResultDelta,
        GoogleSearchCallDelta, GoogleSearchResultDelta,
        McpServerToolCallDelta, McpServerToolResultDelta,
        FileSearchCallDelta, FileSearchResultDelta,
        GoogleMapsCallDelta, GoogleMapsResultDelta,
        TextAnnotationDelta, ImageAnnotationDelta,
        ProcessingCallDelta, ProcessingResultDelta,
        ToolSearchCallDelta, ToolSearchResultDelta,
        RetrievalCallDelta, RetrievalResultDelta, UnknownDelta {
        /**
         * Returns the type of the delta.
         * @return the type of the delta.
         */
        DeltaType type();
    }

    /**
     * Delta for text content.
     *
     * @param type        The type of delta ("text").
     * @param text        The text content.
     * @param annotations List of annotations.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record TextDelta(DeltaType type, String text, List<Content.Annotation> annotations) implements Delta {}

    /**
     * Delta for text annotation.
     *
     * @param type        The type of delta ("text_annotation_delta").
     * @param annotations List of annotations.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record TextAnnotationDelta(DeltaType type, List<Content.Annotation> annotations) implements Delta {}

    /**
     * Delta for image annotation (e.g. grounding URL citations on generated images).
     *
     * @param type        The type of delta ({@link DeltaType#IMAGE_ANNOTATION_DELTA}).
     * @param annotations List of image annotations.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ImageAnnotationDelta(DeltaType type, List<Content.ImageAnnotation> annotations) implements Delta {
        /** Compact constructor defaulting {@code type} to {@link DeltaType#IMAGE_ANNOTATION_DELTA}. */
        public ImageAnnotationDelta {
            if (type == null) {
                type = DeltaType.IMAGE_ANNOTATION_DELTA;
            }
        }
    }

    /**
     * Delta for image content.
     *
     * @param type       The type of delta ("image").
     * @param data       The base64 encoded image data.
     * @param uri        The URI of the image.
     * @param mimeType   The MIME type of the image.
     * @param resolution The resolution of the image.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ImageDelta(DeltaType type, String data, String uri, @JsonProperty("mime_type") String mimeType, String resolution) implements Delta {}

    /**
     * Delta for audio content.
     *
     * @param type       The type of delta ("audio").
     * @param data       The base64 encoded audio data.
     * @param uri        The URI of the audio.
     * @param mimeType   The MIME type of the audio.
     * @param sampleRate The sample rate of the audio in Hertz.
     * @param channels   The number of audio channels.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record AudioDelta(
        DeltaType type,
        String data,
        String uri,
        @JsonProperty("mime_type") String mimeType,
        @JsonProperty("sample_rate") @JsonAlias("rate") Integer sampleRate,
        Integer channels
    ) implements Delta {
        /**
         * Backward-compatible constructor without sampleRate and channels.
         *
         * @param type     The type of delta ("audio").
         * @param data     The base64 encoded audio data.
         * @param uri      The URI of the audio.
         * @param mimeType The MIME type of the audio.
         */
        public AudioDelta(DeltaType type, String data, String uri, String mimeType) {
            this(type, data, uri, mimeType, null, null);
        }

        /**
         * Returns the sample rate of the audio in Hertz.
         *
         * @return The sample rate.
         * @deprecated Use {@link #sampleRate()} instead.
         */
        @Deprecated
        @JsonIgnore
        public Integer rate() {
            return sampleRate;
        }
    }

    /**
     * Delta for document content (PDF, CSV, Microsoft Office, or OpenDocument formats).
     *
     * @param type     The type of delta ("document").
     * @param data     The base64 encoded document data.
     * @param uri      The URI of the document.
     * @param mimeType The MIME type of the document (see {@link Content.DocumentContent} for supported constants).
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record DocumentDelta(DeltaType type, String data, String uri, @JsonProperty("mime_type") String mimeType) implements Delta {}

    /**
     * Delta for video content.
     *
     * @param type       The type of delta ("video").
     * @param data       The base64 encoded video data.
     * @param uri        The URI of the video.
     * @param mimeType   The MIME type of the video.
     * @param resolution The resolution of the video.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record VideoDelta(DeltaType type, String data, String uri, @JsonProperty("mime_type") String mimeType, String resolution) implements Delta {}

    /**
     * Delta for thought summary.
     *
     * @param type    The type of delta ("thought_summary").
     * @param content The thought summary content.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ThoughtSummaryDelta(DeltaType type, Content content) implements Delta {} // content is nested Content (Text/Image)

    /**
     * Delta for thought signature.
     *
     * @param type      The type of delta ("thought_signature").
     * @param signature The thought signature.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ThoughtSignatureDelta(DeltaType type, String signature) implements Delta {}

    /**
     * Delta for function call.
     *
     * @param type      The type of delta ("function_call").
     * @param id        The call ID.
     * @param name      The function name.
     * @param arguments The function arguments.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FunctionCallDelta(DeltaType type, String id, String name, Map<String, Object> arguments) implements Delta {}

    /**
     * Delta for function result.
     *
     * @param type    The type of delta ("function_result").
     * @param callId  The call ID.
     * @param name    The function name.
     * @param isError Whether the result is an error.
     * @param result  The function result: a {@link String}, a JSON object ({@link Map}), or a {@link List}
     *                of multimodal {@link Content} items ({@link Content.TextContent},
     *                {@link Content.ImageContent}, {@link Content.AudioContent},
     *                {@link Content.DocumentContent}, {@link Content.VideoContent}) and/or
     *                {@link Tool.Function} definitions.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FunctionResultDelta(DeltaType type, @JsonProperty("call_id") String callId, String name, @JsonProperty("is_error") Boolean isError, @JsonDeserialize(using = ToolResultDeserializer.class) Object result) implements Delta {}

    /**
     * Delta for arguments.
     *
     * @param type      The type of delta ("arguments_delta").
     * @param arguments The arguments string chunk.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ArgumentsDelta(DeltaType type, String arguments) implements Delta {}

    /**
     * Delta for code execution call.
     *
     * @param type      The type of delta ("code_execution_call").
     * @param id        The call ID.
     * @param arguments The code execution arguments.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record CodeExecutionCallDelta(DeltaType type, String id, Step.CodeExecutionCallArguments arguments) implements Delta {}

    /**
     * Delta for code execution result.
     *
     * @param type      The type of delta ("code_execution_result").
     * @param callId    The call ID.
     * @param result    The code execution result.
     * @param isError   Whether the result is an error.
     * @param signature The signature.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record CodeExecutionResultDelta(DeltaType type, @JsonProperty("call_id") String callId, String result, @JsonProperty("is_error") Boolean isError, String signature) implements Delta {}

    /**
     * Delta for URL context call.
     *
     * @param type      The type of delta ("url_context_call").
     * @param id        The call ID.
     * @param arguments The URL context arguments.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UrlContextCallDelta(DeltaType type, String id, Step.UrlContextCallArguments arguments) implements Delta {}

    /**
     * Delta for URL context result.
     *
     * @param type      The type of delta ("url_context_result").
     * @param callId    The call ID.
     * @param signature The signature.
     * @param result    The URL context result.
     * @param isError   Whether the result is an error.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UrlContextResultDelta(DeltaType type, @JsonProperty("call_id") String callId, String signature, List<Step.UrlContextResult> result, @JsonProperty("is_error") Boolean isError) implements Delta {}

    /**
     * Delta for Google Search call.
     *
     * @param type       The type of delta ("google_search_call").
     * @param id         The call ID.
     * @param arguments  The Google Search arguments.
     * @param searchType The type of search grounding enabled ("web_search" or "image_search").
     * @param signature  The signature hash for backend validation.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleSearchCallDelta(
        DeltaType type,
        String id,
        Step.GoogleSearchCallArguments arguments,
        @JsonProperty("search_type") String searchType,
        String signature
    ) implements Delta {
        /**
         * Backward-compatible constructor without searchType and signature.
         *
         * @param type      The type of delta ("google_search_call").
         * @param id        The call ID.
         * @param arguments The Google Search arguments.
         */
        public GoogleSearchCallDelta(DeltaType type, String id, Step.GoogleSearchCallArguments arguments) {
            this(type, id, arguments, null, null);
        }
    }

    /**
     * Delta for Google Search result.
     *
     * @param type      The type of delta ("google_search_result").
     * @param callId    The call ID.
     * @param signature The signature.
     * @param result    The Google Search result.
     * @param isError   Whether the result is an error.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleSearchResultDelta(DeltaType type, @JsonProperty("call_id") String callId, String signature, List<Step.GoogleSearchResult> result, @JsonProperty("is_error") Boolean isError) implements Delta {}

    /**
     * Delta for MCP server tool call.
     *
     * @param type       The type of delta ("mcp_server_tool_call").
     * @param id         The call ID.
     * @param name       The tool name.
     * @param serverName The server name.
     * @param arguments  The tool arguments.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record McpServerToolCallDelta(DeltaType type, String id, String name, @JsonProperty("server_name") String serverName, Map<String, Object> arguments) implements Delta {}

    /**
     * Delta for MCP server tool result.
     *
     * @param type       The type of delta ("mcp_server_tool_result").
     * @param callId     The call ID.
     * @param name       The tool name.
     * @param serverName The server name.
     * @param result     The tool result: a {@link String}, a JSON object ({@link Map}), or a {@link List}
     *                   of multimodal {@link Content} items ({@link Content.TextContent},
     *                   {@link Content.ImageContent}, {@link Content.AudioContent},
     *                   {@link Content.DocumentContent}, {@link Content.VideoContent}) and/or
     *                   {@link Tool.Function} definitions.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record McpServerToolResultDelta(DeltaType type, @JsonProperty("call_id") String callId, String name, @JsonProperty("server_name") String serverName, @JsonDeserialize(using = ToolResultDeserializer.class) Object result) implements Delta {}

    /**
     * Delta for file search call.
     *
     * @param type The type of delta ("file_search_call").
     * @param id   The call ID.
     * @param signature A signature hash for backend validation.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FileSearchCallDelta(DeltaType type, String id, String signature) implements Delta {}

    /**
     * Delta for file search result.
     *
     * @param type   The type of delta ("file_search_result").
     * @param result The list of file search results.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record FileSearchResultDelta(DeltaType type, List<Step.FileSearchResult> result) implements Delta {}

    /**
     * Delta for Google Maps call.
     *
     * @param type      The type of delta ("google_maps_call").
     * @param id        The call ID.
     * @param arguments The Google Maps arguments.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleMapsCallDelta(DeltaType type, String id, Map<String, Object> arguments) implements Delta {}

    /**
     * Delta for Google Maps result.
     *
     * @param type   The type of delta ("google_maps_result").
     * @param callId The call ID.
     * @param result The list of Google Maps results.
     * @param isError Whether the result is an error.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleMapsResultDelta(DeltaType type, @JsonProperty("call_id") String callId, List<Map<String, Object>> result, @JsonProperty("is_error") Boolean isError) implements Delta {}

    /**
     * Delta for processing call (agentic video understanding).
     *
     * @param type      The type of delta ("processing_call").
     * @param signature The signature.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProcessingCallDelta(
        DeltaType type,
        String signature
    ) implements Delta {
        /** Compact constructor providing default type. */
        public ProcessingCallDelta {
            if (type == null) {
                type = DeltaType.PROCESSING_CALL;
            }
        }
    }

    /**
     * Delta for processing result (agentic video understanding).
     *
     * @param type      The type of delta ("processing_result").
     * @param signature The signature.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProcessingResultDelta(
        DeltaType type,
        String signature
    ) implements Delta {
        /** Compact constructor providing default type. */
        public ProcessingResultDelta {
            if (type == null) {
                type = DeltaType.PROCESSING_RESULT;
            }
        }
    }

    /**
     * Delta for a server-side tool search call ({@code "tool_search_call"}).
     *
     * @param type      The type of delta ({@link DeltaType#TOOL_SEARCH_CALL}).
     * @param id        Optional call ID.
     * @param arguments Arguments specifying which deferred functions to load.
     * @param signature Opaque signature hash for backend context validation.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ToolSearchCallDelta(
        DeltaType type,
        String id,
        Step.ToolSearchCallArguments arguments,
        String signature
    ) implements Delta {
        /** Compact constructor defaulting {@code type} to {@link DeltaType#TOOL_SEARCH_CALL}. */
        public ToolSearchCallDelta {
            if (type == null) {
                type = DeltaType.TOOL_SEARCH_CALL;
            }
        }
    }

    /**
     * Delta for a server-side tool search result ({@code "tool_search_result"}).
     *
     * @param type      The type of delta ({@link DeltaType#TOOL_SEARCH_RESULT}).
     * @param callId    Optional call ID matching the tool search call.
     * @param result    The retrieved {@link Tool.Function} definitions.
     * @param signature Opaque signature hash for backend context validation.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ToolSearchResultDelta(
        DeltaType type,
        @JsonProperty("call_id") String callId,
        List<Tool.Function> result,
        String signature
    ) implements Delta {
        /** Compact constructor defaulting {@code type} to {@link DeltaType#TOOL_SEARCH_RESULT}. */
        public ToolSearchResultDelta {
            if (type == null) {
                type = DeltaType.TOOL_SEARCH_RESULT;
            }
        }
    }

    /**
     * Delta for Retrieval call.
     *
     * @param type          The type of delta ("retrieval_call").
     * @param arguments     The retrieval arguments.
     * @param retrievalType The retrieval type.
     * @param signature     The signature.
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    record RetrievalCallDelta(DeltaType type, RetrievalStepArguments arguments, @JsonProperty("retrieval_type") String retrievalType, String signature) implements Delta {}

    /**
     * Delta for Retrieval result.
     *
     * @param type      The type of delta ("retrieval_result").
     * @param isError   Whether the result is an error.
     * @param signature The signature.
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    record RetrievalResultDelta(DeltaType type, @JsonProperty("is_error") Boolean isError, String signature) implements Delta {}

    /**
     * Delta for unknown or missing types.
     *
     * @param type The type of delta (may be null if missing).
     * @param raw  The raw JSON properties.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UnknownDelta(
        DeltaType type,
        @JsonAnySetter Map<String, Object> raw
    ) implements Delta {
        /**
         * Creates an UnknownDelta.
         */
        public UnknownDelta {
            if (raw == null) {
                raw = new HashMap<>();
            }
        }
    }
}
