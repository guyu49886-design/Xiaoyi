# Eta yi 独立共存版

本仓库独立开发，分支 yi。保留 LICENSE、原作者署名和修改记录。不得自动合入上游或恢复原版更新通道。远端 Xiaoyi 保持私有。禁止提交密钥、设备数据和私人配置。

每个功能单独提交并补充测试和 yi/features.json，提交标题格式为 [类型] 中文功能名称。保留小伊、环境中心和既有功能。手机构建目录 /workspace/etayi-private，原有 eta-yi 和 eta-merge 目录不作为本项目工作区。

共存包名固定 app.xiaoyi.etayi，应用名称 Eta yi，Kotlin 命名空间继续使用 io.github.mangi.eta。发布必须核验专属签名，证书 SHA-256 为 64E883C0245FE7029BBD5336151CE8E97C98A65659D0CF4D79D7692BA42E3791。禁止使用原版签名或覆盖、卸载原版和 PluginLab。请勿清空用户数据。普通更新只递增第三段版本号，使用 python3 yi/yi.py bump，内部版本号必须递增。正式发布前执行入口检查、测试、构建和签名验证。
