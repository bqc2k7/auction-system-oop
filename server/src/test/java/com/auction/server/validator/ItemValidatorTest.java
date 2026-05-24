package com.auction.server.validator;

import com.auction.exception.ValidationException;
import com.auction.model.Electronics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ItemValidatorTest {

  @Test
  void testValidateAddItemAcceptsSupportedTypeAndDescription() {
    assertDoesNotThrow(() -> ItemValidator.validateAddItem(
        "ART",
        "Painting",
        "Landscape",
        100.0
    ));
  }

  @Test
  void testValidateAddItemRejectsNullDescription() {
    assertThrows(ValidationException.class,
        () -> ItemValidator.validateAddItem("ART", "Painting", null, 100.0));
  }

  @Test
  void testValidateAddItemRejectsBlankDescription() {
    assertThrows(ValidationException.class,
        () -> ItemValidator.validateAddItem("ART", "Painting", "   ", 100.0));
  }

  @Test
  void testValidateUpdateRejectsMismatchedId() {
    Electronics item = new Electronics(2L, "Phone", "Flagship", 200.0, 9L);

    assertThrows(ValidationException.class,
        () -> ItemValidator.validateUpdate(1L, item));
  }

  @Test
  void testValidateDeleteRejectsNullId() {
    assertThrows(ValidationException.class,
        () -> ItemValidator.validateDelete(null));
  }

  @Test
  void testValidateTypeRejectsUnsupportedType() {
    assertThrows(ValidationException.class,
        () -> ItemValidator.validateType("BOOK"));
  }

  @Test
  void testValidateStartingPriceRejectsZero() {
    assertThrows(ValidationException.class,
        () -> ItemValidator.validateStartingPrice(0.0));
  }
}
