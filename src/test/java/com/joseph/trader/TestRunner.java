package com.joseph.trader;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class TestRunner {
    private TestRunner() {
    }

    public static void main(String[] args) throws Exception {
        TradingPlatformTest testSuite = new TradingPlatformTest();
        List<String> failures = new ArrayList<>();

        for (Method method : TradingPlatformTest.class.getDeclaredMethods()) {
            if (method.getParameterCount() == 0 && method.getName().matches("[a-z].*")) {
                try {
                    method.invoke(testSuite);
                    System.out.println("[PASS] " + method.getName());
                } catch (ReflectiveOperationException exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    failures.add(method.getName() + " -> " + cause.getMessage());
                    System.out.println("[FAIL] " + method.getName());
                }
            }
        }

        if (!failures.isEmpty()) {
            System.out.println();
            failures.forEach(failure -> System.out.println(" - " + failure));
            throw new IllegalStateException(failures.size() + " test(s) failed.");
        }

        System.out.println();
        System.out.println("All verification checks passed.");
    }
}
