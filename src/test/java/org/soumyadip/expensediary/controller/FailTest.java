package org.soumyadip.expensediary.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

class FailTest {
    @Test
    void failTest(){
        Assertions.assertEquals(1,1, "Intentional failure test");
    }
}
