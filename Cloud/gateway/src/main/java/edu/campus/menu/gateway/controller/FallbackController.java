package edu.campus.menu.gateway.controller;


import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * 熔断降级控制器
 * 当后端服务熔断或不可用时，网关把请求转发到这里的接口
 * */

@Slf4j
@RestController
public class FallbackController
{
    //requestMapping 共享映射  返回json
    @RequestMapping(value = "/fallback/auth", produces = MediaType.APPLICATION_JSON_VALUE)
    //mono一个异步的、最多包含一个元素的数据流
    public Mono<Map<String,Object>> authFallback()
    {
        log.warn("Auth service circuit breaker opened, returning fallback");
        Map<String, Object> body = new HashMap<>();
        body.put("code", 5000);
        body.put("msg", "认证服务暂时不可用，请稍后再试");
        body.put("data", null);
        //just将已经存在，确定的值包装成响应流
        return Mono.just(body);
    }

    @RequestMapping(value = "/fallback/default", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<Map<String, Object>> defaultFallback() {
        log.warn("Downstream service unavailable");
        Map<String, Object> body = new HashMap<>();
        body.put("code", 5000);
        body.put("msg", "服务暂时不可用，请稍后再试");
        body.put("data", null);
        return Mono.just(body);
    }

}
