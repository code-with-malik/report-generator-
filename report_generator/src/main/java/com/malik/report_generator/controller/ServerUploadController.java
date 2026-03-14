package com.malik.report_generator.controller;

import com.malik.report_generator.dto.ResponseDTO;
import com.malik.report_generator.service.ServerFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;


@Controller
public class ServerUploadController {

    private final ServerFileService serverFileService;

    @Autowired
    public ServerUploadController(ServerFileService serverFileService) {
        this.serverFileService = serverFileService;
    }

    @GetMapping({"/","/upload"})
    public String showUploadForm() {
        return "upload";
    }

    @PostMapping("/upload")
    public String handleUpload(@RequestParam("backupServerVeem") MultipartFile backupServerVeem,
                               @RequestParam("backupServerPPDM") MultipartFile backupServerPPDM,
                               @RequestParam("landSeeperServers") MultipartFile landSeeperServers,
                               @RequestParam("vCenterRRMC") MultipartFile vCenterRRMC,
                               @RequestParam("vCenterCHCRR") MultipartFile vCenterCHCRR,
                               @RequestParam("veemExceptionList") MultipartFile veemExceptionList,
                               @RequestParam("ppdmExceptionList") MultipartFile ppdmExceptionList,
                               Model model) {
        ResponseDTO results = serverFileService.processFiles(backupServerVeem, backupServerPPDM, landSeeperServers, vCenterRRMC, vCenterCHCRR, veemExceptionList, ppdmExceptionList);
        model.addAttribute("results", results);
        return "result";
    }
}
