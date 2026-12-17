
package org.ghizlane.ebankservice.config;

import org.ghizlane.ebankservice.tools.BankAccountMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpServerConfig {

    @Bean
    public ToolCallbackProvider bankAccountTools(
            BankAccountMcpTools bankAccountMcpTools) {

        return MethodToolCallbackProvider.builder()
                .toolObjects(bankAccountMcpTools)
                .build();
    }
}

