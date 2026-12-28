---
name: gemini-interactions-java-api
description: Guides the usage of Gemini Interactions API Java SDK. Use when the user wants to use the stateful, server-managed Interactions API or Decisions API for multi-turn conversations, background execution, streaming, structured output, calibrated decision routing/scoring (gemini-decision-2), function calling, multimodal generation (including Lyria 4 music generation), and agent interactions using Java.
---

# Gemini Interactions API Java SDK Skill

This skill provides instructions for authenticating, connecting to, and utilizing the stateful, server-managed **Gemini Interactions API** using the Java SDK.

## 1. Installation

### Maven
Add the dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.glaforge</groupId>
    <artifactId>gemini-interactions-api-sdk</artifactId>
    <version>2.3.1</version>
</dependency>
```

### Gradle
Add the dependency to your `build.gradle` or `build.gradle.kts`:

```gradle
implementation("io.github.glaforge:gemini-interactions-api-sdk:2.3.1")
```

> [!NOTE]
> Check [Maven Central](https://central.sonatype.com/artifact/io.github.glaforge/gemini-interactions-api-sdk) to find the latest available version of the SDK.


## 2. Client Initialization

### Option A: Google AI Studio (Default)
Ensure you have the `GEMINI_API_KEY` environment variable set. You can initialize the client using the builder:

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;

GeminiInteractionsClient client = GeminiInteractionsClient.builder()
    .apiKey(System.getenv("GEMINI_API_KEY"))
    .build();
```

### Option B: Google Cloud Vertex AI
Ensure you are authenticated with Google Cloud Application Default Credentials (`gcloud auth application-default login`). Provide your Google Cloud Project ID and optionally the region:

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;

GeminiInteractionsClient client = GeminiInteractionsClient.builder()
    .project("your-google-cloud-project-id")
    .location("global") // Defaults to "global"
    .build();
```

## 3. Core API Usage

### Simple Text Interaction

Submit a single prompt and read the text response from the model.

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Why is the sky blue?")
    .build();

Interaction response = client.create(request);
System.out.println(response.outputText());
```

### Multimodal Image Generation (Nano Banana Pro)

Generate images and extract the base64-encoded image data.

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.Content.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Interaction.Modality;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_3_PRO_IMAGE)
    .input("Create an infographic about blood, organs, and the circulatory system")
    .responseModalities(Modality.IMAGE)
    .build();

Interaction interaction = client.create(request);
Content.ImageContent image = interaction.outputImage();
if (image != null) {
    System.out.println("Image generated with " + image.data().length + " bytes.");
}
```

### Precision Image Generation & Editing (Nano Banana 3)

Use `ModelOption.GEMINI_NANO_BANANA_3` (`"gemini-nano-banana-3"`) for native alpha transparency (`ImageBackground.TRANSPARENT` + `image/png`), direct upsampling up to `8K` (`ImageConfig.upscale()` + `ImageSize.SIZE_8K`), layered SVG output (`ImageConfig.svgLayering()` + `interaction.outputSvg()` / `interaction.outputImages()`), hard mask-based editing (`ImageContent.baseImage(...)` + `ImageContent.mask(...)`), multi-layer decomposition, and multi-format `responseFormat(new TextResponseFormat(), ImageResponseFormat...)`:

```java
import io.github.glaforge.gemini.interactions.model.Config.AspectRatio;
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.ImageBackground;
import io.github.glaforge.gemini.interactions.model.Config.ImageConfig;
import io.github.glaforge.gemini.interactions.model.Config.ImageResponseFormat;
import io.github.glaforge.gemini.interactions.model.Config.ImageSize;
import io.github.glaforge.gemini.interactions.model.Content.ImageContent;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;

// Transparent RGBA PNG asset
Interaction transparent = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input("A die-cut rocket sticker on a transparent background")
    .responseFormat(ImageResponseFormat.builder()
        .background(ImageBackground.TRANSPARENT)
        .mimeType(ImageContent.IMAGE_PNG)
        .imageSize(ImageSize.SIZE_2K)
        .build())
    .build());

// Direct 8K upsampling
Interaction upscaled = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input(new ImageContent(inputBytes, ImageContent.IMAGE_JPEG))
    .generationConfig(GenerationConfig.builder().imageConfig(ImageConfig.upscale()).build())
    .responseFormat(ImageResponseFormat.builder()
        .imageSize(ImageSize.SIZE_8K)
        .mimeType(ImageContent.IMAGE_PNG)
        .build())
    .build());

// Layered SVG generation (image/svg+xml + PNG preview)
Interaction layeredSvg = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input("Geometric poster with live editable headline")
    .generationConfig(GenerationConfig.builder().imageConfig(ImageConfig.svgLayering()).build())
    .responseFormat(ImageResponseFormat.builder()
        .aspectRatio(AspectRatio.RATIO_3_4)
        .imageSize(ImageSize.SIZE_2K)
        .build())
    .build());
ImageContent svg = layeredSvg.outputSvg();

// Hard mask-based editing
Interaction maskedEdit = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input(
        ImageContent.baseImage(baseBytes, ImageContent.IMAGE_PNG),
        ImageContent.mask(maskBytes, ImageContent.IMAGE_PNG),
        new TextContent("Replace the masked object with a vintage brass lamp.")
    )
    .responseFormat(ImageResponseFormat.builder()
        .mimeType(ImageContent.IMAGE_PNG)
        .imageSize(ImageSize.SIZE_2K)
        .build())
    .build());
```

### Multimodal Video Generation (Gemini Omni Flash)

Generate videos and extract the video data.

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.Content.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Interaction.Modality;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_OMNI_1_2_FLASH)
    .input("A highly detailed cinematic shot of a futuristic banana.")
    .responseModalities(Modality.VIDEO)
    .build();

Interaction interaction = client.create(request);
Content.VideoContent video = interaction.outputVideo();
if (video != null) {
    System.out.println("Video generated with " + video.data().length + " bytes.");
}
```

### Agentic, Auto & Static Video Understanding

Enable model-driven dynamic video navigation (`MediaProcessingConfiguration.agentic()` / `"agentic"`), let the server automatically select static or agentic processing per video duration (`MediaProcessingConfiguration.auto()` / `"auto"`), or use `StaticMediaProcessing(startOffset, endOffset, fps, List.of(VideoContentLayer.FRAMES, VideoContentLayer.AUDIO, VideoContentLayer.TRANSCRIPT))` for static extraction:

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.Content.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

Content.VideoContent videoInput = new Content.VideoContent(
    "video",
    null,
    "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    "video/mp4",
    "sample_clip",
    Content.Resolution.HIGH,
    MediaProcessingConfiguration.auto() // or agentic(), staticMode(), or "auto"/"agentic"/"static"
);

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_HYDROGEN)
    .input(
        new TextContent("At what exact timestamp does the singer start dancing?"),
        videoInput
    )
    .build();

Interaction response = client.create(request);
System.out.println(response.outputText());

// Inspect server-initiated processing steps
for (Step step : response.steps()) {
    if (step instanceof Step.ProcessingCallStep procCall) {
        System.out.println("Processing call ID: " + procCall.id());
    } else if (step instanceof Step.ProcessingResultStep procResult) {
        System.out.println("Processing result for call: " + procResult.callId());
    }
}
```

### Document & Audio Understanding (PDF, CSV, Office, OpenDocument & Processing Options)

Pass documents in PDF, CSV, Microsoft Office (`DOCX`, `DOC`, `DOTX`, `XLSX`, `XLS`, `PPTX`, `PPT`), or OpenDocument (`ODT`, `ODS`, `ODP`) formats using `Content.DocumentContent` with optional `Content.Resolution` and `DocumentProcessingConfiguration` (`PageProcessingOptions` for paginated documents, `SpreadsheetProcessingOptions` for spreadsheets, or `"static"`). Similarly, `Content.AudioContent` accepts optional `AudioProcessingConfiguration` (`AudioStaticMediaProcessing(startOffset, endOffset)` or `"static"`):

```java
import io.github.glaforge.gemini.interactions.model.Content.AudioContent;
import io.github.glaforge.gemini.interactions.model.Content.AudioStaticMediaProcessing;
import io.github.glaforge.gemini.interactions.model.Content.DocumentContent;
import io.github.glaforge.gemini.interactions.model.Content.DocumentStaticMediaProcessing;
import io.github.glaforge.gemini.interactions.model.Content.PageContentLayer;
import io.github.glaforge.gemini.interactions.model.Content.PageProcessingOptions;
import io.github.glaforge.gemini.interactions.model.Content.Resolution;
import io.github.glaforge.gemini.interactions.model.Content.SpreadsheetContentLayer;
import io.github.glaforge.gemini.interactions.model.Content.SpreadsheetProcessingOptions;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;

DocumentStaticMediaProcessing pdfProcessing = DocumentStaticMediaProcessing.forPages(
    PageProcessingOptions.builder()
        .startPage(1).endPage(5)
        .contentLayers(PageContentLayer.PAGE_IMAGE, PageContentLayer.PAGE_TEXT)
        .build()
);

DocumentStaticMediaProcessing sheetProcessing = DocumentStaticMediaProcessing.forSpreadsheet(
    SpreadsheetProcessingOptions.builder()
        .sheetIndex(1).visibleCells("A1:D20")
        .contentLayers(SpreadsheetContentLayer.DATA, SpreadsheetContentLayer.FORMULAS)
        .build()
);

ModelInteractionParams docRequest = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_HYDROGEN)
    .input(
        new TextContent("Extract the action items and key figures from these files"),
        new DocumentContent(docxBytes, DocumentContent.APPLICATION_DOCX, Resolution.HIGH, pdfProcessing),
        new DocumentContent("https://example.com/budget.xlsx", DocumentContent.APPLICATION_XLSX, null, sheetProcessing),
        new AudioContent(audioBytes, "audio/mp3", new AudioStaticMediaProcessing("0s", "60s"))
    )
    .build();
```

### Gemini Files API (Upload Once, Reuse & Slice Across Turns)

Use the built-in Gemini Files API methods on `GeminiInteractionsClient` (`uploadFile` from `Path`, `byte[]`, or `InputStream`; `getFile`; `listFiles`; `deleteFile`; `waitForFileActive`; `registerFiles`; `downloadFile`) to upload files once and reuse their URIs across turns, tool responses, and file-slicing requests. `GeminiFile` provides `toDocumentContent(...)`, `toImageContent(...)`, `toAudioContent(...)`, and `toVideoContent(...)` convenience converters. (Gemini Developer API / API key only; on Vertex AI, pass `gs://` URIs directly.)

```java
import io.github.glaforge.gemini.interactions.model.Content.DocumentStaticMediaProcessing;
import io.github.glaforge.gemini.interactions.model.Content.PageContentLayer;
import io.github.glaforge.gemini.interactions.model.Content.PageProcessingOptions;
import io.github.glaforge.gemini.interactions.model.Content.Resolution;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.GeminiFile;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.UploadFileConfig;
import java.nio.file.Path;

GeminiFile doc = client.uploadFile(
    Path.of("quarterly_report.docx"),
    UploadFileConfig.builder().displayName("Quarterly Report").build()
);
doc = client.waitForFileActive(doc.name());

try {
    // Skim cheaply as extracted text, then zoom into a specific page at high resolution
    Interaction skim = client.create(ModelInteractionParams.builder()
        .model(ModelOption.GEMINI_4_HYDROGEN)
        .input(
            doc.toDocumentContent(null, DocumentStaticMediaProcessing.forPages(
                PageProcessingOptions.builder().contentLayers(PageContentLayer.PAGE_TEXT).build()
            )),
            new TextContent("Which page has the revenue bridge chart?")
        )
        .build());

    Interaction zoom = client.create(ModelInteractionParams.builder()
        .model(ModelOption.GEMINI_4_NEON)
        .input(
            doc.toDocumentContent(Resolution.HIGH, DocumentStaticMediaProcessing.forPages(
                PageProcessingOptions.builder()
                    .startPage(3).endPage(3)
                    .contentLayers(PageContentLayer.PAGE_IMAGE)
                    .build()
            )),
            new TextContent("Extract the figures from the chart on page 3.")
        )
        .build());
} finally {
    client.deleteFile(doc.name());
}
```

### Speech Recognition, Transcription & Voice-Driven Editing (ASR)

Enable speech-to-text recognition (`ModelOption.GEMINI_TRANSCRIBE_1`, `ModelOption.GEMINI_3_5_TRANSCRIBE`, or `ModelOption.GEMINI_3_8_FLASH`) with custom vocabulary, diarization, word-level timestamps (`WordInfo.languageCode()` in verbatim mode), or voice-driven editing of source text (`SmartTranscriptionMode.withSourceText(...)`):

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.SmartTranscriptionMode;
import io.github.glaforge.gemini.interactions.model.Config.TranscriptionConfig;
import io.github.glaforge.gemini.interactions.model.Config.VerbatimTranscriptionMode;
import io.github.glaforge.gemini.interactions.model.Content.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import java.util.List;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

// Verbatim transcription with speaker diarization
TranscriptionConfig verbatimConfig = TranscriptionConfig.builder()
    .languageCodes(List.of("en-US", "auto"))
    .mode(new VerbatimTranscriptionMode("speaker", List.of("word")))
    .build();

// Or Smart transcription with voice-driven text editing (rewrites source_text via spoken instructions)
TranscriptionConfig voiceEditConfig = TranscriptionConfig.builder()
    .languageCodes(List.of("en-US"))
    .mode(SmartTranscriptionMode.withSourceText("The meeting is scheduled for Tuesday at 3 PM."))
    .build();

GenerationConfig generationConfig = GenerationConfig.builder()
    .transcriptionConfig(voiceEditConfig)
    .build();

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_3_5_TRANSCRIBE)
    .input(
        new AudioContent(audioBytes, "audio/wav")
    )
    .generationConfig(generationConfig)
    .build();

Interaction response = client.create(request);
```

### Text-to-Speech (TTS), Voice Design & Voice Replication

Synthesize speech using Gemini 3.8 TTS models (`gemini-3.8-flash-tts`), attach turn-level style instructions (`speech_metadata`), configure multi-speaker dialogues with conversational cadence, or create custom designed/replicated voices:

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.SpeechConfig;
import io.github.glaforge.gemini.interactions.model.Config.SpeakerConfig;
import io.github.glaforge.gemini.interactions.model.Config.TextNormalization;
import io.github.glaforge.gemini.interactions.model.Interaction.Turn;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

// 1. Single-speaker speech synthesis with style delivery metadata
ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_3_8_FLASH_TTS)
    .input(Turn.user(Content.speech(
        "Look out past the rings of Saturn. Those faint photons left their source millions of years ago.",
        "reflective and awe-inspired"
    )))
    .generationConfig(GenerationConfig.builder()
        .speechConfig(List.of(new SpeechConfig("Kore", "en-US")))
        .build())
    .build();

Interaction interaction = client.create(request);
byte[] wavBytes = interaction.outputAudio().data();

// 2. Conversational multi-speaker synthesis with optional text normalization (AUTO, ENABLED, DISABLED)
SpeakerConfig multiSpeaker = SpeakerConfig.builder()
    .speakers(
        new SpeechConfig("Puck", "en-US", "Joe"),
        new SpeechConfig("Kore", "en-US", "Jane")
    )
    .mode("conversational")
    .textNormalization(TextNormalization.ENABLED)
    .build();

ModelInteractionParams dialogue = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_3_8_FLASH_TTS)
    .input(Turn.user(
        Content.speech("How's it going today Jane?", "Joe", "cheerful and friendly"),
        Content.speech("Ready to test these new voices!", "Jane", "calm and relaxed")
    ))
    .generationConfig(GenerationConfig.builder().speechConfig(multiSpeaker).build())
    .build();

// 3. Voice Design: Create a custom persona from natural language (or remix a base_voice)
Voice designedVoice = client.createVoice(Voice.prompted(
    ModelOption.GEMINI_3_8_FLASH_TTS,
    "Warm British Astronomer",
    "A warm, thoughtful astronomer in his late 60s with a gentle British accent."
));

// Remix an existing voice by providing baseVoice
Voice remixedVoice = client.createVoice(Voice.builder()
    .model(ModelOption.GEMINI_3_8_FLASH_TTS)
    .displayName("Faster Astronomer")
    .prompted("Speak at a brisk, energetic pace", designedVoice.id())
    .build());

// 4. Voice Replication: Clone a voice from reference and consent audio clips
Voice clonedVoice = client.createVoice(Voice.replicated(
    ModelOption.GEMINI_3_8_FLASH_TTS,
    "Cloned Voice",
    AudioData.fromFile("audio/wav", Path.of("source.wav")),
    AudioData.fromFile("audio/wav", Path.of("consent.wav"))
));

// 5. Query the Voice catalog
ListVoicesResponse voices = client.listVoices(VoiceListFilter.builder()
    .types(VoiceType.PROMPTED, VoiceType.PREBUILT)
    .languageCodes("en-US", "en-GB")
    .search("warm")
    .build());
```

### Stateful Conversation (Multi-Turn)

Use `store(true)` to persist the conversation in the cloud, and `previousInteractionId` to continue the thread.

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

// 1. First turn (must set store=true)
ModelInteractionParams turn1 = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Hello!")
    .store(true)
    .build();

Interaction response1 = client.create(turn1);
String id = response1.id();
System.out.println(response1.outputText());

// 2. Second turn (referencing previous ID)
ModelInteractionParams turn2 = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Tell me a joke")
    .previousInteractionId(id)
    .store(true)
    .build();

Interaction response2 = client.create(turn2);
System.out.println(response2.outputText());
```

### Mid-Conversation System Instructions & Dynamic Tool Updates (`Step.SystemInputStep`)

Update system instructions or add/remove function tools mid-session on Gemini 4 models without invalidating the prompt cache. Keep top-level `systemInstruction` and `tools` identical across turns, and place one `Step.SystemInputStep` directly before `Step.UserInputStep` using `InteractionInput.ofSteps(...)`:

```java
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionInput;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Step.SystemInputStep;
import io.github.glaforge.gemini.interactions.model.Step.UserInputStep;
import io.github.glaforge.gemini.interactions.model.Tool;

// Keep top-level systemInstruction and tools unchanged across turns to preserve the prompt cache.
ModelInteractionParams turn2 = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_NEON)
    .previousInteractionId(turn1.id())
    .systemInstruction(systemInstruction)
    .tools(getStoreHours, issueRefund)
    .input(InteractionInput.ofSteps(
        SystemInputStep.builder()
            .content("This account is under billing review. Refunds are paused; escalate instead.")
            .removeFunction("issue_refund") // Serializes as {"type": "function", "name": "issue_refund"}
            .addTool(createEscalationTicket)
            .build(),
        UserInputStep.of("Refund order 12345.")
    ))
    .build();

Interaction response2 = client.create(turn2);
```

- For text-only mid-conversation instructions, use `SystemInputStep.of("...")`.
- `content`, `addedTools`, and `removedTools` are each individually optional (a tool-only update can omit `content`).
- When both `removedTools` and `addedTools` are present, `removedTools` are processed before `addedTools` (supporting in-place replacement). Only function tools are supported for dynamic updates.
- When retrieving an interaction via `client.get(id)`, `SystemInputStep` entries appear in `interaction.steps()` in order alongside `UserInputStep` and `ModelOutputStep`.

### Structured Output (JSON)

Use the built-in fluent `GSchema` builder, or generate a schema directly from an annotated Java record/POJO with `GSchema.fromClass(...)`:

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import static io.github.glaforge.gemini.schema.GSchema.*;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

ModelInteractionParams params = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Invent 2 original futuristic cookie recipes with unusual cosmic ingredients")
    .responseFormat(
        arr().items(
            obj()
                .prop("recipe_name", str())
                .prop("ingredients", arr().items(str()))
        )
    )
    .build();

Interaction response = client.create(params);
System.out.println(response.outputText());
```

Or derive the schema from a Java record/class using `@Description`, `@JsonSchema`, and/or Jackson annotations (`@JsonProperty`, `@JsonPropertyDescription`, `@JsonClassDescription`, `@JsonIgnore`, `@JsonIgnoreProperties`, `@JsonPropertyOrder`):

```java
import io.github.glaforge.gemini.schema.Description;
import io.github.glaforge.gemini.schema.GSchema;
import io.github.glaforge.gemini.schema.JsonSchema;
import java.util.List;

@Description("A cookie recipe")
public record Recipe(
    @JsonSchema(name = "recipe_name", description = "The title of the recipe", required = true)
    String name,
    @JsonSchema(description = "List of ingredients", minItems = 1)
    List<String> ingredients
) {}

ModelInteractionParams params = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Invent a cosmic cookie recipe")
    .responseFormat(GSchema.fromClass(Recipe.class))
    .build();
```

### Deep Research Agent Invocation

Run the Deep Research agent and poll until completion.

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.Interaction.Status;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

AgentInteractionParams request = AgentInteractionParams.builder()
    .agent("deep-research-preview-04-2026")
    .input("Research the history of the Google TPUs")
    .background(true)
    .build();

Interaction interaction = client.create(request);

// Poll for completion
while (!interaction.status().isFinished()) {
    try {
        Thread.sleep(2000);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
    interaction = client.get(interaction.id());
}

System.out.println(interaction.steps());
```

### Safety Settings

Customize safety settings to control harmful content generation.

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.SafetySetting;
import io.github.glaforge.gemini.interactions.model.HarmCategory;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import java.util.List;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

ModelInteractionParams params = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Tell me a dangerous secret.")
    .safetySettings(List.of(
        new SafetySetting(HarmCategory.HARM_CATEGORY_DANGEROUS_CONTENT, "BLOCK_LOW_AND_ABOVE", null)
    ))
    .build();

client.create(params);
```

### Streaming Interactions

For long-running tasks or to see real-time updates (thoughts, code execution, text output), you can use the streaming API.

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

AgentInteractionParams params = AgentInteractionParams.builder()
    .agent("deep-research-preview-04-2026")
    .input("Write a Python script for Conway's Game of Life")
    .stream(true)
    .build();

try (var eventStream = client.stream(params)) {
    eventStream.forEach(event -> {
        if (event instanceof Events.InteractionCreated created) {
            System.out.println("Interaction created: " + created.interaction().id());
        } else if (event instanceof Events.ContentDelta contentDelta) {
            if (contentDelta.delta() instanceof Events.TextDelta textDelta) {
                System.out.print(textDelta.text());
            }
        } else if (event instanceof Events.StepDelta stepDelta) {
            if (stepDelta.delta() instanceof Events.ThoughtSummaryDelta thought) {
                System.out.println("\n[Thinking...] " + thought.content());
            } else if (stepDelta.delta() instanceof Events.CodeExecutionCallDelta codeCall) {
                System.out.println("\n[Executing Code...] " + codeCall.arguments());
            }
        }
    });
}
```

### Custom Agents (Sandboxing & Environment Egress)

Create an isolated agent securely using remote sandboxing with specific network allowlists.

```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;
import java.util.List;

GeminiInteractionsClient client = GeminiInteractionsClient.builder().apiKey(System.getenv("GEMINI_API_KEY")).build();

Agent customAgent = Agent.builder()
    .id("my-concise-coder-agent-" + System.currentTimeMillis())
    .description("A custom agent built for secure coding tasks.")
    .baseAgent("antigravity-preview-09-2026")
    .baseEnvironment("remote")
    .systemInstruction("You are a helpful coding assistant. Always respond concisely.")
    .tools(List.of(
        new AgentTool.GoogleSearch(),
        new AgentTool.CodeExecution()
    ))
    .baseEnvironment(new EnvironmentConfig(
        new EnvironmentNetworkEgressAllowlist(List.of(
            new AllowlistEntry("github.com")
        )),
        null
    ))
    .build();

Agent provisioned = client.createAgent(customAgent);
System.out.println("Created custom agent: " + provisioned.id());

try {
    // You can interact with it using AgentInteractionParams...
    AgentInteractionParams params = AgentInteractionParams.builder()
        .agent(provisioned.id())
        .input("Explain the difference between HSL and RGB color systems.")
        .environment("remote")
        .background(true)
        .store(true)
        .build();

    Interaction interaction = client.create(params);
} finally {
    // Delete custom agent when done
    client.deleteAgent(provisioned.id());
}
```

You can also update an existing agent with `client.updateAgent(id, agent, updateMask)`, filter `client.listAgents(pageSize, pageToken, parent, template)` by template, or manage reusable versioned **`AgentTemplate`** resources via `createAgentTemplate`, `getAgentTemplate`, `listAgentTemplates`, `updateAgentTemplate`, and `deleteAgentTemplate` (including `fromAgent(...)` snapshots and `Agent.builder().template("video-agent@v1").environment("remote")`).

In `GenerationConfig`, use `.streamFunctionCallArguments(true)` to stream function call arguments incrementally in `arguments_delta` events, and on `ModelInteractionParams`, use `.cacheControlOff()` / `.cacheControl(RequestCacheControl.off())` to disable prefix cache writes for a turn while still allowing cached-read lookups.

### Antigravity Agent & Budget Controls

The **Antigravity agent** (`antigravity-preview-09-2026`) is a general-purpose managed agent powered by Gemini 3.8 Flash (configurable with `ModelOption.GEMINI_4_CARBON`, `ModelOption.GEMINI_4_ARGON`, `ModelOption.GEMINI_4_NEON`, `ModelOption.GEMINI_4_HYDROGEN`, `ModelOption.GEMINI_3_8_FLASH`, or `ModelOption.GEMINI_3_5_FLASH_LITE`) that reasons, runs code, and manages files in a secure Linux sandbox.

Configure model, token budget caps, and handle continuation when `status: "incomplete"`:

```java
import io.github.glaforge.gemini.interactions.model.AgentOption;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;
import io.github.glaforge.gemini.interactions.model.Config.AntigravityAgentConfig;

AgentInteractionParams params = AgentInteractionParams.builder()
    .agent(AgentOption.ANTIGRAVITY_PREVIEW_09_2026)
    .input("Review recent commits and run tests.")
    .environment("remote")
    .agentConfig(AntigravityAgentConfig.builder()
        .model(ModelOption.GEMINI_3_8_FLASH)
        .maxTotalTokens(50000L)
        .build())
    .build();

Interaction response = client.create(params);

// Continue if budget is reached
if (response.status().isIncomplete()) {
    Interaction continuation = client.create(
        AgentInteractionParams.builder()
            .agent(AgentOption.ANTIGRAVITY_PREVIEW_09_2026)
            .input("continue")
            .previousInteractionId(response.id())
            .environment(response.environmentId())
            .agentConfig(AntigravityAgentConfig.builder().maxTotalTokens(50000L).build())
            .build()
    );
}
```

### CodeMender Agent Configuration

Configure the CodeMender agent for discovering or remediating vulnerabilities in codebases:

```java
import io.github.glaforge.gemini.interactions.model.Config.CodeMenderAgentConfig;
import io.github.glaforge.gemini.interactions.model.Config.FileContent;
import io.github.glaforge.gemini.interactions.model.Config.FindRequest;
import io.github.glaforge.gemini.interactions.model.Config.FixRequest;
import io.github.glaforge.gemini.interactions.model.Config.SessionConfig;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;

// Vulnerability discovery session
AgentInteractionParams findParams = AgentInteractionParams.builder()
    .agent("code-mender")
    .input("Scan the repository for SQL injection flaws.")
    .agentConfig(CodeMenderAgentConfig.builder()
        .sessionId("sess-security-scan-01")
        .sessionConfig(SessionConfig.of(5))
        .findRequest(FindRequest.builder()
            .mode("verify")
            .findingId("FINDING-42")
            .description("Verify SQL injection in users query")
            .sourceFiles(FileContent.of("src/db.py", "query = f'SELECT * FROM users WHERE id = {user_id}'"))
            .build())
        .build())
    .build();

Interaction findResponse = client.create(findParams);

// Remediation session
AgentInteractionParams fixParams = AgentInteractionParams.builder()
    .agent("code-mender")
    .input("Apply parameter binding to remediate the vulnerability.")
    .agentConfig(CodeMenderAgentConfig.builder()
        .sessionId("sess-security-scan-01")
        .fixRequest(FixRequest.builder()
            .findingId("FINDING-42")
            .description("Remediate SQL injection with parameterized query")
            .sourceFiles(FileContent.of("src/db.py", "query = 'SELECT * FROM users WHERE id = ?'"))
            .build())
        .build())
    .build();

Interaction fixResponse = client.create(fixParams);
```

### Environment Workspace (Reading & Extracting Sandbox Files)

After an agent interaction completes, inspect its remote sandbox files using `EnvironmentWorkspace`, or download/upload files directly:

```java
import io.github.glaforge.gemini.interactions.EnvironmentWorkspace;
import java.nio.file.Path;

// Bulk inspection and extraction:
try (EnvironmentWorkspace workspace = client.getWorkspace(interaction.environmentId()).refresh()) {
    if (workspace.fileExists("output.json")) {
        String content = workspace.readTextFile("output.json");
        System.out.println("Output JSON: " + content);
        
        workspace.downloadFile("chart.png", Path.of("./chart.png"));
    }
    // Or extract all files into a local folder
    workspace.extractAll(Path.of("./extracted_env"));
}

// Direct single file download (streaming, bytes, or file):
byte[] code = client.downloadEnvironmentFileBytes(envId, "src/main.py");
client.downloadEnvironmentFile(envId, "src/main.py", Path.of("./main.py"));

// Direct directory TAR download:
client.downloadEnvironmentFile(envId, "src", true, Path.of("./src.tar"));

// Dynamic file and archive upload into active sandbox:
client.uploadEnvironmentFile(envId, "workspace/config.json", "{\"debug\": true}", true);
client.uploadEnvironmentArchive(envId, "workspace/src/", Path.of("./source.tar.gz"), true);

// Or download raw TAR snapshot directly:
client.downloadEnvironment(interaction.environmentId(), Path.of("./snapshot.tar"));
```

### Standalone Environments Management

Create, retrieve, list, and delete standalone execution environments:

```java
import io.github.glaforge.gemini.interactions.model.Environment;
import io.github.glaforge.gemini.interactions.model.EnvironmentNetworkEgressAllowlist;
import io.github.glaforge.gemini.interactions.model.AllowlistEntry;
import io.github.glaforge.gemini.interactions.model.ListEnvironmentsResponse;
import java.util.List;

// Provision environment with egress allowlist and optional server-managed credential ID
Environment env = client.createEnvironment(
    new EnvironmentNetworkEgressAllowlist(List.of(
        AllowlistEntry.of("github.com", "cred-github-service-token")
    )),
    null
);

// Get metadata
Environment retrieved = client.getEnvironment(env.id());
System.out.println("Environment status: " + retrieved.status() + ", files: " + retrieved.fileCount());

// List environments (optionally filtered by EnvironmentMode.ON_DEMAND or EnvironmentMode.SELF_HOSTED)
ListEnvironmentsResponse response = client.listEnvironments();
ListEnvironmentsResponse selfHostedList = client.listEnvironments(EnvironmentMode.SELF_HOSTED);

// Provision a self-hosted environment (returns a one-time environmentKey for the sandbox daemon)
// Supports env() / envCredential() to inject literal or credential-backed environment variables
Environment selfHosted = client.createEnvironment(CreateEnvironmentRequest.builder()
    .mode(EnvironmentMode.SELF_HOSTED)
    .customConfig("runner", "k8s-pool-1")
    .systemInstruction("Use the internal tooling under /opt/tools.")
    .env("LOG_LEVEL", "info")
    .envCredential("API_TOKEN", "cred-api-token")
    .build());
System.out.println("Daemon key: " + selfHosted.environmentKey());

// Clone / fork an environment from an existing snapshot
Environment cloned = client.createEnvironmentFrom(env.id());

// Delete environment
client.deleteEnvironment(env.id());
```

### Server-Managed Credentials (Provisioning, Injection & Rotation)

Securely provision API keys, OAuth tokens, and environment variables into agent environments and tools without exposing secrets in client code or model context:

```java
import io.github.glaforge.gemini.interactions.model.*;

// Provision Bearer token credential (secret is write-only, never returned by server)
Credential jiraCred = client.createCredential(Credential.builder()
    .id("jira-api-token")
    .bearerToken(BearerTokenConfig.builder()
        .token("secret-token-12345")
        .headerName("Authorization")
        .prefix("Bearer")
        .build())
    .build());

// Provision OAuth2 credential
Credential oauthCred = client.createCredential(Credential.oauth2("github-oauth", OAuth2Config.builder()
    .clientId("client-id-xyz")
    .clientSecret("client-secret-xyz")
    .refreshToken("refresh-token-xyz")
    .tokenUrl("https://github.com/login/oauth/access_token")
    .scopes("repo", "read:user")
    .build()));

// Provision Environment Variable credential
Credential slackCred = client.createCredential(Credential.environmentVariable("slack-token", EnvironmentVariableConfig.builder()
    .value("xoxb-secret-slack-token")
    .injectionLocation("header")
    .trustedDomains("*.slack.com", "slack.com")
    .build()));

// Reference credentials in MCP tools (both Tool.McpServer and AgentTool.McpServer)
Tool.McpServer mcpTool = Tool.McpServer.builder()
    .name("jira-tool")
    .url("https://jira.internal.net/sse")
    .credential("jira-api-token")
    .build();

AgentTool.McpServer agentMcpTool = AgentTool.McpServer.builder()
    .name("jira-tool")
    .url("https://jira.internal.net/sse")
    .credential("jira-api-token")
    .build();

// Inject credentials into environment container sandboxes
EnvironmentConfig envConfig = EnvironmentConfig.builder()
    .env("DEBUG", "true")
    .envCredential("SLACK_BOT_TOKEN", "slack-token")
    .build();

// Inspect metadata, list with pagination, rotate secrets, and delete
Credential meta = client.getCredential("jira-api-token");
ListCredentialsResponse list = client.listCredentials(10, null);
client.updateCredential("jira-api-token", CredentialUpdate.ofBearerToken("rotated-token"));
client.deleteCredential("jira-api-token");
```

### Refreshing Credentials on Existing Environments

When auth tokens expire during multi-turn interactions, you can refresh environment credentials without rebuilding or losing files:

```java
import io.github.glaforge.gemini.interactions.model.AllowlistEntry;
import io.github.glaforge.gemini.interactions.model.EnvironmentConfig;
import io.github.glaforge.gemini.interactions.model.EnvironmentNetworkEgressAllowlist;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;
import java.util.List;

// Inject refreshed tokens via egress proxy transforms
EnvironmentNetworkEgressAllowlist refreshedAllowlist = new EnvironmentNetworkEgressAllowlist(List.of(
    AllowlistEntry.of("storage.googleapis.com", "Authorization", "Bearer " + refreshedToken),
    AllowlistEntry.of("*") // Allow all other outbound requests
));

// Update existing environment during interaction creation
AgentInteractionParams params = AgentInteractionParams.builder()
    .agent("antigravity-preview-09-2026")
    .input("Fetch the latest dataset from Cloud Storage.")
    .environment(EnvironmentConfig.forExisting(envId, refreshedAllowlist))
    .build();

Interaction interaction = client.create(params);
```

### Triggers (Scheduling & Automation)

Set up CRON schedules to automatically run agents in the background:

```java
import io.github.glaforge.gemini.interactions.model.TriggerCreateParams;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;

TriggerCreateParams params = TriggerCreateParams.builder()
    .displayName("Daily Audit")
    .schedule("0 0 * * *")
    .interaction(AgentInteractionParams.builder()
        .agent("antigravity-preview-09-2026")
        .input("Audit the codebase.")
        .build())
    .build();

Trigger trigger = client.createTrigger(params);

// Pause and resume triggers
client.pauseTrigger(trigger.id());
client.resumeTrigger(trigger.id());

// Manually execute a trigger immediately
TriggerExecution execution = client.runTrigger(trigger.id());

// List triggers with optional filter and pagination
ListTriggersResponse activeTriggers = client.listTriggers("status=active", 10, null);

// Inspect the scheduled agent interaction template
TriggerInteraction interaction = trigger.interaction();
if (interaction.agentInteraction() != null) {
    AgentInteractionParams agentParams = interaction.agentInteraction();
    System.out.println("Scheduled agent: " + agentParams.agent());
}

// List trigger executions (optionally with pagination and filter)
ListTriggerExecutionsResponse executions = client.listTriggerExecutions(trigger.id(), 10, null, "status=completed");
```

### Thinking Levels, Long Decode, Checkpoints & Stream Resumption

- **Thinking Levels (`Config.ThinkingLevel`)**: Supports `MINIMAL` (`"minimal"`, Flash/Flash-Lite), `LOW` (`"low"`), `MEDIUM` (`"medium"`), `HIGH` (`"high"`), and `XHIGH` (`"xhigh"`, extra-high thinking above `HIGH`).
- **Long Decode (> 64K Output Tokens)**: Supported on Gemini 4 Carbon (`ModelOption.GEMINI_4_CARBON`), Gemini 4 Argon (`ModelOption.GEMINI_4_ARGON`), Gemini 4 Neon (`ModelOption.GEMINI_4_NEON`), Gemini 4 Hydrogen (`ModelOption.GEMINI_4_HYDROGEN`), and Gemini 3.8 Flash (`ModelOption.GEMINI_3_8_FLASH`). Set `background(true)` on `ModelInteractionParams` and `maxOutputTokens` > `65536` (up to `1_048_576`) on `GenerationConfig`. Each 64K decode hop is recorded as a `ModelOutputStep` in `interaction.steps()` (with per-step `stepUsage()` and cumulative `usage()` on `Events.StepStop`), and `interaction.outputText()` automatically concatenates all consecutive `ModelOutputStep`s (skipping any interleaved `ThoughtStep`s).
- **Streaming & Resuming Background Interactions (`client.stream(id, lastEventId)`)**: Reconnect to an in-progress background interaction stream using `client.stream(interaction.id())` or resume without duplicates after a disconnect using `client.stream(interaction.id(), lastEventId)`.
- **Resuming Checkpoints (`REQUIRES_CONTINUATION` / `INCOMPLETE` & `continuationToken`)**: When an interaction reaches `Interaction.Status.REQUIRES_CONTINUATION` or `Interaction.Status.INCOMPLETE`, or during streaming when `Events.InteractionStatusUpdate` is emitted, an opaque `continuationToken` is returned. Pass it back unchanged in `ModelInteractionParams` (with `input` optional) or `AgentInteractionParams` to resume decoding from the latest checkpoint. Interactions also support custom `labels` and per-interaction `webhookConfig`:

```java
// 1. Server-managed Long Decode (> 64K output tokens) with labels and webhookConfig
ModelInteractionParams longDecodeParams = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_CARBON)
    .input("Write a comprehensive 150K-token system architecture specification...")
    .background(true)
    .label("team", "platform")
    .webhookConfig(WebhookConfig.fromWebhookIds("wh-123"))
    .generationConfig(GenerationConfig.builder()
        .maxOutputTokens(200_000)
        .thinkingLevel(ThinkingLevel.MEDIUM)
        .thinkingSummaries(ThinkingSummaries.AUTO)
        .build())
    .build();

Interaction interaction = client.create(longDecodeParams);

// 2. Stream (and resume on disconnect) a background interaction by ID
String lastEventId = null;
client.stream(interaction.id(), lastEventId).forEach(event -> {
    if (event instanceof Events.StepDelta delta && delta.delta() instanceof Events.TextDelta textDelta) {
        System.out.print(textDelta.text());
    } else if (event instanceof Events.StepStop stepStop && stepStop.usage() != null) {
        System.out.println("Cumulative tokens: " + stepStop.usage().totalTokens());
    }
});

// 3. Resuming an interaction requiring continuation via continuationToken
if ((interaction.status().requiresContinuation() || interaction.status().isIncomplete()) && interaction.continuationToken() != null) {
    ModelInteractionParams resumeRequest = ModelInteractionParams.builder()
        .model(ModelOption.GEMINI_3_8_FLASH)
        .continuationToken(interaction.continuationToken())
        .build();

    Interaction resumedResponse = client.create(resumeRequest);
}
```

### Decisions API (`gemini-decision-2`)

Use `client.createDecision(DecisionParams)` (`POST /v1beta/decisions`) to evaluate one or more independent typed questions (`noul` yes/no with calibrated probability in `[0, 1]`, `choice` categorical, and `score` ordered rubric where `confidence` reflects model-dependent clustering around `score` or `p_max`) in parallel against a shared text or multimodal input with zero output tokens:

```java
import io.github.glaforge.gemini.interactions.model.Answer;
import io.github.glaforge.gemini.interactions.model.Content.ImageContent;
import io.github.glaforge.gemini.interactions.model.Content.Resolution;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.Decision;
import io.github.glaforge.gemini.interactions.model.DecisionParams;
import java.util.Map;

DecisionParams params = DecisionParams.builder() // Defaults to ModelOption.GEMINI_DECISION_2
    .input(
        new TextContent("Order #8821: Left earcup audio cuts out. Fix today or I cancel!"),
        new ImageContent(photoBytes, "image/jpeg", Resolution.LOW)
    )
    .noul(
        "is_defect",
        "Is the customer reporting a hardware defect?",
        "The device itself is physically broken or malfunctioning.",
        "Preference, sizing, shipping, or billing complaint."
    )
    .choice("department", "Which department should handle this?", Map.of(
        "billing", "Payments, invoices, and refunds.",
        "technical", "Problems using the product.",
        "shipping", "Delivery and tracking.",
        "other", "Anything outside these categories."
    ))
    .score(
        "churn_risk",
        "How likely is the customer to churn if unresolved?",
        "No churn signal",
        "Mild frustration",
        "Mentions alternatives",
        "Threatens to cancel"
    )
    .build();

Decision decision = client.createDecision(params);

Answer.NoulAnswer isDefect = decision.noulAnswer("is_defect"); // .noul(), .yesProbability(), .noProbability(), .confidence()
Answer.ChoiceAnswer dept = decision.choiceAnswer("department"); // .choice(), .probabilities(), .confidence()
Answer.ScoreAnswer churn = decision.scoreAnswer("churn_risk");  // .score(), .topLevelKey(), .topLevelDescription(), .normalizedScore(), .confidence()
```

### Tool Retrieval (`Tool.ToolSearch` & `deferLoading`)

Enable on-demand tool schema loading for large libraries of custom `Tool.Function` or remote `Tool.McpServer` declarations (`v1beta` preview):

- **Server-side retrieval**: Include `Tool.ToolSearch.server()` (`{"type": "tool_search"}`) and mark deferred tools with `deferLoading(true)` (and optional `shortDescription(...)` on `Tool.Function`). Inspect `Step.ToolSearchCallStep` / `Step.ToolSearchResultStep` (or `Events.ToolSearchCallDelta` / `Events.ToolSearchResultDelta` when streaming). Always resend the full `tools` list on every turn; in stateless mode (`store(false)`), replay all returned steps unchanged with their `signature` fields preserved.
- **Client-side retrieval**: Include `Tool.ToolSearch.client(name, description, parameters)` (`execution: "client"`), handle the resulting `Step.FunctionCallStep`, and return matching `List<Tool.Function>` definitions as the `result` of `Step.FunctionResultStep`. Both `Step.FunctionResultStep` and `Step.McpServerToolResultStep` (and their streaming deltas) deserialize rich result arrays containing `TextContent`, `ImageContent`, `AudioContent`, `DocumentContent`, `VideoContent`, and `Tool.Function` elements.

```java
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Tool;
import io.github.glaforge.gemini.interactions.model.Tool.Function;
import io.github.glaforge.gemini.interactions.model.Tool.McpServer;
import io.github.glaforge.gemini.interactions.model.Tool.ToolSearch;
import java.util.List;
import java.util.Map;

List<Tool> tools = List.of(
    ToolSearch.server(),
    Function.builder()
        .name("convert_currency")
        .description("Convert an amount between currencies using live exchange rates.")
        .shortDescription("Convert currency amounts.")
        .deferLoading(true)
        .parameters(Map.of(
            "type", "object",
            "properties", Map.of("amount", Map.of("type", "number"), "to", Map.of("type", "string")),
            "required", List.of("amount", "to")
        ))
        .build(),
    McpServer.builder()
        .name("weather_service")
        .url("https://gemini-api-demos.uc.r.appspot.com/mcp")
        .deferLoading(true)
        .build()
);

Interaction response = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_HYDROGEN)
    .input("Convert 100 USD to EUR.")
    .tools(tools)
    .build());
```

### Built-in Tools (Google Maps & Computer Use)

Configure `Tool.GoogleMaps` with optional user coordinates and widget context tokens, or `Tool.ComputerUse` with environment and disabled safety policies:

```java
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Tool.ComputerUse;
import io.github.glaforge.gemini.interactions.model.Tool.GoogleMaps;

GoogleMaps mapsTool = GoogleMaps.builder()
    .latitude(37.7749)
    .longitude(-122.4194)
    .enableWidget(true)
    .build();

ComputerUse computerUseTool = ComputerUse.builder()
    .environment("browser")
    .enablePromptInjectionDetection(true)
    .disabledSafetyPolicies(ComputerUse.POLICY_COMMUNICATION_TOOL)
    .build();
```

### Type-Safe Union Configuration Records

The SDK uses specialized union records instead of untyped `Object` fields to handle polymorphic API configuration payloads:

- **`TriggerInteraction`**: Wraps either an agent/request interaction template (`agentInteraction()`, `request()`) or a hydrated `Interaction` resource (`isRequest()`, `isResource()`, `agentInteraction()`).
- **`ToolChoiceConfiguration`**: Wraps either a preset mode string (`"auto"`, `"any"`, `"none"`, `"validated"`) or a detailed `Tool.ToolChoiceConfig` (`isMode()`, `isConfig()`).
- **`SpeechConfiguration`**: Wraps either single-speaker `List<SpeechConfig>` or multi-speaker `SpeakerConfig` (`isSingleSpeaker()`, `isMultiSpeaker()`).
- **`NetworkConfiguration`**: Wraps either a preset network string (e.g. `"disabled"`, `"allow_all"`) or custom `EnvironmentNetworkEgressAllowlist` (`isPreset()`, `isCustom()`). `EnvironmentNetworkEgressAllowlist` also supports `EnvironmentNetworkEgressAllowlist.disabled()` (`{"allowlist": "disabled"}`) as well as `EnvironmentNetworkEgressAllowlist.of(AllowlistEntry...)`.
- **`BaseEnvironment`**: Wraps either a preset base environment string (e.g. `"default"`, `"remote"`) or custom `EnvironmentConfig` (`isPreset()`, `isCustom()`).
- **`MediaProcessingConfiguration`**: Wraps either a preset media mode string (`"static"`, `"agentic"`, `"auto"`, via `staticMode()`, `agentic()`, `auto()`) or custom `Content.MediaProcessing` (`StaticMediaProcessing`, including video `contentLayers`) (`isPreset()`, `isCustom()`).
- **`AudioProcessingConfiguration`**: Wraps either a preset audio processing string (e.g. `"static"`) or custom `Content.AudioMediaProcessing` (`AudioStaticMediaProcessing` with `startOffset` / `endOffset`) (`isPreset()`, `isCustom()`).
- **`DocumentProcessingConfiguration`**: Wraps either a preset document processing string (e.g. `"static"`) or custom `Content.DocumentMediaProcessing` (`DocumentStaticMediaProcessing` with `PageProcessingOptions` / `SpreadsheetProcessingOptions`) (`isPreset()`, `isCustom()`).
- **`TranscriptionModeConfiguration`**: Wraps either a preset transcription mode string (e.g. `"verbatim"`, `"smart"`) or custom `SmartTranscriptionMode` (including `SmartTranscriptionMode.withSourceText(...)`) / `VerbatimTranscriptionMode` (`isPreset()`, `isCustom()`).
- **`TurnContent`**: Wraps either a plain text string or multimodal `List<Content>` parts for conversation turns (`isText()`, `isParts()`, `text()`, `parts()`).
- **`InteractionInput`**: Wraps polymorphic input to an interaction: plain text string, `List<Content>` contents, `List<Turn>` turns, or `List<Step>` steps (`isText()`, `isContents()`, `isTurns()`, `isSteps()`).
- **`CodeExecutionResult`**: Wraps the output of `Step.CodeExecutionResultStep` as either plain text console output (`String text`) or a multimodal list of content parts (`List<Content> contents`, such as generated plots, images, or files). Inspect via `result.isText()` / `result.isContents()` or directly via `step.resultText()` and `step.resultContents()`.
- **`DecisionInstructions`**: Wraps `Question` instructions for the Decisions API as either a plain string (`String text`) or `List<Content.TextContent>` blocks (`isText()`, `isBlocks()`, `asText()`).
- **`CacheControl`**: Wraps request-level prefix caching controls on `ModelInteractionParams` and `Interaction` as either a mode string (`"off"` via `CacheControl.off()`) or a structured `RequestCacheControl` object (`RequestCacheControl.off()`) (`isMode()`, `isConfig()`).



