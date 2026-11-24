package com.sockbrand.modules.mp.controller;

import com.sockbrand.modules.mp.service.MpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class MpCallbackController {

    private final MpService mpService;

    @GetMapping(value = "/admin-api/mp/open/{appId}", produces = MediaType.TEXT_PLAIN_VALUE)
    public String verify(@PathVariable String appId,
                         @RequestParam(required = false) String signature,
                         @RequestParam(required = false) String timestamp,
                         @RequestParam(required = false) String nonce,
                         @RequestParam(required = false) String echostr) {
        return mpService.verifyCallback(appId, signature, timestamp, nonce, echostr);
    }

    @PostMapping(value = "/admin-api/mp/open/{appId}", produces = MediaType.TEXT_PLAIN_VALUE)
    public String receive(@PathVariable String appId,
                          @RequestParam(required = false) String signature,
                          @RequestParam(required = false) String timestamp,
                          @RequestParam(required = false) String nonce,
                          @RequestBody(required = false) String body) {
        return mpService.receiveCallback(appId, signature, timestamp, nonce, body);
    }

    @GetMapping(value = "/api/v1/open/mp/{appId}", produces = MediaType.TEXT_PLAIN_VALUE)
    public String verifyV1(@PathVariable String appId,
                           @RequestParam(required = false) String signature,
                           @RequestParam(required = false) String timestamp,
                           @RequestParam(required = false) String nonce,
                           @RequestParam(required = false) String echostr) {
        return mpService.verifyCallback(appId, signature, timestamp, nonce, echostr);
    }

    @PostMapping(value = "/api/v1/open/mp/{appId}", produces = MediaType.TEXT_PLAIN_VALUE)
    public String receiveV1(@PathVariable String appId,
                            @RequestParam(required = false) String signature,
                            @RequestParam(required = false) String timestamp,
                            @RequestParam(required = false) String nonce,
                            @RequestBody(required = false) String body) {
        return mpService.receiveCallback(appId, signature, timestamp, nonce, body);
    }
}
