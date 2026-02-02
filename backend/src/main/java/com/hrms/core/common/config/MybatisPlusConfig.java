package com.hrms.core.common.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置
 * 
 * 功能：
 * - 注册分页插件（PaginationInnerInterceptor）
 * - 确保分页查询时自动执行 COUNT 查询
 * - 设置分页安全限制
 * 
 * @author HRMS Team
 * @since 1.0.0
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * MyBatis-Plus 拦截器
     * 
     * 注册分页插件，确保 Page.total 正常返回
     * 
     * @return MybatisPlusInterceptor
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        
        // 分页插件（MySQL）
        PaginationInnerInterceptor paginationInterceptor = new PaginationInnerInterceptor(DbType.MYSQL);
        
        // 单页最大限制（防止恶意查询）
        paginationInterceptor.setMaxLimit(500L);
        
        // 溢出总页数后不进行处理（返回空列表）
        paginationInterceptor.setOverflow(false);
        
        // 注册分页插件
        interceptor.addInnerInterceptor(paginationInterceptor);
        
        return interceptor;
    }
}
