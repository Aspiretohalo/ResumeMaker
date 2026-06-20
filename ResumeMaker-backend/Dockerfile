# Chromium and all of its Linux runtime dependencies are preinstalled.
# Keep this tag exactly aligned with the Playwright Java dependency in pom.xml.
FROM mcr.microsoft.com/playwright/java:v1.49.0-noble

# 设置工作目录
WORKDIR /app

# Use the bundled Chinese font so preview and exported PDF have stable metrics.
COPY ./fonts/simhei.ttf /usr/local/share/fonts/resumemaker/simhei.ttf
RUN fc-cache -f

# 将当前目录下的JAR包复制到容器的/app目录中
COPY resumemaker-backend-0.0.1-SNAPSHOT.jar /app/resumemaker-backend-0.0.1-SNAPSHOT.jar

# 暴露应用运行的端口
EXPOSE 8102

# 运行JAR包（限制JVM内存以适应小内存服务器）
ENTRYPOINT ["java", "-Xmx512m", "-Xms256m", "-XX:+UseG1GC", "-jar", "/app/resumemaker-backend-0.0.1-SNAPSHOT.jar", "--spring.profiles.active=prod"]
