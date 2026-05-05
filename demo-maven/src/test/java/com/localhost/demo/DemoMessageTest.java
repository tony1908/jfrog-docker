package com.localhost.demo;

public final class DemoMessageTest {
    public static void main(String[] args) {
        if (!DemoMessage.text().contains("Maven artifact")) {
            throw new IllegalStateException("Unexpected demo message");
        }
    }
}
