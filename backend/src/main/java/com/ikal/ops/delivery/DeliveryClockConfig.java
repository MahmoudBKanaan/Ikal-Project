package com.ikal.ops.delivery;

import com.ikal.ops.common.time.AdjustableBusinessClock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class DeliveryClockConfig {
    @Bean
    AdjustableBusinessClock deliveryClock() {
        return new AdjustableBusinessClock();
    }
}
