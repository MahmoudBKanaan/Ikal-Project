package com.ikal.ops.purchasing.api;

import static org.assertj.core.api.Assertions.assertThat;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag("architecture") class PurchasingApiContractTest {
    private record Route(String method,Class<? extends Annotation> mapping,String path,boolean idempotent){}
    @Test void exposesAllCanonicalKbPurchasingOperations(){assertThat(PurchasingController.class.getAnnotation(RequestMapping.class).value()).containsExactly("/api/v1/purchasing");List.of(
            new Route("searchPurchasingItems",GetMapping.class,"/items",false),new Route("searchPurchasingInventoryDestinations",GetMapping.class,"/inventory-destinations",false),
            new Route("searchSuppliers",GetMapping.class,"/suppliers",false),new Route("createSupplier",PostMapping.class,"/suppliers",true),new Route("getSupplier",GetMapping.class,"/suppliers/{id}",false),new Route("updateSupplier",PatchMapping.class,"/suppliers/{id}",true),
            new Route("searchPurchaseOrders",GetMapping.class,"/orders",false),new Route("createPurchaseOrder",PostMapping.class,"/orders",true),new Route("getPurchaseOrder",GetMapping.class,"/orders/{id}",false),new Route("updatePurchaseOrder",PatchMapping.class,"/orders/{id}",true),new Route("submitPurchaseOrder",PostMapping.class,"/orders/{id}/submit",true),new Route("approvePurchaseOrder",PostMapping.class,"/orders/{id}/approve",true),new Route("cancelPurchaseOrder",PostMapping.class,"/orders/{id}/cancel",true),
            new Route("searchGoodsReceipts",GetMapping.class,"/receipts",false),new Route("receiveGoods",PostMapping.class,"/orders/{id}/receipts",true),new Route("getGoodsReceipt",GetMapping.class,"/receipts/{id}",false)).forEach(PurchasingApiContractTest::assertRoute);}
    private static void assertRoute(Route route){Method method=Arrays.stream(PurchasingController.class.getDeclaredMethods()).filter(v->v.getName().equals(route.method())).findFirst().orElseThrow();assertThat(path(method,route.mapping())).containsExactly(route.path());assertThat(method.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasAuthority('purchasing.manage')");if(route.idempotent())assertThat(Arrays.stream(method.getParameterAnnotations()).flatMap(Arrays::stream).filter(RequestHeader.class::isInstance).map(RequestHeader.class::cast).anyMatch(v->v.value().equals("Idempotency-Key"))).isTrue();}
    private static String[] path(Method method,Class<? extends Annotation> type){Annotation mapping=method.getAnnotation(type);if(mapping instanceof GetMapping v)return v.value();if(mapping instanceof PostMapping v)return v.value();if(mapping instanceof PatchMapping v)return v.value();throw new AssertionError();}
}
