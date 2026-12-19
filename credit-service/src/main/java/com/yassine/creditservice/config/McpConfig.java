package com.yassine.creditservice.config;
import com.yassine.creditservice.mcp.CreditMcpService;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
/**
 * @author pc
 **/
@Configuration
public class McpConfig {

    @Bean
    public ToolCallbackProvider creditTools(CreditMcpService creditMcpService) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(creditMcpService)
                .build();
    }
}