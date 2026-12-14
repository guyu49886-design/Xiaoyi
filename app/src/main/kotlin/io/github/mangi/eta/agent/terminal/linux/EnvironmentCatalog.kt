package io.github.mangi.eta.agent.terminal.linux

import android.content.Context
import io.github.mangi.eta.agent.terminal.LinuxDistribution
import io.github.mangi.eta.agent.terminal.terminalEnvironment

/** Only fixed catalog entries can generate installation or diagnostic commands. */
internal data class EnvironmentKit(
    val group: String,
    val title: String,
    val description: String,
    val profile: LinuxPackageProfile,
    val prerequisite: String? = null,
) {
    val id get() = profile.id
    fun check(distribution: LinuxDistribution) = requireNotNull(profile.spec(distribution).checkScript)
}

internal object EnvironmentCatalog {
    private fun kit(
        group: String, id: String, title: String, description: String,
        debian: String, alpine: String? = null, check: String,
        setup: String? = null, prerequisite: String? = null,
    ): EnvironmentKit {
        fun spec(names: String) = LinuxPackageSpec(
            packages = names.split(" ").filter { it.isNotEmpty() },
            setupScript = setup, checkScript = check,
        )
        val specs = buildMap {
            put(LinuxDistribution.DEBIAN, spec(debian))
            if (alpine != null) put(LinuxDistribution.ALPINE, spec(alpine))
        }
        return EnvironmentKit(group, title, description,
            LinuxPackageProfile(id, ".eta-kit-$id", 1, specs), prerequisite)
    }

    private fun cli(group: String, id: String, title: String, description: String,
                    debian: String, alpine: String?, commands: String) =
        kit(group, id, title, description, debian, alpine,
            commands.split(" ").joinToString(" && ") { "command -v $it" })

    private fun python(id: String, title: String, description: String, names: String, modules: String) =
        kit("数据与文档", id, title, "$description · 使用 /usr/bin/python3",
            "python3 $names", check = "/usr/bin/python3 -I -c 'import importlib.util as u, sys; sys.exit(int(any(u.find_spec(m) is None for m in \"$modules\".split())))'")

    private fun npm(id: String, name: String, pkg: String) =
        kit("AI 与前端", id, name, "$pkg · 需 Node.js，安装后自行登录", "", "",
            "command -v $id", "npm install -g --prefix /usr/local --no-audit --no-fund $pkg", "node")

    val kits = listOf(
        cli("常用工具", "gitlfs", "Git 大文件支持", "Git LFS · 管理模型、素材和大文件", "git-lfs", "git-lfs", "git git-lfs"),
        cli("常用工具", "shell", "命令行增强", "tmux · htop · tree", "tmux htop tree", "tmux htop tree", "tmux htop tree"),
        kit("常用工具", "archive", "压缩与解压", "7-Zip · zip · unzip", "7zip zip unzip", "7zip zip unzip",
            "(command -v 7z || command -v 7zz) && command -v zip && command -v unzip"),
        cli("常用工具", "disk", "磁盘分析", "ncdu · 文件夹占用统计", "ncdu", "ncdu", "ncdu"),
        cli("常用工具", "search", "文本处理", "sed · awk · ripgrep · jq · xmlstarlet", "xmlstarlet", "xmlstarlet", "sed awk rg jq xmlstarlet"),
        kit("AI 与前端", "kimi", "Kimi Code", "需 Python / uv · 安装后运行 kimi 或 kimi web", "", "",
            "command -v kimi", "UV_TOOL_BIN_DIR=/usr/local/bin uv tool install --force kimi-cli", "python"),
        npm("codex", "Codex CLI", "@openai/codex"),
        npm("claude", "Claude Code", "@anthropic-ai/claude-code"),
        npm("opencode", "OpenCode", "opencode-ai"),
        kit("AI 与前端", "web", "前端开发", "TypeScript · Vite · 需 Node.js", "", "",
            "command -v tsc && command -v vite", "npm install -g --prefix /usr/local --no-audit --no-fund typescript vite", "node"),
        cli("编译与开发", "native", "C / C++ 编译", "GCC · G++ · Make · CMake · pkg-config", "build-essential cmake pkg-config", "build-base cmake pkgconf", "gcc g++ make cmake pkg-config"),
        cli("编译与开发", "go", "Go", "Go 编译器与模块工具", "golang-go", "go", "go"),
        cli("编译与开发", "rust", "Rust", "rustc · Cargo · C 链接工具", "rustc cargo build-essential", "rust cargo build-base", "rustc cargo cc"),
        cli("编译与开发", "jdk", "Java 开发", "JDK · javac · jar", "default-jdk-headless", "openjdk21", "java javac jar"),
        cli("编译与开发", "maven", "Maven", "Java 项目构建与依赖管理", "maven", "maven", "mvn"),
        cli("编译与开发", "php", "PHP", "PHP 命令行", "php-cli", null, "php"),
        cli("编译与开发", "ruby", "Ruby", "Ruby 脚本与包管理", "ruby ruby-rubygems", "ruby ruby-rdoc", "ruby gem"),
        cli("安卓工具", "android", "安卓打包工具", "AAPT · zipalign · apksigner，独立于已有 SDK", "aapt zipalign apksigner", null, "aapt zipalign apksigner"),
        cli("安卓工具", "adb", "ADB 客户端", "仅安装客户端，连接需单独授权", "adb", "android-tools", "adb"),
        cli("影音与图像", "media", "音视频处理", "FFmpeg · ffprobe", "ffmpeg", "ffmpeg", "ffmpeg ffprobe"),
        kit("影音与图像", "image", "ImageMagick", "图片转换、裁剪与合成", "imagemagick", "imagemagick", "command -v magick || command -v convert"),
        kit("影音与图像", "ocr", "中英文 OCR", "Tesseract · 简体中文与英文识别",
            "tesseract-ocr tesseract-ocr-chi-sim tesseract-ocr-eng",
            check = "tesseract --list-langs | grep -qx chi_sim && tesseract --list-langs | grep -qx eng"),
        cli("影音与图像", "graph", "Graphviz", "用 dot 绘制流程图和关系图", "graphviz", "graphviz", "dot"),
        cli("数据与文档", "db", "数据库客户端", "SQLite · PostgreSQL · Redis，仅客户端", "sqlite3 postgresql-client redis-tools", null, "sqlite3 psql redis-cli"),
        cli("数据与文档", "pdf", "PDF 工具", "文字提取、转图片、查看文档信息", "poppler-utils", "poppler-utils", "pdftotext pdftoppm pdfinfo"),
        cli("数据与文档", "pandoc", "Pandoc", "Markdown、HTML、Word 文档转换", "pandoc", null, "pandoc"),
        python("office", "办公文档", "Word · Excel", "python3-docx python3-openpyxl", "docx openpyxl"),
        python("data", "数据分析", "NumPy · Pandas · Matplotlib", "python3-numpy python3-pandas python3-matplotlib", "numpy pandas matplotlib"),
        python("vision", "计算机视觉", "OpenCV · Pillow", "python3-opencv python3-pil", "cv2 PIL"),
        python("api", "本地 Web 开发", "Flask · FastAPI · Uvicorn", "python3-flask python3-fastapi python3-uvicorn", "flask fastapi uvicorn"),
    )

    fun available(distribution: LinuxDistribution) = kits.filter { distribution in it.profile.specs }

    fun scanScript(distribution: LinuxDistribution) = buildString {
        for (kit in available(distribution)) {
            appendLine("if ( ${kit.check(distribution)} ) >/dev/null 2>&1; then echo ETA_OK_${kit.id}; elif test -f /${kit.profile.markerName}; then echo ETA_OK_stale_${kit.id}; fi")
        }
        appendLine("if command -v sshd >/dev/null && command -v ssh-agent >/dev/null && command -v ssh-keygen >/dev/null; then echo ETA_OK_ssh; fi")
        appendLine("if command -v npm >/dev/null && command -v node >/dev/null; then echo ETA_OK_node; fi")
        appendLine("if command -v uv >/dev/null && command -v python3 >/dev/null; then echo ETA_OK_python; fi")
        appendLine("if ls /workspace/buildenv/gradle-*/bin/gradle >/dev/null 2>&1 && test -d /workspace/android-sdk/platforms; then echo ETA_OK_sdk; fi")
        appendLine("if ls /workspace/android-sdk/ndk/*/toolchains/llvm/prebuilt/linux-x86_64/bin/clang >/dev/null 2>&1 && test \"$(uname -m)\" = aarch64; then echo ETA_OK_crossndk; fi")
        appendLine("echo ETA_SCAN_DONE")
    }

    fun parse(output: String): Set<String>? {
        val lines = output.lineSequence().map { it.trim() }.toList()
        if ("ETA_SCAN_DONE" !in lines) return null
        return lines.filter { it.startsWith("ETA_OK_") }.map { it.removePrefix("ETA_OK_") }.toSet()
    }

    suspend fun scan(context: Context, distribution: LinuxDistribution): Set<String>? {
        val result = InstallerShellRunner.run(scanScript(distribution), 30L, distribution.terminalEnvironment,
            LinuxEnvironmentPaths.rootfsDir(context, distribution).absolutePath)
        return if (result.exitCode == 0) parse(result.output) else null
    }
}
