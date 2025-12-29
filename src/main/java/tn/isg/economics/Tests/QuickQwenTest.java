// QuickQwenTest.java
package tn.isg.economics.Tests;

import tn.isg.economics.ai.LLMReportService;

public class QuickQwenTest {
    public static void main(String[] args) {
        System.out.println("⚡ Quick Qwen 3 Test");
        System.out.println("=".repeat(40));

        LLMReportService qwen = new LLMReportService("qwen3:8b");

        if (qwen.isConnected()) {
            System.out.println("\n✅ Qwen 3 is connected!");

            // Direct test with simple prompt
            System.out.println("\n🧪 Testing direct prompt...");
            try {
                String response = qwen.generateMarketReport(java.util.List.of());
                System.out.println("Direct test: " + response.substring(0, Math.min(100, response.length())));
            } catch (Exception e) {
                System.err.println("Direct test error: " + e.getMessage());
            }

        } else {
            System.out.println("\n❌ Qwen 3 not connected");
        }
    }
}