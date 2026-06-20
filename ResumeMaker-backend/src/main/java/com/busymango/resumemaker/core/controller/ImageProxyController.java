package com.busymango.resumemaker.core.controller;

import com.busymango.resumemaker.core.annotation.PublicApi;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 图片代理接口 - 用于导出图片时绕过跨域限制
 */
@Slf4j
@RestController
public class ImageProxyController {

    @PublicApi
    @GetMapping("/image-proxy")
    public void proxyImage(@RequestParam String url, HttpServletResponse response) {
        try {
            // Only allow proxying image URLs via http/https
            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                response.sendError(400, "Invalid URL");
                return;
            }
            URL targetUrl = new URL(url);
            HttpURLConnection conn = (HttpURLConnection) targetUrl.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "ResumeMaker/1.0");

            String contentType = conn.getContentType();
            if (contentType != null) {
                response.setContentType(contentType);
            } else {
                response.setContentType("image/jpeg");
            }

            try (InputStream is = conn.getInputStream()) {
                is.transferTo(response.getOutputStream());
            }
            response.getOutputStream().flush();
        } catch (Exception e) {
            log.warn("Image proxy failed: url={}, error={}", url, e.getMessage());
            try {
                response.sendError(502, "Failed to fetch image");
            } catch (Exception ignored) {
            }
        }
    }
}
