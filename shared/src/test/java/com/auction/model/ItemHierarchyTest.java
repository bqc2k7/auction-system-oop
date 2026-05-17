package com.auction.model;

import com.auction.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemHierarchyTest {

    @Test
    void itemSubclassesConstructorsAndTypesWork() {
        Art art = new Art(1L, "Painting", "Oil", 100.0, 11L);
        Electronics electronics = new Electronics(2L, "Laptop", "Gaming", 200.0, 22L);
        Vehicle vehicle = new Vehicle(3L, "Bike", "Sport", 300.0, 33L);

        assertEquals("ART", art.getItemType());
        assertEquals("ELECTRONICS", electronics.getItemType());
        assertEquals("VEHICLE", vehicle.getItemType());

        assertEquals(11L, art.getOwnerId());
        assertEquals(200.0, electronics.getStartingPrice());
        assertEquals("Bike", vehicle.getName());
    }

    @Test
    void shortConstructorsSetNullOwner() {
        Art art = new Art(4L, "A", "B", 10.0);
        Electronics electronics = new Electronics(5L, "E", "F", 20.0);
        Vehicle vehicle = new Vehicle(6L, "V", "G", 30.0);

        assertEquals(null, art.getOwnerId());
        assertEquals(null, electronics.getOwnerId());
        assertEquals(null, vehicle.getOwnerId());
    }

    @Test
    void itemEqualsAndHashCodeBasedOnId() {
        Item first = new Art(10L, "A", "D", 1.0);
        Item second = new Electronics(10L, "B", "D", 2.0);
        Item third = new Vehicle(11L, "C", "D", 3.0);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, third);
        assertNotEquals(first, "not-item");
    }

    @Test
    void copyConstructorsWorkAndRejectNull() {
        Art art = new Art(20L, "Art", "Desc", 100.0, 1L);
        Electronics electronics = new Electronics(21L, "Elec", "Desc", 200.0, 2L);
        Vehicle vehicle = new Vehicle(22L, "Veh", "Desc", 300.0, 3L);

        Art artCopy = new Art(art);
        Electronics electronicsCopy = new Electronics(electronics);
        Vehicle vehicleCopy = new Vehicle(vehicle);

        assertEquals(art.getDescription(), artCopy.getDescription());
        assertEquals(electronics.getId(), electronicsCopy.getId());
        assertEquals(vehicle.getOwnerId(), vehicleCopy.getOwnerId());

        ValidationException ex = assertThrows(ValidationException.class, () -> new Art((Art) null));
        assertTrue(ex.getMessage().contains("Item null"));
    }
}
