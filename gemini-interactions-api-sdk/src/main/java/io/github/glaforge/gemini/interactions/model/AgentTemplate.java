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
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

/**
 * Reusable, versioned definition of an agent.
 *
 * @param id                User-provided ID on create (e.g. "video-agent"); returned with version suffix (e.g. "video-agent@v1").
 * @param baseAgent         The base agent to extend.
 * @param systemInstruction System instruction for the agent template.
 * @param environment       Environment definition for agents created from this template.
 * @param tools             The tools available to agents created from this template.
 * @param description       Template description for developers.
 * @param createTime        Output only. Timestamp when this template version was created.
 * @param agentConfig       Configuration parameters for the agent template.
 * @param fromAgent         Input only. ID of an existing agent to snapshot into a new template on create.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record AgentTemplate(
    String id,
    @JsonProperty("base_agent") String baseAgent,
    @JsonProperty("system_instruction") String systemInstruction,
    EnvironmentConfig environment,
    List<AgentTool> tools,
    String description,
    @JsonProperty("create_time") Instant createTime,
    @JsonProperty("agent_config") Config.AgentConfig agentConfig,
    @JsonProperty("from_agent") String fromAgent
) {
    /**
     * Creates a new Builder for {@link AgentTemplate}.
     *
     * @return AgentTemplate builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for {@link AgentTemplate}.
     */
    public static class Builder {
        private String id;
        private String baseAgent;
        private String systemInstruction;
        private EnvironmentConfig environment;
        private List<AgentTool> tools;
        private String description;
        private Instant createTime;
        private Config.AgentConfig agentConfig;
        private String fromAgent;

        /** Creates a new Builder. */
        public Builder() {}

        /**
         * Sets the template ID.
         *
         * @param id The template ID (e.g. "video-agent").
         * @return This builder.
         */
        public Builder id(String id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the base agent to extend.
         *
         * @param baseAgent The base agent.
         * @return This builder.
         */
        public Builder baseAgent(String baseAgent) {
            this.baseAgent = baseAgent;
            return this;
        }

        /**
         * Sets the system instruction for the agent template.
         *
         * @param systemInstruction The system instruction.
         * @return This builder.
         */
        public Builder systemInstruction(String systemInstruction) {
            this.systemInstruction = systemInstruction;
            return this;
        }

        /**
         * Sets the environment definition for agents created from this template.
         *
         * @param environment The environment configuration.
         * @return This builder.
         */
        public Builder environment(EnvironmentConfig environment) {
            this.environment = environment;
            return this;
        }

        /**
         * Sets the tools list.
         *
         * @param tools The tools list.
         * @return This builder.
         */
        public Builder tools(List<AgentTool> tools) {
            this.tools = tools;
            return this;
        }

        /**
         * Sets the tools array.
         *
         * @param tools The tools.
         * @return This builder.
         */
        public Builder tools(AgentTool... tools) {
            this.tools = tools != null ? List.of(tools) : null;
            return this;
        }

        /**
         * Sets the template description.
         *
         * @param description The template description.
         * @return This builder.
         */
        public Builder description(String description) {
            this.description = description;
            return this;
        }

        /**
         * Sets the creation timestamp.
         *
         * @param createTime The creation timestamp.
         * @return This builder.
         */
        public Builder createTime(Instant createTime) {
            this.createTime = createTime;
            return this;
        }

        /**
         * Sets the agent configuration parameters.
         *
         * @param agentConfig The agent configuration.
         * @return This builder.
         */
        public Builder agentConfig(Config.AgentConfig agentConfig) {
            this.agentConfig = agentConfig;
            return this;
        }

        /**
         * Sets the ID of an existing agent to snapshot into this template on create.
         *
         * @param fromAgent The source agent ID.
         * @return This builder.
         */
        public Builder fromAgent(String fromAgent) {
            this.fromAgent = fromAgent;
            return this;
        }

        /**
         * Builds the {@link AgentTemplate}.
         *
         * @return The AgentTemplate.
         */
        public AgentTemplate build() {
            return new AgentTemplate(
                id,
                baseAgent,
                systemInstruction,
                environment,
                tools,
                description,
                createTime,
                agentConfig,
                fromAgent
            );
        }
    }
}
