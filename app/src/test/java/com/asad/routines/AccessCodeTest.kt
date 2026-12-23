package com.asad.routines

import com.asad.routines.data.AccessCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AccessCodeTest {
    @Test fun wrongCodesAreRejected() {
        assertFalse(AccessCode.isValid(""))
        assertFalse(AccessCode.isValid("PREMIUM"))
    }

    @Test fun typingDetailsDoNotMatter() {
        assertEquals("ABC12DEF", AccessCode.normalize(" abc12-def "))
    }
}
