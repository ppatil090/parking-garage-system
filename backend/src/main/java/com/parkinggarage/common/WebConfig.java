package com.parkinggarage.common;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.layout.SpotStatus;
import com.parkinggarage.payment.PaymentStatus;
import java.util.Locale;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.type.LogicalType;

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

    /** JSON only. The API page brings a YAML library, and Spring would then read and write YAML everywhere. */
    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder converters) {
        converters.configureMessageConvertersList(all -> all.removeIf(
                c -> c.getSupportedMediaTypes().contains(MediaType.APPLICATION_YAML)));
    }

    /** Text must be sent as text, so that {"name": true} does not make a floor called "true". */
    @Bean
    JsonMapperBuilderCustomizer textIsText() {
        return json -> json.withCoercionConfig(LogicalType.Textual, text -> text
                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail));
    }
}
