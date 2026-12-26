# 同文输入法(Astra) 开发交接

## 2026-12-26 Astra 25 候选，待三星实机覆盖验证

- `src` 从 `69cec57f` 快进至 `04fe9cff`，与 upstream/develop 相同。已备份 `archive/astra24-before-private-20261226`。候选分支 `integrate/astra25-private-20261226` 的合并提交 `27aa344c` 双亲为 `0c41fe85` 和 `04fe9cff`。APK 源码 `3ee759a6`。下次整合从本候选继续，`develop` 保持正式 24。
- 上游新增 20 个提交。librime 升至 1.19.0 后的 `b15f0138`，改用内置日志。密码框始终不学习，应用请求隐私时默认不学习，可在常规设置调整。另改进虚拟键可打印字符上屏、方向键选区的 Shift 保持、浮动键盘弹窗位置和剪贴板规则过滤。布局计算移至 KeyboardView，符号固定栏复用键盘按键。构建依赖包括 AGP 9.5.3、Kotlin 2.5.0 和 Spotless 8.12.0。
- 冲突在 Rime.kt 和 KeyView.kt。保留上游输入上下文与隐私选项，部署、同步、回滚仍串行并在关闭引擎后处理文件，重建输入会话时恢复请求的隐私状态。按键组合与长按清空编码统一使用键盘索引。Astra 常用符号的候选及面板两个入口都遵循隐私设置，延迟到达的私密候选不会在换框后计数。标准主题与上游一致。未变更用户数据格式、外部目录或数据库迁移逻辑。
- 首轮合并构建发现新版 Spotless 与 OpenCC 任务没有明确顺序，另有换行及格式差异。修复后 wrapper 9.8.2 完整重跑通过，357 项应用测试无失败或跳过，含 4 项符号隐私测试。spotlessCheck 通过，lint 0 errors / 46 warnings。使用模拟 Rime API 对当前 SessionPool 做了复用、隔离、失败、淘汰、清空及重建测试。49 项 APK 资源匹配清单，48 个共享文件与 24 逐字节一致。ARM64 动态依赖、关键 JNI 入口、包名、签名和对齐均通过检查。日志 E:/trime-build-env/astra25-check/final.log。首组 Gradle 166228 和 Kotlin 166220、47176 自动退出，确认环境独占后 wrapper --stop 关闭 123208、167008，最后两项退出前工作集约 3.71 GiB，复查五个 PID 均已退出。
- NAS `trime-debug/candidates/trime-astra-25-private-candidate-arm64-v8a-debug.apk`，versionCode 20270120。SHA256 回读为 `9cda54595b0a8126b2cda6eede4f6235a37bcc72746193a2a7f56619ca90b83a`。同签名恢复包 E:/trime-build-env/astra25-check/astra23-recovery-20270121.apk 基于已实测的 23，除清单版本号以外内容一致，未装机。后续新包至少 20270122。
- USB 和无线调试均无设备。引擎、构建依赖及输入上下文已变化，不替换正式版。下次核对三星实际版本，先备份私有及外部数据再原地覆盖。检查冷启动、拼音、数字小数点、Shift、浮动预览和两个符号入口。用测试字符确认普通框会累计频次，密码与隐私框不会，换框及部署后仍正确。核对词库、剪贴板、收藏、删词和常用记录后再考虑转正。

## 2026-12-19 Astra 24 正式交付

- 纯上游 `src` 已快进到 `69cec57f`，整合提交 `9ae1a1e8` 的双亲是 Astra 23 的 `a08235c7` 和该上游提交。个人主线 `develop` 从 21 连续纳入 22、23 和 24，包含自 `cdfd0958` 起的 19 个上游提交。备份分支为 `archive/astra21-before-astra24-20261219` 和 `archive/astra23-before-contrast-20261219`。
- 本周上游 4 个提交。开关图标下方的标签按键盘背景检查对比度，不透明纯色低于 4.5∶1 时选用黑色或白色。另新增发布打标签脚本、更新 cliff 模板和贡献者公约。标签组件、标准主题与上游一致，保留 Astra 的雾凇更新入口。按最终包中的颜色计算，Solar 为 8.85∶1，Luna 为 11.26∶1，均保留原色。
- 本轮无连接的三星设备。相对已实测的 23，运行时代码仅更改开关标签颜色，打包后的 AndroidManifest.xml 解析结果仅版本号改变，48 个共享文件及 ARM64 原生库逐字节一致。未更改启动、会话、数据库、文件路径或迁移逻辑，未操作手机。24 的真实覆盖和标签显示尚未实测。
- APK 源码 `53e7b93e`，versionCode 20270118，包名 `com.osfans.trime.debug.fresh`，签名与正式 21 和实测 23 一致。仓库 wrapper 9.8.2 仅构建 arm64-v8a，336 项应用测试全部通过，0 跳过，spotlessCheck 通过，lint 0 errors / 59 warnings，49 个打包资源全部匹配清单。日志 E:/trime-build-env/astra24-validation.log。确认无其他构建后用 wrapper --stop 正常关闭，Gradle 51752、Kotlin 38176 均退出，释放约 3.24 GiB 工作集。
- NAS 正式目录 `trime-debug/trime-astra-24-arm64-v8a-debug.apk` 与同名 .sha256 已回读，SHA256 为 `c7d46905b05204f7fc457d81218568ea8e0dc39385f6fcf561c66825de93a4ba`。本机 E:/trime-build-env/astra24-check/astra23-recovery-20270119.apk 由实测 23 仅提高清单版本号并重新签名，已核对包内文件、签名与对齐，未装机。需要恢复时先备份再原地覆盖，避免卸载或清空数据。后续新包至少 20270120。

## 2026-12-13 Astra 23 三星实机验收

- SM-S9360 先备份应用私有数据和外部目录，再从 22 覆盖到 23，设备 APK 摘要与下方 23 候选一致。强停后系统切换输入法，重新选择 Astra 后主界面和键盘正常，测试进程无崩溃记录。测试框实测“你1.2，给啥”、展开候选翻页与返回、长按菜单、旧删词效果、常用首页和两个“更多”入口。测试框和系统设置搜索框验证了共享及按应用独立中英文，结束后恢复原先的共享模式。
- 剪贴板单行、多行、滚动和收藏夹切换正常。100 条原记录逐条保留，收藏原为 0，数据库完整性检查通过，常用记录及删词文件摘要不变。没有置顶样本，未粘贴私人条目，未重新部署或重新导入。原始记录 E:/trime-build-env/astra23-device/verification.md。

## 2026-12-12 Astra 23 候选：剪贴板条目布局与构建维护

- `src` 已快进到 `092f5d6a`（12 月 9 日），较 Astra 22 新增 5 个提交。已备份 `archive/astra22-before-clipboard-20261212`，从 Astra 22 候选分支继续，真实合并提交 `b10c0f43`，APK 源码 `e5465cd9`。剪贴板直接采用上游实现，无需额外布局补丁。
- 剪贴板条目外缘和行间留白统一、单行文字垂直居中，字号改用主题的 `style/key_text_size`。另外补充应用商店简繁中文标题、把原生构建配置计入 JNI 缓存键、统一 CI 读取 CMake 版本、移除过时 Make 目标。相对 22 没有更改剪贴板数据库、词库、外部目录或会话实现。
- 补记 12 月 5 日实机范围：SM-S9360 已从正式 21 覆盖到候选 22，测试输入框验证“比”、展开候选上下翻页和返回、中文数字键盘 `1.2`、普通中文逗号及原删词记录，最后读回“比1.2，给啥”。当次未验跨应用独立输入状态；不能将此结果记为 23 的覆盖验证。
- 本轮仅 ARM64；APK 与 22 包名和签名一致，49 个资源通过最终包清单验证。与手机已安装的 22 逐文件对照，48 个共享资源及 `librime_jni.so` 字节完全相同。336 项应用测试全部通过，0 跳过；spotlessCheck 通过，lint 0 errors / 57 warnings，实际运行 :app:calculateNativeCacheHash 生成 64 位十六进制摘要。NAS 回读 SHA256 一致。完整日志 E:/trime-build-env/astra23-validation.log；确认没有其他编译任务后使用 wrapper --stop，核实本轮三个 PID 52712、49456、54428 全部退出（约 3.78 GiB 工作集）。未连接手机，未读取或改动用户数据；尚未验证实际剪贴板渲染、真实升级和跨应用输入。
- 23 候选版本 20270116，NAS 相对路径 `trime-debug/candidates/trime-astra-23-clipboard-candidate-arm64-v8a-debug.apk`，SHA256 `f8b2e5815119b00b80953b46c8419f1de264d7b34e3aa9fc640f44a133c60ad3`。已按手机现有 Astra 22 准备并验签前向恢复包 E:/trime-build-env/astra23-check/astra22-recovery-20270117.apk；后续新 APK 至少 20270118。
- 个人主线保留正式版 Astra 21（`b7557651`）。下次先备份手机，做 22 → 23 原地升级，再检查设置冷启动、两应用独立中英文状态、展开候选删词、小数点、两个符号入口，以及剪贴板一行/多行/置顶条目的显示和点选。核对原有数据后再提升为正式版。

## 2026-12-05 Astra 22 候选：按应用保存输入状态、展开候选操作栏

- 从实测主线 Astra 21（`b7557651`）备份到 `archive/astra21-before-app-sessions-20261205`。纯上游 `src` 快进 10 个提交至 `652f1fa0`（12 月 3 日），在候选分支 `integrate/astra22-app-sessions-20261205` 真实合入（`97912711`）。APK 对应源码 `d1054b80`。正式主线不变。
- “共享输入状态”仍是默认；选“按应用”时最多保留 8 个应用会话，分别保留方案和输入选项，离开应用清除未上屏组合串；超过容量回收最久未用的会话。展开候选页从第一项显示，新增返回、退格、上下翻页，长按退格可重复。上游还重构了键盘页面导航、改进构建网络超时并整理测试。
- Astra 部署、同步和失败回滚仍在互斥区执行，先关闭原生会话再操作词库，等原生维护结束后恢复当前应用。会话切换或销毁时清除选项缓存。原版/雾凇配置导入、设置、按键调用改用新连接接口；符号“更多”分类改由新符号页面展示。应用包名和证书与 21 相同，未改数据库格式、用户词库路径、常用记录或外部目录。本轮未写入手机。
- 336 项应用单测通过，无失败、错误或跳过（上游合并和删减旧用例）；涵盖 Astra 布局、符号历史、维护互斥及新页面返回栈。构建机上另以模拟 Rime API 测试真实 SessionPool 的切换与复用、创建失败、容量淘汰、维护清空和重建。最终 APK 49 个资源通过清单校验，48 个共享文件与正式版 21 逐字节相同。五种简繁转换、ARM64 动态库依赖及相关 JNI 入口核验通过。spotlessCheck 通过，lint 0 errors / 57 warnings；NAS 回读摘要一致。完整构建日志 E:/trime-build-env/astra22-release.log。确认没有其他构建后，使用 wrapper --stop 并复核 PID 64132 和 62760 均已退出，释放约 4.75 GiB 工作集。
- NAS 候选 `trime-debug/candidates/trime-astra-22-app-sessions-candidate-arm64-v8a-debug.apk`，versionCode 20270114，SHA256 `f90a59ada1a3b7a6d19df632cb8413d6910cbf8658398ab02122bcf7897bc879`。同签名、基于正式版 21 的前向恢复包在 E:/trime-build-env/astra22-check/astra21-recovery-20270115.apk；后续新包版本号至少 20270116。
- USB 和无线 ADB 均无设备。本地检查不能证明真实覆盖升级和输入。下次先备份手机，再从 21 原地升级至 22，实测两个应用之间切换方案/中英文、部署后返回当前应用、展开候选返回/翻页/退格/长按删词、Astra 数字小数点和两个符号入口，并核对原有数据。通过后再合入 develop，正式包不使用候选目录。

## 2026-11-29 Astra 21 正式交付：三星屏幕验收通过

- 安装包对应提交 `33cd8b51`，版本号 20270112，完整继承上游 `cdfd0958` 和 Astra 19/20 的改动。旧候选 20270110 **不要安装**：实机点击“忘记该词”时，旧的 Kotlin 接口委托抛出 AbstractMethodError。已去掉这个多余的代理，候选栏现在直接调用运行中的 Rime 实例。
- SM-S9360 在同文测试输入框点键输入 geisha，实际长按第二候选，点击“忘记该词”。候选从“给啥、geisha、给”变为“给啥、给”；再次点键和强制停止后重开均未复现该词，空格能上屏“给啥”。数字键盘在工具栏分别显示 En 和“中”时点击 1、小数点、2，实际编辑框均读回 ASCII `1.2`。竖屏浮动及停靠切换通过，已恢复停靠和设备原充电亮屏设置。
- 456 项应用测试通过，spotlessCheck 通过，lint 0 errors / 57 warnings，最终包 49 个资源清单验证通过。手机安装包与 NAS 正式目录 `trime-astra-21-arm64-v8a-debug.apk` 回读 SHA256 一致：`614d04a61d03d374cad15586f8f278903b69202eb17cb5679844f52785266431`。本机已准备同签名、基于 Astra 18 的恢复包 20270113；下一正式包至少 20270114。构建结束使用 Gradle wrapper 正常停止本次守护进程。

## 2026-11-29 Astra 21：已覆盖安装，待解锁后验证键盘操作

- `src` 已同步至 `cdfd0958`，上游内置最小方案改为 rime-pinyin-simp。候选分支 `fix/astra21-delete-decimal` 基于 Astra 20 并真实合入该上游；APK 对应源码 `8673cb2f`。
- Astra 数字键盘的小数点直接提交 ASCII `.`；普通中文键盘标点映射不变。候选长按菜单保留 Rime 原生遗忘逻辑，并按输入方案保存用户明确删除的候选，解决只读词典反复返回同一词的问题。
- SM-S9360 已从 Astra 18 原地升级到 21（versionCode 20270110），同签名、默认输入法已核对，设置冷启动成功。升级前已备份私有和外部数据，同签名恢复包 20270111 已准备；升级前后数据库核对通过。不要重新卸载安装或清空数据。
- 在手机的隔离测试目录、使用设备已部署的雾凇方案加载本版原生库：输入 geisha，删除前有“给啥、geisha、给”，删除后为“给啥、给”；隔离进程重启后仍有效，空格选择首项正确。该检查没有修改用户目录里的删词记录，不能代替在实际候选栏长按。
- 456 项应用测试通过，spotlessCheck 通过，Lint 0 errors / 57 warnings。49 个打包资源通过清单检查。已安装包与 NAS 候选 SHA256 均为 `dc59ecbc5123def9b2846c79f56b6797bb118ffa889a23ad5c4a50a0e67513d7`。
- 待手机解锁：在同文的“测试输入”实际长按 geisha，选择删词，重新键入并验证相邻候选；分别在中文、英文模式进入数字键盘输入 1.2，核对编辑框实际字符。通过后才提升为正式版，当前个人主线仍为已验证的 Astra 18。

## 2026-11-28 astra-20 候选：浮动键盘与 librime 1.18.0

- `src` 快进到 `13e7ebc1`（11 月 27 日）；自 Astra 19 基线新增 23 个上游提交。候选分支 `integrate/astra20-floating-20261128` 从上周候选继续，`f0bfed1b` 为真实上游合并；旧候选保存在 `archive/astra19-before-floating-20261128`。三星实测正式主线仍为 Astra 18（`b01fbbc7`）。
- 上游浮动键盘可通过工具栏切换，竖屏默认停靠，横屏默认浮动，可在当前横屏会话停靠。保留浮动卡片、拖动、缩放、候选弹窗触摸和屏幕边界处理。另有简中、繁中和英文文案及数量提示改进、librime 1.18.0、原生构建和 OpenCC 运行时精简。Astra 布局、标准主题、配色和符号历史未改；相对候选 19，最终 APK 内的共享资源逐文件相同。
- 本地适配 `09958f7f`：上游会直接覆盖已编译的用户词典，失败时还会删除它。现在同目录编译到临时文件，通过后原子替换；写入失败、空结果或无法原子替换均保留原文件。源 .txt 不动。新增测试验证中途失败保留旧词典并可重试。本轮未变更剪贴板、收藏、词库迁移或外部同步逻辑，未写入手机数据。
- 仅 ARM64，沿用正式版包名和证书；versionCode 20270108，已避开 20270107 恢复号。APK 来源 `09958f7f`，SHA256 `151b6c3ad0b1e0787356b2f892b7bdc72aaa42a9395866f0a3e9d6f3f6059881`。NAS 相对路径 `trime-debug/candidates/trime-astra-20-floating-candidate-arm64-v8a-debug.apk`，校验文件同名加 .sha256。
- 本地回归 456 项通过（含 62 项浮动几何与模式用例），0 失败/错误/跳过；最终包 56 个资源与清单匹配，动态库依赖、OpenCC JNI 入口已核对；使用 APK 解出的词典在构建机实际验证了五种简转繁配置。spotlessCheck 通过，lint 0 errors / 57 warnings；NAS 回读摘要一致。确认构建独占并结束后使用 wrapper --stop，核实三个本轮守护进程全部退出（约 5.0 GiB 工作集）。完整日志 E:/trime-build-env/astra20-final.log。
- USB、无线 ADB 均无设备；未验证覆盖启动、实际输入和浮动触摸，不发布到正式目录。下次先备份手机、准备同签名 versionCode 至少 20270109 的可覆盖恢复版，再从实际安装版本直接覆盖到 20。验收设置冷启动、拼音及简繁、横竖屏浮动/停靠/弹窗、Astra 数字及两个符号入口、原有数据。通过后方可快进个人主线。

## 2026-11-21 astra-19 候选：预编译 OpenCC 词典，待三星覆盖验收

- 纯上游 `src` 已快进到 `8ef9ff82`。候选分支 `integrate/astra19-opencc-20261121` 真实合入该提交，APK 源码 `b2a9131c`。主线与备份 `archive/astra18-before-opencc-20261121` 保持已验证的 Astra 18（`b01fbbc7`）。
- 上游新增 1 项：在构建机运行 OpenCC 的 CMake 数据规则，随包交付 22 个二进制词典，补齐简转繁、台湾、香港等五份配置缺少的地区短语生成词典。与 Astra 18 的 APK 对照，共享资源只新增 22 个词典、移除 21 个旧文本文件；未改数据库、用户词库、布局或同步代码。本轮不触碰手机数据。
- Windows 构建使用环境脚本、x64 VS 2019 Build Tools 的 vcvars64、CL=/utf-8、显式 HOST_PYTHON 和仓库 Gradle 9.8.2 wrapper。393 项应用测试全部通过；spotlessCheck 通过；lint 0 errors / 69 warnings；最终 APK 的 56 个资源通过清单摘要校验。用本机 OpenCC 加载最终 APK 解出的词典，s2t、s2tw、s2twp、s2hk、s2hkp 均能将“汉语”转换为“漢語”。这不是 Android 覆盖升级或输入验收。
- 仅 ARM64；包名和证书与 Astra 18 相同，versionCode 20270106 高于已预留恢复版 20270105。候选位于 NAS 的 trime-debug/candidates/trime-astra-19-opencc-candidate-arm64-v8a-debug.apk，同目录附 .sha256；回读 SHA256 为 `87311f2f6c4010dc1a34376b2178caaa83af6aaae8a5253d8b895dacc0037b9f`。构建日志 E:/trime-build-env/astra19-validation.log。确认无其他构建后正常停止守护进程，PID 66144、64336、61900 已退出。
- 当前 USB 和无线 ADB 都没有发现手机。下次先备份设备现有数据，准备同签名且 versionCode 至少 20270107 的可覆盖恢复包，再做 18 → 19 原地升级，验证设置冷启动、键盘、拼音上屏、简繁转换、共享资源替换及原有用户数据。通过后才将候选并入 develop 并交付正式包；不要把本候选当成已验收版本。

## 2026-11-19 astra-18：恢复上游主线，三星实机覆盖验证

- 基线 `b1c2412e`（上游 11 月 15 日），较 `a6307961` 前进 13 个提交；包含分词失败保护和后台预览、键盘与图像的内存优化、librime/spdlog、区域设置修复。完整保留上游提交；按住退格清除组合输入仍走 Astra 自定义手势。
- `378c9475`：数字布局的十个数字走直接上屏。普通符号键盘和工具栏的“更多”页共用方块等分类的内容，选分类只导航，选符号才提交。上游标准主题的符号处理不变。
- SM-S9360 从 astra-16（20270102）保留数据覆盖到 20270104；设置冷启动、键盘弹出、数字 `123` 和中文逗号、两个入口打开方块并分别选 `▀`、`▁`，最终输入框 `123，▀▁`。核对旧剪贴板行及升级前新库已有行均保留；此机旧收藏为空。未覆盖的输入方案和其他机型不在本次验收范围。
- 一次性回退包（20270105）仅用于故障恢复；下一正式版本至少 20270106。覆盖前备份、同签名回退包及已验证 APK 的摘要见本机构建交付记录；用户数据不入 Git 或 NAS。

## 2026-11-11 astra-17：上游整合版修复候选，等待实机调试

- 当前工作分支 `fix/astra17-upstream-assets` 从 `archive/astra15-startup-regression` 恢复完整上游整合代码，基线仍为 `a6307961`。不是恢复版主线，不宣称已同步本次之后的新上游。
- `develop` 保持 astra-16 恢复版；本候选不合入主线，不安装手机，每周自动化继续暂停。用户约定下次连接手机再边调试边修改。
- 已知启动异常：astra-15 APK 的 `checksums.json` 包含不存在的 JPVariants/JPVariantsRev。清单生成改为按本次资源树重新计算，Windows Git 链接先解析真实内容；assemble 自动核对最终 APK 的所有清单文件与 SHA256，缺失、篡改、未声明或未解析链接直接构建失败。
- 准备从 astra-16 再升级：不再跳过旧“已迁移”标记对应的恢复数据库；按内容合并、分配新行 ID，保留两版不同记录及源文件；新增 `astra-upgrade-17/private` 快照，保留版本 15 快照。真实 Room/SAF 升级路径仍待手机验证。
- 候选 versionCode `20270103`，下一次测试前先备份手机现有数据，并准备可覆盖该版本的恢复包（versionCode 至少 `20270104`，支持还原测试前旧库），禁止卸载清数据或直接重装旧低版本包。完成后只在主线实机验收通过时恢复自动化。
- 详细修复和验证记录见 [astra-17-upstream-candidate.md](astra-17-upstream-candidate.md)。本分支构建使用仓库 wrapper Gradle 9.8.2；结束核实空闲再停止全部本任务 Gradle/Kotlin 进程。

## 2026-11-11 紧急恢复：astra-15 启动闪退

- 用户实机反馈 astra-15 设置应用和键盘均闪退。此前构建/单元测试通过不等于可用；astra-15 撤回推荐，NAS 增加禁止安装说明。尚无设备崩溃日志，不能声称已确认根因。
- 每周自动化 `astra` 已暂停，避免继续自动交付。待用户确认恢复和启动回归通过后再恢复；保留完整上游迁移的长期目标，但不能直接重新发布 astra-15。
- 紧急恢复包 astra-16 基于 astra-14 `b03799b1` 完整运行代码，仅提高 versionCode 至 `20270102`（大于 astra-15 的 `20270101`）并增加旧剪贴板/收藏恢复。包名、签名不变，可以按升级覆盖安装，禁止卸载或清除数据。
- 数据库恢复只复制缺失的旧 `clipboard.db`/`collection.db`，来源优先 `.legacy`，其次 astra-15 完整快照。保留 `clip.db`、原始 `.legacy`、设置、词库和常用记录；不覆盖已有旧数据库。新库独有记录仍保存在新库中，尚不自动反向合并。
- astra-16 恢复期间使用 astra-14 的 Gradle 9.5.1 / NDK 28 环境（加载环境后 `gradle.bat`），不是下方 astra-15 的新版 wrapper。结束后使用同版本 `gradle.bat --status/--stop` 收尾。

## 2026-11-09 astra-15：完整跟进上游

- 维护策略改为“完整最新上游 + Astra 扩展”，替代下方历史记录的选择性合入/暂缓策略。`src` 已同步推送至 `a6307961`；个人主线仍为 `develop`。
- 本轮从上游 `a6307961` 创建迁移分支，保留最新主题 DSL/诊断、StorageAccess 双向同步、统一剪贴板数据库、Direct Boot、Shift 和新版工具链；Astra 功能适配新接口，标准主题资源保持上游。详见 [迁移与数据兼容说明](astra-15-upstream-migration.md)。
- 旧主线备份 `archive/astra14-before-upstream-migration`（`b03799b1`）。升级前自动快照旧设置/数据库/常用记录；首次外部同步备份两端并以现有本地内容建立基线。保持包名及签名，覆盖安装，不卸载旧版。
- ARM64 构建、389 项测试（0 失败/错误/跳过）、spotlessCheck、lint（0 errors / 67 warnings）通过。版本号从 `20261101` 升至 `20270101`，签名与 astra-14 相同；未进行三星实机覆盖安装或 SAF/数据库迁移验收。
- 安装包交付编号 astra-15，下一编号 astra-16；固定目录 `\\192.168.1.171\codex\trime-dev\trime-debug`，APK 和 SHA256 不覆盖旧版。
- 每周自动化 `astra` 已改为完整上游迁移策略，仍为每周六北京时间 10:00。构建必须使用仓库 `./gradlew.bat`（9.8.2），不使用环境 PATH 中旧版 `gradle.bat`；完成后按下方流程停止空闲守护进程。
- 上游已移除的旧 OpenCC 子模块目录归档至 `E:/trime-build-env/archives/OpenCC-pre-astra15`；新版使用 librime 内置 OpenCC，未删除旧源码或构建缓存。

## 每轮构建必须执行的资源收尾

构建、测试、打包全部结束后（包括失败），执行 [构建资源收尾流程](astra-build-cleanup.md)：确认同一环境无其他编译任务后，正常停止不再需要的 Gradle/Kotlin 守护进程并核实退出。保留缓存和产物，不批量终止 Java。每周自动化 `astra` 已纳入此步骤。

## 2026-11-08 astra-14 最新状态

- 自动化 `astra` 已启用：每周六北京时间 10:00 检查并同步上游，Astra 布局和功能优先。个人主线仍为 `develop`，不新建 main。
- `src` 已同步并推送至 `102b9cd2`（新增 55 提交）；个人线整合 12 项独立修复，存储/数据库/主题重构与工具链升级暂缓，详见 [astra-14-upstream-and-fixes.md](astra-14-upstream-and-fixes.md)。
- 修复 Solar/Luna 跟随系统：升级首次加载 Astra 时恢复跟随，手动切换不再永久关闭跟随，下一次系统明暗变化自动恢复；以后在设置主动关闭仍生效。
- 常用列表过滤截图中的 `@ / % #` 和全角形式；加载已有历史时同样过滤，保留 emoji 和其余符号频次。
- 代码提交 `12e7e1fe`。ARM64 构建、297 项测试（0 失败/跳过）、lint（0 errors，81 warnings）、签名、包标识和 ABI 检查通过；没有三星实机验证。
- NAS 交付 `trime-astra-14-arm64-v8a-debug.apk` 及 `.sha256`，本地/NAS 哈希一致；下一编号 astra-15。

## 2026-10-13 astra-13 最新状态

- `src` 已完整同步上游 `e4934abf`（新增 41 个提交）并推送；个人主线仍是 `develop`。
- 个人主线选择性合入符号面板 `ascii_punct` 选项名修正，以及切回中文解除 Shift 锁定；主题、存储、Direct Boot 等大型重构暂缓。提交来源与取舍详见 [astra-13-upstream-sync.md](astra-13-upstream-sync.md)。
- ARM64 构建、271 项测试（0 失败、0 跳过）、lint、签名及包标识检查通过；尚未进行三星实机验证。
- NAS 交付 `trime-astra-13-arm64-v8a-debug.apk`，同目录 `.sha256` 记录哈希，本地与 NAS 一致。下一编号 astra-14。

## 2026-09-27 astra-12 最新状态

- 常用栏在统一记录和加载入口排除常见中英文标点，已有条目也在重新进入时过滤，保留数学符号、箭头、中点、emoji 及原频次规则。详见 [astra-12-punctuation-filter.md](astra-12-punctuation-filter.md)。
- ARM64 构建、271 项测试、lint、签名及包标识检查通过；尚未实机验证。
- NAS 交付 `trime-astra-12-arm64-v8a-debug.apk`，同目录 `.sha256` 记录哈希，复制前后相同。下一编号 astra-13。

## 2026-09-27 astra-11 最新状态

- 常用符号改为使用次数降序，同次数最近使用优先；修复常用页点击未累计的问题。重新进入常用页显示新排序，不在连续点击期间跳位。旧记录备份并按每项 1 次迁移，详见 [astra-11-symbol-frequency.md](astra-11-symbol-frequency.md)。
- ARM64 构建、270 项测试、lint、签名和包标识检查通过；尚未实机验证。
- NAS 交付 `trime-astra-11-arm64-v8a-debug.apk`，同目录 `.sha256` 记录校验和，复制前后相同。下一编号 astra-12。

## astra-10 最新状态

- 用户实机确认 astra-9 功能正常；本版扩展纯符号候选收录，支持 `dayu → ＞`、`wuxian → ∞`，沿用 emoji 的历史保存机制。普通文本中的标点不收录。详见 [astra-10-symbol-history.md](astra-10-symbol-history.md)。
- ARM64 构建、268 项测试、lint、APK 签名与包标识检查通过。本版尚未实机验证。
- NAS 交付 `trime-astra-10-arm64-v8a-debug.apk`，同目录 `.sha256` 保存哈希，本地/NAS 一致。下一编号 astra-11。

## 2026-09-25 astra-9 最新状态

- 拼音候选成功上屏后，emoji 自动合并到“常用”记录；普通文字不收录，组合表情保持完整。修复面板旧缓存可能覆盖候选新增历史的问题。详见 [astra-9-emoji-history.md](astra-9-emoji-history.md)。
- ARM64 构建、265 项测试及 lint 通过，APK 签名、包名、显示名、ABI 检查通过；尚无三星实机验证。
- NAS 交付 `trime-astra-9-arm64-v8a-debug.apk`，同目录 `.sha256` 记录哈希，本地/NAS 一致。日志 `E:\trime-build-env\astra-9-validation.log`。下一编号 astra-10。

## 2026-09-20 astra-8 最新状态

- 按用户新要求，将 Astra 两个文本键盘的长按空格从 `Mode_switch` 改为 `VOICE_ASSIST`，提示自动显示“语音”。点击空格、滑动动作及工具栏中英文切换保持原样。
- 复用现有 `switchToVoiceInputMethod`：优先匹配设置中的“首选语音输入法”（用户选择 Whisper+），不可用时采用已有的首个语音输入法回退逻辑。此前主文本键盘没有语音入口，只有其他备用布局存在绑定。
- YAML 语义比对确认仅两处长按绑定改变，更新现有布局测试；262 项测试、ARM64 构建、签名及包标识检查通过。未进行三星/Whisper+ 实机验证。
- NAS 交付 `trime-astra-8-arm64-v8a-debug.apk`，同目录 `.sha256` 记录哈希，复制前后相同。构建日志 `E:\trime-build-env\astra-8-validation.log`，下一编号 astra-9。

## 2026-09-19 astra-7 最新状态

- Astra 符号页将“常用”（HISTORY）移至 emoji 前，其他标签相对顺序和内容保持不变。工具栏符号按钮使用独立的 `liquid_keyboard_history` 动作，每次打开明确选中常用页；原有 emoji 动作保留。
- 仅改动 Astra YAML。语义比对确认除顺序和入口外配置不变；ARM64 构建、262 项测试、签名、包名、显示名及 ABI 检查通过，未重复运行 lint。尚无三星实机验证。
- NAS 交付 `trime-astra-7-arm64-v8a-debug.apk`，同目录 `.sha256` 记录哈希，复制前后哈希一致。日志：`E:\trime-build-env\astra-7-validation.log`。下一编号 astra-8。

## 2026-09-10 astra-6 最新状态

- 当前主线 `develop`。独立 Astra 主题、Solar / Luna 和模式图标、Z 提示修正均已合入；主题配色提交 `a2a6406f`，上游合并提交 `310649ad`。详见 [astra-6-refinements.md](astra-6-refinements.md)。
- `src` 与上游 `develop` 一致，均为 `15487288`，已推送 `origin/src`。本次上游只新增弹窗配色刷新修复，无冲突合入主线。
- astra-6 已交付 NAS，262 项测试、lint、ARM64 构建、签名与包内容检查通过；尚无三星实机验证。下一编号 astra-7。
- 下文为历史记录；其中未提交、未合并和下一编号的描述均按对应版本理解。

## 2026-09-10 astra-4 最新状态

- 切换修复连同 astra-3 工作区已提交为 `4513e1ad`，合并并推送至 `origin/develop`。
- 当前开发分支 `feat/astra-theme`，主题实现提交 `94277e32`；详细说明见 [astra-4-theme.md](astra-4-theme.md)。主题分支尚未合并到 develop。
- Astra 独立主题、标准上游布局还原、主题去重、文本符号长按和数字键盘布局完成。259 项测试、lint、签名及仅 ARM64 的包内容检查通过，仍无三星实机验证。
- NAS 已交付 `trime-astra-4-arm64-v8a-debug.apk`，SHA256 `f834683b1322b5840c2237d2819d0dcb62e68b98f42a51197e7226eacbd3c8e4`，本地/NAS 一致。下一交付编号 astra-5。
- 安装后需要在主题列表选择 Astra，现有选择不会自动替换。手动长按阴阳图标切换明暗会关闭跟随系统明暗，以持久保存手动选择。

## 2026-09-10 astra-3 接手后更新

astra-3 已完成源码修复和 NAS 交付，详细证据、改动和限制见 [astra-3-validation.md](astra-3-validation.md)。本文件下文保留 astra-2 接手时的背景；其中“下次 astra-3”“没有重建 APK”等描述属于旧状态。

- 当前工作区包含 astra-2 原有修改和 astra-3 新增修改，均未提交、未推送。
- 已修复 native 维护结束等待、停机后导入、输入/维护互斥、通知事件丢弃、主题和重启入口互斥；补齐 shared-only 导入所需的目标目录依赖、用户配置保护与备份过滤。
- 新增日志页菜单“导出维护诊断（不含输入内容）”，只导出专用阶段记录，不读取普通日志或个人输入。
- 最终 ARM64 构建、252 项测试、lint、包名/显示名/签名/ABI 检查通过；NAS 和本地 SHA256 一致。产物 `trime-astra-3-arm64-v8a-debug.apk`，下一交付编号为 astra-4。
- 仍未拿到三星实机日志，也没有此次 ARM64 实机验证；不能据本地通过宣称用户故障全部解决。后续先查看实机反馈与维护诊断。

更新日期：2026-09-10。本文是新会话的任务入口，不要求继承旧会话推理。

## 当前任务与实机反馈

用户希望按个人习惯维护自己的同文输入法 fork，名称为“同文输入法(Astra)”，目标仅为三星手机。优先恢复稳定输入，不继续叠加功能。

astra-2 用户最新反馈（未拿到手机日志，原因尚未确认）：

1. 初始化“同步原版”期间，Rime 守护程序部署失败，随后同步失败。
2. 不走同步原版，直接选择外部目录，设置雾凇拼音和 tongwen 样式，也不能切换中英文。
3. Rime 守护程序长时间显示部署中；很久后可以输入，但后台仍显示部署。
4. 点击“同步雾凇”后再次无法输入。

请独立审查启动、部署、外部配置同步、互斥锁和事件通知生命周期。不要把先前模拟器成功当成实机已修复，也不要未经日志就认定只是通知未清除。核对长任务是否正常结束、异常是否恢复引擎、启动是否反复触发部署、状态通知是否正确配对；这些是排查方向，不是根因结论。

用户远程发送需求，无法提供实时 ADB 实机调试。必要时设计可由应用导出的诊断日志，避免输出个人输入内容。不要通过删除用户目录或数据库来掩盖问题。

## 仓库与分支

- 本地：`E:\Work\GitHub\trime`，上层规则：`E:\Work\GitHub\AGENTS.md`。
- 用户 fork（origin）：`git@github.com:AiurArtanis/trime.git`。
- 上游（upstream）：`https://github.com/osfans/trime.git`。
- 上游默认开发主线是 `develop`，不是 master；`main` 是发行线。
- `src`：纯上游镜像，当前 `8351a570`，不加入用户定制。它跟踪 `upstream/develop`。该哈希是此前同步结果，不代表未来最新。
- 本地 `develop`：`09d95310`，跟踪 `origin/develop`。
- 当前工作分支：`feat/fresh-setup-rime-sync`，HEAD `521576cd`，跟踪同名 origin 分支。
- 核心重建提交：`b2a588b2`；`521576cd` 仅文档更正。
- 保留旧线：`feat/backspace-clear-composition`（`4a831d46`）、`fix/v21-rime-ice-stability`（`454912fc`）。不要整体合回旧实现。

重要：astra-2 是当前未提交工作区构建的，不只对应 HEAD。接手前运行 git status/diff，保留以下改动：

- `app/build.gradle.kts`：Debug 显示名改为“同文输入法(Astra)”。
- `app/src/main/java/com/osfans/trime/data/sync/ConfigurationTransfer.kt`：修复原版 files 下只有 shared 时被跳过的问题。
- `app/src/test/java/com/osfans/trime/data/sync/ConfigurationTransferTest.kt`：四个目录选择回归测试，未跟踪新文件。
- `docs/fresh-rebuild.md`：NAS 版本命名和仅 ARM64 的约定。
- 本交接文件。

## 保留的功能要求

- 标准 tongwenfeng 主题：行间距 8，键盘高度竖屏/横屏 230/180。
- 候选基准 22sp；竖屏单码点候选 21sp、双/三码点 23sp，其余 22sp；横屏 22sp，按宽度自然排布，不固定 8 字。
- 仅按下退格时已有组合输入，长按 600ms 清空组合输入；触发后不继续删除宿主文本。没有组合输入时维持正常连续退格。开启按键振动时触发对应反馈。
- 初始化存储页提供“同步原版”，配置导入主存储根目录 `/rime`（`/storage/emulated/0/rime`）。首次 Android 目录授权不可绕过。
- 更多菜单提供“同步雾凇”：点击自动从官方仓库下载并更新、时间戳 .bak 备份、成功/失败提示；不应每次弹目录选择器。
- 保护用户 custom YAML、自定义短语、用户数据库和已有设置，不擅自改变已选方案。
- 历史需求还包括数字九宫格右上角退格、右上角下两格空格，及常用符号持久化；本次纯上游重建没有迁移这些功能，不能声称已实现。
- 个人词汇学习和一般自动化方案已被用户暂缓，不在当前修复范围。

## 当前实现与限制

- 包名仍是 `com.osfans.trime.debug.fresh`，用于隔离旧 Debug 的坏状态，与原版共存；名称不是包名，不要随意变更包名导致授权丢失。
- 原版 SAF provider：`com.osfans.trime.provider`，根 `files`。用户截图证实此处只有 shared 子目录；目标 primary:rime 已有 cn_dicts、en_dicts、lua、build 和用户数据。
- astra-2 修复了 shared-only 文件发现，但并未解决最新报告的部署失败。
- 导入排除 build、sync、活动 .userdb、隐藏路径、备份及 installation.yaml。因此不是逐字节全量复制，需保护运行数据。
- 雾凇更新下载 iDvel/rime-ice nightly full.zip，验证 GitHub SHA256，解压检查路径和体积，保留个性配置，不强制选方案。
- 当前外部同步在维护互斥锁下完成；本地安装在引擎停止时进行；重启和部署事件等待逻辑是优先审计对象。
- 备份/异常回滚不是断电或进程被杀情况下的多文件原子事务。

重点文件：`core/Rime.kt`、`core/RimeApi.kt`、`core/RimeDaemon.kt`、`ui/setup/SetupActivity.kt`，以及 `data/sync/` 内 ConfigurationTransfer、ConfigurationInstall、ExternalConfigurationInstall、RimeIceUpdate、ImportedThemeTuning。

此前构建修正：Windows Git 符号链接占位文件由 DataChecksumsPlugin 准备为真实 YAML 资源；Kotlin incremental 已禁用，避免接口委托残留导致 AbstractMethodError；native min_log_level=1 避免逐词 INFO 洪泛。不要无依据撤销这些修正，但也不要把它们当成这次三星故障的已知根因。

## 编译、验证与发布

环境集中在 `E:\trime-build-env`。PowerShell 必须 dot-source：

```powershell
. E:/trime-build-env/trime-env.ps1
$env:BUILD_ABI='arm64-v8a'
gradle.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain
```

- 仅构建 ARM64（准确 ABI 名为 arm64-v8a）；用户明确不要再编译 x86/x86_64，包括为了模拟器而偷偷增加构建架构。
- JDK17、Gradle9.5.1、Android SDK/NDK 和缓存均由环境脚本配置；SDK 为 `E:\trime-build-env\android-sdk`。
- APK 从 `app/build/outputs/apk/debug/output-metadata.json` 获取，不凭猜测挑旧产物。
- 所有交付 Debug APK 放 NAS：`\\192.168.1.171\codex\trime-dev\trime-debug`。
- 文件名：`trime-astra-N-arm64-v8a-debug.apk`，逐次发行递增，不覆盖旧文件。
- 已交付 astra-1、astra-2；下次 **astra-3**。该编号目前是交付文件名，不等于 Android versionCode/versionName。
- 应用显示名必须“同文输入法(Astra)”。
- 发布前验证编译、相关回归测试、APK 签名、包名、显示名、ABI，复制后比较 NAS 和本地 SHA256。
- astra-2：244 项测试通过，lint 成功；仅目录识别有回归测试，没有本次三星实机验证，用户反馈说明部署仍有问题。
- 先前 b2a588b2 曾在 Android15 x86_64 模拟器验证导入、部署、更新、切换中英文；这只说明当时样例通过，不覆盖用户现有大词库/外部目录/三星环境。模拟器旧 APK 不能作为新 ARM64 修改的测试证据。
- 旧模拟器可能仍在运行，AVD trime-fresh-test，adb emulator-5554；不要求重新构建 x86。

## 工作约定

中文沟通，结论在前。先读现状再改，保留未提交改动。此次交接没有提交、推送或重建 APK。
新会话应先复核本文与实际源码，针对最新故障推进修复；不要继续沿用“已修复”的旧结论。无法验证的行为明确说明，不用不断发布未经诊断的版本代替定位。
