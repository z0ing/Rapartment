package com.rapartment.web.admin.controller.apartment;

import com.rapartment.web.admin.service.FileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/admin/file")
public class FileController {

    @Autowired
    private FileService fileService;

    @PostMapping("upload")
    public String upload(@RequestParam MultipartFile file) {
        return fileService.upload(file);
    }
}
