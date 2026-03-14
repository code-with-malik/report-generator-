package com.malik.report_generator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DTO representing Land Seeper Servers file data.
 * Contains server information from Land Seeper system.
 *
 * @author Febin Malik
 * @version 1.0
 * @since 2026-03-14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LanSeeperServersDto {
    private Integer totalServers;
    private List<String> headers; // Column headers from Excel
    private List<Map<String, String>> serverRecords; // List of server records for table display
    private Map<String, List<String>> domainServersMap; // Map of domain categories (RRMC, CHCRR, Others) to server lists
    private Set<String> uniqueDomainsRRMC;
    private Set<String> uniqueDomainsCHCRR;
}
