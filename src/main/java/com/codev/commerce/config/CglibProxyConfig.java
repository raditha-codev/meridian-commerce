package com.codev.commerce.config;

import com.codev.commerce.pricing.TaxRateCalculator;
import net.sf.cglib.proxy.Enhancer;
import net.sf.cglib.proxy.MethodInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.atomic.AtomicLong;

@Configuration
public class CglibProxyConfig {

    private static final Logger log = LoggerFactory.getLogger(CglibProxyConfig.class);

    private final AtomicLong taxCalculationInvocations = new AtomicLong(0);

    @Bean
    public TaxRateCalculator taxRateCalculator() {
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(TaxRateCalculator.class);
        enhancer.setCallback((MethodInterceptor) (obj, method, args, proxy) -> {
            if ("applyTax".equals(method.getName())) {
                long startNanos = System.nanoTime();
                try {
                    return proxy.invokeSuper(obj, args);
                } finally {
                    long count = taxCalculationInvocations.incrementAndGet();
                    long elapsedMicros = (System.nanoTime() - startNanos) / 1_000;
                    log.debug("TaxRateCalculator.applyTax invocation #{} completed in {}us", count, elapsedMicros);
                }
            }
            return proxy.invokeSuper(obj, args);
        });
        return (TaxRateCalculator) enhancer.create();
    }

    public long getTaxCalculationInvocations() {
        return taxCalculationInvocations.get();
    }
}
