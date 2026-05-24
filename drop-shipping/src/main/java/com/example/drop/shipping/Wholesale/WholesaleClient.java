package com.example.drop.shipping.Wholesale;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

@Component
public class WholesaleClient {
    private final RestTemplate rest = new RestTemplate();
    private final String root = "https://pmaier.eu.pythonanywhere.com/wss";

    public Map getProduct(String productId) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(root).path("/product/").path(productId).toUriString();
            @SuppressWarnings("unchecked")
            Map map = rest.getForObject(url, Map.class);
            return map;
        } catch (Exception e) {
            return null;
        }
    }
}
