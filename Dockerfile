FROM eclipse-temurin:17.0.21.1_2-jdk-noble AS tools
RUN apt-get update && apt-get install -y --no-install-recommends unzip curl && rm -rf /var/lib/apt/lists/*
ADD --checksum=sha256:b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b \
    https://services.gradle.org/distributions/gradle-9.9.4-bin.zip /tmp/gradle.zip
RUN unzip -q /tmp/gradle.zip -d /opt && mv /opt/gradle-9.9.4 /opt/gradle
RUN curl -fsSL -o /tmp/cmdline-tools.zip https://dl.google.com/android/repository/commandlinetools-linux-14742923_latest.zip \
    && echo "48833c34b761c10cb20bcd16582129395d121b27  /tmp/cmdline-tools.zip" | sha1sum -c - \
    && mkdir -p /opt/android-sdk/cmdline-tools \
    && unzip -q /tmp/cmdline-tools.zip -d /tmp/cmdline-tools \
    && mv /tmp/cmdline-tools/cmdline-tools /opt/android-sdk/cmdline-tools/latest
RUN yes | /opt/android-sdk/cmdline-tools/latest/bin/sdkmanager --licenses > /dev/null \
    && /opt/android-sdk/cmdline-tools/latest/bin/sdkmanager "platform-tools" "platforms;android-37.1" "build-tools;37.0.0" \
    && chmod -R a+rX /opt/android-sdk

FROM eclipse-temurin:17.0.21.1_2-jdk-noble
COPY --from=tools /opt/android-sdk /opt/android-sdk
COPY --from=tools /opt/gradle /opt/gradle
ENV ANDROID_HOME=/opt/android-sdk \
    HOME=/home/blaster \
    ANDROID_USER_HOME=/home/blaster/.android \
    GRADLE_USER_HOME=/home/blaster/.gradle \
    JAVA_TOOL_OPTIONS=-Duser.home=/home/blaster \
    PATH=/opt/gradle/bin:/opt/android-sdk/platform-tools:/opt/java/openjdk/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin
WORKDIR /workspace
USER 1000:1000
