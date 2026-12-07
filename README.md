# 风息岛地图 V1.3 — Android 离线影视道具应用

## 先看这里

- `www/index.html` 是完整的可交互网页，也是安装包中的界面源码。HTML、CSS、JavaScript、SVG 地图和图标全部内嵌；浏览器可单独预览，不需要启动网站服务器。
- `native/android/` 保存项目自有 Android 源码（原生方向传感器、入口 Activity、Manifest、主题、桌面图标）。
- `npm run android:prepare` 使用固定版本的 Capacitor 模板生成 `android/`，覆盖项目自有原生源码，再执行 `cap sync android`。不需要手工逐个创建 Gradle 文件。
- `.github/workflows/android-debug.yml` 是自动编译配置。提交到 GitHub 后会自动安装依赖、检查源代码、生成 Android 工程、编译 Debug APK、检查安装包内容和权限，并上传 Artifacts。
- **本次交付是完整项目源码与构建流程，不是已经编译成功的 APK。** 当前制作环境不能连接 npm 仓库（`EAI_AGAIN`），也没有 Android SDK。因此尚未执行真实的 Gradle 编译、安装或真机传感器测试。网页、算法及模拟桥接测试已通过；首次云端编译和真机验收仍必需。

## 1. 本版地图改动

- 以你提供的新群湾卫星截图为地理参考，维持现有 SVG 海岸、道路与建筑轮廓。
- 沙滩不设名称、POI 或可搜索的沙滩地点。海岸、沙滩色块照常保留。
- 风北冲浪店坐标 `(650, 695)`，风南冲浪店坐标 `(660, 726)`，在地图正北向上时南北相对，中间是短巷。两家店中心点按道具地图换算约 19.5 米；不是实际测绘值。
- 两店实际地图坐标固定，低缩放级别只微调标记的屏幕显示位置，带细连接线，避免图标重叠。路线和距离仍使用原始坐标。
- 默认搜索风南冲浪店，不显示导航路线。保留拖拽、双指缩放及旋转、地点选择、模拟步行路线、比例尺、虚拟定位和拍摄控制。
- 不绘制时间、电量、信号、刘海或系统手势条；不强制沉浸全屏。真实 Android 状态栏和导航栏由系统显示。

## 2. 技术与依赖

| 项目 | 固定配置 / 说明 |
| --- | --- |
| 应用桌面名称 | 风息岛地图 |
| 应用 ID | `com.fengxi.propmap` |
| 版本 | `1.3.0`，Android versionCode `10300` |
| 界面 | 原生 HTML + CSS + JavaScript + SVG；无前端框架、无 bundler |
| Capacitor | `@capacitor/core`、`@capacitor/android`、`@capacitor/cli` 均固定 `7.6.11` |
| Node.js | 推荐 22，项目要求 >=20 且 <23 |
| Java | JDK 21 |
| Android Gradle Plugin / Wrapper | 由固定模板生成：8.7.2 / Gradle 8.11.1 |
| Android SDK | compileSdk / targetSdk = 35；模板 minSdk = 23 |
| WebView | 源码需要现代 Chromium WebView，配置最低 86；建议 Android 8+ 且系统 WebView 更新。不同机型需实际验证 |
| GitHub runner | ubuntu-24.04，云端生成 Debug APK |
| 资源入口 | `www/index.html` |

选用 Capacitor 7 的理由是保留较广的旧 Android 机型覆盖，同时支持当前项目所需的原生桥接。本项目是拍摄道具、侧载 Debug APK，并非 Google Play 上架版本；如将来要公开上架，需要另行检查届时的 target SDK、签名与发布要求。

参考资料：
- https://capacitorjs.com/docs/v7/updating/7-0
- https://capacitorjs.com/docs/v7/android/custom-code
- https://capacitorjs.com/docs/v7/config
- https://github.com/ionic-team/capacitor/blob/7.6.11/android-template/variables.gradle
- https://developer.android.com/develop/sensors-and-location/sensors/sensors_position
- https://docs.github.com/en/actions/how-tos/manage-workflow-runs/download-workflow-artifacts

## 3. 项目目录

```text
fengxi-android/
├── .github/workflows/android-debug.yml  # 自动编译与 APK 校验
├── .gitattributes                      # 固定文本换行
├── .gitignore                          # 不提交生成文件、密钥、node_modules
├── .npmrc                              # 保存精确依赖、启用 lockfile
├── .nvmrc                              # Node 22
├── package.json
├── capacitor.config.json
├── README.md
├── www/
│   └── index.html                      # 完整地图 UI / SVG / CSS / JS
├── native/android/app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/fengxi/propmap/
│   │   ├── MainActivity.java
│   │   ├── FengxiHeadingPlugin.java
│   │   └── HeadingMath.java
│   └── res/
│       ├── drawable/ic_fengxi_launcher.xml
│       └── values/                     # styles.xml 与 strings.xml
├── scripts/
│   ├── verify-web.mjs                  # 路径、资源、配置与 JS 语法检查
│   ├── prepare-android.mjs             # 生成/同步原生工程
│   └── build-android.mjs               # Gradle assembleDebug
└── tests/
    ├── map.test.mjs                    # 无额外依赖的地图/方向单元测试
    ├── HeadingMathTest.java            # 真正的 Java 方向数学单元测试
    ├── browser-smoke.py                # 可选 Chromium 模拟测试
    └── browser-test-results.txt        # 本次实际执行的测试结果
```

`android/`、`node_modules/`、`artifacts/` 都是构建生成目录，不随初始源码压缩包提交。`package-lock.json` 在首次联网 `npm install` 时生成，首次 GitHub Actions 也会生成并把它放入 Artifacts。**下载后将真正生成的 lockfile 提交回仓库**，后续工作流自动改用 `npm ci` 锁定传递依赖。当前环境无法取得依赖树，故没有伪造 lockfile。首次构建需要联网下载 npm、Gradle、Android SDK、Maven 依赖；运行应用不需要联网。

## 4. 最简单方式：使用 GitHub 云端编译（无需安装 Android Studio）

### 4.1 建仓库

1. 登录 https://github.com ，新建一个仓库，例如 `fengxi-map-android`。若只供剧组使用，建议设为 Private。
2. 解压本项目 ZIP，把压缩包内 `fengxi-android` **文件夹里面的全部内容**提交到仓库根目录。注意 `.github` 是隐藏目录，不能漏掉；仓库根目录应直接出现 `package.json`、`www/`、`native/`、`scripts/` 和 `.github/`，而不是再套一层 `fengxi-android/`。
3. 可以用 GitHub Desktop 提交，也可以使用 Git 命令（先创建空仓库，不要额外勾选初始化 README）：

```bash
cd fengxi-android
git init
git add .
git commit -m "Initial Fengxi map Android v1.3"
git branch -M main
git remote add origin https://github.com/你的用户名/fengxi-map-android.git
git push -u origin main
```

首次使用 Git 时如被提示，按 Git/GitHub 客户端要求设置用户名、邮件并完成账号认证。将示例 URL 换成你自己的仓库 URL，不要把账号密码或访问令牌写进项目源码。

### 4.2 查看自动构建

1. 打开 GitHub 仓库的 **Actions** 选项卡。
2. 选择 `Build Fengxi Android Debug APK`。每次 push 都会触发，也支持 Pull Request 与 `Run workflow` 手动运行。若工作流被禁用，在仓库 Actions 设置中启用允许使用的官方 Actions；手动运行按钮要求工作流已存在于默认分支。
3. 查看本次任务日志。工作流依次执行 Node/JDK 准备、npm 依赖安装、地图/算法测试、Android SDK 准备、`npm run android:debug`、APK 校验、Artifact 上传。
4. 构建成功时在任务详情最下方 **Artifacts** 点击 `FengxiMap-Android-Debug-<运行序号>`。下载的是 ZIP，解压后获得：
   - `FengxiMap-v1.3.0-debug.apk`（可安装 Debug APK）
   - `package-lock.json`（第一次构建时生成，提交回源码仓库根目录；后续会用 npm ci）
   - `permissions.txt`（从最终 APK 读取的权限清单）
   - `apk-info.txt`（应用 ID、版本、SDK、桌面入口等）
   - `signature.txt`（APK 签名验证及证书摘要）
   - `SHA256SUMS.txt`（APK SHA-256）
5. GitHub Artifacts 需登录并有仓库读权限；此工作流保留 30 天。下载后建议在剧组电脑上保存副本。

如果构建为红色失败，APK 不应被当作可用成果。展开失败步骤查日志；源码中的检查会拒绝包含远程服务器地址、网络或定位权限、资源不一致、缺少桌面入口或签名异常的 APK。可在仓库中修正后再提交自动重编译。

### 4.3 建议：固定剧组测试签名（方便后续覆盖安装）

默认云端 Debug APK 由运行器生成临时 debug 密钥。不同运行器的签名可能不同，导致旧版无法被新版覆盖安装。若需要频繁更新，建议在**首次正式安装前**设置固定 Debug 签名：

在自己安全的电脑上用 JDK `keytool` 生成专用 debug keystore：

```bash
keytool -genkeypair -storetype JKS -keystore fengxi-debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Fengxi Debug,O=Film Props,C=CN"
```

macOS/Linux：

```bash
base64 < fengxi-debug.keystore | tr -d '\n'
```

Windows PowerShell：

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\fengxi-debug.keystore)))
```

把生成的 Base64 文本复制到自己仓库 `Settings → Secrets and variables → Actions → New repository secret`，名称为 `ANDROID_DEBUG_KEYSTORE_BASE64`。工作流会在 push 和手动运行时自动恢复到 `$HOME/.android/debug.keystore`。PR 构建不读取这个 secret。不要把 keystore、Base64 或证书私钥提交到 GitHub 文件区、截图或聊天。请自己安全备份密钥；debug 密钥仅适合内部测试，不应当作发布密钥使用。若已安装不同签名的旧版本，需要先卸载旧版再装新签名的版本。

## 5. 本地编译方式（可选）

### 5.1 环境准备

1. 安装 Node.js 22、JDK 21、Android Studio Ladybug 2024.2.1 或更高版本。
2. Android Studio → SDK Manager：安装 Android 15 / API 35、Build-Tools 35.0.0（也建议安装 34.0.0，兼容 AGP 默认工具版本）、Platform-Tools、Command-line Tools latest。
3. 将 `JAVA_HOME` 指向 JDK 21，将 `ANDROID_HOME` 指向 SDK 目录（例如 Windows `%LOCALAPPDATA%\Android\Sdk`，macOS `~/Library/Android/sdk`）。加入 `platform-tools` 到 PATH。确认 `node -v`、`npm -v`、`java -version`、`adb version` 正常。
4. 第一次需有网络，能够下载 npm 包、Gradle 与 Maven 依赖；Android SDK 许可需已接受。若 Android Studio 使用其他 Gradle JDK，请在 Settings → Build Tools → Gradle 改成 JDK 21。

### 5.2 运行命令

在解压后的项目根目录（含 `package.json`）打开终端：

```bash
npm install --no-audit --no-fund
npm test
npm run android:debug
```

如仓库中已有 `package-lock.json`，把第一条换成 `npm ci --no-audit --no-fund`。不需要全局安装 Capacitor，也不需要使用 `npx cap init`。

生成文件位于：

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

若仅想打开 Android Studio：

```bash
npm run android:prepare
npm run android:open
```

`android:prepare` 主要执行：

1. 校验 `www/index.html`、本地资源及配置。
2. 若 `android/` 不存在，运行本地依赖的 `cap add android`，从该精确版本的模板生成 Gradle Wrapper、Gradle 配置、Android 资源和其他平台文件。
3. 复制 `native/android/` 下的项目专用 Java、Manifest、图标和主题文件到对应路径，依据 `package.json` 设置版本号。
4. 运行 `cap sync android` 将网页资源复制到 `android/app/src/main/assets/public/index.html`，并生成原生 Capacitor 配置；逐字节比对 HTML。
5. `android:debug` 调用 `gradlew assembleDebug --no-daemon`（Windows 使用 `gradlew.bat`）。

不要只在生成目录 `android/` 中修改项目自有源码，否则重新生成/同步时可能丢失。要重建原生工程，可以删除根目录下的生成目录 `android/`（不是 `native/android/`），然后重新执行 `npm run android:prepare`。如要使用与 GitHub 一样的 debug 签名，编译前把自己生成的同一 keystore 复制到 `~/.android/debug.keystore`（Windows 为 `%USERPROFILE%\.android\debug.keystore`）。先备份任何已有的 debug keystore，避免影响其他项目。

## 6. 安装到手机

**直接安装：** 将解压后的 `.apk` 传入 Android 手机，点击文件安装。根据系统提示允许对应文件管理器/浏览器「安装未知应用」。只安装你自己仓库构建的 APK；安装完可关闭此来源的安装权限。装好后桌面出现「风息岛地图」图标，直接打开即可。

**通过 ADB 安装（已开启 USB 调试）：**

```bash
adb devices
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.fengxi.propmap/.MainActivity
```

若从 GitHub 下载 APK，将命令中的 APK 路径改为下载的文件路径。

- `INSTALL_FAILED_UPDATE_INCOMPATIBLE`：旧 APK 与新 APK 签名不同。若可丢弃旧版应用数据，可卸载旧版 `adb uninstall com.fengxi.propmap` 后重新安装；长期使用应按 4.3 固定签名。
- `INSTALL_FAILED_VERSION_DOWNGRADE`：新版 versionCode 不能低于已装版本。更新 `package.json` 版本并重新构建；或在允许删除旧数据时卸载旧版。
- 手机自带安全中心阻止 Debug APK：按系统官方安装说明操作，不要关闭设备全部安全防护。部分工作设备、受管理手机可能禁止侧载。
- 旧机型白屏/功能缺失：更新 Android System WebView（部分机型由 Chrome 提供）；此项目要求现代 WebView。确认安装包本身包含 `assets/public/index.html`。

## 7. 方向感应与拍摄操作

网页预览继续使用 `DeviceOrientationEvent`。安装版优先调用本项目自写的 Capacitor 插件 `FengxiHeading`，从 Android `SensorManager` 读取系统融合旋转向量：

- `TYPE_GAME_ROTATION_VECTOR` 优先用于短时间相对旋转，原生请求约 60 Hz，实际频率由设备与系统决定；避免直接用易受金属与磁场影响的电子罗盘角度追踪每次转身。
- `TYPE_ROTATION_VECTOR` 提供绝对方向辅助；缺失时尝试地磁旋转向量，再尝试加速度计+磁力计。设备不具备适合的传感器时退回网页方向感应或手动方向模式。
- 三轴旋转矩阵通过 `HeadingMath.yaw()` 提取水平转向，网页端处理角度跨越 0/360°、校准和平滑。没有外部定位服务，不移动虚拟 GPS 点。
- 方向传感器在应用进入后台时注销，返回时重新注册并重建相对角度参考；停止感应时同样注销。短时拍摄建议校准后使用相对基准，长期可能出现陀螺仪漂移。
- 无硬件传感器权限弹窗要求；没有请求真实 GPS、通讯录、相机等权限。原生旋转传感器不等于测绘级罗盘，真机精度仍取决于硬件、手机姿态及干扰。

### 7.1 开启隐藏拍摄控制

1. 打开地图，连续点击左下角比例尺 **5 次**（间隔别超过约 1.6 秒）。
2. 选择「初始拍摄画面」：搜索风南冲浪店、地图首页、搜索风北冲浪店、步行路线预览或两店特写。
3. 方向感应默认开启。检查后台显示 `Android 原生`、跟踪模式及数据频率；若暂无数据，转动手机并点击「授权 / 检测」。
4. 先选「灵敏跟手」，如仍觉得有滞后，选「直接响应（无滤波）」。若屏幕特写时略抖，可选「稳定防抖」。
5. 按演员正常手持姿态面向预定地图方向，输入对应角度（北 0°、东 90°、南 180°、西 270°），点击「校准当前方向」。地图保持正北朝向时测试最直观。
6. 点击「应用并恢复拍摄画面」重置视角；或点「返回地图」保留当前视角。可以设定人物虚拟位置、距店显示、是否显示虚构码头等。

若演员必须在固定位置转身但手机没有可靠传感器，可以关闭感应，用模拟朝向滑块设定光标。使用已知方向校准，不必开启真实位置权限。

## 8. 离线能力、网络权限与资源检查

本应用不存在外部地图 API、地图瓦片请求、远程字体、远程图片、统计 SDK、登录或在线更新机制。`www/index.html` 内嵌所有地图图形、CSS、JS，使用手机本机系统字体。`server.hostname=localhost` 是 Capacitor 的内部虚拟资源地址，WebView 拦截并直接读取 APK 中的静态资源，不是让用户访问网站或启动本地服务器。没有 `server.url`；禁用 CapacitorHttp、CapacitorCookies 代理及明文流量，CSP 禁止网络连接。

Android Manifest 明确移除 `INTERNET`、`ACCESS_NETWORK_STATE`、`ACCESS_FINE_LOCATION`、`ACCESS_COARSE_LOCATION`。CI 对最终合并后的 APK 权限再次检查，因此不仅检查源码声明。原生方向插件只读取设备内传感器，不需要网络权限或定位权限。无 GPS 读取；蓝点是拍摄指定虚拟位置。

**构建时联网与使用时联网是两回事。** 云端首次编译需联网下载依赖，但 APK 的运行资源是本地的。当前已通过断网浏览器渲染及零外部请求检查；仍应在真实 APK 和至少一台实际拍摄手机上执行下列飞行模式冷启动测试。

## 9. 已完成的测试与需要验收的测试

| 检查 | 本次状态 |
| --- | --- |
| `npm test`：路径、配置、资源 URL、JS 语法、地图数据、两店南北关系 | 通过（不依赖第三方包） |
| Java 纯数学测试 `HeadingMathTest`：35 组角度/握姿与面朝下退化情况 | 通过（JDK 21） |
| Chromium 离线渲染：320×568、360×780、390×844、430×932、844×390 | 通过（浏览器载入本地 HTML 源码，offline=true，无网络请求；非真机 WebView） |
| 两店标签、搜索、路线开关、后台场景 | 上述五个尺寸通过 |
| 模拟原生桥接：90°、180°、270°、360°、跨零点、校准、后台返回、关闭传感器 | 通过；并验证地图和人物位置未改变 |
| npm 真实依赖安装、真实 Capacitor 平台生成、Gradle APK 编译 | 当前环境网络/Android SDK 受限，尚未执行；需首次 GitHub Actions |
| 最终 APK 资源、实际 Manifest 权限、包名、签名 | 已配置 CI 自动检查，等待首次真实构建执行 |
| Android 真机安装、离线冷启动、原生传感器频率/精度、系统状态栏 | 需在拍摄设备上实际验收 |

可以复现已完成的无依赖检查：

```bash
npm test
```

可选 Java 测试（需 JDK 21）：

```bash
mkdir -p artifacts/heading-test
javac -d artifacts/heading-test native/android/app/src/main/java/com/fengxi/propmap/HeadingMath.java tests/HeadingMathTest.java
java -cp artifacts/heading-test HeadingMathTest
```

可选浏览器冒烟测试（不属于应用运行依赖）：安装 Python 3、Playwright 和 Chromium，执行 `python tests/browser-smoke.py`。可用环境变量 `CHROMIUM_PATH` 指定 Chromium 可执行文件；没有系统 Chromium 时需提前 `python -m playwright install chromium`。脚本用 Playwright 的 `set_content` 将本地 HTML 字符串渲染到浏览器，在离线模式下检查请求及操作，输出 `artifacts/browser-tests/preview.png`、`closeup.png` 和 `results.txt`。它不是 WebView 运行验证。

### 真机验收清单（建议 APK 首次构建后逐项勾选）

- [ ] 新安装后，先断开 Wi-Fi 和移动数据，再开启飞行模式，直接从桌面冷启动；无需浏览器、VPN 或登录。
- [ ] 地图、道路、字体、全部图标和搜索框正常显示；沙滩无标注，风北/风南两店在窄巷相对。
- [ ] 默认地图无导航线；搜索、点店、路线开关、缩放、平移、双指旋转正常。
- [ ] 真实状态栏、底部系统手势/三键区域没有与搜索框、详情卡重叠；尝试横竖屏和实际拍摄机型。
- [ ] 点击比例尺五次进入后台，显示 Android 原生感应数据，记录实际报告的 Hz 和方向。
- [ ] 站立正常握手机校准到 0°，原地依次顺时针转约 90°、180°、270°、360°；光标相应旋转，虚拟人物位置及底图不动。建议先用直接响应模式，观察转向延迟和回到原方位的偏差。
- [ ] 换普通倾斜、接近竖直握持姿势重复；若偏差较大，远离磁性手机壳、扬声器、大型金属设备后重新校准。相对传感器仍可能有漂移，长时间拍摄前重校。
- [ ] 切到桌面再返回，确认感应恢复；手动关闭方向感应后光标可由后台滑块控制。
- [ ] 检查系统应用权限，确认不需要网络、位置等；核对 GitHub `permissions.txt`。安装同签名的新版本进行覆盖更新测试。

若 APK 显示空白、启动崩溃或传感器未连接，请优先保留 GitHub Actions 构建日志、APK 版本与手机型号/Android 版本，以及 `adb logcat` 中的应用错误（避免分享其他应用的隐私日志）。

## 10. 后续修改与自动更新编译

常规美术修改只需编辑 `www/index.html`：

- 地名和商铺坐标：搜索 `const places=`；风北和风南为 `north`、`south` 两个 POI。
- 地形：SVG 中 `world` 图层以及 `mainRoad`、`localRoads`、`roofs`。
- 布局、字号、颜色：文件顶部 `<style>`。
- 定位和路线：`locs`、`routePath()`、`distance()`。
- 方向算法：`poseHeading()`、`acceptRelative()`、`acceptAbsolute()`、`pushHeading()`；Android 传感器逻辑在 `native/android/.../FengxiHeadingPlugin.java` 与 `HeadingMath.java`。
- 应用版本：`package.json` 的 version，例如从 `1.3.0` 改为 `1.3.1`。如已经提交 lockfile，请同步更新其根项目版本（联网时 `npm install --package-lock-only --no-audit --no-fund`）。

提交并推送后自动触发 Actions：

```bash
npm test
git add www native scripts tests package.json .github capacitor.config.json
git commit -m "Update Fengxi map"
git push
```

若修改或新生成了 `package-lock.json`，也执行 `git add package-lock.json` 后提交。以后每次 push 都可在 GitHub Actions 查看对应构建并下载新 APK。需要手机安装新版，而不是由地图偷偷联网更新。

## 11. 交付边界

所有地图地形、建筑、道路关系与虚拟商户均基于剧本和卫星截图进行影视道具近似重绘；非真实导航、精确测绘或高德官方产品。两家冲浪店的位置和距离、虚构码头与路线均可根据现场走位进一步修改。不同 Android OEM/WebView 与手机传感器不保证完全一致。首次 CI 编译通过、实际手机完成离线和方向跟随验收后，再将该 APK 作为正式拍摄版本使用。
