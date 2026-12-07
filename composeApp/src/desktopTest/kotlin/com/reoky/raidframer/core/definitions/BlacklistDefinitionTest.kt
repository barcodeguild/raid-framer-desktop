package com.reoky.raidframer.core.definitions

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BlacklistDefinitionTest {

  @Test
  fun blacklistedPlayerNamesAreMatchedIgnoringCaseAndWhitespace() {
    assertTrue(isBlacklistedPlayerName("Thunderbolt"))
    assertTrue(isBlacklistedPlayerName(" thunderbolt "))
    assertFalse(isBlacklistedPlayerName("Aelith"))
  }
}
