package com.buildrun.jbank.filter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

@Configuration
public class FilterConfig {
    private final IpFilter ipFilter;

    public FilterConfig(IpFilter ipFilter) {
        this.ipFilter = ipFilter;
    }

    @Bean
    public FilterRegistrationBean<IpFilter> filterFilterRegistrationBean(){
        var registrationBean = new FilterRegistrationBean<IpFilter>();
        registrationBean.setFilter(ipFilter);
        registrationBean.setOrder(0);
        return registrationBean;
    }
}
