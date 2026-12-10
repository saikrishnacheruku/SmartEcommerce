package com.saikrishna.smartshop;

import com.saikrishna.smartshop.discovery.DiscoveryServerApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = DiscoveryServerApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DiscoveryServerApplicationTest {

    @Test
    void contextLoads() {
    }
}
