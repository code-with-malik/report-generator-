package com.malik.report_generator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * DTO representing vCenter RRMC and CHCRR file data.
 * Contains virtual machine and resource information from both vCenter files.
 *
 * @author Febin Malik
 * @version 1.0
 * @since 2026-03-14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VCenterSeversDto {
    // RRMC file data
    private Integer totalServersRRMC;
    private Map<String, List<String>> stateServersMapRRMC;

    // CHCRR file data
    private Integer totalServersCHCRR;
    private Map<String, List<String>> stateServersMapCHCRR;

    // Combined totals
    private Integer totalServers;
//    private Map<String, List<String>> stateServersMap;
}
