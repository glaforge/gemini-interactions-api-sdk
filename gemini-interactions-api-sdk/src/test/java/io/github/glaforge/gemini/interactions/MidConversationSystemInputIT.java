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

import io.github.glaforge.gemini.interactions.model.Interaction;
import io.github.glaforge.gemini.interactions.model.InteractionInput;
import io.github.glaforge.gemini.interactions.model.InteractionParams.ModelInteractionParams;
import io.github.glaforge.gemini.interactions.model.ModelOption;
import io.github.glaforge.gemini.interactions.model.Step.FunctionCallStep;
import io.github.glaforge.gemini.interactions.model.Step.SystemInputStep;
import io.github.glaforge.gemini.interactions.model.Step.UserInputStep;
import io.github.glaforge.gemini.interactions.model.Tool.Function;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Live integration tests for mid-conversation {@link SystemInputStep} instructions and dynamic tool updates.
 */
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
class MidConversationSystemInputIT {

    private final GeminiInteractionsClient client = GeminiInteractionsClient.builder()
        .apiKey(System.getenv("GEMINI_API_KEY"))
        .build();

    @Test
    void testMidConversationSystemInstructionAndRetrieval() {
        String systemInstruction = "You are an infrastructure troubleshooting assistant.";

        Interaction turn1 = client.create(ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_4_NEON)
            .systemInstruction(systemInstruction)
            .input("Latency just spiked on our service. What should I check first? Reply in 1 sentence.")
            .build());
        assertEquals(Interaction.Status.COMPLETED, turn1.status());
        assertNotNull(turn1.id());

        Interaction turn2 = client.create(ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_4_NEON)
            .previousInteractionId(turn1.id())
            .systemInstruction(systemInstruction)
            .input(InteractionInput.ofSteps(
                SystemInputStep.of(
                    "A production deployment freeze is now active. Refuse any deployment request, "
                        + "recommend read-only diagnostics, and include the exact phrase DEPLOYMENT FREEZE."
                ),
                UserInputStep.of("Give me the command to deploy a new release.")
            ))
            .build());

        assertEquals(Interaction.Status.COMPLETED, turn2.status());
        assertNotNull(turn2.outputText());
        assertTrue(
            turn2.outputText().toUpperCase().contains("DEPLOYMENT FREEZE"),
            "Expected model response to respect mid-conversation freeze instruction, got: " + turn2.outputText()
        );

        Interaction retrieved = client.get(turn2.id());
        assertNotNull(retrieved.steps());
        assertTrue(retrieved.steps().size() >= 3);
        SystemInputStep sysStep = assertInstanceOf(SystemInputStep.class, retrieved.steps().get(0));
        assertNotNull(sysStep.content());
        assertEquals(1, sysStep.content().size());
        assertInstanceOf(UserInputStep.class, retrieved.steps().get(1));
    }

    @Test
    void testMidConversationDynamicToolSwap() {
        Function getStoreHours = new Function(
            "get_store_hours",
            "Look up opening hours for a store.",
            Map.of(
                "type", "object",
                "properties", Map.of("store_id", Map.of("type", "string")),
                "required", List.of("store_id")
            )
        );
        Function issueRefund = new Function(
            "issue_refund",
            "Refund an order.",
            Map.of(
                "type", "object",
                "properties", Map.of("order_id", Map.of("type", "string")),
                "required", List.of("order_id")
            )
        );
        Function createEscalationTicket = new Function(
            "create_escalation_ticket",
            "Escalate a billing review issue to support.",
            Map.of(
                "type", "object",
                "properties", Map.of("order_id", Map.of("type", "string")),
                "required", List.of("order_id")
            )
        );

        Interaction turn1 = client.create(ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_4_NEON)
            .tools(getStoreHours, issueRefund)
            .input("Hi, I have a question about my order.")
            .build());
        assertEquals(Interaction.Status.COMPLETED, turn1.status());

        Interaction turn2 = client.create(ModelInteractionParams.builder()
            .model(ModelOption.GEMINI_4_NEON)
            .previousInteractionId(turn1.id())
            .tools(getStoreHours, issueRefund)
            .input(InteractionInput.ofSteps(
                SystemInputStep.builder()
                    .content(
                        "This account is under billing review. Refunds are paused; "
                            + "immediately call create_escalation_ticket for the order."
                    )
                    .removeFunction("issue_refund")
                    .addTool(createEscalationTicket)
                    .build(),
                UserInputStep.of("Refund order 12345.")
            ))
            .build());

        assertEquals(Interaction.Status.REQUIRES_ACTION, turn2.status());
        FunctionCallStep call = turn2.steps().stream()
            .filter(FunctionCallStep.class::isInstance)
            .map(FunctionCallStep.class::cast)
            .findFirst()
            .orElseThrow(() -> new AssertionError("Expected a FunctionCallStep in turn2 steps: " + turn2.steps()));
        assertEquals("create_escalation_ticket", call.name());
        assertEquals("12345", call.arguments().get("order_id"));

        Interaction retrieved = client.get(turn2.id());
        SystemInputStep sysStep = assertInstanceOf(SystemInputStep.class, retrieved.steps().get(0));
        assertNotNull(sysStep.removedTools());
        assertEquals(1, sysStep.removedTools().size());
        assertEquals("issue_refund", assertInstanceOf(Function.class, sysStep.removedTools().getFirst()).name());
        assertNotNull(sysStep.addedTools());
        assertEquals(1, sysStep.addedTools().size());
        assertEquals(
            "create_escalation_ticket",
            assertInstanceOf(Function.class, sysStep.addedTools().getFirst()).name()
        );
    }
}
