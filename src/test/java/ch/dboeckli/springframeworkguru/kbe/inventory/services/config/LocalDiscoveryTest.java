package ch.dboeckli.springframeworkguru.kbe.inventory.services.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class LocalDiscoveryTest {

    @Test
    void canBeInstantiated() {
        assertNotNull(new LocalDiscovery());
    }

}
