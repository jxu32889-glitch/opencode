FROM openjdk:11-jdk

# 安装Android SDK
ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV ANDROID_HOME=/opt/android-sdk
ENV PATH=$PATH:$ANDROID_SDK_ROOT/tools:$ANDROID_SDK_ROOT/platform-tools

# 下载Android SDK
RUN wget -O android-sdk.zip https://dl.google.com/android/repository/commandlinetools-linux-8512546_latest.zip && \
    unzip android-sdk.zip -d /opt && \
    rm android-sdk.zip && \
    mv /opt/cmdline-tools /opt/android-sdk/cmdline-tools && \
    mkdir -p $ANDROID_SDK_ROOT/cmdline-tools/latest/bin && \
    ln -s $ANDROID_SDK_ROOT/cmdline-tools/bin/* $ANDROID_SDK_ROOT/cmdline-tools/latest/bin/

# 设置SDK许可
RUN echo "y" | $ANDROID_SDK_ROOT/cmdline-tools/bin/sdkmanager --licenses

# 安装构建工具
RUN $ANDROID_SDK_ROOT/cmdline-tools/bin/sdkmanager --install "build-tools;34.0.0" "platforms;android-34" "platform-tools"

# 复制项目文件
COPY . /app
WORKDIR /app

# 构建APK
RUN ./gradlew assembleDebug

# 输出APK位置
RUN find /app -name "*.apk" -type f