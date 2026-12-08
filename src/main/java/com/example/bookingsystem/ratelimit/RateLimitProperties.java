package com.example.bookingsystem.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;
    private int loginLimit = 10;
    private int registerLimit = 5;
    private int publicBookingLimit = 10;
    private int generalLimit = 300;
}