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

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.List;
import java.util.Map;

/**
 * Represents a tool definition that a custom Agent can use.
 */
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXISTING_PROPERTY,
    property = "type",
    visible = true
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = AgentTool.GoogleSearch.class, name = "google_search"),
    @JsonSubTypes.Type(value = AgentTool.CodeExecution.class, name = "code_execution"),
    @JsonSubTypes.Type(value = AgentTool.UrlContext.class, name = "url_context"),
    @JsonSubTypes.Type(value = AgentTool.McpServer.class, name = "mcp_server")
})
public sealed interface AgentTool permits
    AgentTool.GoogleSearch,
    AgentTool.CodeExecution,
    AgentTool.UrlContext,
    AgentTool.McpServer {

    /**
     * Returns the type of the tool.
     *
     * @return The tool type.
     */
    String type();

    /**
     * Agent tool definition for Google Search.
     *
     * @param type        The type of tool (must be "google_search").
     * @param searchTypes The types of search grounding to enable (e.g. "enterprise_web_search").
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GoogleSearch(
        String type,
        @JsonProperty("search_types") List<String> searchTypes
    ) implements AgentTool {
        /**
         * Creates a new GoogleSearch tool.
         */
        public GoogleSearch() {
            this("google_search", null);
        }
    }

    /**
     * Agent tool definition for Code Execution.
     *
     * @param type The type of tool (must be "code_execution").
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record CodeExecution(
        String type
    ) implements AgentTool {
        /**
         * Creates a new CodeExecution tool.
         */
        public CodeExecution() {
            this("code_execution");
        }
    }

    /**
     * Agent tool definition for URL Context.
     *
     * @param type The type of tool (must be "url_context").
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record UrlContext(
        String type
    ) implements AgentTool {
        /**
         * Creates a new UrlContext tool.
         */
        public UrlContext() {
            this("url_context");
        }
    }

    /**
     * Agent tool definition for an MCP Server.
     *
     * @param type         The type of tool (must be "mcp_server").
     * @param name         The name of the MCP server.
     * @param url          The URL of the MCP server.
     * @param headers      Headers for the MCP server connection.
     * @param allowedTools List of allowed tools on the server.
     * @param credential   Optional server-managed credential ID for authenticating with the MCP server.
     * @param deferLoading If true, loading of tools exposed by this MCP server is deferred.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record McpServer(
        String type,
        String name,
        String url,
        Map<String, String> headers,
        @JsonProperty("allowed_tools") List<Tool.AllowedTools> allowedTools,
        String credential,
        @JsonProperty("defer_loading") Boolean deferLoading
    ) implements AgentTool {
        /** Compact constructor defaulting {@code type} to {@code "mcp_server"}. */
        public McpServer {
            if (type == null) {
                type = "mcp_server";
            }
        }

        /**
         * Backward-compatible constructor without deferLoading.
         *
         * @param type         The type of tool (must be "mcp_server").
         * @param name         The name of the MCP server.
         * @param url          The URL of the MCP server.
         * @param headers      Headers for the MCP server connection.
         * @param allowedTools List of allowed tools on the server.
         * @param credential   Optional server-managed credential ID.
         */
        public McpServer(
            String type,
            String name,
            String url,
            Map<String, String> headers,
            List<Tool.AllowedTools> allowedTools,
            String credential
        ) {
            this(type, name, url, headers, allowedTools, credential, null);
        }

        /**
         * Backward-compatible constructor without credential and deferLoading.
         *
         * @param type         The type of tool (must be "mcp_server").
         * @param name         The name of the MCP server.
         * @param url          The URL of the MCP server.
         * @param headers      Headers for the MCP server connection.
         * @param allowedTools List of allowed tools on the server.
         */
        public McpServer(
            String type,
            String name,
            String url,
            Map<String, String> headers,
            List<Tool.AllowedTools> allowedTools
        ) {
            this(type, name, url, headers, allowedTools, null, null);
        }

        /**
         * Creates a new McpServer tool.
         *
         * @param name The name of the MCP server.
         * @param url  The URL of the MCP server.
         */
        public McpServer(String name, String url) {
            this("mcp_server", name, url, null, null, null, null);
        }

        /**
         * Creates a new McpServer tool with a credential reference.
         *
         * @param name       The name of the MCP server.
         * @param url        The URL of the MCP server.
         * @param credential The server-managed credential ID.
         */
        public McpServer(String name, String url, String credential) {
            this("mcp_server", name, url, null, null, credential, null);
        }

        /**
         * Returns a new builder for {@link McpServer}.
         *
         * @return A new builder for {@link McpServer}.
         */
        public static Builder builder() {
            return new Builder();
        }

        /** Builder for {@link McpServer}. */
        public static class Builder {
            private String type = "mcp_server";
            private String name;
            private String url;
            private Map<String, String> headers;
            private List<Tool.AllowedTools> allowedTools;
            private String credential;
            private Boolean deferLoading;

            /** Creates a new Builder. */
            public Builder() {}

            /**
             * Sets the tool type.
             *
             * @param type The tool type.
             * @return This builder.
             */
            public Builder type(String type) {
                this.type = type;
                return this;
            }

            /**
             * Sets the MCP server name.
             *
             * @param name The name of the MCP server.
             * @return This builder.
             */
            public Builder name(String name) {
                this.name = name;
                return this;
            }

            /**
             * Sets the MCP server URL.
             *
             * @param url The URL of the MCP server.
             * @return This builder.
             */
            public Builder url(String url) {
                this.url = url;
                return this;
            }

            /**
             * Sets the headers for the MCP server connection.
             *
             * @param headers The headers map.
             * @return This builder.
             */
            public Builder headers(Map<String, String> headers) {
                this.headers = headers;
                return this;
            }

            /**
             * Sets the allowed tools on the MCP server.
             *
             * @param allowedTools The allowed tools list.
             * @return This builder.
             */
            public Builder allowedTools(List<Tool.AllowedTools> allowedTools) {
                this.allowedTools = allowedTools;
                return this;
            }

            /**
             * Sets the server-managed credential ID.
             *
             * @param credential The credential ID.
             * @return This builder.
             */
            public Builder credential(String credential) {
                this.credential = credential;
                return this;
            }

            /**
             * Sets whether loading of tools exposed by this MCP server is deferred.
             *
             * @param deferLoading {@code true} to defer loading of this MCP server's tools.
             * @return This builder.
             */
            public Builder deferLoading(Boolean deferLoading) {
                this.deferLoading = deferLoading;
                return this;
            }

            /**
             * Builds the {@link McpServer}.
             *
             * @return A new {@link McpServer} instance.
             */
            public McpServer build() {
                return new McpServer(type, name, url, headers, allowedTools, credential, deferLoading);
            }
        }
    }
}
