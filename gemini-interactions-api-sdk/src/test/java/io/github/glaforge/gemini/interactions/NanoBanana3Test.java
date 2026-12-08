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

import io.github.glaforge.gemini.interactions.model.Config.AspectRatio;
import io.github.glaforge.gemini.interactions.model.Config.GenerationConfig;
import io.github.glaforge.gemini.interactions.model.Config.ImageBackground;
import io.github.glaforge.gemini.interactions.model.Config.ImageConfig;
import io.github.glaforge.gemini.interactions.model.Config.ImageConfigTask;
import io.github.glaforge.gemini.interactions.model.Config.ImageResponseFormat;
import io.github.glaforge.gemini.interactions.model.Config.ImageSize;
import io.github.glaforge.gemini.interactions.model.Config.PersonGeneration;
import io.github.glaforge.gemini.interactions.model.Config.ProminentPeople;
import io.github.glaforge.gemini.interactions.model.Config.ResponseFormat;
import io.github.glaforge.gemini.interactions.model.Config.ResponseFormatList;
import io.github.glaforge.gemini.interactions.model.Config.TextResponseFormat;
import io.github.glaforge.gemini.interactions.model.Content.ImageAnnotation;
import io.github.glaforge.gemini.interactions.model.Content.ImageContent;
import io.github.glaforge.gemini.interactions.model.Content.ImageMetadata;
import io.github.glaforge.gemini.interactions.model.Content.ImageReferenceType;
import io.github.glaforge.gemini.interactions.model.Content.TextContent;
import io.github.glaforge.gemini.interactions.model.Content.UnknownImageAnnotation;
import io.github.glaforge.gemini.interactions.model.Content.UrlCitation;
import io.github.glaforge.gemini.interactions.model.Events;
import io.github.glaforge.gemini.interactions.model.Events.DeltaType;
import io.github.glaforge.gemini.interactions.model.Events.ImageAnnotationDelta;
import io.github.glaforge.gemini.interactions.model.Events.StepDelta;
import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Tool;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for Gemini Nano Banana 3 ({@code gemini-nano-banana-3}) model constant,
 * native alpha transparency, 8K output, direct upsampling, layered SVG generation,
 * hard mask-based editing, multi-modality response formats, and image grounding citations.
 */
class NanoBanana3Test {

    private ObjectMapper mapper;
    private MockWebServer mockServer;
    private GeminiInteractionsClient client;

    @BeforeEach
    void setUp() throws IOException {
        mapper = JsonMapper.builder().build();
        mockServer = new MockWebServer();
        mockServer.start();
        client = GeminiInteractionsClient.builder()
            .apiKey("test-api-key")
            .baseUrl(mockServer.url("/").toString().replaceAll("/$", ""))
            .build();
    }

    @AfterEach
    void tearDown() throws IOException {
        mockServer.shutdown();
    }

    @Test
    void testModelOptionConstant() {
        assertEquals("gemini-nano-banana-3", ModelOption.GEMINI_NANO_BANANA_3);
    }

    @Test
    void testTransparentPngAndGcsUriImageResponseFormat() throws Exception {
        ImageResponseFormat format = ImageResponseFormat.builder()
            .mimeType(ImageContent.IMAGE_PNG)
            .background(ImageBackground.TRANSPARENT)
            .aspectRatio(AspectRatio.RATIO_1_1)
            .imageSize(ImageSize.SIZE_2K)
            .delivery("uri")
            .gcsUri("gs://my-bucket/outputs/")
            .build();

        String json = mapper.writeValueAsString(format);
        JsonNode root = mapper.readTree(json);
        assertEquals("image", root.get("type").asString());
        assertEquals("image/png", root.get("mime_type").asString());
        assertEquals("transparent", root.get("background").asString());
        assertEquals("1:1", root.get("aspect_ratio").asString());
        assertEquals("2K", root.get("image_size").asString());
        assertEquals("uri", root.get("delivery").asString());
        assertEquals("gs://my-bucket/outputs/", root.get("gcs_uri").asString());

        ResponseFormat deserialized = mapper.readValue(json, ResponseFormat.class);
        ImageResponseFormat parsed = assertInstanceOf(ImageResponseFormat.class, deserialized);
        assertEquals(ImageBackground.TRANSPARENT, parsed.background());
        assertEquals(ImageSize.SIZE_2K, parsed.imageSize());
        assertEquals("gs://my-bucket/outputs/", parsed.gcsUri());
    }

    @Test
    void testDirectUpsamplingTo8KAndImageConfig() throws Exception {
        GenerationConfig genConfig = GenerationConfig.builder()
            .imageConfig(ImageConfig.builder()
                .task(ImageConfigTask.UPSCALE)
                .personGeneration(PersonGeneration.ALLOW_ADULT)
                .prominentPeople(ProminentPeople.BLOCK)
                .build())
            .build();

        ModelInteractionParams request = ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_NANO_BANANA_3)
            .input(new ImageContent("raw-1k-bytes".getBytes(StandardCharsets.UTF_8), ImageContent.IMAGE_JPEG))
            .generationConfig(genConfig)
            .responseFormat(ImageResponseFormat.builder()
                .imageSize(ImageSize.SIZE_8K)
                .mimeType(ImageContent.IMAGE_PNG)
                .build())
            .build();

        String json = mapper.writeValueAsString(request);
        JsonNode root = mapper.readTree(json);
        assertEquals("gemini-nano-banana-3", root.get("model").asString());
        assertEquals("upscale", root.get("generation_config").get("image_config").get("task").asString());
        assertEquals("allow_adult", root.get("generation_config").get("image_config").get("person_generation").asString());
        assertEquals("block", root.get("generation_config").get("image_config").get("prominent_people").asString());
        assertEquals("8K", root.get("response_format").get("image_size").asString());
        assertEquals("image/png", root.get("response_format").get("mime_type").asString());

        // Round-trip deserialization
        ModelInteractionParams parsed = mapper.readValue(json, ModelInteractionParams.class);
        assertEquals(ImageConfigTask.UPSCALE, parsed.generationConfig().imageConfig().task());
        assertEquals(PersonGeneration.ALLOW_ADULT, parsed.generationConfig().imageConfig().personGeneration());
        assertEquals(ProminentPeople.BLOCK, parsed.generationConfig().imageConfig().prominentPeople());
        ImageResponseFormat parsedFormat = assertInstanceOf(ImageResponseFormat.class, parsed.responseFormat());
        assertEquals(ImageSize.SIZE_8K, parsedFormat.imageSize());
    }

    @Test
    void testHardMaskBasedEditingAnnotations() throws Exception {
        byte[] baseBytes = "base-image".getBytes(StandardCharsets.UTF_8);
        byte[] maskBytes = "mask-image".getBytes(StandardCharsets.UTF_8);

        ModelInteractionParams request = ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_NANO_BANANA_3)
            .input(
                ImageContent.baseImage(baseBytes, ImageContent.IMAGE_PNG),
                ImageContent.mask(maskBytes, ImageContent.IMAGE_PNG),
                new TextContent("Replace the mug inside the masked area with a terracotta mug.")
            )
            .responseFormat(ImageResponseFormat.builder()
                .mimeType(ImageContent.IMAGE_PNG)
                .imageSize(ImageSize.SIZE_2K)
                .build())
            .build();

        String json = mapper.writeValueAsString(request);
        JsonNode root = mapper.readTree(json);
        JsonNode input = root.get("input");
        assertEquals(3, input.size());
        assertEquals("image_metadata", input.get(0).get("annotations").get(0).get("type").asString());
        assertEquals("base_image", input.get(0).get("annotations").get(0).get("reference_type").asString());
        assertEquals("image_metadata", input.get(1).get("annotations").get(0).get("type").asString());
        assertEquals("mask", input.get(1).get("annotations").get(0).get("reference_type").asString());

        // Round-trip ImageContent deserialization including ImageMetadata and UnknownImageAnnotation
        ImageContent parsedBase = mapper.readValue(input.get(0).toString(), ImageContent.class);
        assertNotNull(parsedBase.annotations());
        assertEquals(1, parsedBase.annotations().size());
        ImageMetadata baseMeta = assertInstanceOf(ImageMetadata.class, parsedBase.annotations().get(0));
        assertEquals(ImageReferenceType.BASE_IMAGE, baseMeta.referenceType());

        String unknownAnnotationJson = """
            {"type":"future_image_tag","foo":"bar"}
            """;
        ImageAnnotation unknown = mapper.readValue(unknownAnnotationJson, ImageAnnotation.class);
        UnknownImageAnnotation parsedUnknown = assertInstanceOf(UnknownImageAnnotation.class, unknown);
        assertEquals("future_image_tag", parsedUnknown.type());
        assertEquals("bar", parsedUnknown.raw().get("foo"));
    }

    @Test
    void testMultiModalityResponseFormatArray() throws Exception {
        ModelInteractionParams request = ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_NANO_BANANA_3)
            .input("Write a poem and illustrate it.")
            .responseFormat(
                new TextResponseFormat(),
                ImageResponseFormat.builder()
                    .aspectRatio(AspectRatio.RATIO_16_9)
                    .imageSize(ImageSize.SIZE_2K)
                    .build()
            )
            .build();

        String json = mapper.writeValueAsString(request);
        JsonNode root = mapper.readTree(json);
        JsonNode formatArray = root.get("response_format");
        assertTrue(formatArray.isArray());
        assertEquals(2, formatArray.size());
        assertEquals("text", formatArray.get(0).get("type").asString());
        assertEquals("image", formatArray.get(1).get("type").asString());
        assertEquals("16:9", formatArray.get(1).get("aspect_ratio").asString());
        assertEquals("2K", formatArray.get(1).get("image_size").asString());

        ModelInteractionParams parsed = mapper.readValue(json, ModelInteractionParams.class);
        ResponseFormatList list = assertInstanceOf(ResponseFormatList.class, parsed.responseFormat());
        assertEquals(2, list.formats().size());
        assertInstanceOf(TextResponseFormat.class, list.formats().get(0));
        ImageResponseFormat imgFmt = assertInstanceOf(ImageResponseFormat.class, list.formats().get(1));
        assertEquals(AspectRatio.RATIO_16_9, imgFmt.aspectRatio());
    }

    @Test
    void testImageAnnotationDeltaSseEvent() throws Exception {
        String sseJson = """
            {
              "event_type": "step.delta",
              "event_id": "evt_img_1",
              "index": 0,
              "delta": {
                "type": "image_annotation_delta",
                "annotations": [
                  {
                    "type": "url_citation",
                    "url": "https://example.com/article",
                    "title": "Reference Photo",
                    "image_url": "https://example.com/photo.jpg"
                  }
                ]
              }
            }
            """;

        Events event = mapper.readValue(sseJson, Events.class);
        StepDelta stepDelta = assertInstanceOf(StepDelta.class, event);
        ImageAnnotationDelta imgDelta = assertInstanceOf(ImageAnnotationDelta.class, stepDelta.delta());
        assertEquals(DeltaType.IMAGE_ANNOTATION_DELTA, imgDelta.type());
        assertEquals(1, imgDelta.annotations().size());
        UrlCitation citation = assertInstanceOf(UrlCitation.class, imgDelta.annotations().get(0));
        assertEquals("https://example.com/article", citation.url());
        assertEquals("Reference Photo", citation.title());
        assertEquals("https://example.com/photo.jpg", citation.imageUrl());
    }

    @Test
    void testLayeredSvgAndMultiLayerOutputHelpersEndToEnd() throws Exception {
        String svgPayload = Base64.getEncoder().encodeToString("<svg><text>PARIS JAZZ 2026</text></svg>".getBytes(StandardCharsets.UTF_8));
        String pngPayload = Base64.getEncoder().encodeToString("png-preview-bytes".getBytes(StandardCharsets.UTF_8));

        mockServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("""
                {
                  "id": "int_nb3_svg",
                  "model": "gemini-nano-banana-3",
                  "status": "completed",
                  "steps": [
                    {
                      "type": "user_input",
                      "content": [{"type": "text", "text": "Old turn image"}, {"type": "image", "mime_type": "image/png", "data": "%s"}]
                    },
                    {
                      "type": "model_output",
                      "content": [
                        {
                          "type": "image",
                          "mime_type": "image/svg+xml",
                          "data": "%s",
                          "annotations": [
                            {"type": "url_citation", "url": "https://example.com/jazz", "title": "Jazz Poster", "image_url": "https://example.com/jazz.png"}
                          ]
                        },
                        {
                          "type": "image",
                          "mime_type": "image/png",
                          "data": "%s"
                        }
                      ]
                    }
                  ]
                }
                """.formatted(pngPayload, svgPayload, pngPayload)));

        ModelInteractionParams request = ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_NANO_BANANA_3)
            .input("Design a mid-century jazz poster.")
            .generationConfig(GenerationConfig.builder()
                .imageConfig(ImageConfig.svgLayering())
                .build())
            .tools(List.of(new Tool.GoogleSearch("google_search", List.of("web_search", "image_search"))))
            .responseFormat(ImageResponseFormat.builder()
                .aspectRatio(AspectRatio.RATIO_3_4)
                .imageSize(ImageSize.SIZE_2K)
                .build())
            .build();

        Interaction response = client.create(request);

        RecordedRequest recorded = mockServer.takeRequest();
        JsonNode sent = mapper.readTree(recorded.getBody().readUtf8());
        assertEquals("gemini-nano-banana-3", sent.get("model").asString());
        assertEquals("svg_layering", sent.get("generation_config").get("image_config").get("task").asString());
        assertEquals("3:4", sent.get("response_format").get("aspect_ratio").asString());
        assertEquals("2K", sent.get("response_format").get("image_size").asString());

        // outputImages() should return only the 2 model output images in order (ignoring user_input)
        List<ImageContent> images = response.outputImages();
        assertEquals(2, images.size());
        assertTrue(images.get(0).isSvg());
        assertFalse(images.get(1).isSvg());
        assertEquals(ImageContent.IMAGE_SVG_XML, images.get(0).mimeType());
        assertEquals(ImageContent.IMAGE_PNG, images.get(1).mimeType());

        // outputSvg() should extract the SVG content with its grounding citation
        ImageContent svg = response.outputSvg();
        assertNotNull(svg);
        assertEquals("<svg><text>PARIS JAZZ 2026</text></svg>", new String(svg.data(), StandardCharsets.UTF_8));
        UrlCitation citation = assertInstanceOf(UrlCitation.class, svg.annotations().get(0));
        assertEquals("https://example.com/jazz.png", citation.imageUrl());
    }

    @Test
    void testLargeImagePayloadExceedingDefaultJacksonLimit() {
        // 16 MB raw -> ~21.3 MB base64, exceeding Jackson's default 20 MB StreamReadConstraints limit
        byte[] largeImageBytes = new byte[16 * 1024 * 1024];
        largeImageBytes[0] = (byte) 0x89;
        largeImageBytes[largeImageBytes.length - 1] = (byte) 0x42;
        String largeB64 = Base64.getEncoder().encodeToString(largeImageBytes);

        mockServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("""
                {
                  "id": "int_nb3_large",
                  "model": "gemini-nano-banana-3",
                  "status": "completed",
                  "steps": [
                    {
                      "type": "model_output",
                      "content": [
                        {
                          "type": "image",
                          "mime_type": "image/png",
                          "data": "%s"
                        }
                      ]
                    }
                  ]
                }
                """.formatted(largeB64)));

        Interaction response = client.create(ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_NANO_BANANA_3)
            .input("Generate a high-resolution 2K PNG")
            .responseFormat(ImageResponseFormat.builder()
                .mimeType(ImageContent.IMAGE_PNG)
                .imageSize(ImageSize.SIZE_2K)
                .build())
            .build());

        ImageContent img = response.outputImage();
        assertNotNull(img);
        assertEquals(largeImageBytes.length, img.data().length);
        assertEquals((byte) 0x89, img.data()[0]);
        assertEquals((byte) 0x42, img.data()[img.data().length - 1]);
    }
}
