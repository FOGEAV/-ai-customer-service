package com.example.aicustomer.service.mcp;

import java.lang.annotation.*;

/**
 * MCP 工具注解
 * 用于标记方法为 MCP 工具
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface McpTool {
    /**
     * 工具名称
     */
    String name();

    /**
     * 工具描述
     */
    String description() default "";

    /**
     * 参数描述
     */
    McpParam[] params() default {};
}
