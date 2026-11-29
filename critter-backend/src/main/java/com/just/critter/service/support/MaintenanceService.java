package com.just.critter.service.support;

import com.just.critter.config.CritterProperties;
import com.just.critter.support.exception.BusinessException;
import com.just.critter.support.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * 平台维护（FR-SYS-04）：整库备份导出、演示数据重置。
 *
 * <p>仅本地演示环境启用：备份通过 {@code mysqldump} 导出整库 SQL；重置复刻
 * {@code scripts/demo/reset-demo.ps1} 的两步导入（基线脚本 + 补充脚本），
 * 回到演示基线数据。连接信息与命令行工具路径集中在 {@link CritterProperties.Maintenance}。</p>
 */
@Service
public class MaintenanceService {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceService.class);

    private final CritterProperties properties;

    public MaintenanceService(CritterProperties properties) {
        this.properties = properties;
    }

    /** 导出整库为 SQL 脚本字节流，供后台下载。 */
    public byte[] backupDatabase() {
        CritterProperties.Maintenance m = properties.getMaintenance();
        List<String> command = List.of(
                m.getMysqldumpBin(),
                "--host=" + m.getHost(),
                "--port=" + m.getPort(),
                "--user=" + m.getUsername(),
                "--password=" + m.getPassword(),
                "--default-character-set=utf8mb4",
                "--single-transaction",
                "--routines",
                "--events",
                m.getDatabase());
        ProcessResult result = run(command, null);
        if (result.exitCode() != 0) {
            log.error("数据库备份失败 exit={} stderr={}", result.exitCode(), decode(result.stderr()));
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "数据库备份失败，请稍后重试");
        }
        return result.stdout();
    }

    /** 重置演示数据：导入基线脚本与补充脚本，回到演示基线。 */
    public void resetDemoData() {
        Path baseSql = Paths.get("demo", "qywl-demo.sql").toAbsolutePath().normalize();
        Path supplementSql = Paths.get("scripts", "demo", "seed-supplement.sql").toAbsolutePath().normalize();
        if (!Files.isRegularFile(baseSql) || !Files.isRegularFile(supplementSql)) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "演示基线脚本缺失，无法重置");
        }
        importSql(baseSql);
        importSql(supplementSql);
    }

    private void importSql(Path sqlFile) {
        CritterProperties.Maintenance m = properties.getMaintenance();
        List<String> command = List.of(
                m.getMysqlBin(),
                "--host=" + m.getHost(),
                "--port=" + m.getPort(),
                "--user=" + m.getUsername(),
                "--password=" + m.getPassword(),
                "--default-character-set=utf8mb4",
                m.getDatabase());
        ProcessResult result = run(command, sqlFile);
        if (result.exitCode() != 0) {
            log.error("导入 SQL 失败 file={} exit={} stderr={}", sqlFile, result.exitCode(), decode(result.stderr()));
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "演示数据重置失败，请检查数据库连接");
        }
    }

    /**
     * 执行外部命令。先把 stdin 文件内容写入并关闭，再回收输出、等待退出，
     * 避免父进程先阻塞读输出而子进程等待 stdin 造成死锁。
     */
    private ProcessResult run(List<String> command, Path stdinFile) {
        ProcessBuilder builder = new ProcessBuilder(command);
        Process process;
        try {
            process = builder.start();
        } catch (IOException ex) {
            log.error("维护命令启动失败 cmd={}", command, ex);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "维护工具启动失败");
        }

        if (stdinFile != null) {
            try (var out = process.getOutputStream()) {
                out.write(Files.readAllBytes(stdinFile));
                out.flush();
            } catch (IOException ex) {
                log.error("写入 SQL 到 stdin 失败 file={}", stdinFile, ex);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "维护命令执行异常");
            }
        }

        byte[] stdout;
        byte[] stderr;
        try (var out = process.getInputStream(); var err = process.getErrorStream()) {
            stdout = out.readAllBytes();
            stderr = err.readAllBytes();
        } catch (IOException ex) {
            log.error("读取维护命令输出失败", ex);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "维护命令执行异常");
        }

        int exitCode;
        try {
            exitCode = process.waitFor();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "维护命令被中断");
        }
        return new ProcessResult(exitCode, stdout, stderr);
    }

    private record ProcessResult(int exitCode, byte[] stdout, byte[] stderr) {
    }

    private static String decode(byte[] bytes) {
        return bytes == null ? "" : new String(bytes, StandardCharsets.UTF_8);
    }
}
