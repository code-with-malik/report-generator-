package com.malik.report_generator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DTO representing Backup Server PPDM (PowerProtect Data Manager) file data.
 * Contains statistics and server records from PPDM backup system.
 *
 * @author Febin Malik
 * @version 1.0
 * @since 2026-03-14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BackupServer {
    private Integer totalServers;
    private Integer successfulBackups;
    private Integer failedBackups;
    private Double successRate;
    private Double failedRate;
    private List<String> headers; // Column headers from Excel
    private List<Map<String, String>> serverRecords; // List of server records for table display
    Set<String> uniqueDomains; // List of unique domains for dropdown
}
