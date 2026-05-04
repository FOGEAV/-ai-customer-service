package com.example.aicustomer.service.mcp;

import java.lang.annotation.*;

/**
 * MCP 工具参数注解
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface McpParam {
    /**
     * 参数名称
     */
    String name();

    /**
     * 参数描述
     */
    String description() default "";

    /**
     * 是否必填
     */
    boolean required() default true;
}
