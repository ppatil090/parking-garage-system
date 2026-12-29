package com.parkinggarage.common;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.layout.SpotStatus;
import com.parkinggarage.payment.PaymentStatus;
import java.util.Locale;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** Lets web addresses use the same words as the JSON, such as ?status=available. */
    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, SpotStatus.class, SpotStatus::of);
        registry.addConverter(String.class, PaymentStatus.class, PaymentStatus::of);
        registry.addConverter(String.class, AuditAction.class,
                text -> AuditAction.valueOf(text.toUpperCase(Locale.ROOT)));
    }
}
