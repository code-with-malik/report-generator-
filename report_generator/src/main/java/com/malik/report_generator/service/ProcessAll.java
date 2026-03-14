package com.malik.report_generator.service;

import com.malik.report_generator.dto.BackupServer;
import com.malik.report_generator.dto.ComparisonResultDTO;
import com.malik.report_generator.dto.LanSeeperServersDto;
import com.malik.report_generator.dto.VCenterSeversDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 *
 * @author Febin Malik
 * @version 1.0
 * @contact Email: codewithfebinmalik@gmail.com
 * Phone: +91 9656668856
 * @since 2026-03-14
 */

@Service
@Slf4j
public class ProcessAll {
    public ComparisonResultDTO processAll(BackupServer veemDto, BackupServer ppdmDto, LanSeeperServersDto lanSeeperData, VCenterSeversDto vCenterDto, Map<String, Set<String>> expLis) {

        Set<String> veemUnique = veemDto.getUniqueDomains();
        Set<String> pppdmUnique = ppdmDto.getUniqueDomains();

        // Create unique server sets for RRMC
        Set<String> uniqueRRMCServers = new HashSet<>();
        // Create unique server sets for CHCRR
        Set<String> uniqueCHCRRServers = new HashSet<>();

        // Add RRMC servers from Lansweeper
        if (lanSeeperData != null && lanSeeperData.getDomainServersMap() != null) {
            List<String> lansweeperRRMC = lanSeeperData.getDomainServersMap().get("RRMC");
            if (lansweeperRRMC != null) {
                uniqueRRMCServers.addAll(lansweeperRRMC);
                log.info("Added {} RRMC servers from Lansweeper", lansweeperRRMC.size());
            }
        }

        // Add CHCRR servers from Lansweeper
        if (lanSeeperData != null && lanSeeperData.getDomainServersMap() != null) {
            List<String> lansweeperCHCRR = lanSeeperData.getDomainServersMap().get("CHCRR");
            if (lansweeperCHCRR != null) {
                uniqueCHCRRServers.addAll(lansweeperCHCRR);
                log.info("Added {} CHCRR servers from Lansweeper", lansweeperCHCRR.size());
            }
        }

        // Add RRMC servers from vCenter (PoweredOn)
        if (vCenterDto != null && vCenterDto.getStateServersMapRRMC() != null) {
            List<String> vCenterRRMCPoweredOn = vCenterDto.getStateServersMapRRMC().get("PoweredOn");

            if (vCenterRRMCPoweredOn != null) {
                uniqueRRMCServers.addAll(vCenterRRMCPoweredOn);
                log.info("Added {} RRMC PoweredOn servers from vCenter", vCenterRRMCPoweredOn.size());
            }

        }

        // Add CHCRR servers from vCenter (PoweredOn)
        if (vCenterDto != null && vCenterDto.getStateServersMapCHCRR() != null) {
            List<String> vCenterCHCRRPoweredOn = vCenterDto.getStateServersMapCHCRR().get("PoweredOn");

            if (vCenterCHCRRPoweredOn != null) {
                uniqueCHCRRServers.addAll(vCenterCHCRRPoweredOn);
                log.info("Added {} CHCRR PoweredOn servers from vCenter", vCenterCHCRRPoweredOn.size());
            }

        }

        // ==================== VEEM vs RRMC COMPARISON ====================
        // Create sets for matching and non-matching servers
        Set<String> veemRRMCMatching = new HashSet<>();
        Set<String> veemRRMCNonMatching = new HashSet<>();

        // Find matching servers (present in both Veem and RRMC)
        if (veemUnique != null) {
            for (String server : veemUnique) {
                if (uniqueRRMCServers.contains(server)) {
                    veemRRMCMatching.add(server);
                } else {
                    veemRRMCNonMatching.add(server);
                }
            }
        }

        // Find RRMC servers not in Veem backup
        Set<String> rrmcNotInVeem = new HashSet<>(uniqueRRMCServers);
        if (veemUnique != null) {
            rrmcNotInVeem.removeAll(veemUnique);
        }

        log.info("=== VEEM vs RRMC Comparison ===");
        log.info("Veem servers matching RRMC: {}", veemRRMCMatching.size());
        log.info("Veem servers NOT in RRMC: {}", veemRRMCNonMatching.size());
        log.info("RRMC servers NOT in Veem: {}", rrmcNotInVeem.size());

        // ==================== PPDM vs CHCRR COMPARISON ====================
        // Create sets for matching and non-matching servers
        Set<String> ppdmCHCRRMatching = new HashSet<>();
        Set<String> ppdmCHCRRNonMatching = new HashSet<>();

        // Find matching servers (present in both PPDM and CHCRR)
        if (pppdmUnique != null) {
            for (String server : pppdmUnique) {
                if (uniqueCHCRRServers.contains(server)) {
                    ppdmCHCRRMatching.add(server);
                } else {
                    ppdmCHCRRNonMatching.add(server);
                }
            }
        }


        // Find CHCRR servers not in PPDM backup
        Set<String> chcrrNotInPPDM = new HashSet<>(uniqueCHCRRServers);
        if (pppdmUnique != null) {
            chcrrNotInPPDM.removeAll(pppdmUnique);
        }

        //comapre ppdmCHCRRNonMatching with expList to find if any server in ppdmCHCRRNonMatching is present in expList of PPDM
        Set<String> ppdmCHCRRNonMatchingInExpList = new HashSet<>();
        if (ppdmCHCRRNonMatching != null && expLis.get("PPDM") != null) {
            for (String server : ppdmCHCRRNonMatching) {
                if (expLis.get("PPDM").contains(server)) {
                    ppdmCHCRRNonMatchingInExpList.add(server);
                }
            }
        }

        //comapre veemRRMCNonMatching with expList to find if any server in veemRRMCNonMatching is present in expList of veem
        Set<String> veemRRMCNonMatchingInExpList = new HashSet<>();
        if (veemRRMCNonMatching != null && expLis.get("VEEM") != null) {
            for (String server : veemRRMCNonMatching) {
                if (expLis.get("VEEM").contains(server)) {
                    veemRRMCNonMatchingInExpList.add(server);
                }
            }
        }

        log.info("=== PPDM vs CHCRR Comparison ===");
        log.info("PPDM servers matching CHCRR: {}", ppdmCHCRRMatching.size());
        log.info("PPDM servers NOT in CHCRR: {}", ppdmCHCRRNonMatching.size());
        log.info("CHCRR servers NOT in PPDM: {}", chcrrNotInPPDM.size());
        log.info("PPDM Non-Matching servers in Exception List: {}", ppdmCHCRRNonMatchingInExpList.size());
        log.info("Veem Non-Matching servers in Exception List: {}", veemRRMCNonMatchingInExpList.size());

        // Log final combined unique counts
        log.info("=================================================");
        log.info("Combined Unique RRMC Servers: {}", uniqueRRMCServers.size());
        log.info("Combined Unique CHCRR Servers: {}", uniqueCHCRRServers.size());
        log.info("Total Combined Unique Servers: {}", uniqueRRMCServers.size() + uniqueCHCRRServers.size());
        log.info("=================================================");

        // Build and return the comparison result DTO
        return ComparisonResultDTO.builder()
                .uniqueRRMCServers(uniqueRRMCServers)
                .uniqueCHCRRServers(uniqueCHCRRServers)
                .veemRRMCMatching(veemRRMCMatching)
                .veemRRMCNonMatching(veemRRMCNonMatching)
                .rrmcNotInVeem(rrmcNotInVeem)
                .ppdmCHCRRMatching(ppdmCHCRRMatching)
                .ppdmCHCRRNonMatching(ppdmCHCRRNonMatching)
                .chcrrNotInPPDM(chcrrNotInPPDM)
                .veemRRMCNonMatchingInExpList(veemRRMCNonMatchingInExpList)
                .ppdmCHCRRNonMatchingInExpList(ppdmCHCRRNonMatchingInExpList)
                .exceptionLists(expLis)
                .build();
    }
}