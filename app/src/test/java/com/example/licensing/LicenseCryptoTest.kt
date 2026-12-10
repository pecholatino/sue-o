package com.example.licensing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseCryptoTest {

  @Test
  fun generatedCodeVerifiesForMatchingDeviceAndRejectsOthers() {
    val devCode = LicenseCrypto.deriveDeviceCode("android-test-seed-12345")
    val code =
      LicenseCrypto.generateActivationCode(
        deviceCode = devCode,
        plan = LicensePlan.PRO,
        duration = LicenseDuration.DAYS_90,
        salt = 12345,
        anyDevice = false,
      )

    val valid = LicenseCrypto.verifyActivationCode(code, devCode)
    assertTrue(valid is LicenseCrypto.VerifyOutcome.Valid)
    val payload = (valid as LicenseCrypto.VerifyOutcome.Valid).payload
    assertEquals(LicensePlan.PRO, payload.plan)
    assertEquals(LicenseDuration.DAYS_90, payload.duration)
    assertEquals(12345, payload.salt)

    val wrongDevice = LicenseCrypto.verifyActivationCode(code, "ZZZZ-YYYY")
    assertTrue(wrongDevice is LicenseCrypto.VerifyOutcome.WrongDeviceOrTampered)
  }

  @Test
  fun anyDeviceCodeVerifiesAcrossDevices() {
    val code =
      LicenseCrypto.generateActivationCode(
        deviceCode = "IGNORED",
        plan = LicensePlan.BASIC,
        duration = LicenseDuration.DAYS_30,
        salt = 777,
        anyDevice = true,
      )

    val res = LicenseCrypto.verifyActivationCode("TK-$code", "7K4M-9P2X")
    assertTrue(res is LicenseCrypto.VerifyOutcome.Valid)
    val payload = (res as LicenseCrypto.VerifyOutcome.Valid).payload
    assertEquals(LicensePlan.BASIC, payload.plan)
    assertEquals(LicenseDuration.DAYS_30, payload.duration)
    assertTrue(payload.anyDevice)
  }

  @Test
  fun matchesExactCodesProducedByHtmlGenerator() {
    val pro90 = LicenseCrypto.verifyActivationCode("CJCD-AQRK-53Z4-HRWF", "7K4M-9P2X")
    assertTrue(pro90 is LicenseCrypto.VerifyOutcome.Valid)
    val p1 = (pro90 as LicenseCrypto.VerifyOutcome.Valid).payload
    assertEquals(LicensePlan.PRO, p1.plan)
    assertEquals(LicenseDuration.DAYS_90, p1.duration)

    val any30 = LicenseCrypto.verifyActivationCode("DEBS-GCL6-Y5SJ-7A5M", "ANYO-THER")
    assertTrue(any30 is LicenseCrypto.VerifyOutcome.Valid)
    val p2 = (any30 as LicenseCrypto.VerifyOutcome.Valid).payload
    assertEquals(LicensePlan.BASIC, p2.plan)
    assertEquals(LicenseDuration.DAYS_30, p2.duration)
    assertTrue(p2.anyDevice)

    val survey3d = LicenseCrypto.verifyActivationCode("CJDT-B2JT-N3DS-KPB5", "7K4M-9P2X")
    assertTrue(survey3d is LicenseCrypto.VerifyOutcome.Valid)
    val p3 = (survey3d as LicenseCrypto.VerifyOutcome.Valid).payload
    assertEquals(LicensePlan.PRO, p3.plan)
    assertEquals(LicenseDuration.DAYS_3, p3.duration)
    assertEquals(3, p3.duration.days)
  }
}
