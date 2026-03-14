package com.malik.report_generator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.Set;

/**
 * DTO representing comparison results between backup servers and infrastructure servers.
 * Contains matching and non-matching servers for RRMC (Veem) and CHCRR (PPDM).
 *
 * @author Febin Malik
 * @version 1.0
 * @since 2026-03-14
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComparisonResultDTO {
    // RRMC Combined unique servers (Lansweeper + vCenter)
    private Set<String> uniqueRRMCServers;

    // CHCRR Combined unique servers (Lansweeper + vCenter)
    private Set<String> uniqueCHCRRServers;

    // VEEM vs RRMC comparison results
    private Set<String> veemRRMCMatching;          // Servers present in both Veem and RRMC
    private Set<String> veemRRMCNonMatching;       // Servers in Veem but NOT in RRMC
    private Set<String> rrmcNotInVeem;             // Servers in RRMC but NOT in Veem

    // PPDM vs CHCRR comparison results
    private Set<String> ppdmCHCRRMatching;         // Servers present in both PPDM and CHCRR
    private Set<String> ppdmCHCRRNonMatching;      // Servers in PPDM but NOT in CHCRR
    private Set<String> chcrrNotInPPDM;            // Servers in CHCRR but NOT in PPDM

    // Exception List comparisons
    private Set<String> veemRRMCNonMatchingInExpList;   // Non-matching Veem servers found in exception list
    private Set<String> ppdmCHCRRNonMatchingInExpList;  // Non-matching PPDM servers found in exception list

    // Exception Lists (raw data)
    private Map<String, Set<String>> exceptionLists;    // Map containing VEEM and PPDM exception lists
}
