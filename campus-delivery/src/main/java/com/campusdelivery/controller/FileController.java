package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/upload")
public class FileController {

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @PostMapping
    public Result<List<Map<String, String>>> upload(
            @RequestParam("files") MultipartFile[] files,
            HttpServletRequest request) {

        List<Map<String, String>> result = new ArrayList<>();

        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        Path basePath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path uploadPath = basePath.resolve(dateDir);
        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            return Result.error("创建上传目录失败: " + e.getMessage());
        }

        for (MultipartFile file : files) {
            if (file.isEmpty()) continue;

            String originalName = file.getOriginalFilename();
            String ext = "";
            if (originalName != null && originalName.contains(".")) {
                ext = originalName.substring(originalName.lastIndexOf("."));
            }
            String newName = UUID.randomUUID().toString().replace("-", "") + ext;

            try {
                Path dest = uploadPath.resolve(newName);
                Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);

                String url = "/uploads/" + dateDir + "/" + newName;
                Map<String, String> info = new HashMap<>();
                info.put("name", originalName);
                info.put("url", url);
                info.put("size", String.valueOf(file.getSize()));
                result.add(info);

            } catch (IOException e) {
                return Result.error("文件保存失败: " + e.getMessage());
            }
        }

        return Result.success(result);
    }

    @PostMapping("/single")
    public Result<Map<String, String>> uploadSingle(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {

        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        Path basePath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path uploadPath = basePath.resolve(dateDir);
        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            return Result.error("创建上传目录失败: " + e.getMessage());
        }

        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf("."));
        }
        String newName = UUID.randomUUID().toString().replace("-", "") + ext;

        try {
            Path dest = uploadPath.resolve(newName);
            Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);

            String url = "/uploads/" + dateDir + "/" + newName;
            Map<String, String> result = new HashMap<>();
            result.put("name", originalName);
            result.put("url", url);
            result.put("size", String.valueOf(file.getSize()));
            return Result.success(result);

        } catch (IOException e) {
            return Result.error("文件保存失败: " + e.getMessage());
        }
    }
}
