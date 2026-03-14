package com.malik.report_generator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 *
 * @author Febin Malik
 * @version 1.0
 * @contact Email: codewithfebinmalik@gmail.com
 * Phone: +91 9656668856
 * @since 2026-03-14
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResponseDTO {
    private BackupServer backupServerVeemDto;
    private BackupServer backupServerPPDMDto;
    private LanSeeperServersDto lanSeeperServersDto;
    private VCenterSeversDto vCenterSeversDto;
    private ComparisonResultDTO comparisonResultDTO;
}