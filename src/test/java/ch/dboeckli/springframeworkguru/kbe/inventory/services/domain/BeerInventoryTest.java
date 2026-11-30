package ch.dboeckli.springframeworkguru.kbe.inventory.services.domain;

import org.hibernate.proxy.HibernateProxy;
import org.hibernate.proxy.LazyInitializer;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

class BeerInventoryTest {

    @Test
    void isNew_returnsTrueWhenIdIsNull() {
        BeerInventory inventory = new BeerInventory();
        inventory.setId(null);

        assertTrue(inventory.isNew());
    }

    @Test
    void isNew_returnsFalseWhenIdIsSet() {
        BeerInventory inventory = new BeerInventory();
        inventory.setId(UUID.randomUUID());

        assertFalse(inventory.isNew());
    }

    @Test
    void equals_returnsTrueForSameInstance() {
        BeerInventory inventory = new BeerInventory();

        assertEquals(inventory, inventory);
    }

    @Test
    void equals_returnsFalseForNull() {
        BeerInventory inventory = new BeerInventory();

        assertNotEquals(null, inventory);
    }

    @Test
    void equals_returnsFalseForDifferentClass() {
        BeerInventory inventory = new BeerInventory();

        assertNotEquals("not-a-beer-inventory", inventory);
    }

    @Test
    void equals_returnsTrueWhenIdsMatchAndNotNull() {
        UUID id = UUID.randomUUID();
        BeerInventory left = new BeerInventory();
        left.setId(id);

        BeerInventory right = new BeerInventory();
        right.setId(id);

        assertEquals(left, right);
        assertEquals(right, left);
    }

    @Test
    void equals_returnsFalseWhenIdIsNull() {
        UUID id = UUID.randomUUID();
        BeerInventory left = new BeerInventory();
        left.setId(null);

        BeerInventory right = new BeerInventory();
        right.setId(id);

        assertNotEquals(left, right);
        assertNotEquals(right, left);
    }

    @Test
    void hashCode_isClassBasedForNonProxyInstances() {
        BeerInventory left = new BeerInventory();
        BeerInventory right = new BeerInventory();

        assertEquals(left.hashCode(), right.hashCode());
        assertEquals(BeerInventory.class.hashCode(), left.hashCode());
    }

    @Test
    void equals_returnsFalseWhenComparedWithNullDirectly() {
        BeerInventory inventory = new BeerInventory();

        assertFalse(inventory.equals(null));
    }

    @Test
    void equals_returnsFalseForDifferentObjectType() {
        BeerInventory inventory = new BeerInventory();

        assertFalse(inventory.equals("not-a-beer-inventory"));
    }

    @Test
    void equals_usesPersistentClassOfHibernateProxy() {
        UUID id = UUID.randomUUID();
        BeerInventory inventory = BeerInventory.builder().id(id).build();
        BeerInventory proxy = hibernateProxy(id);

        assertEquals(inventory, proxy);
        assertEquals(proxy, inventory);
    }

    @Test
    void hashCode_usesPersistentClassForHibernateProxy() {
        BeerInventory proxy = hibernateProxy(UUID.randomUUID());

        assertEquals(BeerInventory.class.hashCode(), proxy.hashCode());
    }

    private BeerInventory hibernateProxy(UUID id) {
        LazyInitializer lazyInitializer = mock(LazyInitializer.class);
        doReturn(BeerInventory.class).when(lazyInitializer).getPersistentClass();
        return new BeerInventoryProxy(id, lazyInitializer);
    }

    private static class BeerInventoryProxy extends BeerInventory implements HibernateProxy {

        private final LazyInitializer lazyInitializer;

        private BeerInventoryProxy(UUID id, LazyInitializer lazyInitializer) {
            setId(id);
            this.lazyInitializer = lazyInitializer;
        }

        @Override
        public LazyInitializer getHibernateLazyInitializer() {
            return lazyInitializer;
        }

        @Override
        public Object writeReplace() {
            return this;
        }

    }

}