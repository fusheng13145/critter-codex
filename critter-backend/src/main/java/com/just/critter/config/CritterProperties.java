package com.just.critter.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

/**
 * 成员 A 域的可配置项（application.yaml 的 critter.* 段）。
 * 集中一处，避免 JWT/AES/文件目录等常量散落在各个类里。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "critter")
public class CritterProperties {

    private final Cache cache = new Cache();
    private final Security security = new Security();
    private final Register register = new Register();
    private final Login login = new Login();
    private final File file = new File();
    private final Export export = new Export();
    private final Qrcode qrcode = new Qrcode();
    private final Certificate certificate = new Certificate();
    private final Maintenance maintenance = new Maintenance();

    @Getter
    @Setter
    public static class Cache {
        /** memory | redis：本机无 Redis 默认 memory，接入 Redis 后改一行即切换 */
        private String mode = "memory";
    }

    @Getter
    @Setter
    public static class Security {
        private String jwtSecret;
        private long accessTokenSeconds = 7200;
        private long refreshTokenSeconds = 604800;
        private String aesKey;
        private String corsAllowedOrigins = "http://localhost:5173";
        /** 联调工具需要直接拿到刷新令牌时置 true；生产建议 false，只走 httpOnly Cookie */
        private boolean exposeRefreshToken = true;

        public List<String> corsOrigins() {
            return Arrays.stream(corsAllowedOrigins.split(","))
                    .map(String::trim)
                    .filter(item -> !item.isEmpty())
                    .toList();
        }
    }

    @Getter
    @Setter
    public static class Register {
        /** true：验证码通过 SMTP 发到邮箱；false：仅写后端日志，不寄邮件。 */
        private boolean mailEnabled = true;
        /** 仅测试/纯演示可置 true 让接口回传 devCode；正常环境必须 false。 */
        private boolean exposeVerificationCode = false;
        private long codeTtlSeconds = 300;
    }

    @Getter
    @Setter
    public static class Login {
        private int maxFailures = 5;
        private long lockSeconds = 600;
    }

    @Getter
    @Setter
    public static class File {
        private String storageDir = "data/files";
        private long maxSizeBytes = 5 * 1024 * 1024L;
    }

    /**
     * 统计导出（GET /stats/export）。
     * 超过 {@link #asyncThreshold} 行走异步任务：立即返回 taskId，前端轮询 /tasks/export/{taskId}。
     * 阈值做成配置项，测试可以调到 0 覆盖异步分支，不需要真造 5 万行数据。
     */
    @Getter
    @Setter
    public static class Export {
        private long asyncThreshold = 50000L;
        private String dir = "data/exports";
        /** 异步任务结果保留时长（秒），过期的下载地址自然失效 */
        private long taskTtlSeconds = 3600L;
    }

    /**
     * 档案二维码内容前缀。默认指向本机 Vite 的公开档案页，生产改成真实域名。
     */
    @Getter
    @Setter
    public static class Qrcode {
        private String animalUrlPrefix = "http://localhost:5173/p/";
    }

    /**
     * 捐赠凭证 PDF 的中文字体路径。优先用配置路径，找不到再按系统常见字体兜底；
     * 生产镜像里安装 fonts-noto-cjk 后即可稳定输出中文。
     */
    @Getter
    @Setter
    public static class Certificate {
        private String fontPath = "";
    }

    /**
     * 平台维护（FR-SYS-04）：数据库备份导出与演示数据重置。
     * 仅本地演示环境启用；命令行工具路径与连接信息集中在此，便于改环境。
     */
    @Getter
    @Setter
    public static class Maintenance {
        private String host = "127.0.0.1";
        private int port = 3306;
        private String username = "root";
        private String password = "1234";
        private String database = "critter_codex";
        private String mysqlBin = "C:/Program Files/MySQL/MySQL Server 8.4/bin/mysql.exe";
        private String mysqldumpBin = "C:/Program Files/MySQL/MySQL Server 8.4/bin/mysqldump.exe";
    }
}
