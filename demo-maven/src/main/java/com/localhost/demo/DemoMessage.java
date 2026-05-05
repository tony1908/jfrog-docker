package com.localhost.demo;

public final class DemoMessage {
    private DemoMessage() {
    }

    public static String text() {
        return "Hello from a Maven artifact deployed to local JFrog.";
    }
}
