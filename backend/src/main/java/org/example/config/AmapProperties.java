package org.example.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "amap.web-service")
public class AmapProperties {
    private String baseUrl = "https://restapi.amap.com/v5";
    private String key;
    private int defaultRadius = 5000;
    private String defaultKeywords = "";
    private String defaultTypes = "050500|050600|050700";
    private String foodTypes = "050100|050200|050300|050400";
    private int PageSize = 25;
    private int PageNum = 1;
    private int maxResults = 100;
    private int connectTimeoutSeconds = 3;
    private int requestTimeoutSeconds = 8;
}
