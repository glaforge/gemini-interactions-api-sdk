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
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.github.glaforge.gemini.interactions.model.deserializer.ResponseFormatDeserializer;
import io.github.glaforge.gemini.interactions.model.deserializer.ResponseFormatListSerializer;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;

/**
 * Configuration records for interactions.
 */
public class Config {

    /** Private constructor to prevent instantiation. */
    private Config() {}

    /**
     * Configuration options for model generation.
     *
     * @param temperature       Controls randomness in generation. Deprecated in the Gemini Interactions API.
     * @param topP             The maximum cumulative probability of tokens to consider when sampling. Deprecated in the Gemini Interactions API.
     * @param seed             Seed for random number generation.
     * @param stopSequences    List of strings that stop generation.
     * @param toolChoice       Configuration for tool use.
     * @param thinkingLevel    Level of thinking to use for the model.
     * @param thinkingSummaries Configuration for thinking summaries.
     * @param maxOutputTokens  The maximum number of tokens to include in a candidate.
     * @param speechConfig     Type-safe structured speech generation configuration.
     * @param presencePenalty  The presence penalty.
     * @param frequencyPenalty The frequency penalty.
     * @param videoConfig      The video configuration.
     * @param transcriptionConfig Configuration for speech recognition (transcription).
     * @param imageConfig      Configuration options for image generation and editing (e.g. {@code upscale}, {@code svg_layering}).
     * @param streamFunctionCallArguments When true, function call arguments stream out incrementally in {@code arguments_delta} pieces.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GenerationConfig(
        @Deprecated Double temperature,
        @Deprecated @JsonProperty("top_p") Double topP,
        Integer seed,
        @JsonProperty("stop_sequences") List<String> stopSequences,
        @JsonProperty("tool_choice") ToolChoiceConfiguration toolChoice,
        @JsonProperty("thinking_level") ThinkingLevel thinkingLevel,
        @JsonProperty("thinking_summaries") ThinkingSummaries thinkingSummaries,
        @JsonProperty("max_output_tokens") Integer maxOutputTokens,
        @JsonProperty("structured_speech_config") @JsonAlias("speech_config") SpeechConfiguration speechConfig,
        @JsonProperty("presence_penalty") Double presencePenalty,
        @JsonProperty("frequency_penalty") Double frequencyPenalty,
        @JsonProperty("video_config") VideoConfig videoConfig,
        @JsonProperty("transcription_config") TranscriptionConfig transcriptionConfig,
        @JsonProperty("image_config") ImageConfig imageConfig,
        @JsonProperty("stream_function_call_arguments") Boolean streamFunctionCallArguments
    ) {
        /**
         * Returns the structured speech configuration.
         *
         * @return The structured speech configuration.
         */
        @JsonIgnore
        public SpeechConfiguration structuredSpeechConfig() {
            return speechConfig;
        }

        /**
         * Backward-compatible constructor without {@code streamFunctionCallArguments}.
         *
         * @param temperature         The temperature.
         * @param topP                The topP value.
         * @param seed                The seed.
         * @param stopSequences       The stop sequences.
         * @param toolChoice          The tool choice configuration.
         * @param thinkingLevel       The thinking level.
         * @param thinkingSummaries   The thinking summaries.
         * @param maxOutputTokens     The max output tokens.
         * @param speechConfig        The speech config.
         * @param presencePenalty     The presence penalty.
         * @param frequencyPenalty    The frequency penalty.
         * @param videoConfig         The video config.
         * @param transcriptionConfig The transcription config.
         * @param imageConfig         The image config.
         */
        public GenerationConfig(
            Double temperature,
            Double topP,
            Integer seed,
            List<String> stopSequences,
            ToolChoiceConfiguration toolChoice,
            ThinkingLevel thinkingLevel,
            ThinkingSummaries thinkingSummaries,
            Integer maxOutputTokens,
            SpeechConfiguration speechConfig,
            Double presencePenalty,
            Double frequencyPenalty,
            VideoConfig videoConfig,
            TranscriptionConfig transcriptionConfig,
            ImageConfig imageConfig
        ) {
            this(temperature, topP, seed, stopSequences, toolChoice,
                thinkingLevel, thinkingSummaries, maxOutputTokens, speechConfig,
                presencePenalty, frequencyPenalty, videoConfig, transcriptionConfig, imageConfig, null);
        }

        /**
         * Backward-compatible constructor without {@code imageConfig} and {@code streamFunctionCallArguments}.
         *
         * @param temperature         The temperature.
         * @param topP                The topP value.
         * @param seed                The seed.
         * @param stopSequences       The stop sequences.
         * @param toolChoice          The tool choice configuration.
         * @param thinkingLevel       The thinking level.
         * @param thinkingSummaries   The thinking summaries.
         * @param maxOutputTokens     The max output tokens.
         * @param speechConfig        The speech config.
         * @param presencePenalty     The presence penalty.
         * @param frequencyPenalty    The frequency penalty.
         * @param videoConfig         The video config.
         * @param transcriptionConfig The transcription config.
         */
        public GenerationConfig(
            Double temperature,
            Double topP,
            Integer seed,
            List<String> stopSequences,
            ToolChoiceConfiguration toolChoice,
            ThinkingLevel thinkingLevel,
            ThinkingSummaries thinkingSummaries,
            Integer maxOutputTokens,
            SpeechConfiguration speechConfig,
            Double presencePenalty,
            Double frequencyPenalty,
            VideoConfig videoConfig,
            TranscriptionConfig transcriptionConfig
        ) {
            this(temperature, topP, seed, stopSequences, toolChoice,
                thinkingLevel, thinkingSummaries, maxOutputTokens, speechConfig,
                presencePenalty, frequencyPenalty, videoConfig, transcriptionConfig, null, null);
        }

        /**
         * Backward-compatible constructor accepting {@link Tool.ToolChoiceConfig}.
         *
         * @param temperature       The temperature.
         * @param topP              The topP value.
         * @param seed              The seed.
         * @param stopSequences     The stop sequences.
         * @param toolChoice        The tool choice config.
         * @param thinkingLevel     The thinking level.
         * @param thinkingSummaries The thinking summaries.
         * @param maxOutputTokens   The max output tokens.
         * @param speechConfig      The speech config.
         * @param presencePenalty   The presence penalty.
         * @param frequencyPenalty  The frequency penalty.
         * @param videoConfig       The video config.
         * @param transcriptionConfig The transcription config.
         */
        public GenerationConfig(
            Double temperature,
            Double topP,
            Integer seed,
            List<String> stopSequences,
            Tool.ToolChoiceConfig toolChoice,
            ThinkingLevel thinkingLevel,
            ThinkingSummaries thinkingSummaries,
            Integer maxOutputTokens,
            SpeechConfiguration speechConfig,
            Double presencePenalty,
            Double frequencyPenalty,
            VideoConfig videoConfig,
            TranscriptionConfig transcriptionConfig
        ) {
            this(temperature, topP, seed, stopSequences, toolChoice != null ? ToolChoiceConfiguration.of(toolChoice) : null,
                thinkingLevel, thinkingSummaries, maxOutputTokens, speechConfig, presencePenalty, frequencyPenalty, videoConfig, transcriptionConfig, null, null);
        }

        /**
         * Backward-compatible accessor for ToolChoiceConfig.
         *
         * @return The ToolChoiceConfig, or null if using a preset mode string or not set.
         */
        public Tool.ToolChoiceConfig toolChoiceConfig() {
            return toolChoice != null ? toolChoice.config() : null;
        }

        /**
         * Returns a new builder for GenerationConfig.
         * @return a new builder for GenerationConfig.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link GenerationConfig}. */
        public static class Builder {
            private Double temperature;
            private Double topP;
            private Integer seed;
            private List<String> stopSequences;
            private ToolChoiceConfiguration toolChoice;
            private ThinkingLevel thinkingLevel;
            private ThinkingSummaries thinkingSummaries;
            private Integer maxOutputTokens;
            private SpeechConfiguration speechConfig;
            private Double presencePenalty;
            private Double frequencyPenalty;
            private VideoConfig videoConfig;
            private TranscriptionConfig transcriptionConfig;
            private ImageConfig imageConfig;
            private Boolean streamFunctionCallArguments;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets the temperature.
             *
             * @param temperature The temperature.
             * @return This builder.
             * @deprecated Deprecated in the Gemini Interactions API.
             */
            @Deprecated
            public Builder temperature(Double temperature) { this.temperature = temperature; return this; }

            /**
             * Sets top_p.
             *
             * @param topP The top_p value.
             * @return This builder.
             * @deprecated Deprecated in the Gemini Interactions API.
             */
            @Deprecated
            public Builder topP(Double topP) { this.topP = topP; return this; }

            /**
             * Sets the seed.
             *
             * @param seed The seed.
             * @return This builder.
             */
            public Builder seed(Integer seed) { this.seed = seed; return this; }

            /**
             * Sets the stop sequences.
             *
             * @param stopSequences The stop sequences.
             * @return This builder.
             */
            public Builder stopSequences(List<String> stopSequences) { this.stopSequences = stopSequences; return this; }

            /**
             * Sets the tool choice configuration.
             *
             * @param toolChoice The tool choice configuration.
             * @return This builder.
             */
            public Builder toolChoice(ToolChoiceConfiguration toolChoice) { this.toolChoice = toolChoice; return this; }

            /**
             * Sets the tool choice using a detailed ToolChoiceConfig.
             *
             * @param toolChoice The tool choice config.
             * @return This builder.
             */
            public Builder toolChoice(Tool.ToolChoiceConfig toolChoice) { this.toolChoice = toolChoice != null ? ToolChoiceConfiguration.of(toolChoice) : null; return this; }

            /**
             * Sets the tool choice mode string ("auto", "any", "none", "validated").
             *
             * @param mode The tool choice mode string.
             * @return This builder.
             */
            public Builder toolChoice(String mode) { this.toolChoice = mode != null ? ToolChoiceConfiguration.of(mode) : null; return this; }

            /**
             * Sets the thinking level.
             *
             * @param thinkingLevel The thinking level.
             * @return This builder.
             */
            public Builder thinkingLevel(ThinkingLevel thinkingLevel) { this.thinkingLevel = thinkingLevel; return this; }

            /**
             * Sets the thinking summaries.
             *
             * @param thinkingSummaries The thinking summaries.
             * @return This builder.
             */
            public Builder thinkingSummaries(ThinkingSummaries thinkingSummaries) { this.thinkingSummaries = thinkingSummaries; return this; }

            /**
             * Sets max output tokens.
             *
             * @param maxOutputTokens Max output tokens.
             * @return This builder.
             */
            public Builder maxOutputTokens(Integer maxOutputTokens) { this.maxOutputTokens = maxOutputTokens; return this; }

            /**
             * Sets the speech configuration.
             *
             * @param speechConfig The speech configuration.
             * @return This builder.
             */
            public Builder speechConfig(SpeechConfiguration speechConfig) { this.speechConfig = speechConfig; return this; }

            /**
             * Sets single-speaker speech configs.
             *
             * @param speechConfig List of speech configs.
             * @return This builder.
             */
            public Builder speechConfig(List<SpeechConfig> speechConfig) { this.speechConfig = speechConfig != null ? SpeechConfiguration.of(speechConfig) : null; return this; }

            /**
             * Sets multi-speaker config.
             *
             * @param speakerConfig Speaker config.
             * @return This builder.
             */
            public Builder speechConfig(SpeakerConfig speakerConfig) { this.speechConfig = speakerConfig != null ? SpeechConfiguration.of(speakerConfig) : null; return this; }

            /**
             * Sets the structured speech configuration.
             *
             * @param structuredSpeechConfig The structured speech configuration.
             * @return This builder.
             */
            public Builder structuredSpeechConfig(SpeechConfiguration structuredSpeechConfig) { this.speechConfig = structuredSpeechConfig; return this; }

            /**
             * Sets single-speaker structured speech configs.
             *
             * @param structuredSpeechConfig List of speech configs.
             * @return This builder.
             */
            public Builder structuredSpeechConfig(List<SpeechConfig> structuredSpeechConfig) { this.speechConfig = structuredSpeechConfig != null ? SpeechConfiguration.of(structuredSpeechConfig) : null; return this; }

            /**
             * Sets multi-speaker structured speech config.
             *
             * @param speakerConfig Speaker config.
             * @return This builder.
             */
            public Builder structuredSpeechConfig(SpeakerConfig speakerConfig) { this.speechConfig = speakerConfig != null ? SpeechConfiguration.of(speakerConfig) : null; return this; }

            /**
             * Sets presence penalty.
             *
             * @param presencePenalty Presence penalty.
             * @return This builder.
             */
            public Builder presencePenalty(Double presencePenalty) { this.presencePenalty = presencePenalty; return this; }

            /**
             * Sets frequency penalty.
             *
             * @param frequencyPenalty Frequency penalty.
             * @return This builder.
             */
            public Builder frequencyPenalty(Double frequencyPenalty) { this.frequencyPenalty = frequencyPenalty; return this; }

            /**
             * Sets video config.
             *
             * @param videoConfig Video config.
             * @return This builder.
             */
            public Builder videoConfig(VideoConfig videoConfig) { this.videoConfig = videoConfig; return this; }

            /**
             * Sets transcription config.
             *
             * @param transcriptionConfig Transcription config.
             * @return This builder.
             */
            public Builder transcriptionConfig(TranscriptionConfig transcriptionConfig) { this.transcriptionConfig = transcriptionConfig; return this; }

            /**
             * Sets image config (e.g. {@link ImageConfig#upscale()}, {@link ImageConfig#svgLayering()}).
             *
             * @param imageConfig Image config.
             * @return This builder.
             */
            public Builder imageConfig(ImageConfig imageConfig) { this.imageConfig = imageConfig; return this; }

            /**
             * Sets whether function call arguments stream incrementally in {@code arguments_delta} pieces.
             *
             * @param streamFunctionCallArguments True to stream function call arguments incrementally.
             * @return This builder.
             */
            public Builder streamFunctionCallArguments(Boolean streamFunctionCallArguments) {
                this.streamFunctionCallArguments = streamFunctionCallArguments;
                return this;
            }

            /**
             * Builds the GenerationConfig.
             *
             * @return The GenerationConfig.
             */
            public GenerationConfig build() {
                return new GenerationConfig(
                    temperature, topP, seed, stopSequences, toolChoice,
                    thinkingLevel, thinkingSummaries, maxOutputTokens, speechConfig,
                    presencePenalty, frequencyPenalty, videoConfig, transcriptionConfig, imageConfig,
                    streamFunctionCallArguments
                );
            }
        }
    }

    /**
     * Level of thinking to use for the model.
     */
    public enum ThinkingLevel {
        /** Minimal thinking level (supported on Flash and Flash-Lite models). */
        @JsonProperty("minimal") MINIMAL,
        /** Low thinking level. */
        @JsonProperty("low") LOW,
        /** Medium thinking level (default for Gemini 4 Argon). */
        @JsonProperty("medium") MEDIUM,
        /** High thinking level. */
        @JsonProperty("high") HIGH,
        /** Extra high thinking level, above {@link #HIGH}. */
        @JsonProperty("xhigh") XHIGH
    }

    /**
     * Configuration for thinking summaries.
     */
    public enum ThinkingSummaries {
        /** Auto thinking summaries. */
        @JsonProperty("auto") AUTO,
        /** No thinking summaries. */
        @JsonProperty("none") NONE
    }

    /**
     * Configuration for speech generation.
     *
     * @param voice    The voice to use.
     * @param language The language of the speech.
     * @param speaker  The speaker identity.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SpeechConfig(
        String voice,
        String language,
        String speaker
    ) {
        /**
         * Creates a new SpeechConfig with voice and language.
         *
         * @param voice    The voice to use.
         * @param language The language of the speech.
         */
        public SpeechConfig(String voice, String language) {
            this(voice, language, null);
        }
    }

    /**
     * Controls text normalization before speech synthesis.
     */
    public enum TextNormalization {
        /** Automatically determines whether to apply text normalization based on the model and speech mode. */
        @JsonProperty("auto") AUTO,
        /** Enables text normalization for numbers, currencies, dates, and units. */
        @JsonProperty("enabled") ENABLED,
        /** Disables text normalization for pre-normalized or phonetic inputs. */
        @JsonProperty("disabled") DISABLED
    }

    /**
     * Configuration for multi-speaker and speech generation.
     *
     * @param speakers          Individual speaker configurations.
     * @param mode              Optional turn-taking cadence mode (e.g. "conversational").
     * @param textNormalization Optional text normalization mode before speech synthesis.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SpeakerConfig(
        List<SpeechConfig> speakers,
        String mode,
        @JsonProperty("text_normalization") TextNormalization textNormalization
    ) {
        /**
         * Creates a SpeakerConfig with a list of speakers.
         *
         * @param speakers Individual speaker configurations.
         */
        public SpeakerConfig(List<SpeechConfig> speakers) {
            this(speakers, null, null);
        }

        /**
         * Backward-compatible constructor with speakers and mode.
         *
         * @param speakers Individual speaker configurations.
         * @param mode     Optional turn-taking cadence mode.
         */
        public SpeakerConfig(List<SpeechConfig> speakers, String mode) {
            this(speakers, mode, null);
        }

        /**
         * Creates a SpeakerConfig with only a text normalization setting.
         *
         * @param textNormalization Text normalization setting before speech synthesis.
         */
        public SpeakerConfig(TextNormalization textNormalization) {
            this(null, null, textNormalization);
        }

        /**
         * Creates a SpeakerConfig with speakers and a text normalization setting.
         *
         * @param speakers          Individual speaker configurations.
         * @param textNormalization Text normalization setting before speech synthesis.
         */
        public SpeakerConfig(List<SpeechConfig> speakers, TextNormalization textNormalization) {
            this(speakers, null, textNormalization);
        }

        /**
         * Creates a conversational multi-speaker configuration.
         *
         * @param speakers Individual speaker configurations.
         * @return A conversational SpeakerConfig.
         */
        public static SpeakerConfig conversational(List<SpeechConfig> speakers) {
            return new SpeakerConfig(speakers, "conversational", null);
        }

        /**
         * Creates a conversational multi-speaker configuration.
         *
         * @param speakers Individual speaker configurations.
         * @return A conversational SpeakerConfig.
         */
        public static SpeakerConfig conversational(SpeechConfig... speakers) {
            return new SpeakerConfig(List.of(speakers), "conversational", null);
        }

        /**
         * Returns a new builder for {@link SpeakerConfig}.
         *
         * @return A new Builder instance.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link SpeakerConfig}. */
        public static class Builder {
            private List<SpeechConfig> speakers;
            private String mode;
            private TextNormalization textNormalization;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets the individual speaker configurations.
             *
             * @param speakers The speaker configurations list.
             * @return This builder.
             */
            public Builder speakers(List<SpeechConfig> speakers) {
                this.speakers = speakers;
                return this;
            }

            /**
             * Sets the individual speaker configurations.
             *
             * @param speakers The speaker configurations.
             * @return This builder.
             */
            public Builder speakers(SpeechConfig... speakers) {
                this.speakers = List.of(speakers);
                return this;
            }

            /**
             * Sets the turn-taking cadence mode (e.g. {@code "conversational"}).
             *
             * @param mode The cadence mode.
             * @return This builder.
             */
            public Builder mode(String mode) {
                this.mode = mode;
                return this;
            }

            /**
             * Sets the text normalization mode applied before speech synthesis.
             *
             * @param textNormalization The text normalization mode.
             * @return This builder.
             */
            public Builder textNormalization(TextNormalization textNormalization) {
                this.textNormalization = textNormalization;
                return this;
            }

            /**
             * Builds the {@link SpeakerConfig}.
             *
             * @return A new SpeakerConfig instance.
             */
            public SpeakerConfig build() {
                return new SpeakerConfig(speakers, mode, textNormalization);
            }
        }
    }

    /**
     * Sealed interface for response formats.
     * Supports both single format objects and multi-format arrays via {@link ResponseFormatList}.
     */
    @JsonDeserialize(using = ResponseFormatDeserializer.class)
    public sealed interface ResponseFormat permits TextResponseFormat, ImageResponseFormat, AudioResponseFormat, VideoResponseFormat, ResponseFormatList {
        /**
         * Returns the type.
         * @return the type.
         */
        String type();
    }

    /**
     * Represents an array of multiple {@link ResponseFormat} entries (for example,
     * requesting both text and image outputs in a single interaction).
     *
     * @param formats The list of response formats.
     */
    @JsonSerialize(using = ResponseFormatListSerializer.class)
    public record ResponseFormatList(
        List<ResponseFormat> formats
    ) implements ResponseFormat {
        /** Compact constructor making a defensive copy when non-null. */
        public ResponseFormatList {
            if (formats != null) {
                formats = List.copyOf(formats);
            }
        }

        /**
         * Creates a {@link ResponseFormatList} from varargs formats.
         *
         * @param formats The response formats.
         * @return A {@link ResponseFormatList}.
         */
        public static ResponseFormatList of(ResponseFormat... formats) {
            return new ResponseFormatList(List.of(formats));
        }

        @Override
        @JsonIgnore
        public String type() {
            return "list";
        }
    }

    /**
     * Configuration for text output format.
     *
     * @param type     The type of format ({@code "text"}).
     * @param mimeType The MIME type.
     * @param schema   The JSON schema.
     */
    @JsonDeserialize
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TextResponseFormat(
        String type,
        @JsonProperty("mime_type") String mimeType,
        Map<String, Object> schema
    ) implements ResponseFormat {
        /** Compact constructor defaulting {@code type} to {@code "text"}. */
        public TextResponseFormat {
            if (type == null) {
                type = "text";
            }
        }

        /** Creates a {@link TextResponseFormat} with default type {@code "text"}. */
        public TextResponseFormat() {
            this("text", null, null);
        }
    }

    /**
     * Background transparency mode for generated images.
     */
    public enum ImageBackground {
        /** Let the model choose based on the prompt and input images. */
        @JsonProperty("auto") AUTO,
        /** Generate an opaque background. */
        @JsonProperty("opaque") OPAQUE,
        /** Generate a transparent RGBA background (requires {@code image/png}). */
        @JsonProperty("transparent") TRANSPARENT
    }

    /**
     * Configuration for image output format.
     *
     * @param type        The type of format ({@code "image"}).
     * @param mimeType    The MIME type (e.g. {@code "image/png"}, {@code "image/jpeg"}).
     * @param delivery    The delivery mode ({@code "inline"} or {@code "uri"}).
     * @param aspectRatio The aspect ratio.
     * @param imageSize   The image size ({@code 512}, {@code 1K}, {@code 2K}, {@code 4K}, {@code 8K}).
     * @param background  Background transparency mode ({@code auto}, {@code opaque}, {@code transparent}).
     * @param gcsUri      Optional Cloud Storage URI to write the image output to (for Vertex AI URI delivery).
     */
    @JsonDeserialize
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ImageResponseFormat(
        String type,
        @JsonProperty("mime_type") String mimeType,
        String delivery,
        @JsonProperty("aspect_ratio") AspectRatio aspectRatio,
        @JsonProperty("image_size") ImageSize imageSize,
        @JsonProperty("background") ImageBackground background,
        @JsonProperty("gcs_uri") String gcsUri
    ) implements ResponseFormat {
        /** Compact constructor defaulting {@code type} to {@code "image"}. */
        public ImageResponseFormat {
            if (type == null) {
                type = "image";
            }
        }

        /** Creates an {@link ImageResponseFormat} with default type {@code "image"}. */
        public ImageResponseFormat() {
            this("image", null, null, null, null, null, null);
        }

        /**
         * Backward-compatible constructor without {@code background} and {@code gcsUri}.
         *
         * @param type        The type of format.
         * @param mimeType    The MIME type.
         * @param delivery    The delivery method.
         * @param aspectRatio The aspect ratio.
         * @param imageSize   The image size.
         */
        public ImageResponseFormat(
            String type,
            String mimeType,
            String delivery,
            AspectRatio aspectRatio,
            ImageSize imageSize
        ) {
            this(type, mimeType, delivery, aspectRatio, imageSize, null, null);
        }

        /**
         * Returns a new builder for {@link ImageResponseFormat}.
         *
         * @return A new builder.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link ImageResponseFormat}. */
        public static class Builder {
            private String type = "image";
            private String mimeType;
            private String delivery;
            private AspectRatio aspectRatio;
            private ImageSize imageSize;
            private ImageBackground background;
            private String gcsUri;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets the format type (defaults to {@code "image"}).
             *
             * @param type The type.
             * @return This builder.
             */
            public Builder type(String type) { this.type = type; return this; }

            /**
             * Sets the MIME type (e.g. {@code "image/png"}, {@code "image/jpeg"}).
             *
             * @param mimeType The MIME type.
             * @return This builder.
             */
            public Builder mimeType(String mimeType) { this.mimeType = mimeType; return this; }

            /**
             * Sets the delivery mode ({@code "inline"} or {@code "uri"}).
             *
             * @param delivery The delivery mode.
             * @return This builder.
             */
            public Builder delivery(String delivery) { this.delivery = delivery; return this; }

            /**
             * Sets the output aspect ratio.
             *
             * @param aspectRatio The aspect ratio.
             * @return This builder.
             */
            public Builder aspectRatio(AspectRatio aspectRatio) { this.aspectRatio = aspectRatio; return this; }

            /**
             * Sets the output image size ({@code 1K}, {@code 2K}, {@code 4K}, {@code 8K}, {@code 512}).
             *
             * @param imageSize The image size.
             * @return This builder.
             */
            public Builder imageSize(ImageSize imageSize) { this.imageSize = imageSize; return this; }

            /**
             * Sets the background transparency mode ({@link ImageBackground#AUTO}, {@link ImageBackground#OPAQUE}, {@link ImageBackground#TRANSPARENT}).
             *
             * @param background The background mode.
             * @return This builder.
             */
            public Builder background(ImageBackground background) { this.background = background; return this; }

            /**
             * Sets the Cloud Storage URI for URI-based output delivery (Vertex AI).
             *
             * @param gcsUri The GCS URI.
             * @return This builder.
             */
            public Builder gcsUri(String gcsUri) { this.gcsUri = gcsUri; return this; }

            /**
             * Builds the {@link ImageResponseFormat}.
             *
             * @return The {@link ImageResponseFormat}.
             */
            public ImageResponseFormat build() {
                return new ImageResponseFormat(type, mimeType, delivery, aspectRatio, imageSize, background, gcsUri);
            }
        }
    }

    /**
     * Configuration for audio output format.
     *
     * @param type       The type of format.
     * @param mimeType   The MIME type.
     * @param delivery   The delivery method.
     * @param sampleRate The sample rate.
     * @param bitRate    The bit rate.
     */
    @JsonDeserialize
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AudioResponseFormat(
        String type,
        @JsonProperty("mime_type") String mimeType,
        String delivery,
        @JsonProperty("sample_rate") Integer sampleRate,
        @JsonProperty("bit_rate") Integer bitRate
    ) implements ResponseFormat {
        /** Compact constructor defaulting {@code type} to {@code "audio"}. */
        public AudioResponseFormat {
            if (type == null) {
                type = "audio";
            }
        }
    }

    /**
     * Configuration for video output format.
     *
     * @param type        The type of format ("video").
     * @param gcsUri      Cloud Storage URI to store the video output.
     * @param resolution  Video output resolution ("1080p", "360p", "4k", "720p").
     * @param aspectRatio Aspect ratio for video output ("16:9", "9:16", "1:1", etc.).
     * @param delivery    Delivery mode for the video output ("URI", "INLINE").
     * @param duration    Duration for the video output (e.g. "5s", "10s").
     */
    @JsonDeserialize
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VideoResponseFormat(
        String type,
        @Deprecated @JsonProperty("gcs_uri") String gcsUri,
        String resolution,
        @JsonProperty("aspect_ratio") String aspectRatio,
        String delivery,
        String duration
    ) implements ResponseFormat {
        /** Compact constructor defaulting {@code type} to {@code "video"}. */
        public VideoResponseFormat {
            if (type == null) {
                type = "video";
            }
        }

        /** Creates a VideoResponseFormat with default type. */
        public VideoResponseFormat() {
            this("video", null, null, null, null, null);
        }

        /**
         * Creates a VideoResponseFormat with GCS URI and resolution.
         *
         * @param gcsUri     GCS URI.
         * @param resolution Output resolution.
         */
        public VideoResponseFormat(String gcsUri, String resolution) {
            this("video", gcsUri, resolution, null, null, null);
        }

        /**
         * Creates a VideoResponseFormat with all parameters.
         *
         * @param gcsUri      GCS URI.
         * @param resolution  Output resolution.
         * @param aspectRatio Aspect ratio.
         * @param delivery    Delivery mode.
         * @param duration    Duration.
         */
        public VideoResponseFormat(String gcsUri, String resolution, String aspectRatio, String delivery, String duration) {
            this("video", gcsUri, resolution, aspectRatio, delivery, duration);
        }

        /**
         * Returns a new builder for VideoResponseFormat.
         * @return a new builder.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link VideoResponseFormat}. */
        public static class Builder {
            private String type = "video";
            private String gcsUri;
            private String resolution;
            private String aspectRatio;
            private String delivery;
            private String duration;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets the type.
             * @param type the type.
             * @return This builder.
             */
            public Builder type(String type) { this.type = type; return this; }

            /**
             * Sets the Cloud Storage URI.
             * @param gcsUri GCS URI.
             * @return This builder.
             */
            public Builder gcsUri(String gcsUri) { this.gcsUri = gcsUri; return this; }

            /**
             * Sets the resolution.
             * @param resolution Video resolution.
             * @return This builder.
             */
            public Builder resolution(String resolution) { this.resolution = resolution; return this; }

            /**
             * Sets the aspect ratio.
             * @param aspectRatio Aspect ratio.
             * @return This builder.
             */
            public Builder aspectRatio(String aspectRatio) { this.aspectRatio = aspectRatio; return this; }

            /**
             * Sets the delivery mode.
             * @param delivery Delivery mode.
             * @return This builder.
             */
            public Builder delivery(String delivery) { this.delivery = delivery; return this; }

            /**
             * Sets the duration.
             * @param duration Video duration.
             * @return This builder.
             */
            public Builder duration(String duration) { this.duration = duration; return this; }

            /**
             * Builds the VideoResponseFormat.
             * @return The VideoResponseFormat.
             */
            public VideoResponseFormat build() {
                return new VideoResponseFormat(type, gcsUri, resolution, aspectRatio, delivery, duration);
            }
        }
    }

    /**
     * Aspect ratio for generated images.
     */
    public enum AspectRatio {
        /** 1:1. */
        @JsonProperty("1:1") RATIO_1_1,
        /** 2:3. */
        @JsonProperty("2:3") RATIO_2_3,
        /** 3:2. */
        @JsonProperty("3:2") RATIO_3_2,
        /** 3:4. */
        @JsonProperty("3:4") RATIO_3_4,
        /** 4:3. */
        @JsonProperty("4:3") RATIO_4_3,
        /** 4:5. */
        @JsonProperty("4:5") RATIO_4_5,
        /** 5:4. */
        @JsonProperty("5:4") RATIO_5_4,
        /** 9:16. */
        @JsonProperty("9:16") RATIO_9_16,
        /** 16:9. */
        @JsonProperty("16:9") RATIO_16_9,
        /** 21:9. */
        @JsonProperty("21:9") RATIO_21_9,
        /** 1:8. */
        @JsonProperty("1:8") RATIO_1_8,
        /** 8:1. */
        @JsonProperty("8:1") RATIO_8_1,
        /** 1:4. */
        @JsonProperty("1:4") RATIO_1_4,
        /** 4:1. */
        @JsonProperty("4:1") RATIO_4_1
    }

    /**
     * Size for generated images.
     */
    public enum ImageSize {
        /** 1K. */
        @JsonProperty("1K") SIZE_1K,
        /** 2K. */
        @JsonProperty("2K") SIZE_2K,
        /** 4K. */
        @JsonProperty("4K") SIZE_4K,
        /** 8K. */
        @JsonProperty("8K") SIZE_8K,
        /** 512. */
        @JsonProperty("512") SIZE_512
    }

    /**
     * Optional task for {@link ImageConfig}.
     */
    public enum ImageConfigTask {
        /** Direct upsampling to 2K, 4K, or 8K while preserving composition and aspect ratio. */
        @JsonProperty("upscale") UPSCALE,
        /** Layered SVG generation returning editable {@code image/svg+xml} plus a flattened PNG preview. */
        @JsonProperty("svg_layering") SVG_LAYERING
    }

    /**
     * Controls whether the model can generate images of people (Vertex AI).
     */
    public enum PersonGeneration {
        /** Allow generating images of all people. */
        @JsonProperty("allow_all") ALLOW_ALL,
        /** Allow generating images of adults only. */
        @JsonProperty("allow_adult") ALLOW_ADULT,
        /** Disallow generating images of people. */
        @JsonProperty("allow_none") ALLOW_NONE
    }

    /**
     * Controls whether the model can generate images of prominent people (Vertex AI).
     */
    public enum ProminentPeople {
        /** Allow generating images of prominent people. */
        @JsonProperty("allow") ALLOW,
        /** Block generating images of prominent people. */
        @JsonProperty("block") BLOCK
    }

    /**
     * Configuration for image interactions (such as direct upsampling via {@code task: "upscale"}
     * or layered SVG generation via {@code task: "svg_layering"}).
     *
     * @param aspectRatio      Optional aspect ratio for generated images.
     * @param imageSize        Optional image size for generated images.
     * @param personGeneration Controls whether the model can generate images of people (Vertex AI).
     * @param prominentPeople  Controls whether the model can generate images of prominent people (Vertex AI).
     * @param task             Optional image task ({@link ImageConfigTask#UPSCALE} or {@link ImageConfigTask#SVG_LAYERING}).
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ImageConfig(
        @JsonProperty("aspect_ratio") AspectRatio aspectRatio,
        @JsonProperty("image_size") ImageSize imageSize,
        @JsonProperty("person_generation") PersonGeneration personGeneration,
        @JsonProperty("prominent_people") ProminentPeople prominentPeople,
        @JsonProperty("task") ImageConfigTask task
    ) {
        /**
         * Creates an {@link ImageConfig} configured with the given task.
         *
         * @param task The image task.
         * @return An {@link ImageConfig}.
         */
        public static ImageConfig ofTask(ImageConfigTask task) {
            return new ImageConfig(null, null, null, null, task);
        }

        /**
         * Creates an {@link ImageConfig} for direct image upsampling ({@code task: "upscale"}).
         *
         * @return An {@link ImageConfig} with {@link ImageConfigTask#UPSCALE}.
         */
        public static ImageConfig upscale() {
            return ofTask(ImageConfigTask.UPSCALE);
        }

        /**
         * Creates an {@link ImageConfig} for layered SVG generation ({@code task: "svg_layering"}).
         *
         * @return An {@link ImageConfig} with {@link ImageConfigTask#SVG_LAYERING}.
         */
        public static ImageConfig svgLayering() {
            return ofTask(ImageConfigTask.SVG_LAYERING);
        }

        /**
         * Returns a new builder for {@link ImageConfig}.
         *
         * @return A new builder.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link ImageConfig}. */
        public static class Builder {
            private AspectRatio aspectRatio;
            private ImageSize imageSize;
            private PersonGeneration personGeneration;
            private ProminentPeople prominentPeople;
            private ImageConfigTask task;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets the aspect ratio.
             *
             * @param aspectRatio The aspect ratio.
             * @return This builder.
             */
            public Builder aspectRatio(AspectRatio aspectRatio) { this.aspectRatio = aspectRatio; return this; }

            /**
             * Sets the image size.
             *
             * @param imageSize The image size.
             * @return This builder.
             */
            public Builder imageSize(ImageSize imageSize) { this.imageSize = imageSize; return this; }

            /**
             * Sets the person generation control (Vertex AI).
             *
             * @param personGeneration The person generation setting.
             * @return This builder.
             */
            public Builder personGeneration(PersonGeneration personGeneration) { this.personGeneration = personGeneration; return this; }

            /**
             * Sets the prominent people control (Vertex AI).
             *
             * @param prominentPeople The prominent people setting.
             * @return This builder.
             */
            public Builder prominentPeople(ProminentPeople prominentPeople) { this.prominentPeople = prominentPeople; return this; }

            /**
             * Sets the image task ({@link ImageConfigTask#UPSCALE} or {@link ImageConfigTask#SVG_LAYERING}).
             *
             * @param task The image task.
             * @return This builder.
             */
            public Builder task(ImageConfigTask task) { this.task = task; return this; }

            /**
             * Builds the {@link ImageConfig}.
             *
             * @return The {@link ImageConfig}.
             */
            public ImageConfig build() {
                return new ImageConfig(aspectRatio, imageSize, personGeneration, prominentPeople, task);
            }
        }
    }

    /**
     * Sealed interface for agent configurations.
     */
    @JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible = true
    )
    @JsonSubTypes({
        @JsonSubTypes.Type(value = DynamicAgentConfig.class, name = "dynamic"),
        @JsonSubTypes.Type(value = DeepResearchAgentConfig.class, name = "deep-research"), // mapping key from spec
        @JsonSubTypes.Type(value = CodeMenderAgentConfig.class, name = "code-mender"),
        @JsonSubTypes.Type(value = CodeMenderAgentConfig.class, name = "code_mender"),
        @JsonSubTypes.Type(value = AntigravityAgentConfig.class, name = "antigravity")
    })
    public sealed interface AgentConfig permits DynamicAgentConfig, DeepResearchAgentConfig, CodeMenderAgentConfig, AntigravityAgentConfig {
        /**
         * Returns the type of the agent.
         *
         * @return The agent type.
         */
        String type();

        /**
         * Returns the maximum total tokens for the agent run.
         *
         * @return the max total tokens.
         */
        Long maxTotalTokens();
    }

    /**
     * Configuration for dynamic agents.
     *
     * @param type           The type of agent (must be "dynamic").
     * @param maxTotalTokens Max total tokens.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DynamicAgentConfig(
        String type,
        @JsonProperty("max_total_tokens") Long maxTotalTokens
    ) implements AgentConfig {
        /** Creates a new DynamicAgentConfig with default type "dynamic". */
        public DynamicAgentConfig() {
            this("dynamic", null);
        }

        /** 
         * Creates a new DynamicAgentConfig with a token limit. 
         * @param maxTotalTokens Max total tokens.
         */
        public DynamicAgentConfig(Long maxTotalTokens) {
            this("dynamic", maxTotalTokens);
        }
    }

    /**
     * Configuration for visualization in Deep Research agent.
     */
    public enum Visualization {
        /** Off. */
        @JsonProperty("off") OFF,
        /** Auto. */
        @JsonProperty("auto") AUTO
    }

    /**
     * Configuration for deep research agents.
     *
     * @param type                  The type of agent (must be "deep-research").
     * @param maxTotalTokens        Max total tokens.
     * @param thinkingSummaries     Configuration for thinking summaries.
     * @param visualization         Configuration for visualization.
     * @param collaborativePlanning Whether human-in-the-loop planning is enabled.
     * @param enableBigqueryTool    Whether the BigQuery tool is enabled.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DeepResearchAgentConfig(
        String type,
        @JsonProperty("max_total_tokens") Long maxTotalTokens,
        @JsonProperty("thinking_summaries") ThinkingSummaries thinkingSummaries,
        @JsonProperty("visualization") Visualization visualization,
        @JsonProperty("collaborative_planning") Boolean collaborativePlanning,
        @Deprecated @JsonProperty("enable_bigquery_tool") Boolean enableBigqueryTool
    ) implements AgentConfig {
        /** Creates a new DeepResearchAgentConfig with default type and no summaries. */
        public DeepResearchAgentConfig() {
            this("deep-research", null, null, null, null, null);
        }
        /**
         * Creates a new DeepResearchAgentConfig with default type.
         *
         * @param thinkingSummaries The thinking summaries configuration.
         */
        public DeepResearchAgentConfig(ThinkingSummaries thinkingSummaries) {
            this("deep-research", null, thinkingSummaries, null, null, null);
        }



        /**
         * Returns a new builder for deep research agent config.
         * @return a new builder for deep research agent config.
         */
        public static Builder builder() { return new Builder(); }

        /** Builder for DeepResearchAgentConfig. */
        public static class Builder {
            private String type = "deep-research";
            private Long maxTotalTokens;
            private ThinkingSummaries thinkingSummaries;
            private Visualization visualization;
            private Boolean collaborativePlanning;
            private Boolean enableBigqueryTool;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets max total tokens.
             *
             * @param maxTotalTokens max tokens.
             * @return This builder.
             */
            public Builder maxTotalTokens(Long maxTotalTokens) { this.maxTotalTokens = maxTotalTokens; return this; }

            /**
             * Sets the thinking summaries configuration.
             *
             * @param thinkingSummaries The thinking summaries configuration.
             * @return This builder.
             */
            public Builder thinkingSummaries(ThinkingSummaries thinkingSummaries) { this.thinkingSummaries = thinkingSummaries; return this; }

            /**
             * Sets the visualization configuration.
             *
             * @param visualization The visualization configuration.
             * @return This builder.
             */
            public Builder visualization(Visualization visualization) { this.visualization = visualization; return this; }

            /**
             * Sets the collaborative planning flag.
             *
             * @param collaborativePlanning Whether human-in-the-loop planning is enabled.
             * @return This builder.
             */
            public Builder collaborativePlanning(Boolean collaborativePlanning) { this.collaborativePlanning = collaborativePlanning; return this; }

            /**
             * Sets the enable BigQuery tool flag.
             *
             * @param enableBigqueryTool Whether the BigQuery tool is enabled.
             * @return This builder.
             * @deprecated Deprecated in the Gemini Interactions API.
             */
            @Deprecated
            public Builder enableBigqueryTool(Boolean enableBigqueryTool) { this.enableBigqueryTool = enableBigqueryTool; return this; }

            /**
             * Builds the DeepResearchAgentConfig.
             *
             * @return The DeepResearchAgentConfig.
             */
            public DeepResearchAgentConfig build() {
                return new DeepResearchAgentConfig(type, maxTotalTokens, thinkingSummaries, visualization, collaborativePlanning, enableBigqueryTool);
            }
        }
    }

    /**
     * Content of a single file in the codebase.
     *
     * @param path    The relative path of the file from the project root.
     * @param content The UTF-8 encoded text content of the file.
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FileContent(
        String path,
        String content
    ) {
        /**
         * Creates a new FileContent.
         *
         * @param path    The relative path of the file.
         * @param content The content of the file.
         * @return A new FileContent instance.
         */
        public static FileContent of(String path, String content) {
            return new FileContent(path, content);
        }
    }

    /**
     * Session configuration for CodeMender.
     *
     * @param maxRounds The maximum number of interaction rounds before reaching timeout.
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SessionConfig(
        @JsonProperty("max_rounds") Integer maxRounds
    ) {
        /**
         * Creates a new SessionConfig.
         *
         * @param maxRounds Maximum rounds.
         * @return A new SessionConfig instance.
         */
        public static SessionConfig of(Integer maxRounds) {
            return new SessionConfig(maxRounds);
        }
    }

    /**
     * Request parameters specific to FIND sessions, used for discovering vulnerabilities in a codebase.
     *
     * @param mode        The mode of the find session ("scan" or "verify").
     * @param findingId   The identifier of a specific finding to verify.
     * @param description Additional context or custom instructions.
     * @param sourceFiles A list of source files to provide as context.
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FindRequest(
        String mode,
        @JsonProperty("finding_id") String findingId,
        String description,
        @JsonProperty("source_files") List<FileContent> sourceFiles
    ) {
        /**
         * Creates a builder for FindRequest.
         *
         * @return A new Builder.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link FindRequest}. */
        public static class Builder {
            private String mode;
            private String findingId;
            private String description;
            private List<FileContent> sourceFiles;

            /**
             * Creates a new Builder instance.
             */
            public Builder() {}

            /**
             * Sets the mode ("scan" or "verify").
             *
             * @param mode The find session mode.
             * @return This builder.
             */
            public Builder mode(String mode) {
                this.mode = mode;
                return this;
            }

            /**
             * Sets the finding ID.
             *
             * @param findingId The finding ID.
             * @return This builder.
             */
            public Builder findingId(String findingId) {
                this.findingId = findingId;
                return this;
            }

            /**
             * Sets the description.
             *
             * @param description The description or custom instructions.
             * @return This builder.
             */
            public Builder description(String description) {
                this.description = description;
                return this;
            }

            /**
             * Sets the source files.
             *
             * @param sourceFiles The source files.
             * @return This builder.
             */
            public Builder sourceFiles(List<FileContent> sourceFiles) {
                this.sourceFiles = sourceFiles;
                return this;
            }

            /**
             * Sets the source files.
             *
             * @param sourceFiles The source files.
             * @return This builder.
             */
            public Builder sourceFiles(FileContent... sourceFiles) {
                this.sourceFiles = sourceFiles != null ? List.of(sourceFiles) : null;
                return this;
            }

            /**
             * Builds the FindRequest.
             *
             * @return A new FindRequest instance.
             */
            public FindRequest build() {
                return new FindRequest(mode, findingId, description, sourceFiles);
            }
        }
    }

    /**
     * Request parameters specific to FIX sessions, used for generating and validating security patches.
     *
     * @param findingId   The identifier of the specific security finding to be remediated.
     * @param description Additional context or custom instructions.
     * @param sourceFiles A list of source files providing context for remediation.
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FixRequest(
        @JsonProperty("finding_id") String findingId,
        String description,
        @JsonProperty("source_files") List<FileContent> sourceFiles
    ) {
        /**
         * Creates a builder for FixRequest.
         *
         * @return A new Builder.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link FixRequest}. */
        public static class Builder {
            private String findingId;
            private String description;
            private List<FileContent> sourceFiles;

            /**
             * Creates a new Builder instance.
             */
            public Builder() {}

            /**
             * Sets the finding ID.
             *
             * @param findingId The finding ID.
             * @return This builder.
             */
            public Builder findingId(String findingId) {
                this.findingId = findingId;
                return this;
            }

            /**
             * Sets the description.
             *
             * @param description The description or custom instructions.
             * @return This builder.
             */
            public Builder description(String description) {
                this.description = description;
                return this;
            }

            /**
             * Sets the source files.
             *
             * @param sourceFiles The source files.
             * @return This builder.
             */
            public Builder sourceFiles(List<FileContent> sourceFiles) {
                this.sourceFiles = sourceFiles;
                return this;
            }

            /**
             * Sets the source files.
             *
             * @param sourceFiles The source files.
             * @return This builder.
             */
            public Builder sourceFiles(FileContent... sourceFiles) {
                this.sourceFiles = sourceFiles != null ? List.of(sourceFiles) : null;
                return this;
            }

            /**
             * Builds the FixRequest.
             *
             * @return A new FixRequest instance.
             */
            public FixRequest build() {
                return new FixRequest(findingId, description, sourceFiles);
            }
        }
    }

    /**
     * Configuration for the CodeMender agent runtime.
     *
     * @param type           The type ("code-mender").
     * @param findRequest    Parameters for finding vulnerabilities.
     * @param fixRequest     Parameters for fixing vulnerabilities.
     * @param model          The name of the model to use for the CodeMender session.
     * @param sessionConfig  Session-specific configuration (e.g. max_rounds).
     * @param sessionId      Parameter for grouping multiple interactions that belong to the same session.
     * @param maxTotalTokens Max total tokens (deprecated).
     * @deprecated Removed from the Gemini Interactions OpenAPI specification.
     */
    @Deprecated
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CodeMenderAgentConfig(
        String type,
        @JsonProperty("find_request") FindRequest findRequest,
        @JsonProperty("fix_request") FixRequest fixRequest,
        String model,
        @JsonProperty("session_config") SessionConfig sessionConfig,
        @JsonProperty("session_id") String sessionId,
        @Deprecated @JsonProperty("max_total_tokens") Long maxTotalTokens
    ) implements AgentConfig {

        /**
         * Compact constructor setting default type "code-mender" if null.
         */
        public CodeMenderAgentConfig {
            if (type == null) {
                type = "code-mender";
            }
        }

        /**
         * Creates a CodeMenderAgentConfig with default settings.
         */
        public CodeMenderAgentConfig() {
            this("code-mender", null, null, null, null, null, null);
        }

        /**
         * Backward-compatible constructor for token limit.
         *
         * @param maxTotalTokens Max total tokens.
         * @deprecated Use {@link #builder()} to configure the CodeMender agent.
         */
        @Deprecated
        public CodeMenderAgentConfig(Long maxTotalTokens) {
            this("code-mender", null, null, null, null, null, maxTotalTokens);
        }

        /**
         * Creates a builder for CodeMenderAgentConfig.
         *
         * @return A new Builder.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link CodeMenderAgentConfig}. */
        public static class Builder {
            private String type = "code-mender";
            private FindRequest findRequest;
            private FixRequest fixRequest;
            private String model;
            private SessionConfig sessionConfig;
            private String sessionId;
            private Long maxTotalTokens;

            /**
             * Creates a new Builder instance.
             */
            public Builder() {}

            /**
             * Sets the type (defaults to "code-mender").
             *
             * @param type The agent config type.
             * @return This builder.
             */
            public Builder type(String type) {
                this.type = type;
                return this;
            }

            /**
             * Sets the find request.
             *
             * @param findRequest The find request.
             * @return This builder.
             */
            public Builder findRequest(FindRequest findRequest) {
                this.findRequest = findRequest;
                return this;
            }

            /**
             * Sets the fix request.
             *
             * @param fixRequest The fix request.
             * @return This builder.
             */
            public Builder fixRequest(FixRequest fixRequest) {
                this.fixRequest = fixRequest;
                return this;
            }

            /**
             * Sets the model name.
             *
             * @param model The model name.
             * @return This builder.
             */
            public Builder model(String model) {
                this.model = model;
                return this;
            }

            /**
             * Sets the session config.
             *
             * @param sessionConfig The session config.
             * @return This builder.
             */
            public Builder sessionConfig(SessionConfig sessionConfig) {
                this.sessionConfig = sessionConfig;
                return this;
            }

            /**
             * Sets the session config with max rounds.
             *
             * @param maxRounds Maximum rounds.
             * @return This builder.
             */
            public Builder sessionConfig(Integer maxRounds) {
                this.sessionConfig = new SessionConfig(maxRounds);
                return this;
            }

            /**
             * Sets the session ID.
             *
             * @param sessionId The session ID.
             * @return This builder.
             */
            public Builder sessionId(String sessionId) {
                this.sessionId = sessionId;
                return this;
            }

            /**
             * Sets the max total tokens.
             *
             * @param maxTotalTokens Max total tokens.
             * @return This builder.
             * @deprecated Deprecated in the remote specification.
             */
            @Deprecated
            public Builder maxTotalTokens(Long maxTotalTokens) {
                this.maxTotalTokens = maxTotalTokens;
                return this;
            }

            /**
             * Builds the CodeMenderAgentConfig.
             *
             * @return The CodeMenderAgentConfig.
             */
            public CodeMenderAgentConfig build() {
                return new CodeMenderAgentConfig(type, findRequest, fixRequest, model, sessionConfig, sessionId, maxTotalTokens);
            }
        }
    }

    /**
     * Configuration for speech recognition (transcription).
     *
     * @param languageCodes        Optional BCP-47 language codes providing hints about the languages present in the audio.
     * @param languageHints        Deprecated: use {@link #languageCodes()}.
     * @param adaptationPhrases    Optional list of phrases to bias the ASR model towards (deprecated).
     * @param customVocabulary     Optional list of custom vocabulary phrases to bias speech recognition.
     * @param diarizationMode      Optional speaker diarization configuration (e.g. "speaker").
     * @param timestampGranularities Granularity of timestamps to include in transcription output (e.g. "word").
     */
    /**
     * Marker interface for transcription modes.
     */
    public sealed interface TranscriptionMode permits SmartTranscriptionMode, VerbatimTranscriptionMode {}

    /**
     * Smart transcription mode configuration.
     *
     * @param type       Mode type (always "smart").
     * @param sourceText Optional source text to be edited or rewritten via voice instructions.
     *                   When provided, the model performs voice-driven editing and outputs the
     *                   finalized replacement text.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SmartTranscriptionMode(
        String type,
        @JsonProperty("source_text") String sourceText
    ) implements TranscriptionMode {
        /** Creates a SmartTranscriptionMode with default type "smart" and no source text. */
        public SmartTranscriptionMode() {
            this("smart", null);
        }

        /**
         * Creates a SmartTranscriptionMode with the given source text to be edited via voice instructions.
         *
         * @param sourceText The source text to be edited or rewritten via voice instructions.
         */
        public SmartTranscriptionMode(String sourceText) {
            this("smart", sourceText);
        }

        /**
         * Creates a SmartTranscriptionMode configured with source text for voice-driven editing.
         *
         * @param sourceText The source text to be edited or rewritten via voice instructions.
         * @return A SmartTranscriptionMode instance.
         */
        public static SmartTranscriptionMode withSourceText(String sourceText) {
            return new SmartTranscriptionMode("smart", sourceText);
        }
    }

    /**
     * Verbatim transcription mode configuration.
     *
     * @param diarizationMode        Optional speaker diarization configuration ("speaker").
     * @param timestampGranularities Granularity of timestamps ("word").
     * @param type                   Mode type (always "verbatim").
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VerbatimTranscriptionMode(
        @JsonProperty("diarization_mode") String diarizationMode,
        @JsonProperty("timestamp_granularities") List<String> timestampGranularities,
        String type
    ) implements TranscriptionMode {
        /** Creates a VerbatimTranscriptionMode with default type. */
        public VerbatimTranscriptionMode() {
            this(null, null, "verbatim");
        }
        /**
         * Creates a VerbatimTranscriptionMode with diarization and timestamp options.
         *
         * @param diarizationMode        Diarization mode.
         * @param timestampGranularities Timestamp granularities.
         */
        public VerbatimTranscriptionMode(String diarizationMode, List<String> timestampGranularities) {
            this(diarizationMode, timestampGranularities, "verbatim");
        }
    }

    /**
     * Configuration for speech recognition (transcription).
     *
     * @param languageCodes        Optional list of BCP-47 language codes providing hints about languages.
     * @param languageHints        Deprecated alias for languageCodes.
     * @param adaptationPhrases    Optional list of phrases to bias the ASR model towards (deprecated).
     * @param customVocabulary     Optional list of custom vocabulary phrases to bias speech recognition.
     * @param diarizationMode      Optional speaker diarization configuration (e.g. "speaker").
     * @param timestampGranularities Granularity of timestamps to include in transcription output (e.g. "word").
     * @param mode                 Optional transcription mode (smart, verbatim, or custom config).
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TranscriptionConfig(
        @JsonProperty("language_codes") List<String> languageCodes,
        @Deprecated @JsonProperty("language_hints") List<String> languageHints,
        @Deprecated @JsonProperty("adaptation_phrases") List<String> adaptationPhrases,
        @JsonProperty("custom_vocabulary") List<String> customVocabulary,
        @JsonProperty("diarization_mode") String diarizationMode,
        @JsonProperty("timestamp_granularities") List<String> timestampGranularities,
        @JsonProperty("mode") TranscriptionModeConfiguration mode
    ) {
        /**
         * Creates a new TranscriptionConfig.
         *
         * @param languageCodes        Optional BCP-47 language codes.
         * @param adaptationPhrases    Optional adaptation phrases (deprecated).
         * @param customVocabulary     Optional custom vocabulary.
         * @param diarizationMode      Optional diarization mode.
         * @param timestampGranularities Optional timestamp granularities.
         */
        public TranscriptionConfig(List<String> languageCodes, List<String> adaptationPhrases, List<String> customVocabulary, String diarizationMode, List<String> timestampGranularities) {
            this(languageCodes, languageCodes, adaptationPhrases, customVocabulary, diarizationMode, timestampGranularities, null);
        }

        /**
         * Returns a new builder for TranscriptionConfig.
         * @return a new builder for TranscriptionConfig.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link TranscriptionConfig}. */
        public static class Builder {
            private List<String> languageCodes;
            private List<String> languageHints;
            private List<String> adaptationPhrases;
            private List<String> customVocabulary;
            private String diarizationMode;
            private List<String> timestampGranularities;
            private TranscriptionModeConfiguration mode;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets language codes.
             * @param languageCodes BCP-47 language codes.
             * @return This builder.
             */
            public Builder languageCodes(List<String> languageCodes) { this.languageCodes = languageCodes; return this; }

            /**
             * Sets language hints.
             * @param languageHints Language hints.
             * @return This builder.
             * @deprecated Use {@link #languageCodes(List)} instead.
             */
            @Deprecated
            public Builder languageHints(List<String> languageHints) {
                this.languageHints = languageHints;
                if (this.languageCodes == null) {
                    this.languageCodes = languageHints;
                }
                return this;
            }

            /**
             * Sets adaptation phrases.
             * @param adaptationPhrases Adaptation phrases.
             * @return This builder.
             */
            public Builder adaptationPhrases(List<String> adaptationPhrases) { this.adaptationPhrases = adaptationPhrases; return this; }

            /**
             * Sets custom vocabulary.
             * @param customVocabulary Custom vocabulary.
             * @return This builder.
             */
            public Builder customVocabulary(List<String> customVocabulary) { this.customVocabulary = customVocabulary; return this; }

            /**
             * Sets diarization mode.
             * @param diarizationMode Diarization mode.
             * @return This builder.
             */
            public Builder diarizationMode(String diarizationMode) { this.diarizationMode = diarizationMode; return this; }

            /**
             * Sets timestamp granularities.
             * @param timestampGranularities Timestamp granularities.
             * @return This builder.
             */
            public Builder timestampGranularities(List<String> timestampGranularities) { this.timestampGranularities = timestampGranularities; return this; }

            /**
             * Sets transcription mode configuration.
             * @param mode Transcription mode configuration.
             * @return This builder.
             */
            public Builder mode(TranscriptionModeConfiguration mode) { this.mode = mode; return this; }

            /**
             * Sets transcription mode as a structured object.
             * @param mode Transcription mode object.
             * @return This builder.
             */
            public Builder mode(TranscriptionMode mode) { this.mode = TranscriptionModeConfiguration.of(mode); return this; }

            /**
             * Sets transcription mode preset string.
             * @param preset Preset string ("smart", "verbatim").
             * @return This builder.
             */
            public Builder mode(String preset) { this.mode = TranscriptionModeConfiguration.of(preset); return this; }

            /**
             * Builds the TranscriptionConfig.
             * @return The TranscriptionConfig.
             */
            public TranscriptionConfig build() {
                List<String> codes = languageCodes != null ? languageCodes : languageHints;
                return new TranscriptionConfig(codes, languageHints != null ? languageHints : codes, adaptationPhrases, customVocabulary, diarizationMode, timestampGranularities, mode);
            }
        }
    }

    /**
     * Configuration for the Antigravity agent runtime.
     *
     * @param type           The type ("antigravity").
     * @param maxTotalTokens Max total tokens.
     * @param model          The model to use for agent reasoning.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AntigravityAgentConfig(
        String type,
        @JsonProperty("max_total_tokens") Long maxTotalTokens,
        String model
    ) implements AgentConfig {
        /** Creates a AntigravityAgentConfig. */
        public AntigravityAgentConfig() {
            this("antigravity", null, null);
        }
        /** 
         * Creates a AntigravityAgentConfig with token limit. 
         * @param maxTotalTokens Max total tokens.
         */
        public AntigravityAgentConfig(Long maxTotalTokens) {
            this("antigravity", maxTotalTokens, null);
        }
        /** 
         * Creates an AntigravityAgentConfig with model. 
         * @param model Model name.
         */
        public AntigravityAgentConfig(String model) {
            this("antigravity", null, model);
        }

        /** 
         * Creates a AntigravityAgentConfig with token limit and model. 
         * @param maxTotalTokens Max total tokens.
         * @param model Model name.
         */
        public AntigravityAgentConfig(Long maxTotalTokens, String model) {
            this("antigravity", maxTotalTokens, model);
        }

        /**
         * Creates a new builder for {@link AntigravityAgentConfig}.
         *
         * @return A new Builder instance.
         */
        public static Builder builder() {
            return new Builder();
        }

        /**
         * Builder for {@link AntigravityAgentConfig}.
         */
        public static class Builder {
            private Long maxTotalTokens;
            private String model;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets the max total tokens for the agent run.
             *
             * @param maxTotalTokens Max total tokens.
             * @return This builder.
             */
            public Builder maxTotalTokens(Long maxTotalTokens) {
                this.maxTotalTokens = maxTotalTokens;
                return this;
            }

            /**
             * Sets the max total tokens for the agent run from a string.
             *
             * @param maxTotalTokens Max total tokens as a string.
             * @return This builder.
             */
            public Builder maxTotalTokens(String maxTotalTokens) {
                this.maxTotalTokens = maxTotalTokens != null ? Long.parseLong(maxTotalTokens) : null;
                return this;
            }

            /**
             * Sets the model to use for agent reasoning.
             *
             * @param model The model name (e.g., "gemini-4-argon", "gemini-3.8-flash", "gemini-3.5-flash-lite").
             * @return This builder.
             */
            public Builder model(String model) {
                this.model = model;
                return this;
            }

            /**
             * Builds the {@link AntigravityAgentConfig}.
             *
             * @return A new AntigravityAgentConfig instance.
             */
            public AntigravityAgentConfig build() {
                return new AntigravityAgentConfig("antigravity", maxTotalTokens, model);
            }
        }
    }
}
