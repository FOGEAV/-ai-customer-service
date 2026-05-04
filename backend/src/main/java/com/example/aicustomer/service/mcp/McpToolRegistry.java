package com.example.aicustomer.service.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MCP 工具注册中心
 */
@Slf4j
@Component
public class McpToolRegistry {

    private final Map<String, ToolDefinition> tools = new ConcurrentHashMap<>();
    private final Map<String, Object> toolInstances = new ConcurrentHashMap<>();

    /**
     * 注册工具
     */
    public void registerTool(Object instance) {
        Class<?> clazz = instance.getClass();
        String instanceName = clazz.getSimpleName();

        for (Method method : clazz.getDeclaredMethods()) {
            McpTool annotation = method.getAnnotation(McpTool.class);
            if (annotation != null) {
                String toolName = annotation.name();
                String description = annotation.description();

                // 解析参数
                List<ParameterDefinition> params = parseParameters(method);

                ToolDefinition definition = new ToolDefinition(
                        toolName,
                        description,
                        params,
                        method,
                        instance
                );

                tools.put(toolName, definition);
                toolInstances.put(toolName, instance);
                log.info("Registered MCP tool: {}", toolName);
            }
        }
    }

    /**
     * 获取工具定义
     */
    public ToolDefinition getTool(String name) {
        return tools.get(name);
    }

    /**
     * 获取所有工具
     */
    public List<ToolDefinition> getAllTools() {
        return new ArrayList<>(tools.values());
    }

    /**
     * 执行工具
     */
    public Object executeTool(String name, Map<String, Object> args) throws Exception {
        ToolDefinition definition = tools.get(name);
        if (definition == null) {
            throw new IllegalArgumentException("Tool not found: " + name);
        }

        Method method = definition.getMethod();
        Object instance = definition.getInstance();

        // 构建参数
        Object[] paramValues = buildParamValues(method, args);

        // 执行
        return method.invoke(instance, paramValues);
    }

    private List<ParameterDefinition> parseParameters(Method method) {
        List<ParameterDefinition> params = new ArrayList<>();
        Parameter[] parameters = method.getParameters();

        for (Parameter param : parameters) {
            McpParam annotation = param.getAnnotation(McpParam.class);
            if (annotation != null) {
                params.add(new ParameterDefinition(
                        annotation.name(),
                        annotation.description(),
                        annotation.required(),
                        param.getType()
                ));
            }
        }

        return params;
    }

    private Object[] buildParamValues(Method method, Map<String, Object> args) {
        Parameter[] parameters = method.getParameters();
        Object[] values = new Object[parameters.length];

        for (int i = 0; i < parameters.length; i++) {
            Parameter param = parameters[i];
            McpParam annotation = param.getAnnotation(McpParam.class);

            if (annotation != null) {
                Object value = args.get(annotation.name());
                if (value == null && annotation.required()) {
                    throw new IllegalArgumentException("Missing required parameter: " + annotation.name());
                }
                values[i] = convertValue(value, param.getType());
            }
        }

        return values;
    }

    private Object convertValue(Object value, Class<?> type) {
        if (value == null) return null;

        String strValue = value.toString();
        if (type == String.class) return strValue;
        if (type == Long.class || type == long.class) return Long.parseLong(strValue);
        if (type == Integer.class || type == int.class) return Integer.parseInt(strValue);
        if (type == Double.class || type == double.class) return Double.parseDouble(strValue);
        if (type == Boolean.class || type == boolean.class) return Boolean.parseBoolean(strValue);

        return value;
    }

    /**
     * 工具定义
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class ToolDefinition {
        private String name;
        private String description;
        private List<ParameterDefinition> parameters;
        private Method method;
        private Object instance;
    }

    /**
     * 参数定义
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class ParameterDefinition {
        private String name;
        private String description;
        private boolean required;
        private Class<?> type;
    }
}
