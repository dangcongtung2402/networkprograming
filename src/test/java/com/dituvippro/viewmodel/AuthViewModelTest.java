package com.dituvippro.viewmodel;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthViewModelTest {
    @Test void acceptsLanAndHostname() {
        assertEquals(new AuthViewModel.Address("localhost",5000),AuthViewModel.Address.parse(" localhost "));
        assertEquals(5200,AuthViewModel.Address.parse("192.168.2.5:5200").port());
    }
    @Test void refusesMalformedAddresses() {
        for(String value:new String[]{"",":5000","http://host","a:0","a:65536","999.0.0.1","127.0..1","a:b","a:4:2"})
            assertThrows(IllegalArgumentException.class,()->AuthViewModel.Address.parse(value),value);
    }
    @Test void validatesEmail() {
        assertTrue(AuthViewModel.emailValid("tung+demo@example.test"));
        for(String s:new String[]{"tung","u@@host.net","a@a..cc","a b@x.cc"})assertFalse(AuthViewModel.emailValid(s));
    }
}
