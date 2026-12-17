
package org.ghizlane.ebankservice.controller;

import org.springframework.ai.model.function.FunctionCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
public class McpTestController {

    private final ToolCallbackProvider toolCallbackProvider;

    public McpTestController(ToolCallbackProvider toolCallbackProvider) {
        this.toolCallbackProvider = toolCallbackProvider;
    }

    @GetMapping("/mcp/tools")
    public List<String> getMcpTools() {
        return Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .map(FunctionCallback::getName)
                .toList();
    }
}
