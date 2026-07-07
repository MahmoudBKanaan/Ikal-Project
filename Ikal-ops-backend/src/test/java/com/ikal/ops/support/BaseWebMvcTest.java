package com.ikal.ops.support;

import com.ikal.ops.common.context.RequestContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.slf4j.MDC;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@Tag("web")
public abstract class BaseWebMvcTest extends BaseUnitTest {

    @AfterEach
    void clearRequestState() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    protected MockMvc standaloneMockMvc(Object controller, Object... controllerAdvice) {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(controllerAdvice)
                .setValidator(validator)
                .build();
    }
}
