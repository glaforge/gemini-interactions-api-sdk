# Gemini Interactions SDK for Java

A modern Java SDK for the [Google Gemini Interactions API](https://ai.google.dev/gemini-api/docs/interactions).

## Features
- **Modern Java**: Built with Java 17+, utilizing Records, Sealed Interfaces, and pattern matching.
- **Easy to Use**: Fluent Builder APIs for constructing requests.
- **Multimodal**: Native support for Text, Image, and Function Calling.
- **Lightweight**: Minimal dependencies (Jackson, Java Standard Library).

> [!WARNING]
> **⚠️ API Migration Notice (May 2026)**
> The Gemini Interactions API has undergone a major breaking change to a polymorphic `Step`-based architecture.
> - **Legacy:** `interaction.outputs()`
> - **New:** `interaction.steps()`
>
> Interactions now consist of a sequence of `Step` objects (e.g., `ModelOutputStep`, `FunctionCallStep`). All `Content` items
> are now nested within these steps. However, the SDK provides convenience getters like `interaction.outputText()`, `interaction.outputImage()`, `interaction.outputAudio()`, and `interaction.outputVideo()` to dynamically extract the final output from the steps sequence for you. Furthermore, Server-Sent Events
> (SSE) now use `StepDelta` instead of `ContentDelta`.

## Installation

To use the core client SDK, add the following dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.glaforge</groupId>
    <artifactId>gemini-interactions-api-sdk</artifactId>
    <version>2.3.1</version>
</dependency>
```

If you are implementing the server-side webhook handler (`InteractionsHandler`), add the server dependency:

```xml
<dependency>
    <groupId>io.github.glaforge</groupId>
    <artifactId>gemini-interactions-server</artifactId>
    <version>2.3.1</version>
</dependency>
```

> [!NOTE]
> Check [Maven Central](https://central.sonatype.com/artifact/io.github.glaforge/gemini-interactions-api-sdk) to find the latest available version of these artifacts.

## AI Agent Skill
[![skills.sh](https://skills.sh/b/glaforge/gemini-interactions-api-sdk)](https://skills.sh/glaforge/gemini-interactions-api-sdk)

This project provides an officially maintained [Agent Skill](skills/gemini-interactions-java-api/SKILL.md) to help your AI coding assistants write code using the SDK.
If you use an agentic IDE or AI coding assistant that supports the [Agent Skills specification](https://agentskills.io/home), it should automatically discover and use this skill when you are working with the SDK in your projects. 

You can also install this skill across your projects globally using the [Vercel skills CLI](https://skills.sh/):

```bash
npx skills add glaforge/gemini-interactions-api-sdk
```

This will automatically install the skill into the `.agents/skills/gemini-interactions-java-api` directory at the root of your workspace, allowing compatible AI coding assistants to load it instantly.

## Usage

### Initialization

#### Option A: Google AI Studio (Default)
```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;

GeminiInteractionsClient client = GeminiInteractionsClient.builder()
    .apiKey(System.getenv("GEMINI_API_KEY"))
    .build();
```

#### Option B: Google Cloud Vertex AI
```java
import io.github.glaforge.gemini.interactions.GeminiInteractionsClient;

// When using Vertex AI, the SDK automatically uses Google Cloud Application Default Credentials (ADC)
// and dynamically constructs the appropriate enterprise endpoints.
GeminiInteractionsClient client = GeminiInteractionsClient.builder()
    .project("your-google-cloud-project-id")
    .location("global") // Defaults to "global", can also be specific regions
    .build();
```

> [!NOTE]
> Currently, standard Gemini models are not supported directly on Google Cloud via the Gemini Interactions API endpoint. However, you can generate an API key from your Google Cloud Project and use it with the usual API key approach (Option A) to interact with Gemini models.

### Simple Text Interaction
```java
ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Why is the sky blue?")
    .build();

Interaction response = client.create(request);
System.out.println(response.outputText());
```

### Configuration (GenerationConfig)

You can customize the model's generation behavior using the fluent `GenerationConfig` builder:

```java
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Interaction;

GenerationConfig config = GenerationConfig.builder()
    .temperature(0.7)
    .topP(0.9)
    .maxOutputTokens(1024)
    .streamFunctionCallArguments(true)
    .build();

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Write a short story about a brave knight.")
    .generationConfig(config)
    .cacheControl(CacheControl.off()) // or RequestCacheControl.off() to disable cache writes for this turn
    .build();

Interaction response = client.create(request);
```

### Safety Settings

You can customize the safety settings for an interaction to control the likelihood of the model generating harmful content.

```java
import io.github.glaforge.gemini.interactions.model.SafetySetting;
import io.github.glaforge.gemini.interactions.model.HarmCategory;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Interaction;
import java.util.List;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("How do I make gunpowder?")
    .safetySettings(List.of(
        new SafetySetting(HarmCategory.HARM_CATEGORY_DANGEROUS_CONTENT, "BLOCK_LOW_AND_ABOVE", null)
    ))
    .build();

Interaction response = client.create(request);
```

### Streaming Response
```java
import io.github.glaforge.gemini.interactions.model.Events.StepDelta;
import io.github.glaforge.gemini.interactions.model.Events.TextDelta;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Why is the sky blue?")
    .stream(true)
    .build();

client.stream(request).forEach(event -> {
    if (event instanceof StepDelta delta) {
        if (delta.delta() instanceof TextDelta textPart) {
            System.out.print(textPart.text());
        }
    }
});
```

### Multi-turn Conversation
```java
import io.github.glaforge.gemini.interactions.model.Interaction.Turn;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Content.*;
import static io.github.glaforge.gemini.interactions.model.Interaction.Role.*;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input(
        new Turn(USER, "Hello!"),
        new Turn(MODEL, "Hi! How can I help?"),
        new Turn(USER, "Tell me a joke")
    )
    .build();

Interaction response = client.create(request);
```

### Multi-turn Conversation with Persistence

You can also continue a conversation by referencing the ID of a previous interaction. Ensure you set `store(true)` to persist the interaction context.

```java
// 1. First turn (must set store=true)
ModelInteractionParams turn1 = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Hello!")
    .store(true)
    .build();

Interaction response1 = client.create(turn1);
String id = response1.id();
Step.ModelOutputStep step1 = (Step.ModelOutputStep) response1.steps().get(0);
System.out.println(step1.content().get(0));

// 2. Second turn (referencing previous ID)
ModelInteractionParams turn2 = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Tell me a joke")
    .previousInteractionId(id)
    .store(true) // Optional if you want to extend further
    .build();

Interaction response2 = client.create(turn2);
Step.ModelOutputStep step2 = (Step.ModelOutputStep) response2.steps().get(0);
System.out.println(step2.content().get(0));
```

### Mid-Conversation System Instructions & Tool Updates (`Step.SystemInputStep`)

In stateful multi-turn conversations (on Gemini 4 models), you can update system instructions or dynamically add/remove function tools partway through a session without invalidating the prompt cache. Keep the top-level `systemInstruction` and `tools` unchanged across turns, and pass a `Step.SystemInputStep` directly before `Step.UserInputStep` in `InteractionInput.ofSteps(...)`:

```java
// Turn 2: inject a mid-conversation system instruction and swap function tools
ModelInteractionParams turn2 = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_NEON)
    .previousInteractionId(turn1.id())
    .systemInstruction(originalSystemInstruction) // Keep unchanged to preserve prompt cache
    .tools(getStoreHours, issueRefund)            // Keep unchanged to preserve prompt cache
    .input(InteractionInput.ofSteps(
        Step.SystemInputStep.builder()
            .content("This account is under billing review. Explain that refunds are paused and offer to escalate.")
            .removeFunction("issue_refund")
            .addTool(createEscalationTicket)
            .build(),
        Step.UserInputStep.of("Refund order 12345.")
    ))
    .build();

Interaction response2 = client.create(turn2);
```

When both `removedTools` and `addedTools` are set in the same `SystemInputStep`, the API processes `removedTools` before `addedTools`, allowing in-place function replacement. You can also send a text-only `Step.SystemInputStep.of("...")` or a tool-only update without `content`.

### Gemini 4 (Carbon, Argon, Neon & Hydrogen), Thinking Levels, & Long Decode (> 64K Output Tokens)

**Gemini 4 Carbon** (`ModelOption.GEMINI_4_CARBON`, `"gemini-4-carbon"`), **Gemini 4 Argon** (`ModelOption.GEMINI_4_ARGON`, `"gemini-4-argon"`), **Gemini 4 Neon** (`ModelOption.GEMINI_4_NEON`, `"gemini-4-neon"`), and **Gemini 4 Hydrogen** (`ModelOption.GEMINI_4_HYDROGEN`, `"gemini-4-hydrogen"`) feature a unified **1 million token context window** shared dynamically across input, thinking, and output tokens.

- **Thinking Levels (`Config.ThinkingLevel`)**: Supports `MINIMAL` (Flash / Flash-Lite models), `LOW`, `MEDIUM`, `HIGH`, and `XHIGH` (`"xhigh"`, extra-high thinking above `HIGH`).
- **Long Decode**: To generate more than 65,536 output tokens in a single interaction (up to the 1M unified context limit), set `background(true)` and configure `maxOutputTokens` > `65536` in `GenerationConfig`. The server automatically chains multiple 64K-token decode hops and appends each hop as a `ModelOutputStep` in `interaction.steps()`. Calling `interaction.outputText()` automatically concatenates all consecutive `ModelOutputStep` hops (skipping any interleaved `ThoughtStep`s):

```java
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.ThinkingLevel;
import io.github.glaforge.gemini.interactions.model.Config.ThinkingSummaries;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;

ModelInteractionParams longDecodeRequest = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_CARBON)
    .input("Write a complete, detailed architectural specification and reference implementation...")
    .background(true) // Required when maxOutputTokens > 65,536
    .generationConfig(GenerationConfig.builder()
        .maxOutputTokens(200_000)
        .thinkingLevel(ThinkingLevel.MEDIUM)
        .thinkingSummaries(ThinkingSummaries.AUTO)
        .build())
    .build();

Interaction initial = client.create(longDecodeRequest);

// Poll until finished (or stream via client.stream(initial.id()))
Interaction current = initial;
while (!current.status().isFinished()) {
    Thread.sleep(10_000);
    current = client.get(initial.id());
}

if (current.status().isCompleted()) {
    // Concatenates text across all Long Decode model_output steps
    System.out.println(current.outputText());
}
```

### Background Execution & Resuming SSE Streams (`last_event_id` & `continuationToken`)

Interactions running in the background (`background(true)` — supported by `gemini-4-carbon`, `gemini-4-argon`, `gemini-3.8-flash`, and agents like `antigravity-preview-09-2026` and `deep-research-preview-04-2026`) can be streamed or resumed if a network connection drops:

1. **Stream or Resume an Existing Interaction by ID (`client.stream(id, lastEventId)`)**:
   Every SSE event carries an `eventId()`. If a streaming connection is interrupted during a long-running generation, reconnect using `client.stream(interactionId, lastEventId)` to resume from the exact event where you left off without duplicating chunks:

```java
String lastEventId = null;
try {
    var eventStream = (lastEventId == null)
        ? client.stream(interaction.id())
        : client.stream(interaction.id(), lastEventId);

    for (Events event : (Iterable<Events>) eventStream::iterator) {
        if (event.eventId() != null) {
            lastEventId = event.eventId();
        }
        if (event instanceof Events.StepDelta delta && delta.delta() instanceof Events.TextDelta textDelta) {
            System.out.print(textDelta.text());
        } else if (event instanceof Events.StepStop stepStop && stepStop.usage() != null) {
            System.out.println("\nCumulative tokens after step: " + stepStop.usage().totalTokens());
        }
    }
} catch (Exception e) {
    // Reconnect using client.stream(interaction.id(), lastEventId)
}
```

2. **Resuming Checkpoints (`REQUIRES_CONTINUATION` / `INCOMPLETE` & `continuationToken`)**:
   When an interaction pauses or finishes with `Interaction.Status.REQUIRES_CONTINUATION` or `Interaction.Status.INCOMPLETE` (or when a stream emits an `InteractionStatusUpdate` checkpoint), the API provides an opaque `continuationToken`. Pass it back unchanged in a subsequent request (`ModelInteractionParams` or `AgentInteractionParams`)—with `input` omitted if not needed—to resume decoding from the latest checkpoint. You can also attach custom `labels` and per-interaction `webhookConfig`:

```java
if ((response.status().requiresContinuation() || response.status().isIncomplete()) && response.continuationToken() != null) {
    ModelInteractionParams resumeRequest = ModelInteractionParams.builder()
        .model(ModelOption.GEMINI_3_8_FLASH)
        .continuationToken(response.continuationToken())
        .label("env", "production")
        .webhookConfig(WebhookConfig.fromWebhookIds("wh-123"))
        .build();

    Interaction resumedResponse = client.create(resumeRequest);
    System.out.println(resumedResponse.outputText());
}
```

### Multimodal (Image)
```java
import io.github.glaforge.gemini.interactions.model.Content.*;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input(
        new TextContent("Describe this image"),
        // Create an image from Base64 bytes
        new ImageContent(imageBytes, "image/png")
    )
    .build();

Interaction response = client.create(request);
```

### Multimodal (Audio)
`AudioContent` supports optional `AudioProcessingConfiguration` (either `"static"` or `AudioStaticMediaProcessing` with `startOffset` / `endOffset` segment bounds):
```java
import io.github.glaforge.gemini.interactions.model.Content.AudioContent;
import io.github.glaforge.gemini.interactions.model.Content.AudioStaticMediaProcessing;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_3_8_FLASH)
    .input(
        new TextContent("Transcribe this audio segment"),
        new AudioContent(audioBytes, "audio/mp3", new AudioStaticMediaProcessing("10.5s", "30s"))
    )
    .build();

Interaction response = client.create(request);
```

### Multimodal (Documents: PDF, CSV, Office & OpenDocument)
`DocumentContent` supports PDF, CSV, Microsoft Office (`DOCX`, `DOC`, `DOTX`, `XLSX`, `XLS`, `PPTX`, `PPT`), and OpenDocument (`ODT`, `ODS`, `ODP`) formats via built-in MIME type constants, along with optional `Resolution` and `DocumentProcessingConfiguration` (`PageProcessingOptions` for paginated docs and `SpreadsheetProcessingOptions` for spreadsheets):
```java
import io.github.glaforge.gemini.interactions.model.Content.DocumentContent;
import io.github.glaforge.gemini.interactions.model.Content.DocumentStaticMediaProcessing;
import io.github.glaforge.gemini.interactions.model.Content.PageContentLayer;
import io.github.glaforge.gemini.interactions.model.Content.PageProcessingOptions;
import io.github.glaforge.gemini.interactions.model.Content.Resolution;
import io.github.glaforge.gemini.interactions.model.Content.SpreadsheetContentLayer;
import io.github.glaforge.gemini.interactions.model.Content.SpreadsheetProcessingOptions;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;

DocumentStaticMediaProcessing pdfProcessing = DocumentStaticMediaProcessing.forPages(
    PageProcessingOptions.builder()
        .startPage(1)
        .endPage(5)
        .contentLayers(PageContentLayer.PAGE_IMAGE, PageContentLayer.PAGE_TEXT)
        .build()
);

DocumentStaticMediaProcessing sheetProcessing = DocumentStaticMediaProcessing.forSpreadsheet(
    SpreadsheetProcessingOptions.builder()
        .sheetIndex(1)
        .visibleCells("A1:D20")
        .contentLayers(SpreadsheetContentLayer.DATA, SpreadsheetContentLayer.FORMULAS)
        .build()
);

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_3_8_FLASH)
    .input(
        new TextContent("Summarize the key findings and financial tables in these documents"),
        new DocumentContent(docxBytes, DocumentContent.APPLICATION_DOCX, Resolution.HIGH, pdfProcessing),
        new DocumentContent("https://example.com/quarterly-metrics.xlsx", DocumentContent.APPLICATION_XLSX, null, sheetProcessing)
    )
    .build();

Interaction response = client.create(request);
```

### Gemini Files API (Upload Once, Slice Across Turns)
Upload large PDFs, Microsoft Office / OpenDocument files, images, audio, or video once via the Gemini Files API (`POST /upload/v1beta/files`) and reuse the resulting `GeminiFile` URI across multiple turns and file-slicing requests without re-uploading bytes:
```java
import io.github.glaforge.gemini.interactions.model.Content.DocumentStaticMediaProcessing;
import io.github.glaforge.gemini.interactions.model.Content.PageContentLayer;
import io.github.glaforge.gemini.interactions.model.Content.PageProcessingOptions;
import io.github.glaforge.gemini.interactions.model.Content.Resolution;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.GeminiFile;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ListFilesResponse;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import java.nio.file.Path;

// 1. Upload once (MIME type auto-detected from file extension; retained for 48 hours)
GeminiFile doc = client.uploadFile(Path.of("quarterly_report.docx"));
doc = client.waitForFileActive(doc.name()); // polls until ACTIVE (useful for videos / large files)

try {
    // 2. Skim the whole document cheaply as extracted text
    Interaction skim = client.create(ModelInteractionParams.builder()
        .model(ModelOption.GEMINI_4_HYDROGEN)
        .input(
            doc.toDocumentContent(null, DocumentStaticMediaProcessing.forPages(
                PageProcessingOptions.builder().contentLayers(PageContentLayer.PAGE_TEXT).build()
            )),
            new TextContent("Which page has the revenue bridge chart?")
        )
        .build());
    System.out.println(skim.outputText());

    // 3. Zoom into the target page at high resolution (reusing the same uploaded file URI)
    Interaction detail = client.create(ModelInteractionParams.builder()
        .model(ModelOption.GEMINI_4_NEON)
        .input(
            doc.toDocumentContent(Resolution.HIGH, DocumentStaticMediaProcessing.forPages(
                PageProcessingOptions.builder()
                    .startPage(3)
                    .endPage(3)
                    .contentLayers(PageContentLayer.PAGE_IMAGE)
                    .build()
            )),
            new TextContent("Read the revenue bridge chart and footnotes on page 3.")
        )
        .build());
    System.out.println(detail.outputText());

    // Manage files: getFile, listFiles, registerFiles (GCS), downloadFile (model-generated files)
    ListFilesResponse page = client.listFiles(20, null);
    System.out.println("Uploaded files: " + page.files().size());
} finally {
    // 4. Clean up when done
    client.deleteFile(doc.name());
}
```
> [!NOTE]
> The Gemini Files API (`/v1beta/files`) is supported when initialized with a Gemini Developer API key. On Vertex AI, pass Google Cloud Storage (`gs://...`) URIs directly in content blocks.

### Speech Recognition, Transcription & Voice-Driven Editing (ASR)
Dedicated transcription (`ModelOption.GEMINI_TRANSCRIBE_1`, `ModelOption.GEMINI_3_5_TRANSCRIBE`) and multimodal (`ModelOption.GEMINI_3_8_FLASH`) models support verbatim ASR with speaker diarization, word timestamps, per-word detected language (`WordInfo.languageCode()`), and voice-driven text editing:
```java
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.SmartTranscriptionMode;
import io.github.glaforge.gemini.interactions.model.Config.TranscriptionConfig;
import io.github.glaforge.gemini.interactions.model.Config.VerbatimTranscriptionMode;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Content.*;
import java.util.List;

// 1. Verbatim transcription with speaker diarization and word timestamps
TranscriptionConfig verbatimConfig = TranscriptionConfig.builder()
    .languageCodes(List.of("en-US", "auto"))
    .mode(new VerbatimTranscriptionMode("speaker", List.of("word")))
    .build();

// 2. Smart transcription with voice-driven editing (rewriting source text via spoken instructions)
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
        new AudioContent(voiceInstructionBytes, "audio/wav")
    )
    .generationConfig(generationConfig)
    .build();

Interaction response = client.create(request);
```

### Image Generation (Nano Banana Pro)
```java
import io.github.glaforge.gemini.interactions.model.Content.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Interaction.Modality;
import io.github.glaforge.gemini.interactions.model.ModelOption;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_3_PRO_IMAGE)
    .input("Create an infographic about blood, organs, and the circulatory system")
    .responseModalities(Modality.IMAGE)
    .build();

Interaction interaction = client.create(request);

interaction.steps().forEach(step -> {
    if (step instanceof Step.ModelOutputStep modelOutputStep) {
        modelOutputStep.content().forEach(content -> {
            if (content instanceof ImageContent image) {
                byte[] imageBytes = Base64.getDecoder().decode(image.data());
                // Save imageBytes to a file
            }
        });
    }
});
```

### Precision Image Generation & Editing (Nano Banana 3)

With **Gemini Nano Banana 3** (`ModelOption.GEMINI_NANO_BANANA_3`, `"gemini-nano-banana-3"`), you can generate native transparent RGBA PNGs, upscale directly to `2K`/`4K`/`8K`, generate editable layered SVGs (`image/svg+xml` + PNG preview), perform hard mask-based editing, decompose scenes into layers, and request multiple response modalities:

```java
import io.github.glaforge.gemini.interactions.model.Config.AspectRatio;
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.ImageBackground;
import io.github.glaforge.gemini.interactions.model.Config.ImageConfig;
import io.github.glaforge.gemini.interactions.model.Config.ImageResponseFormat;
import io.github.glaforge.gemini.interactions.model.Config.ImageSize;
import io.github.glaforge.gemini.interactions.model.Config.TextResponseFormat;
import io.github.glaforge.gemini.interactions.model.Content.ImageContent;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import java.nio.file.Files;
import java.nio.file.Path;

// 1. Native alpha transparency (RGBA PNG)
Interaction sticker = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input("A brass steampunk compass game icon on a transparent background")
    .responseFormat(ImageResponseFormat.builder()
        .background(ImageBackground.TRANSPARENT)
        .mimeType(ImageContent.IMAGE_PNG)
        .imageSize(ImageSize.SIZE_2K)
        .aspectRatio(AspectRatio.RATIO_1_1)
        .build())
    .build());
Files.write(Path.of("compass_icon.png"), sticker.outputImage().data());

// 2. Direct upsampling to 8K
Interaction upscaled = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input(new ImageContent(inputBytes, ImageContent.IMAGE_JPEG))
    .generationConfig(GenerationConfig.builder()
        .imageConfig(ImageConfig.upscale())
        .build())
    .responseFormat(ImageResponseFormat.builder()
        .imageSize(ImageSize.SIZE_8K)
        .mimeType(ImageContent.IMAGE_PNG)
        .build())
    .build());

// 3. Layered SVG generation (returns editable image/svg+xml + PNG preview)
Interaction layered = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input("Mid-century modern jazz festival poster with bold title 'PARIS JAZZ 2026'")
    .generationConfig(GenerationConfig.builder()
        .imageConfig(ImageConfig.svgLayering())
        .build())
    .responseFormat(ImageResponseFormat.builder()
        .aspectRatio(AspectRatio.RATIO_3_4)
        .imageSize(ImageSize.SIZE_2K)
        .build())
    .build());
ImageContent svg = layered.outputSvg(); // or iterate layered.outputImages()

// 4. Hard mask-based editing (white mask pixels = edit region)
Interaction edited = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input(
        ImageContent.baseImage(baseImageBytes, ImageContent.IMAGE_PNG),
        ImageContent.mask(binaryMaskBytes, ImageContent.IMAGE_PNG),
        new TextContent("Replace the mug inside the masked area with a matte terracotta mug.")
    )
    .responseFormat(ImageResponseFormat.builder()
        .mimeType(ImageContent.IMAGE_PNG)
        .imageSize(ImageSize.SIZE_2K)
        .build())
    .build());

// 5. Multi-modality response_format (text + image)
Interaction illustrated = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_NANO_BANANA_3)
    .input("Write a short poem about a starry night and illustrate it.")
    .responseFormat(
        new TextResponseFormat(),
        ImageResponseFormat.builder().aspectRatio(AspectRatio.RATIO_16_9).build()
    )
    .build());
```

### Audio Output, Voice Design & Speech Synthesis

With Gemini 3.8 TTS models (`gemini-3.8-flash-tts` and `gemini-3.8-flash-lite-tts`), you can synthesize high-fidelity audio with turn-level delivery styles, conversational cadence, and custom designed or cloned vocal personas:

```java
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.SpeechConfig;
import io.github.glaforge.gemini.interactions.model.Config.SpeakerConfig;
import io.github.glaforge.gemini.interactions.model.Config.TextNormalization;
import io.github.glaforge.gemini.interactions.model.Interaction.Turn;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;

// 1. Synthesize single-speaker audio with delivery style metadata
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
byte[] audioBytes = interaction.outputAudio().data(); // Default is audio/wav

// 2. Multi-speaker dialogue with conversational cadence and optional text normalization (AUTO, ENABLED, DISABLED)
SpeakerConfig multiSpeaker = SpeakerConfig.builder()
    .speakers(
        new SpeechConfig("Puck", "en-US", "Joe"),
        new SpeechConfig("Kore", "en-US", "Jane")
    )
    .mode("conversational")
    .textNormalization(TextNormalization.ENABLED)
    .build();

ModelInteractionParams dialogueRequest = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_3_8_FLASH_TTS)
    .input(Turn.user(
        Content.speech("How's it going today Jane?", "Joe", "cheerful and friendly"),
        Content.speech("Not too bad, ready to test these new voices!", "Jane", "calm and relaxed")
    ))
    .generationConfig(GenerationConfig.builder()
        .speechConfig(multiSpeaker)
        .build())
    .build();

// 3. Voice Design: Create a brand new custom voice from natural language (or remix a base_voice)
Voice astronomer = client.createVoice(Voice.prompted(
    ModelOption.GEMINI_3_8_FLASH_TTS,
    "Warm British Astronomer",
    "A warm, thoughtful astronomer in his late 60s with a gentle British accent."
));

// Or remix an existing voice by specifying baseVoice:
Voice remixedVoice = client.createVoice(Voice.builder()
    .model(ModelOption.GEMINI_3_8_FLASH_TTS)
    .displayName("Faster Astronomer")
    .prompted("Speak at a brisk, energetic pace", astronomer.id())
    .build());

// Pass the persistent voice ID (voice_...) in synthesis requests:
GenerationConfig customVoiceConfig = GenerationConfig.builder()
    .structuredSpeechConfig(List.of(new SpeechConfig(astronomer.id(), "en-GB")))
    .build();

// 4. Voice Replication: Clone a voice from source and consent audio clips
AudioData sourceAudio = AudioData.fromFile("audio/wav", Path.of("reference_speaker.wav"));
AudioData consentAudio = AudioData.fromFile("audio/wav", Path.of("speaker_consent.wav"));

Voice clonedVoice = client.createVoice(Voice.replicated(
    ModelOption.GEMINI_3_8_FLASH_TTS,
    "Cloned Speaker",
    sourceAudio,
    consentAudio
));

// 5. Query and search the Voice library
ListVoicesResponse voices = client.listVoices(VoiceListFilter.builder()
    .types(VoiceType.PROMPTED, VoiceType.PREBUILT)
    .languageCodes("en-US", "en-GB")
    .genders("female")
    .search("warm")
    .build());
```

> [!NOTE]
> Custom stored voices (`store = true`) expire after 1 year of inactivity. Using a stored voice in speech synthesis or as a `base_voice` in `createVoice` automatically extends its `expireTime`. Catalog prebuilt voices do not expire.

### Agentic, Auto & Static Video Understanding
Enable model-driven dynamic video navigation (`MediaProcessingConfiguration.agentic()` / `"agentic"`), let the server automatically pick static or agentic processing based on video duration (`MediaProcessingConfiguration.auto()` / `"auto"`), or configure `StaticMediaProcessing` with segment offsets, FPS, and `VideoContentLayer` extraction (`FRAMES`, `AUDIO`, `TRANSCRIPT`):

```java
import io.github.glaforge.gemini.interactions.model.*;
import io.github.glaforge.gemini.interactions.model.Content.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;

Content.VideoContent videoInput = new Content.VideoContent(
    "video",
    null,
    "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    "video/mp4",
    "sample_clip",
    Content.Resolution.HIGH,
    MediaProcessingConfiguration.auto() // or MediaProcessingConfiguration.agentic() / MediaProcessingConfiguration.staticMode()
);

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_HYDROGEN)
    .input(
        new TextContent("What happens at the key moment of this video?"),
        videoInput
    )
    .build();

Interaction response = client.create(request);
System.out.println(response.outputText());

// Inspect server-initiated processing steps
for (Step step : response.steps()) {
    if (step instanceof Step.ProcessingCallStep procCall) {
        System.out.println("Processing Call: " + procCall.id());
    } else if (step instanceof Step.ProcessingResultStep procResult) {
        System.out.println("Processing Result for Call: " + procResult.callId());
    }
}
```

### Lyria Music Generation
Generate full-length songs with `ModelOption.LYRIA_4` (supporting instrumental audio references and multi-turn editing), `ModelOption.LYRIA_3_5`, or clip-based preview models:

```java
import io.github.glaforge.gemini.interactions.model.Content.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Interaction.Modality;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import java.nio.file.Files;
import java.nio.file.Paths;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model(ModelOption.LYRIA_4)
    .input("An epic song with opera voices about a quest. Deep synths and a speeding up tempo.")
    .responseModalities(Modality.AUDIO, Modality.TEXT)
    .build();

Interaction interaction = client.create(request);

interaction.steps().forEach(step -> {
    if (step instanceof Step.ModelOutputStep modelOutputStep) {
        modelOutputStep.content().forEach(content -> {
            if (content instanceof TextContent text) {
                System.out.println("Lyrics / Structure Generated:\\n" + text.text());
            }
            if (content instanceof AudioContent audio) {
                // Lyria directly returns an encoded MP3 byte stream!
                try {
                    Files.write(Paths.get("quest-song.mp3"), audio.data());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }
});
```

### Deep Research
```java
import io.github.glaforge.gemini.interactions.model.AgentOption;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.Interaction.Status;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;

AgentInteractionParams request = AgentInteractionParams.builder()
    .agent(AgentOption.DEEP_RESEARCH_PREVIEW_04_2026)
    .input("Research the history of the Google TPUs")
    .build();

Interaction interaction = client.create(request);

// Poll for completion
while (!interaction.status().isFinished()) {
    Thread.sleep(1000);
    interaction = client.get(interaction.id());
}

System.out.println(interaction.steps());
```

### Custom Agents (CRUD & Remote Sandboxing)

The SDK provides first-class support for creating, managing, and running **Custom Agents** in secure remote or local sandboxed environments.

#### 1. Defining and Provisioning a Custom Agent
You can easily provision custom agents configured with system instructions, specific base models/agents, mounted sources, custom tools, and fine-grained network egress rules:

```java
import io.github.glaforge.gemini.interactions.model.*;
import java.util.List;

Agent customAgent = Agent.builder()
    .id("my-concise-coder-agent")
    .description("A custom agent built for secure coding tasks.")
    .baseAgent(AgentOption.ANTIGRAVITY_PREVIEW_09_2026)
    .baseEnvironment("remote") // Run inside a secure, remote Linux sandbox
    .systemInstruction("You are a helpful coding assistant. Always respond concisely.")
    .tools(List.of(
        new AgentTool.GoogleSearch(), // Enable grounded search
        new AgentTool.CodeExecution() // Enable secure code execution in the sandbox
    ))
    .environmentConfig(EnvironmentConfig.builder()
        .network(EnvironmentNetworkEgressAllowlist.builder()
            .allowlist(List.of(
                new AllowlistEntry("github.com", List.of("*:443")) // Safely allow GitHub traffic
            ))
            .build()
        )
        .build()
    )
    .build();

// Create the custom agent
Agent provisioned = client.createAgent(customAgent);
```

#### 2. Running an Interaction with the Custom Agent
To run interactions against your custom agent, use `AgentInteractionParams` specifying your agent's unique ID:

```java
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;

AgentInteractionParams params = AgentInteractionParams.builder()
    .agent("my-concise-coder-agent")
    .input("Explain the difference between HSL and RGB color systems.")
    .environment("remote") // Run in remote sandboxed workspace
    .build();

Interaction interaction = client.create(params);

// Poll remote sandbox until completion
while (!interaction.status().isFinished()) {
    Thread.sleep(2000);
    interaction = client.get(interaction.id());
}

System.out.println(interaction.steps());
```

#### 3. Inspecting & Reading Files from an Agent's Environment Workspace

The SDK provides two complementary ways to work with an agent's remote environment files:

> [!TIP]
> **Choosing the right approach:**
> - **`EnvironmentWorkspace` (Local TAR Cache)**: Best when you need to **read, extract, or download actual file contents** (text, images, data). Downloads the workspace archive once into a temporary local cache so subsequent file reads (`readTextFile`, `readBinaryFile`, `downloadFile`) incur zero extra network calls.
> - **`client.getEnvironmentFiles(...)` (REST API Metadata Inspection)**: Best when you want to **browse directory trees, check file existence, or inspect file sizes & timestamps** directly via the API with pagination, without downloading the entire TAR archive.

##### Option A: Bulk File Content Reading & Extraction (`EnvironmentWorkspace`)
```java
import io.github.glaforge.gemini.interactions.EnvironmentWorkspace;
import java.nio.file.Path;

// Download workspace snapshot once and inspect file contents locally
try (EnvironmentWorkspace workspace = client.getWorkspace(interaction.environmentId()).refresh()) {
    if (workspace.fileExists("output.json")) {
        // Read file contents directly into a String
        String content = workspace.readTextFile("output.json");
        System.out.println(content);
        
        // Save binary files (e.g. charts, PDFs) to your local disk
        workspace.downloadFile("chart.png", Path.of("/local/path/chart.png"));
    }

    // Extract all environment files to a local directory
    workspace.extractAll(Path.of("./local/extracted_snapshot"));
}

// Or download the complete raw TAR snapshot directly to a file:
client.downloadEnvironment(interaction.environmentId(), Path.of("./snapshot.tar"));
```

##### Option B: Direct Single File & Directory Downloads (`downloadEnvironmentFile`)
Download individual files or subdirectories directly without fetching the full environment archive:
```java
import java.io.InputStream;
import java.nio.file.Path;

// Download single file content directly as bytes or save to disk
byte[] codeBytes = client.downloadEnvironmentFileBytes(envId, "src/main.py");
client.downloadEnvironmentFile(envId, "src/main.py", Path.of("./main.py"));

// Stream raw content
try (InputStream in = client.downloadEnvironmentFile(envId, "workspace/report.md")) {
    // Process stream...
}

// Download a subdirectory as a TAR archive (with recursive=true)
client.downloadEnvironmentFile(envId, "src", true, Path.of("./src.tar"));
```

##### Option C: Uploading Files & Archives into Sandbox (`uploadEnvironmentFile` & `uploadEnvironmentArchive`)
Upload files or seed entire directory structures dynamically into an active sandbox:
```java
import java.nio.file.Path;

// Upload a single text file (with overwrite protection)
client.uploadEnvironmentFile(envId, "workspace/config.json", "{\"debug\": true}", true);

// Upload a local binary file
client.uploadEnvironmentFile(envId, "workspace/data.bin", Path.of("./local/data.bin"), true);

// Upload and automatically extract a .tar or .tar.gz directory archive into destination path
client.uploadEnvironmentArchive(envId, "workspace/src/", Path.of("./source.tar.gz"), true);
```

##### Option D: Remote Metadata Inspection & Directory Browsing (`getEnvironmentFiles`)
```java
import io.github.glaforge.gemini.interactions.model.GetEnvironmentFilesResponse;
import io.github.glaforge.gemini.interactions.model.EnvironmentFile;
import java.util.Optional;

// Fetch metadata for a specific file
Optional<EnvironmentFile> file = client.getEnvironmentFile(envId, "src/main.py");
file.ifPresent(f -> System.out.println(f.name() + ": " + f.sizeBytes() + " bytes"));

// Inspect directory tree metadata via API
GetEnvironmentFilesResponse filesResponse = client.getEnvironmentFiles(
    interaction.environmentId(), 
    "workspace", // path
    50,          // pageSize
    null,        // pageToken
    true         // recursive
);

filesResponse.files().forEach(f -> {
    System.out.println(f.path() + " (" + f.type() + ", " + f.sizeBytes() + " bytes)");
});
```

#### 4. Managing Standalone Environments
The SDK supports full CRUD operations for standalone execution environments (`Environment` resources):

```java
import io.github.glaforge.gemini.interactions.model.Environment;
import io.github.glaforge.gemini.interactions.model.EnvironmentNetworkEgressAllowlist;
import io.github.glaforge.gemini.interactions.model.AllowlistEntry;
import io.github.glaforge.gemini.interactions.model.ListEnvironmentsResponse;
import java.util.List;

// Create a standalone execution environment with egress allowlists
Environment env = client.createEnvironment(
    new EnvironmentNetworkEgressAllowlist(List.of(new AllowlistEntry("github.com"))),
    null
);

// Retrieve environment metadata
Environment retrieved = client.getEnvironment(env.id());
System.out.println("Status: " + retrieved.status() + ", files: " + retrieved.fileCount());

// List environments with pagination or filter by compute lifecycle mode (ON_DEMAND / SELF_HOSTED)
ListEnvironmentsResponse response = client.listEnvironments(10, null);
response.environments().forEach(e -> System.out.println(e.id() + ": " + e.status()));

// Create a self-hosted environment (returns a one-time environmentKey for the sandbox daemon)
// Supports env() / envCredential() to inject literal or credential-backed environment variables
Environment selfHosted = client.createEnvironment(CreateEnvironmentRequest.builder()
    .mode(EnvironmentMode.SELF_HOSTED)
    .customConfig("runner", "k8s-pool-1")
    .systemInstruction("Use the internal tooling installed under /opt/tools.")
    .env("LOG_LEVEL", "info")
    .envCredential("API_TOKEN", "cred-api-token")
    .build());
System.out.println("Self-hosted daemon key: " + selfHosted.environmentKey());

// List only self-hosted environments
ListEnvironmentsResponse selfHostedEnvs = client.listEnvironments(EnvironmentMode.SELF_HOSTED);

// Clone / fork an existing environment directly from a snapshot
Environment cloned = client.createEnvironmentFrom(env.id());

// Delete environment
client.deleteEnvironment(env.id());
```

#### 5. Server-Managed Credentials (Provisioning, Injection & Rotation)
The SDK supports Google's server-managed Credentials API, allowing developers to securely provision API keys, OAuth tokens, and environment variables into agent environments and tools without exposing secrets in client logs or model context:

```java
import io.github.glaforge.gemini.interactions.model.Credential;
import io.github.glaforge.gemini.interactions.model.CredentialType;
import io.github.glaforge.gemini.interactions.model.BearerTokenConfig;
import io.github.glaforge.gemini.interactions.model.OAuth2Config;
import io.github.glaforge.gemini.interactions.model.EnvironmentVariableConfig;
import io.github.glaforge.gemini.interactions.model.CredentialUpdate;
import io.github.glaforge.gemini.interactions.model.ListCredentialsResponse;
import io.github.glaforge.gemini.interactions.model.Tool;
import io.github.glaforge.gemini.interactions.model.EnvironmentConfig;

// 1. Provision a Bearer token credential (secret is write-only, never returned by server)
Credential jiraCred = client.createCredential(Credential.builder()
    .id("jira-api-token")
    .bearerToken(BearerTokenConfig.builder()
        .token("secret-token-12345")
        .headerName("Authorization")
        .prefix("Bearer")
        .build())
    .build());

// 2. Provision an OAuth2 credential
Credential oauthCred = client.createCredential(Credential.oauth2("github-oauth", OAuth2Config.builder()
    .clientId("client-id-xyz")
    .clientSecret("client-secret-xyz")
    .refreshToken("refresh-token-xyz")
    .tokenUrl("https://github.com/login/oauth/access_token")
    .scopes("repo", "read:user")
    .build()));

// 3. Provision an environment variable credential with trusted domains
Credential slackCred = client.createCredential(Credential.environmentVariable("slack-token", EnvironmentVariableConfig.builder()
    .value("xoxb-secret-slack-token")
    .injectionLocation("header")
    .trustedDomains("*.slack.com", "slack.com")
    .build()));

// 4. Reference credentials in MCP Tools (both Tool.McpServer and AgentTool.McpServer)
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

// 5. Inject credentials into Environment sandbox containers
EnvironmentConfig envConfig = EnvironmentConfig.builder()
    .env("DEBUG", "true")
    .envCredential("SLACK_BOT_TOKEN", "slack-token")
    .build();

// 6. Inspect metadata, list, rotate secrets, and delete
Credential meta = client.getCredential("jira-api-token");
ListCredentialsResponse list = client.listCredentials(10, null);

// Rotate secret without changing referencing agents
client.updateCredential("jira-api-token", CredentialUpdate.ofBearerToken("rotated-secret-token"));

// Delete credential
client.deleteCredential("jira-api-token");
```

#### 6. Refreshing Credentials on Existing Environments
When tokens expire during multi-step tasks, you can update network credentials on an active sandbox while preserving all installed packages, repositories, and workspace files:

```java
import io.github.glaforge.gemini.interactions.model.AllowlistEntry;
import io.github.glaforge.gemini.interactions.model.EnvironmentConfig;
import io.github.glaforge.gemini.interactions.model.EnvironmentNetworkEgressAllowlist;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;
import java.util.List;
import java.util.Map;

// Configure updated network allowlist with refreshed token (egress proxy header injection)
EnvironmentNetworkEgressAllowlist refreshedNetwork = new EnvironmentNetworkEgressAllowlist(List.of(
    AllowlistEntry.of("storage.googleapis.com", "Authorization", "Bearer " + refreshedGcsToken),
    AllowlistEntry.of("api.github.com", Map.of("Authorization", "Bearer " + refreshedGithubPat)),
    AllowlistEntry.of("*") // Allow all other outbound traffic without transformation
));

// Update the existing environment during interaction creation
AgentInteractionParams refreshParams = AgentInteractionParams.builder()
    .agent("antigravity-preview-05-2026")
    .input("Fetch the latest reports from gs://my-bucket/data/ and create a PR on GitHub.")
    .environment(EnvironmentConfig.forExisting(env.id(), refreshedNetwork))
    .build();

Interaction refreshedInteraction = client.create(refreshParams);
```

#### 7. Listing, Updating, Retrieving, and Deleting Agents
The SDK supports standard management CRUD endpoints, including updating agents (`PATCH /agents/{id}`) and filtering by template:

```java
// List agents with pagination (and optional parent / template filter)
ListAgentsResponse listResponse = client.listAgents(10, null, "video-agent@v1");
listResponse.agents().forEach(System.out::println);

// Retrieve agent details (including provisioned environmentId)
Agent retrieved = client.getAgent("my-concise-coder-agent");

// Update an existing custom agent
Agent updated = client.updateAgent(
    "my-concise-coder-agent",
    Agent.builder().description("Updated description").template("video-agent@latest").build(),
    "description,template"
);

// Delete custom agent
client.deleteAgent("my-concise-coder-agent");
```

#### 8. Agent Templates (Reusable Versioned Agents)
Create reusable, versioned `AgentTemplate` definitions from scratch or by snapshotting an existing agent (`fromAgent`), then instantiate agents from a pinned version (`"video-agent@v1"`) or `"video-agent@latest"`:

```java
// Create a template (or snapshot an existing agent via .fromAgent("my-agent"))
AgentTemplate createdTemplate = client.createAgentTemplate(
    AgentTemplate.builder()
        .id("video-agent")
        .baseAgent(ModelOption.ANTIGRAVITY_PREVIEW_09_2026)
        .systemInstruction("You process and analyze videos.")
        .description("Reusable video agent template")
        .build()
);

// Instantiate an agent from the template
Agent fromTemplate = client.createAgent(
    Agent.builder()
        .id("my-video-agent")
        .template("video-agent@v1")
        .environment("remote")
        .build()
);

// List, get, update (creates a new immutable version), and delete templates
ListAgentTemplatesResponse templates = client.listAgentTemplates(20, null);
AgentTemplate latest = client.getAgentTemplate("video-agent@v1");
AgentTemplate v2 = client.updateAgentTemplate(
    "video-agent",
    AgentTemplate.builder().systemInstruction("Updated instructions").build(),
    "system_instruction"
);
client.deleteAgentTemplate("video-agent");
```

#### 9. Server-Side Handling (InteractionsHandler)

> [!NOTE]
> To use `InteractionsHandler`, make sure you have added the `gemini-interactions-server` dependency to your project.

If you are exposing interactions endpoints or webhooks using `InteractionsHandler`, you can seamlessly plug in agent management support. Simply extend the handler and override the default concrete agent methods:

```java
import io.github.glaforge.gemini.interactions.server.InteractionsHandler;

public class MyInteractionsServer extends InteractionsHandler {
    @Override
    public Agent createAgent(Agent agent) {
        // Expose custom agent creation logic (e.g. database persistence)
        return agent;
    }

    @Override
    public Agent getAgent(String id) {
        // Expose agent retrieval logic
        return fetchAgentFromDB(id);
    }
}
```

### Antigravity Agent & Budget Controls

The **Antigravity agent** (`antigravity-preview-09-2026`) is a general-purpose managed agent that can reason, run code (Bash, Python, Node.js), manage files, and search the web inside an isolated remote Linux sandbox.

You can configure its underlying model (`ModelOption.GEMINI_4_CARBON`, `ModelOption.GEMINI_4_ARGON`, `ModelOption.GEMINI_3_8_FLASH`, or `ModelOption.GEMINI_3_5_FLASH_LITE`), set token budget caps with `AntigravityAgentConfig.builder()`, and seamlessly continue executions when the token budget is reached (`status: "incomplete"`):

```java
import io.github.glaforge.gemini.interactions.model.AgentOption;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Config.AntigravityAgentConfig;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;

// 1. Run Antigravity with a token budget
AgentInteractionParams params = AgentInteractionParams.builder()
    .agent(AgentOption.ANTIGRAVITY_PREVIEW_09_2026)
    .input("Review recent commits and run test suite.")
    .environment("remote")
    .agentConfig(AntigravityAgentConfig.builder()
        .model(ModelOption.GEMINI_3_8_FLASH)
        .maxTotalTokens(50000L) // Budget cap
        .build())
    .build();

Interaction response = client.create(params);

// 2. If status is incomplete, continue in the same environment:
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

### CodeMender (Automated Vulnerability Discovery & Remediation)

The `CodeMender` agent can scan codebases for vulnerabilities or generate and validate security patches:

```java
import io.github.glaforge.gemini.interactions.model.Config.CodeMenderAgentConfig;
import io.github.glaforge.gemini.interactions.model.Config.FileContent;
import io.github.glaforge.gemini.interactions.model.Config.FindRequest;
import io.github.glaforge.gemini.interactions.model.Config.FixRequest;
import io.github.glaforge.gemini.interactions.model.Config.SessionConfig;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;

// Scan & verify a vulnerability
AgentInteractionParams scanParams = AgentInteractionParams.builder()
    .agent("code-mender")
    .input("Verify if the users query is vulnerable to SQL injection.")
    .agentConfig(CodeMenderAgentConfig.builder()
        .sessionId("sec-scan-01")
        .sessionConfig(SessionConfig.of(5))
        .findRequest(FindRequest.builder()
            .mode("verify")
            .findingId("SQL-INJ-1")
            .description("Verify SQL injection in db.py")
            .sourceFiles(FileContent.of("src/db.py", "query = f'SELECT * FROM users WHERE id = {user_id}'"))
            .build())
        .build())
    .build();

Interaction scanResponse = client.create(scanParams);
```

### Triggers (Scheduling & Automation)

You can set up CRON-like schedules to automatically run agents in the background. This is useful for periodic auditing, continuous integration, or recurring tasks.

```java
import io.github.glaforge.gemini.interactions.model.AgentOption;
import io.github.glaforge.gemini.interactions.model.Trigger;
import io.github.glaforge.gemini.interactions.model.TriggerCreateParams;
import io.github.glaforge.gemini.interactions.model.InteractionParams.AgentInteractionParams;
import io.github.glaforge.gemini.interactions.model.Config.AntigravityAgentConfig;

TriggerCreateParams params = TriggerCreateParams.builder()
    .displayName("Daily Security Audit")
    .schedule("0 0 * * *") // Run daily at midnight
    .interaction(AgentInteractionParams.builder()
        .agent(AgentOption.ANTIGRAVITY_PREVIEW_09_2026)
        .input("Audit the codebase for hardcoded secrets.")
        .agentConfig(AntigravityAgentConfig.builder().maxTotalTokens(50000L).build()) // Budget cap: 50K tokens
        .build())
    .build();

Trigger trigger = client.createTrigger(params);
System.out.println("Created Trigger ID: " + trigger.id());

// Pause and resume triggers
client.pauseTrigger(trigger.id());
client.resumeTrigger(trigger.id());

// Run immediately on demand
TriggerExecution execution = client.runTrigger(trigger.id());

// Query and list triggers by filter/status
ListTriggersResponse activeTriggers = client.listTriggers("status=active", 10, null);

// Inspect the trigger's scheduled interaction template or resource in a type-safe way
TriggerInteraction interaction = trigger.interaction();
if (interaction.agentInteraction() != null) {
    AgentInteractionParams agentParams = interaction.agentInteraction();
    System.out.println("Scheduled agent: " + agentParams.agent());
} else if (interaction.isRequest()) {
    InteractionParams.Request req = interaction.request();
} else if (interaction.isResource()) {
    Interaction res = interaction.resource();
}

// List trigger executions (optionally filtered)
ListTriggerExecutionsResponse executions = client.listTriggerExecutions(trigger.id(), 10, null, "status=completed");
```

### Function Calling
```java
import io.github.glaforge.gemini.interactions.model.Content;
import io.github.glaforge.gemini.interactions.model.Content.*;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Tool;
import io.github.glaforge.gemini.interactions.model.Tool.Function;

// 1. Define the tool
Function weatherTool = Function.builder()
    .name("get_weather")
    .description("Get the current weather")
    .parameters(
        Map.of(
            "type", "object",
            "properties", Map.of(
            "location", Map.of("type", "string")
        ),
        "required", List.of("location")
    )
    .build();

// 2. Initial Request with Tools
ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("What is the weather in London?")
    .tools(weatherTool)
    .build();

Interaction interaction = client.create(request);

// 3. Handle Function Call
Step.FunctionCallStep callStep = (Step.FunctionCallStep) interaction.steps().getLast();
if ("get_weather".equals(callStep.name())) {
    String location = (String) callStep.arguments().get("location");
    // Execute local logic...
    String weather = "Rainy, 15°C"; // Simulated result

    // 4. Send Function Result
    ModelInteractionParams continuation = ModelInteractionParams.builder()
        .model("gemini-3.8-flash")
        .previousInteractionId(interaction.id())
        .input(new Step.FunctionResultStep(
            "step-result-id",
            callStep.name(),
            false,
            Map.of("weather", weather)
        ))
        .build();

    Interaction finalResponse = client.create(continuation);
    Step.ModelOutputStep finalStep = (Step.ModelOutputStep) finalResponse.steps().getLast();
    System.out.println(finalStep.content().getLast());
}
```

### Gemma Open Models

You can use the open Gemma models through the interactions API just like the standard Gemini models.

#### Simple Interaction (Gemma 4 26B)
```java
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Interaction;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("models/gemma-4-26b-a4b-it")
    .input("What is the capital of France? Answer in one word.")
    .build();

Interaction interaction = client.create(request);
Step.ModelOutputStep step = (Step.ModelOutputStep) interaction.steps().getLast();
System.out.println(step.content().getLast());
```

#### Grounded Search (Gemma 4 31B)
Gemma 4 models fully support the Google Search grounding tool.

```java
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.Tool;

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("models/gemma-4-31b-it")
    .input("Who is the actress who invented the MemPalace agent memory project?")
    .tools(new Tool.GoogleSearch())
    .build();

Interaction interaction = client.create(request);
Step.ModelOutputStep step = (Step.ModelOutputStep) interaction.steps().getLast();
System.out.println(step.content().getLast());
```

### Tool Retrieval (`tool_search` & `defer_loading`)

When working with large libraries of custom functions or remote MCP servers, **Tool Retrieval** (preview, `v1beta`) lets Gemini load full parameter schemas on demand instead of sending every schema upfront:

- **Server-side retrieval (default)**: Add `Tool.ToolSearch.server()` (`{"type": "tool_search"}`) and set `deferLoading(true)` (plus optional `shortDescription(...)`) on `Tool.Function` or `deferLoading(true)` on `Tool.McpServer`. Gemini emits `Step.ToolSearchCallStep` and `Step.ToolSearchResultStep` (and `Events.ToolSearchCallDelta` / `Events.ToolSearchResultDelta` when streaming) inside the same turn. In stateless conversations (`store(false)`), replay all returned steps unchanged—including their `signature` values—alongside the full `tools` list.
- **Client-side retrieval**: Add `Tool.ToolSearch.client(name, description, parameters)` (`execution: "client"`). Gemini invokes it as a standard `Step.FunctionCallStep`, and you return matching `List<Tool.Function>` definitions in a `Step.FunctionResultStep`. Both `Step.FunctionResultStep` and `Step.McpServerToolResultStep` (along with `Events.FunctionResultDelta` / `Events.McpServerToolResultDelta`) support rich result arrays containing `TextContent`, `ImageContent`, `AudioContent`, `DocumentContent`, `VideoContent`, and `Tool.Function` items.

```java
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Step;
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
        .description("Convert an amount between currencies using live mid-market rates.")
        .shortDescription("Convert currency amounts.")
        .deferLoading(true)
        .parameters(Map.of(
            "type", "object",
            "properties", Map.of(
                "amount", Map.of("type", "number"),
                "to", Map.of("type", "string")
            ),
            "required", List.of("amount", "to")
        ))
        .build(),
    McpServer.builder()
        .name("weather_service")
        .url("https://gemini-api-demos.uc.r.appspot.com/mcp")
        .deferLoading(true)
        .build()
);

Interaction interaction = client.create(ModelInteractionParams.builder()
    .model(ModelOption.GEMINI_4_HYDROGEN)
    .input("Check the temperature in London and convert 100 USD to EUR.")
    .tools(tools)
    .build());

for (Step step : interaction.steps()) {
    if (step instanceof Step.ToolSearchCallStep searchCall) {
        System.out.println("Loaded tools: " + searchCall.arguments().functionNames());
    } else if (step instanceof Step.FunctionCallStep fnCall) {
        System.out.println("Execute function: " + fnCall.name() + " " + fnCall.arguments());
    }
}
```

### Built-in Tools (Google Maps)
```java
import io.github.glaforge.gemini.interactions.model.Content;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Tool;

// 1. Define the Google Maps tool (optionally specifying user coordinates and widget context token)
Tool googleMaps = Tool.GoogleMaps.builder()
    .latitude(48.8584)
    .longitude(2.2945)
    .enableWidget(true)
    .build();

// 2. Initial Request with the Tool
ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Can you recommend some good restaurants near the Eiffel tower in Paris?")
    .tools(googleMaps)
    .build();

Interaction interaction = client.create(request);

// 3. Handle Result
Step.ModelOutputStep step = (Step.ModelOutputStep) interaction.steps().getLast();
System.out.println(step.content().getLast());
```

### Built-in Tools (Computer Use)
```java
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.Tool.ComputerUse;

ComputerUse computerUse = ComputerUse.builder()
    .environment("browser")
    .enablePromptInjectionDetection(true)
    .disabledSafetyPolicies(ComputerUse.POLICY_COMMUNICATION_TOOL)
    .build();

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Find a flight to Tokyo")
    .tools(computerUse)
    .build();

Interaction interaction = client.create(request);
```

### Built-in Tools (Retrieval)

The SDK provides support for Retrieval tools like Google Search and Vertex AI Search using the fluent `Retrieval` builder:

```java
import io.github.glaforge.gemini.interactions.model.Tool.Retrieval;
import io.github.glaforge.gemini.interactions.model.Tool.GoogleSearchRetrieval;
import io.github.glaforge.gemini.interactions.model.Tool.DynamicRetrievalConfig;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;

Retrieval retrievalTool = Retrieval.builder()
    .googleSearchRetrieval(new GoogleSearchRetrieval(
        new DynamicRetrievalConfig("unspecified", 0.7)
    ))
    .build();

ModelInteractionParams request = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("What are the latest advancements in quantum computing?")
    .tools(retrievalTool)
    .build();
```

### JSON Output (Structured Output)
You can enforce the model to output a specific JSON structure using the `responseFormat` parameter.

#### Map-based Approach
You can pass a `Map` representing the JSON Schema directly.

```java
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import java.util.Map;
import java.util.List;

ModelInteractionParams params = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Invent 5 original cookie recipes")
    .responseMimeType("application/json")
    .responseFormat(Map.of(
        "type", "array",
        "items", Map.of(
            "type", "object",
            "properties", Map.of(
                "recipe_name", Map.of("type", "string")
            )
        )
    ))
    .build();
```

#### Schema Builder Approach
You can use the fluent Schema builder API provided by the SDK.

```java
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.schema.GSchema;
import static io.github.glaforge.gemini.schema.GSchema.*;

ModelInteractionParams params = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Invent 5 original cookie recipes")
    .responseMimeType("application/json")
    .responseFormat(
        arr().items(
            obj()
                .prop("recipe_name", str())
                .prop("ingredients", arr().items(str()))
        )
    )
    .build();
```

#### From Java Class
You can generate the schema directly from a Java class (Records or POJOs), optionally customizing it with SDK annotations (`@Description`, `@JsonSchema`) and/or Jackson annotations (`@JsonProperty`, `@JsonPropertyDescription`, `@JsonClassDescription`, `@JsonIgnore`, `@JsonIgnoreProperties`, `@JsonPropertyOrder`):

```java
import io.github.glaforge.gemini.schema.Description;
import io.github.glaforge.gemini.schema.GSchema;
import io.github.glaforge.gemini.schema.JsonSchema;

@Description("A cookie recipe")
public record Recipe(
    @JsonSchema(name = "recipe_name", description = "The title of the recipe", required = true)
    String name,

    @Description("Number of servings")
    @JsonSchema(min = 1, max = 20, required = true)
    int servings,

    @Description("List of required ingredients")
    @JsonSchema(minItems = 1, maxItems = 15)
    List<String> ingredients
) {}

ModelInteractionParams params = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Invent 5 original cookie recipes")
    .responseMimeType("application/json")
    .responseFormat(GSchema.fromClass(Recipe.class))
    .build();
```

Properties are optional by default and are added to `required` when marked with `@JsonSchema(required = true)` or `@JsonProperty(required = true)` / `@JsonProperty(isRequired = OptBoolean.TRUE)`. Standard Jackson annotations such as `@JsonProperty`, `@JsonPropertyDescription`, `@JsonClassDescription`, `@JsonIgnore`, `@JsonIgnoreProperties`, and `@JsonPropertyOrder` are also recognized automatically (including `@JsonProperty` and `@JsonIgnore` on enum constants).

#### From JSON Schema String
You can also parse an existing JSON Schema string.

```java
String jsonSchema = """
    {
      "type": "array",
      "items": { "type": "string" }
    }
    """;

ModelInteractionParams params = ModelInteractionParams.builder()
    .model("gemini-3.8-flash")
    .input("Invent 5 original cookie recipes")
    .responseMimeType("application/json")
    .responseFormat(GSchema.fromJson(jsonSchema))
    .build();
```

### Decisions API (`gemini-decision-2`)

When your application needs calibrated probabilities (`[0, 1]`) and confidence scores to branch, route, triage, or enforce guardrails — rather than generating prose — use `client.createDecision(DecisionParams)` (`POST /v1beta/decisions`). It evaluates multiple independent questions (`noul` yes/no, `choice` categorical, and `score` ordered rubric) in parallel against a shared text or multimodal input in a single forward pass with **zero output tokens**:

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
        new TextContent("Order #8821 (Gold tier): Audio cuts out on left earcup. Fix today or I cancel!"),
        new ImageContent(photoBytes, "image/jpeg", Resolution.LOW)
    )
    .noul(
        "is_defect",
        "Is the customer reporting a hardware defect?",
        "The device itself is physically broken or malfunctioning.",
        "Preference, sizing, shipping, or billing complaint."
    )
    .choice("next_action", "What is the right resolution?", Map.of(
        "instant_refund", "Refund without return for clear fault.",
        "replacement_shipment", "Ship a replacement and return original.",
        "troubleshooting_flow", "Issue may be fixable by the customer.",
        "human_escalation", ""
    ))
    .score(
        "churn_risk",
        "How likely is the customer to churn if unresolved now?",
        "No churn signal",
        "Mild frustration",
        "Mentions alternatives",
        "Threatens to cancel"
    )
    .build();

Decision decision = client.createDecision(params);

Answer.NoulAnswer isDefect = decision.noulAnswer("is_defect");
Answer.ChoiceAnswer nextAction = decision.choiceAnswer("next_action");
Answer.ScoreAnswer churnRisk = decision.scoreAnswer("churn_risk");

String action = (isDefect.noul() > 0.9 && nextAction.confidence() > 0.6)
    ? nextAction.choice()
    : "human_escalation";

System.out.printf(
    "Action: %s | Churn score: %.2f (%s)%n",
    action,
    churnRisk.score(),
    churnRisk.topLevelDescription()
);
```

## Type-Safe Union Records

To avoid untyped `Object` fields and provide compile-time safety when working with polymorphic payloads, the SDK provides dedicated union records with helper predicates:

- **`InteractionInput`**: Represents the polymorphic input to an interaction (`String text`, `List<Content> contents`, `List<Turn> turns`, `List<Step> steps`). Inspect with `input.isText()`, `input.isContents()`, `input.isTurns()`, `input.isSteps()`, or extract with `input.text()`, `input.contents()`, `input.turns()`, `input.steps()`.
- **`TurnContent`**: Represents multi-turn conversation turn content (`String text` or `List<Content> parts`). Inspect with `content.isText()`, `content.isParts()`, or use convenience methods directly on `Turn`: `turn.text()` and `turn.parts()`.
- **`BaseEnvironment`**: Configures an agent's sandbox environment as either a preset string (e.g. `"default"`, `"remote"`) or custom `EnvironmentConfig` (`isPreset()`, `isCustom()`, `preset()`, `config()`).
- **`TriggerInteraction`**: Encapsulates scheduled trigger interactions as an interaction template (`InteractionParams.Request` or `agentInteraction()`) or a hydrated `Interaction` resource (`isRequest()`, `isResource()`, `agentInteraction()`, `request()`, `resource()`).
- **`ToolChoiceConfiguration`**: Configures tool choice mode as either a preset string (`"auto"`, `"any"`, `"none"`, `"validated"`) or detailed `Tool.ToolChoiceConfig` (`isMode()`, `isConfig()`).
- **`SpeechConfiguration`**: Encapsulates speech config as single-speaker `List<SpeechConfig>` or multi-speaker `SpeakerConfig` (`isSingleSpeaker()`, `isMultiSpeaker()`).
- **`NetworkConfiguration`**: Configures environment networking as a preset string (e.g. `"disabled"`, `"allow_all"`) or custom allowlist `EnvironmentNetworkEgressAllowlist` (`isPreset()`, `isCustom()`).
- **`MediaProcessingConfiguration`**: Configures media mode as a preset string (`"static"`, `"agentic"`, `"auto"`, via `staticMode()`, `agentic()`, `auto()`) or custom `Content.MediaProcessing` (`isPreset()`, `isCustom()`).
- **`TranscriptionModeConfiguration`**: Configures audio transcription mode as a preset string or custom config (`isPreset()`, `isCustom()`).
- **`CodeExecutionResult`**: Encapsulates the output of a `Step.CodeExecutionResultStep` as either plain text output (`String text`) or a list of multimodal content parts (`List<Content> contents`, e.g. generated plots, images, or files). Inspect with `result.isText()` / `result.isContents()` or directly via `step.resultText()` and `step.resultContents()`.
- **`DecisionInstructions`**: Encapsulates `Question` instructions for the Decisions API as either a plain string (`String text`) or `List<Content.TextContent>` blocks (`isText()`, `isBlocks()`, `asText()`).
- **`CacheControl`**: Configures request-level prefix caching controls on `ModelInteractionParams` and `Interaction` as either a mode string (`"off"` via `CacheControl.off()`) or a structured `RequestCacheControl` object (`RequestCacheControl.off()`) (`isMode()`, `isConfig()`).

## License
Apache 2.0

## Disclaimer
This is not an official Google project.

