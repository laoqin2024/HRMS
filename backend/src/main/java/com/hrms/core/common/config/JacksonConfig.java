package com.hrms.core.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

/**
 * Jackson 配置
 * 
 * 功能：
 * - 提供全局 ObjectMapper Bean
 * - 注册 JavaTimeModule（如果存在，使用反射避免编译期依赖）
 * - 关闭 WRITE_DATES_AS_TIMESTAMPS（避免日期序列化为数组）
 * 
 * @author HRMS Team
 * @since 1.0.0
 */
@Configuration
public class JacksonConfig {

    private static final Logger log = LoggerFactory.getLogger(JacksonConfig.class);

    /**
     * 全局 ObjectMapper Bean
     * 
     * 策略：
     * 1. 优先使用 Jackson2ObjectMapperBuilder（Spring Boot 默认配置）
     * 2. 如果 builder 不可用，fallback 到 new ObjectMapper()
     * 3. 尝试注册 JavaTimeModule（反射方式，避免编译期依赖）
     * 4. 关闭 WRITE_DATES_AS_TIMESTAMPS（日期序列化为字符串而非数组）
     * 
     * @param builder Jackson2ObjectMapperBuilder（Spring Boot 自动注入）
     * @return ObjectMapper
     */
    @Bean
    public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
        ObjectMapper objectMapper;
        
        try {
            // 优先使用 Spring Boot 的 Jackson2ObjectMapperBuilder
            objectMapper = builder.build();
            log.info("[JacksonConfig] ObjectMapper created via Jackson2ObjectMapperBuilder");
        } catch (Exception e) {
            // Fallback: 直接创建 ObjectMapper
            objectMapper = new ObjectMapper();
            log.warn("[JacksonConfig] Jackson2ObjectMapperBuilder not available, fallback to new ObjectMapper()");
        }
        
        // 关闭 WRITE_DATES_AS_TIMESTAMPS（日期序列化为字符串而非数组）
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        
        // 尝试注册 JavaTimeModule（反射方式，避免编译期依赖）
        registerJavaTimeModule(objectMapper);
        
        return objectMapper;
    }

    /**
     * 注册 JavaTimeModule（反射方式，避免编译期依赖）
     * 
     * 如果 com.fasterxml.jackson.datatype.jsr310.JavaTimeModule 类存在，则注册；
     * 如果不存在，不报错，确保编译通过。
     * 
     * @param objectMapper ObjectMapper 实例
     */
    private void registerJavaTimeModule(ObjectMapper objectMapper) {
        try {
            // 反射加载 JavaTimeModule 类
            Class<?> javaTimeModuleClass = Class.forName("com.fasterxml.jackson.datatype.jsr310.JavaTimeModule");
            
            // 反射创建 JavaTimeModule 实例
            Object javaTimeModule = javaTimeModuleClass.getDeclaredConstructor().newInstance();
            
            // 反射调用 objectMapper.registerModule(javaTimeModule)
            objectMapper.registerModule((com.fasterxml.jackson.databind.Module) javaTimeModule);
            
            log.info("[JacksonConfig] JavaTimeModule registered successfully (Java 8 Date/Time support enabled)");
            
        } catch (ClassNotFoundException e) {
            // JavaTimeModule 类不存在，跳过注册（不影响编译）
            log.warn("[JacksonConfig] JavaTimeModule not found, skipping registration (jackson-datatype-jsr310 not in classpath)");
        } catch (Exception e) {
            // 其他异常，记录日志但不中断启动
            log.warn("[JacksonConfig] Failed to register JavaTimeModule: {}", e.getMessage());
        }
    }
}
