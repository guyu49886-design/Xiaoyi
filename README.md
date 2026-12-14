# Eta yi

基于 [Mangi-11/Eta](https://github.com/Mangi-11/Eta) 的独立 Android 共存版，保留原项目许可与署名。2026-12-14 从本地小伊版 33bc04a 分出，首版 4.0.2。原项目文档见 [原版说明](README.upstream.md)。

- 独立应用 ID 为 `app.xiaoyi.etayi`。原版及 PluginLab 继续保留，各自管理聊天、授权、模型和 Linux 环境。
- 保留小伊陪聊、十套场景和环境管理中心。Root 终端工作区为 `/data/local/tmp/eta-yi`，MCP 默认端口 8791。使用前自行选择需要授权的功能。
- 采用独立发布签名，移除上游版本检查入口。日常更新只递增第三段，例如 4.0.2 → 4.0.3。内部版本号按北京时间日期加当日序号递增。

## 构建和发布

使用 JDK 25、项目内 Gradle Wrapper 和对应 Android SDK，执行 `./gradlew :app:assembleRelease`。无签名环境变量时生成未签名包。发布签名由仓库外的本地工具处理，严禁上传密钥、口令、聊天、账户配置或签名文件。

在干净的 yi 分支运行 `python3 yi/yi.py bump` 准备下一次小版本，检查变更后提交。运行 `python3 yi/yi.py check` 检查关键功能入口。手机 Linux 的专用构建脚本依赖已配置的 SDK 和 Gradle 目录。

本仓库按私有方式维护，保留 [GPLv3 许可](LICENSE) 及原有版权说明。
