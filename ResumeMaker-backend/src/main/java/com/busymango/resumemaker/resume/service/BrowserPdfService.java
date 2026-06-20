package com.busymango.resumemaker.resume.service;

import com.busymango.resumemaker.core.common.ErrorCode;
import com.busymango.resumemaker.core.exception.BusinessException;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitUntilState;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * A single, long-lived Chromium renderer with a bounded queue.
 * Playwright is thread-affine, so all browser work stays on one platform
 * thread. This also gives a 2C/2G host a hard upper bound on PDF memory use.
 */
@Slf4j
@Service
public class BrowserPdfService {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(90);
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(
        1, 1, 0, TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(3),
        runnable -> {
            Thread thread = new Thread(runnable, "pdf-chromium-renderer");
            thread.setDaemon(true);
            return thread;
        },
        new ThreadPoolExecutor.AbortPolicy()
    );

    private Playwright playwright;
    private Browser browser;

    @PostConstruct
    public void warmup() {
        executor.execute(() -> {
            long startedAt = System.nanoTime();
            try {
                ensureBrowser();
                log.info("PDF Chromium renderer ready in {} ms", elapsedMillis(startedAt));
            } catch (Exception e) {
                // Do not prevent the API from starting. The next export retries
                // browser creation and returns the actual cause if it still fails.
                log.error("PDF Chromium renderer warmup failed", e);
                closeRenderer();
            }
        });
    }

    public byte[] render(String html) {
        final Future<byte[]> future;
        final long queuedAt = System.nanoTime();
        try {
            future = executor.submit(() -> {
                log.info("PDF render started after {} ms in queue, htmlChars={}",
                    elapsedMillis(queuedAt), html.length());
                return renderOnBrowserThread(html);
            });
        } catch (RejectedExecutionException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "PDF导出队列已满，请稍后重试");
        }

        try {
            byte[] pdf = future.get(REQUEST_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            log.info("PDF render completed in {} ms, pdfBytes={}", elapsedMillis(queuedAt), pdf.length);
            return pdf;
        } catch (TimeoutException e) {
            // Playwright calls are thread-affine and must not be interrupted
            // from this request thread. DOM loading has its own shorter timeout.
            future.cancel(false);
            log.error("PDF request timed out after {} ms, active={}, queued={}",
                elapsedMillis(queuedAt), executor.getActiveCount(), executor.getQueue().size());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "PDF导出超时，请稍后重试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "PDF导出已取消");
        } catch (ExecutionException e) {
            log.error("Chromium PDF export failed", e.getCause());
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "PDF导出失败");
        }
    }

    private byte[] renderOnBrowserThread(String html) {
        long startedAt = System.nanoTime();
        ensureBrowser();
        log.debug("PDF browser ready after {} ms", elapsedMillis(startedAt));
        BrowserContext context = browser.newContext(
            new Browser.NewContextOptions().setJavaScriptEnabled(false));
        Page page = context.newPage();
        try {
            // The submitted document is self-contained. Blocking network here
            // prevents crafted HTML from turning the renderer into an SSRF proxy.
            context.route("**/*", route -> route.abort());
            page.setContent(html, new Page.SetContentOptions()
                .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                .setTimeout(10_000));
            log.debug("PDF DOM loaded after {} ms", elapsedMillis(startedAt));
            byte[] result = page.pdf(new Page.PdfOptions()
                .setPrintBackground(true)
                .setPreferCSSPageSize(true));
            log.debug("PDF bytes generated after {} ms", elapsedMillis(startedAt));
            return result;
        } finally {
            page.close();
            context.close();
        }
    }

    private void ensureBrowser() {
        if (browser != null && browser.isConnected()) return;
        closeRenderer();
        playwright = Playwright.create();
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
            .setHeadless(true)
            .setArgs(List.of(
                "--disable-dev-shm-usage",
                "--disable-gpu",
                "--no-sandbox",
                "--disable-extensions",
                "--disable-background-networking"
            ));
        Path executablePath = findChromiumExecutable();
        if (executablePath != null) {
            log.info("PDF renderer uses Chromium executable: {}", executablePath);
            options.setExecutablePath(executablePath);
        }
        browser = playwright.chromium().launch(options);
    }

    private Path findChromiumExecutable() {
        String configured = System.getenv("PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH");
        if (configured != null && !configured.isBlank()) {
            Path path = Path.of(configured);
            if (Files.isRegularFile(path)) return path;
            log.warn("PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH does not exist: {}", path);
        }

        String programFiles = System.getenv("PROGRAMFILES");
        String programFilesX86 = System.getenv("PROGRAMFILES(X86)");
        String localAppData = System.getenv("LOCALAPPDATA");
        List<Path> candidates = new java.util.ArrayList<>();
        if (programFiles != null) {
            candidates.add(Path.of(programFiles, "Google", "Chrome", "Application", "chrome.exe"));
            candidates.add(Path.of(programFiles, "Microsoft", "Edge", "Application", "msedge.exe"));
        }
        if (programFilesX86 != null) {
            candidates.add(Path.of(programFilesX86, "Google", "Chrome", "Application", "chrome.exe"));
            candidates.add(Path.of(programFilesX86, "Microsoft", "Edge", "Application", "msedge.exe"));
        }
        if (localAppData != null) {
            candidates.add(Path.of(localAppData, "Google", "Chrome", "Application", "chrome.exe"));
            candidates.add(Path.of(localAppData, "Microsoft", "Edge", "Application", "msedge.exe"));
        }
        candidates.add(Path.of("/usr/bin/google-chrome"));
        candidates.add(Path.of("/usr/bin/chromium"));
        candidates.add(Path.of("/usr/bin/chromium-browser"));
        return candidates.stream().filter(Files::isRegularFile).findFirst().orElse(null);
    }

    private void closeRenderer() {
        try {
            if (browser != null) browser.close();
        } catch (Exception e) {
            log.debug("Failed to close Chromium: {}", e.getMessage());
        } finally {
            browser = null;
        }
        try {
            if (playwright != null) playwright.close();
        } catch (Exception e) {
            log.debug("Failed to close Playwright: {}", e.getMessage());
        } finally {
            playwright = null;
        }
    }

    private long elapsedMillis(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }

    @PreDestroy
    public void shutdown() {
        try {
            Future<?> closeTask = executor.submit(() -> {
                closeRenderer();
            });
            closeTask.get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Failed to close PDF browser cleanly: {}", e.getMessage());
        } finally {
            executor.shutdownNow();
        }
    }
}
