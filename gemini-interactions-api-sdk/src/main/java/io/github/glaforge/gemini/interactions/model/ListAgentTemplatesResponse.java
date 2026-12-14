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

package io.github.glaforge.gemini.interactions.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Response message for listing AgentTemplates.
 *
 * @param agentTemplates The list of agent templates (each populated with its latest version).
 * @param nextPageToken  A token to retrieve the next page of results.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ListAgentTemplatesResponse(
    @JsonProperty("agent_templates") List<AgentTemplate> agentTemplates,
    @JsonProperty("next_page_token") String nextPageToken
) {}
