package com.fss.aut.ui.common.util;

import com.microsoft.playwright.*;
import java.nio.file.Paths;
import com.microsoft.playwright.Page.NavigateOptions;
import com.microsoft.playwright.options.WaitUntilState;

import java.awt.Dimension;
import java.awt.Toolkit;
import java.io.File;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WebDriverUtil {

	private static final String SCREENSHOT_PATH = Paths.get(System.getProperty("user.dir"), "reports", "screenshots")
			.toString() + java.io.File.separator;

    private static final ThreadLocal<Playwright> playwrightThread = new ThreadLocal<>();
    private static final ThreadLocal<Browser> browserThread = new ThreadLocal<>();
    private static final ThreadLocal<BrowserContext> contextThread = new ThreadLocal<>();
    private static final ThreadLocal<Page> pageThread = new ThreadLocal<>();

    /**
     * Supported browserType values:
     * chromium | firefox | webkit | headless | android | ios
     */
    // Main method: Accepts browserType, headless flag, and optional target OS ("windows" / "linux")
    public static void initDriver(String browserType, String headMode, String osType) {
        if (pageThread.get() != null) {
            return;
        }

        // 1. Resolve Browser Type
        if (browserType == null || browserType.trim().isEmpty()) {
            browserType = System.getProperty("browser", "chromium");
        }
        browserType = browserType.toLowerCase().trim();

        // 2. Resolve Headless Flag (String parameter > System Property > Default: false)
        if (headMode == null || headMode.trim().isEmpty()) {
            headMode = System.getProperty("headless", "false");
        }
        headMode = headMode.trim();

        boolean headless = headMode.equalsIgnoreCase("headless") 
                        || headMode.equalsIgnoreCase("true") 
                        || headMode.equalsIgnoreCase("yes");

        // 3. Resolve OS (String parameter > System Property > Auto-detect)
        boolean isLinux;
        if (osType != null && !osType.trim().isEmpty()) {
            isLinux = osType.equalsIgnoreCase("linux");
        } else {
            String detectedOs = System.getProperty("os", System.getProperty("os.name", "")).toLowerCase();
            isLinux = detectedOs.contains("nix") || detectedOs.contains("nux") || detectedOs.contains("aix");
        }

        Playwright playwright = Playwright.create();
        playwrightThread.set(playwright);

        // 4. Configure Browser Context
        Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
                .setAcceptDownloads(true)
                .setIgnoreHTTPSErrors(true);

        // CRITICAL: null viewport allows --start-maximized to work on Windows in head mode
        if (headless) {
            contextOptions.setViewportSize(1920, 1080);
        } else {
            contextOptions.setViewportSize(null);
        }

        // 5. Build Launch Options & Chromium Arguments
        BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions()
                .setHeadless(headless);

        List<String> args = new ArrayList<>();
        if (headless) {
            args.add("--window-size=1920,1080");
        } else {
            args.add("--start-maximized");
        }

        // Critical flags for Linux (AWS EC2, Jenkins, Docker)
        if (isLinux) {
            args.addAll(Arrays.asList(
                    "--no-sandbox",
                    "--disable-dev-shm-usage",
                    "--disable-setuid-sandbox",
                    "--disable-gpu"
            ));
        }
        launchOptions.setArgs(args);

        // 6. Launch specific browser
        Browser browser;
        switch (browserType) {
            case "chromium":
            case "chrome":
                browser = playwright.chromium().launch(launchOptions);
                break;
            case "firefox":
                browser = playwright.firefox().launch(new BrowserType.LaunchOptions().setHeadless(headless));
                break;
            case "webkit":
                browser = playwright.webkit().launch(new BrowserType.LaunchOptions().setHeadless(headless));
                break;
            case "headless":
                launchOptions.setHeadless(true);
                browser = playwright.chromium().launch(launchOptions);
                break;

            /* ---------------- MOBILE EMULATION ---------------- */
            case "android":
                browser = playwright.chromium().launch(launchOptions);
                contextOptions
                        .setViewportSize(393, 851)
                        .setIsMobile(true)
                        .setHasTouch(true)
                        .setDeviceScaleFactor(2.5)
                        .setUserAgent("Mozilla/5.0 (Linux; Android 13; Pixel 5) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36");
                break;
            case "ios":
                browser = playwright.webkit().launch(new BrowserType.LaunchOptions().setHeadless(headless));
                contextOptions
                        .setViewportSize(390, 844)
                        .setIsMobile(true)
                        .setHasTouch(true)
                        .setDeviceScaleFactor(3)
                        .setUserAgent("Mozilla/5.0 (iPhone; CPU iPhone OS 16_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.0 Mobile/15E148 Safari/604.1");
                break;
            default:
                throw new IllegalArgumentException("Unsupported browser type: " + browserType);
        }

        browserThread.set(browser);
        BrowserContext context = browser.newContext(contextOptions);
        contextThread.set(context);

        Page page = context.newPage();
        pageThread.set(page);

        System.out.printf("[WebDriverUtil] Initialized | Browser: %s | Headless: %b | Platform: %s%n",
                browserType, headless, isLinux ? "Linux" : "Windows");
    }

    public static Page getPage() {
        return pageThread.get();
    }

    public static void launchUrl(String url) {
        Page page = getPage();
        if (page == null) {
            throw new IllegalStateException("Playwright page not initialized");
        }
        page.navigate(url, new NavigateOptions().setWaitUntil(WaitUntilState.LOAD));
        page.evaluate("() => document.body.style.zoom='90%'");
    }

    public static void closeDriver() {

        if (contextThread.get() != null) {
            contextThread.get().close();
            contextThread.remove();
        }

        if (browserThread.get() != null) {
            browserThread.get().close();
            browserThread.remove();
        }

        if (playwrightThread.get() != null) {
            playwrightThread.get().close();
            playwrightThread.remove();
        }

        pageThread.remove();
        System.out.println("[WebDriverUtil] Playwright thread closed successfully.");
    }

    public static String takeScreenshot() {

        Page page = getPage();
        if (page == null) {
            throw new IllegalStateException("Page not initialized for screenshot");
        }

        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filePath = SCREENSHOT_PATH + "screenshot_" + timestamp + ".png";

        try {
            File dir = new File(SCREENSHOT_PATH);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            page.screenshot(new Page.ScreenshotOptions()
                    .setPath(Paths.get(filePath)));

            System.out.println("[WebDriverUtil] Screenshot saved: " + filePath);
            return filePath;

        } catch (Exception e) {
            System.out.println("[WebDriverUtil] Screenshot failed: " + e.getMessage());
            return null;
        }
    }
    
    public static String captureStepScreenshot(String prefix) {
        try {
            Page page = getPage();
            // If page is null or closed, return empty string to avoid Extent error
            if (page == null || page.isClosed()) return ""; 

            String reportPath = System.getProperty("user.dir") + "/reports/";
            String screenshotName = prefix + "_" + System.currentTimeMillis() + ".png";
            String screenshotPath = "screenshots/" + screenshotName;
            
            new File(reportPath + "screenshots/").mkdirs();

            // Add a shorter timeout for the screenshot itself so it doesn't hang the whole test
            page.screenshot(new Page.ScreenshotOptions()
                    .setPath(Paths.get(reportPath + screenshotPath))
                    .setFullPage(true)
                    .setTimeout(5000)); // 5 second limit for screenshotting
            
            return screenshotPath;
        } catch (Exception e) {
            System.err.println("Screenshot failed for " + prefix + ": " + e.getMessage());
            return ""; // Return empty string instead of null
        }
    }
}