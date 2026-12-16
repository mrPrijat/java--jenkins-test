package com.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HelloWorldTest {
    @Test
    void shouldReturnCorrectMessage() {
        assertEquals("Hello from Java and Jenkins!", HelloWorld.getMessage());
    }
}
