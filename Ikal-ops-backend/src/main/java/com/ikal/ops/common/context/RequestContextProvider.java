package com.ikal.ops.common.context;

import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class RequestContextProvider {

    public Optional<RequestContext> current() {
        return RequestContextHolder.get();
    }
}
