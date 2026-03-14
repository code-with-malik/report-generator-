package com.malik.report_generator.service;

import com.malik.report_generator.dto.BackupServer;
import com.malik.report_generator.dto.ComparisonResultDTO;
import com.malik.report_generator.dto.LanSeeperServersDto;
import com.malik.report_generator.dto.ResponseDTO;
import com.malik.report_generator.dto.VCenterSeversDto;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
@Slf4j
@AllArgsConstructor
public class ServerFileService {

    private final ProcessAll processAll;

    /**
     * Process seven uploaded server files and return a simple result map.
     * For Excel files (.xls/.xlsx) counts rows on the first sheet.
     * If a file is empty or can't be processed, value is -1.
     */
    public ResponseDTO processFiles(MultipartFile backupServerVeem,
                                    MultipartFile backupServerPPDM,
                                    MultipartFile lanSeeperServers,
                                    MultipartFile vCenterRRMC,
                                    MultipartFile vCenterCHCRR,
                                    MultipartFile veemExceptionList,
                                    MultipartFile ppdmExceptionList) {

        // Process Veem backup server file
        BackupServer veemDto = processBackupServerFile(backupServerVeem, "Veem");

        // Process PPDM backup server file
        BackupServer ppdmDto = processBackupServerFile(backupServerPPDM, "PPDM");

        //process lanSeeper file
        LanSeeperServersDto lanSeeperData = processLansweeperFile(lanSeeperServers);

        //process vCenter RRMC file
        VCenterSeversDto vCenterRRMCDto = processVCenterFile(vCenterRRMC, vCenterCHCRR);

        Map<String, Set<String>> expLis= processException(veemExceptionList, ppdmExceptionList);


        // process all and generate comparison report
        ComparisonResultDTO comparisonResult = processAll.processAll(veemDto, ppdmDto, lanSeeperData, vCenterRRMCDto, expLis);

        return ResponseDTO.builder()
                .backupServerVeemDto(veemDto)
                .backupServerPPDMDto(ppdmDto)
                .lanSeeperServersDto(lanSeeperData)
                .vCenterSeversDto(vCenterRRMCDto)
                .comparisonResultDTO(comparisonResult)
                .build();
    }

    private Map<String, Set<String>> processException(MultipartFile veemExceptionList, MultipartFile ppdmExceptionList) {
        //get list of servers from each excel and add to set and retun map with key as veem and ppdm
        Set<String> veemExceptions = extractServerNamesFromExcel(veemExceptionList, "Veem Exception List");
        Set<String> ppdmExceptions = extractServerNamesFromExcel(ppdmExceptionList, "PPDM Exception List");
        Map<String, Set<String>> exceptionMap = new HashMap<>();
        exceptionMap.put("VEEM", veemExceptions);
        exceptionMap.put("PPDM", ppdmExceptions);
        return exceptionMap;
    }

    private Set<String> extractServerNamesFromExcel(MultipartFile veemExceptionList, String veemExceptionList1) {
        Set<String> serverNames = new HashSet<>();
        try (InputStream is = veemExceptionList.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);

            // Extract headers from first row
            Row headerRow = sheet.getRow(0);
            java.util.List<String> headers = new java.util.ArrayList<>();
            if (headerRow != null) {
                for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                    headers.add(headerRow.getCell(i) != null ? headerRow.getCell(i).getStringCellValue() : "Column " + i);
                }
            }

            // Find column index for server names
            int serverNameColIndex = findColumnIndex(headers, "servername", "server name", "assetname", "asset name", "name");

            if (serverNameColIndex == -1) {
                log.error("{} - Server name column not found in Excel headers: {}", veemExceptionList1, headers);
                throw new IllegalArgumentException("Server name column not found. Expected: ServerName, Server Name, AssetName, Asset Name, or Name");
            }

            log.info("{} - Found server name column at index: {}", veemExceptionList1, serverNameColIndex);

            // Process all rows to extract server names
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; // skip header

                String serverName = row.getCell(serverNameColIndex) != null ? getCellValueAsString(row.getCell(serverNameColIndex)) : "";

                if (!serverName.isEmpty()) {
                    serverNames.add(serverName);
                }
            }

            log.info("{} - Extracted {} unique server names from exception list", veemExceptionList1, serverNames.size());
        } catch (Exception e) {
            log.error("{} - Error processing exception list file: {}", veemExceptionList1, e.getMessage());
        }
        return serverNames;
    }

    private VCenterSeversDto processVCenterFile(MultipartFile vCenterRRMC, MultipartFile vCenterCHCRR) {
        // Create separate maps for RRMC
        Map<String, List<String>> stateServersMapRRMC = new LinkedHashMap<>();
        stateServersMapRRMC.put("PoweredOn", new java.util.ArrayList<>());
        stateServersMapRRMC.put("Other", new java.util.ArrayList<>());

        // Create separate maps for CHCRR
        Map<String, List<String>> stateServersMapCHCRR = new LinkedHashMap<>();
        stateServersMapCHCRR.put("PoweredOn", new java.util.ArrayList<>());
        stateServersMapCHCRR.put("Other", new java.util.ArrayList<>());

//        // Create combined map
        Map<String, List<String>> stateServersMapCombined = new LinkedHashMap<>();
        stateServersMapCombined.put("PoweredOn", new java.util.ArrayList<>());
        stateServersMapCombined.put("Other", new java.util.ArrayList<>());

        // Process RRMC file separately
        int totalServersRRMC = processSingleVCenterFile(vCenterRRMC, "RRMC", stateServersMapRRMC);

        // Process CHCRR file separately
        int totalServersCHCRR = processSingleVCenterFile(vCenterCHCRR, "CHCRR", stateServersMapCHCRR);

//        // Combine the results
        stateServersMapCombined.get("PoweredOn").addAll(stateServersMapRRMC.get("PoweredOn"));
        stateServersMapCombined.get("PoweredOn").addAll(stateServersMapCHCRR.get("PoweredOn"));
        stateServersMapCombined.get("Other").addAll(stateServersMapRRMC.get("Other"));
        stateServersMapCombined.get("Other").addAll(stateServersMapCHCRR.get("Other"));

        int totalServers = totalServersRRMC + totalServersCHCRR;

        log.info("vCenter RRMC - Total: {}, PoweredOn: {}, Other: {}",
                totalServersRRMC,
                stateServersMapRRMC.get("PoweredOn").size(),
                stateServersMapRRMC.get("Other").size());

        log.info("vCenter CHCRR - Total: {}, PoweredOn: {}, Other: {}",
                totalServersCHCRR,
                stateServersMapCHCRR.get("PoweredOn").size(),
                stateServersMapCHCRR.get("Other").size());

        log.info("vCenter Combined - Total: {}, PoweredOn: {}, Other: {}",
                totalServers,
                stateServersMapCombined.get("PoweredOn").size(),
                stateServersMapCombined.get("Other").size());

        return VCenterSeversDto.builder()
                .totalServersRRMC(totalServersRRMC)
                .stateServersMapRRMC(stateServersMapRRMC)
                .totalServersCHCRR(totalServersCHCRR)
                .stateServersMapCHCRR(stateServersMapCHCRR)
                .totalServers(totalServers)
                .build();
    }

    /**
     * Process a single vCenter file and categorize servers by power state.
     *
     * @param file The vCenter Excel file to process
     * @param fileType The type identifier (RRMC or CHCRR)
     * @param stateServersMap The map to populate with categorized servers
     * @return Number of servers processed from this file
     */
    private int processSingleVCenterFile(MultipartFile file, String fileType, Map<String, List<String>> stateServersMap) {
        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);

            // Extract headers from first row
            Row headerRow = sheet.getRow(0);
            java.util.List<String> headers = new java.util.ArrayList<>();
            if (headerRow != null) {
                for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                    headers.add(headerRow.getCell(i) != null ? headerRow.getCell(i).getStringCellValue() : "Column " + i);
                }
            }

            // Find column indices dynamically based on header names (case-insensitive)
            int serverNameColIndex = findColumnIndex(headers, "vm", "vmname", "vm name", "name", "servername", "server name");
            int powerStateColIndex = findColumnIndex(headers, "powerstate", "power state", "state", "status", "power status");

            if (serverNameColIndex == -1) {
                log.error("{} - Server/VM name column not found in Excel headers: {}", fileType, headers);
                throw new IllegalArgumentException("Server/VM name column not found. Expected: VM, VMName, VM Name, Name, ServerName, or Server Name");
            }

            if (powerStateColIndex == -1) {
                log.error("{} - Power state column not found in Excel headers: {}", fileType, headers);
                throw new IllegalArgumentException("Power state column not found. Expected: PowerState, Power State, State, Status, or Power Status");
            }

            log.info("{} - Found server name column at index: {}, power state column at index: {}", fileType, serverNameColIndex, powerStateColIndex);

            int serversProcessed = 0;

            // Process all rows
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; // skip header

                String serverName = row.getCell(serverNameColIndex) != null ? getCellValueAsString(row.getCell(serverNameColIndex)) : "";
                String powerState = row.getCell(powerStateColIndex) != null ? getCellValueAsString(row.getCell(powerStateColIndex)) : "";

                if (serverName.isEmpty()) continue; // skip empty server names

                serversProcessed++;

                // Categorize based on power state
                if (powerState.equalsIgnoreCase("PoweredOn") || powerState.equalsIgnoreCase("Powered On")) {
                    stateServersMap.get("PoweredOn").add(serverName);
                } else {
                    stateServersMap.get("Other").add(serverName + " - " + powerState);
                }
            }

            log.info("{} - Processed successfully. Total servers: {}", fileType, serversProcessed);
            return serversProcessed;

        } catch (Exception e) {
            log.error("{} - Error processing vCenter file: {}", fileType, e.getMessage());
            return 0;
        }
    }

    /**
     * Process Lansweeper server file and categorize servers by domain (RRMC, CHCRR, others).
     * Returns a map where keys are domain categories and values are lists of server names.
     */
    private LanSeeperServersDto processLansweeperFile(MultipartFile file) {
        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);

            // Extract headers from first row
            Row headerRow = sheet.getRow(0);
            java.util.List<String> headers = new java.util.ArrayList<>();
            if (headerRow != null) {
                for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                    headers.add(headerRow.getCell(i) != null ? headerRow.getCell(i).getStringCellValue() : "Column " + i);
                }
            }

            // Find column indices dynamically based on header names (case-insensitive)
            int serverNameColIndex = findColumnIndex(headers, "servername", "server name", "Asset Name", "AssetName", "host name");
            int domainColIndex = findColumnIndex(headers, "domain", "domainname", "domain name");

            if (serverNameColIndex == -1) {
                log.error("Lansweeper - Server name column not found in Excel headers: {}", headers);
                throw new IllegalArgumentException("Server name column not found. Expected: ServerName, Server Name, Name, HostName, or Host Name");
            }

            if (domainColIndex == -1) {
                log.error("Lansweeper - Domain column not found in Excel headers: {}", headers);
                throw new IllegalArgumentException("Domain column not found. Expected: Domain or DomainName");
            }

            log.info("Lansweeper - Found server name column at index: {}, domain column at index: {}", serverNameColIndex, domainColIndex);

            // Categorize servers by domain
            Map<String, List<String>> domainServersMap = new LinkedHashMap<>();
            domainServersMap.put("RRMC", new java.util.ArrayList<>());
            domainServersMap.put("CHCRR", new java.util.ArrayList<>());
            domainServersMap.put("Others", new java.util.ArrayList<>());

            // Track unique servers for each domain
            java.util.Set<String> uniqueRRMCServers = new java.util.HashSet<>();
            java.util.Set<String> uniqueCHCRRServers = new java.util.HashSet<>();


            List<Map<String, String>> allServerRecords = new java.util.ArrayList<>();
            int totalServers = 0;

            // Process all rows
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; // skip header

                String serverName = row.getCell(serverNameColIndex) != null ? getCellValueAsString(row.getCell(serverNameColIndex)) : "";
                String domain = row.getCell(domainColIndex) != null ? getCellValueAsString(row.getCell(domainColIndex)) : "";

                if (serverName.isEmpty()) continue; // skip empty server names

                totalServers++;

                // Categorize based on domain value and add to unique sets
                if (domain.equalsIgnoreCase("RRMC")) {
                    domainServersMap.get("RRMC").add(serverName);
                    uniqueRRMCServers.add(serverName);
                } else if (domain.equalsIgnoreCase("CHCRR")) {
                    domainServersMap.get("CHCRR").add(serverName);
                    uniqueCHCRRServers.add(serverName);
                } else {
                    domainServersMap.get("Others").add(serverName);
                }

//                // Store ALL server records for table display
//                Map<String, String> record = new LinkedHashMap<>();
//                for (int i = 0; i < headers.size(); i++) {
//                    String cellValue = getCellValueAsString(row.getCell(i));
//                    record.put(headers.get(i), cellValue);
//                }
//                allServerRecords.add(record);
            }

            log.info("Lansweeper - Processed successfully. Total: {}, RRMC: {} (Unique: {}), CHCRR: {} (Unique: {}), Others: {} (Unique: {})",
                    totalServers,
                    domainServersMap.get("RRMC").size(), uniqueRRMCServers.size(),
                    domainServersMap.get("CHCRR").size(), uniqueCHCRRServers.size());

            return LanSeeperServersDto.builder()
                    .totalServers(totalServers)
                    .headers(headers)
                    .serverRecords(allServerRecords)
                    .domainServersMap(domainServersMap)
                    .uniqueDomainsCHCRR(uniqueCHCRRServers)
                    .uniqueDomainsRRMC(uniqueRRMCServers)
                    .build();

        } catch (Exception e) {
            log.error("Lansweeper - Error processing file: {}", e.getMessage());
            return LanSeeperServersDto.builder()
                    .totalServers(-1)
                    .headers(new java.util.ArrayList<>())
                    .serverRecords(new java.util.ArrayList<>())
                    .domainServersMap(new LinkedHashMap<>())
                    .build();
        }
    }

    /**
     * Process Veem backup server file
     */
    private BackupServer processBackupServerFile(MultipartFile file, String fileType) {
        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);

            // Extract headers from first row
            Row headerRow = sheet.getRow(0);
            java.util.List<String> headers = new java.util.ArrayList<>();
            if (headerRow != null) {
                for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                    headers.add(headerRow.getCell(i) != null ? headerRow.getCell(i).getStringCellValue() : "Column " + i);
                }
            }

            // Find column indices dynamically based on header names (case-insensitive)
            int serverNameColIndex = findColumnIndex(headers, "servername", "server name", "assetname", "asset name");
            int backupStatusColIndex = findColumnIndex(headers, "backupstatus", "backup status", "completion status", "completionstatus");

            if (serverNameColIndex == -1) {
                log.error("{} - Server name column not found in Excel headers: {}", fileType, headers);
                throw new IllegalArgumentException("Server name column not found. Expected: ServerName, Server Name, AssetName, or Asset Name");
            }

            if (backupStatusColIndex == -1) {
                log.error("{} - Backup status column not found in Excel headers: {}", fileType, headers);
                throw new IllegalArgumentException("Backup status column not found. Expected: BackupStatus, Backup Status, Completion Status, or CompletionStatus");
            }

            log.info("{} - Found server name column at index: {}, backup status column at index: {}", fileType, serverNameColIndex, backupStatusColIndex);

            Map<String, Integer> serverCountMap = new LinkedHashMap<>();
            java.util.Set<String> uniqueServers = new java.util.HashSet<>();
            List<Map<String, String>> allServerRecords = new java.util.ArrayList<>();
            int successfulBackups = 0;
            int failedBackups = 0;
            // Collect all data and track occurrences
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; // skip header

                String serverName = row.getCell(serverNameColIndex) != null ? getCellValueAsString(row.getCell(serverNameColIndex)) : "";

                if (serverName.isEmpty()) continue; // skip empty server names

                // Add server name to unique set
                uniqueServers.add(serverName);

                serverCountMap.put(serverName, serverCountMap.getOrDefault(serverName, 0) + 1);

                // Check backup status for success/failure counts
                String backupStatus = row.getCell(backupStatusColIndex) != null ? getCellValueAsString(row.getCell(backupStatusColIndex)) : "";
                if (backupStatus.equalsIgnoreCase("success") || backupStatus.equalsIgnoreCase("successfull") || backupStatus.equalsIgnoreCase("completed") || backupStatus.equalsIgnoreCase("warning")) {
                    successfulBackups++;
                } else if (backupStatus.equalsIgnoreCase("failed") || backupStatus.equalsIgnoreCase("error")) {
                    failedBackups++;
                }

                // Store ALL server records for table display
                Map<String, String> record = new LinkedHashMap<>();
                for (int i = 0; i < headers.size(); i++) {
                    String cellValue = getCellValueAsString(row.getCell(i));
                    record.put(headers.get(i), cellValue);
                }
                allServerRecords.add(record);

            }





            // Calculate server counts
            int totalServers = allServerRecords.size();
            int duplicateServers = (int) serverCountMap.values().stream().filter(count -> count > 1).count(); // Servers that appear more than once

            double successRate = totalServers > 0 ? Math.round(((double) successfulBackups / totalServers) * 10000.0) / 100.0 : 0.0;
            double failedRate = totalServers > 0 ? Math.round(((double) failedBackups / totalServers) * 10000.0) / 100.0 : 0.0;

            log.info("{} - Processed successfully. Total: {}, Unique: {}, Duplicates: {}, Success: {}, Failed: {}, All Records: {}",
                    fileType, totalServers, uniqueServers.size(), duplicateServers, successfulBackups, failedBackups, allServerRecords.size());

            return BackupServer.builder()
                    .totalServers(totalServers)
                    .successfulBackups(successfulBackups)
                    .failedBackups(failedBackups)
                    .successRate(successRate)
                    .failedRate(failedRate)
                    .headers(headers)
                    .serverRecords(allServerRecords)
                    .uniqueDomains(uniqueServers)
                    .build();
        } catch (Exception e) {
            log.error("{} - Error processing backup server file: {}", fileType, e.getMessage());
            return BackupServer.builder()
                    .totalServers(-1)
                    .successfulBackups(-1)
                    .failedBackups(-1)
                    .successRate(0.0)
                    .failedRate(0.0)
                    .headers(new java.util.ArrayList<>())
                    .serverRecords(new java.util.ArrayList<>())
                    .build();
        }
    }


    /**
     * Find column index by checking multiple possible header name variations (case-insensitive).
     * Returns -1 if no match is found.
     *
     * @param headers List of header names from Excel
     * @param variations Possible header name variations to search for
     * @return Index of the column, or -1 if not found
     */
    private int findColumnIndex(java.util.List<String> headers, String... variations) {
        for (int i = 0; i < headers.size(); i++) {
            String header = headers.get(i).trim().toLowerCase().replaceAll("\\s+", "");
            for (String variation : variations) {
                String normalizedVariation = variation.trim().toLowerCase().replaceAll("\\s+", "");
                if (header.equals(normalizedVariation)) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * Safely extract cell value as a string, handling different cell types.
     *
     * @param cell The cell to extract value from
     * @return String representation of the cell value
     */
    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return "";
        }

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    Date dateValue = cell.getDateCellValue();
                    SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    return dateFormat.format(dateValue);
                } else {
                    double numericValue = cell.getNumericCellValue();
                    if (numericValue == Math.floor(numericValue)) {
                        return String.valueOf((long) numericValue);
                    } else {
                        return String.valueOf(numericValue);
                    }
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                try {
                    return cell.getStringCellValue().trim();
                } catch (Exception e) {
                    try {
                        double formulaValue = cell.getNumericCellValue();
                        return String.valueOf(formulaValue);
                    } catch (Exception ex) {
                        return "";
                    }
                }
            case BLANK:
                return "";
            default:
                return "";
        }
    }


}
