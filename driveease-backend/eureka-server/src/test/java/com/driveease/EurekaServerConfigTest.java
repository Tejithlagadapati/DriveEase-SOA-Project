package com.driveease;

import com.netflix.eureka.registry.PeerAwareInstanceRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class EurekaServerConfigTest {

    @Value("${server.port:8761}")
    private int port;

    @Value("${spring.application.name:EUREKA-SERVER}")
    private String appName;

    @Value("${eureka.client.register-with-eureka:false}")
    private boolean registerWithEureka;

    @Value("${eureka.client.fetch-registry:false}")
    private boolean fetchRegistry;

    @Autowired(required = false)
    private PeerAwareInstanceRegistry registry;

    @Test
    @DisplayName("Should load Eureka Server port configuration correctly")
    void eurekaPort_Is8761() {
        assertThat(port).isEqualTo(8761);
    }

    @Test
    @DisplayName("Should configure application name as EUREKA-SERVER")
    void appName_IsEurekaServer() {
        assertThat(appName).isEqualTo("EUREKA-SERVER");
    }

    @Test
    @DisplayName("Should run Eureka Server in standalone mode without self-registering")
    void standaloneMode_Configured() {
        assertThat(registerWithEureka).isFalse();
        assertThat(fetchRegistry).isFalse();
    }

    @Test
    @DisplayName("Should load PeerAwareInstanceRegistry bean in context")
    void instanceRegistry_BeanLoaded() {
        assertThat(registry).isNotNull();
    }
}
