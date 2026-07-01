package com.hmdp.controller;

import cn.hutool.core.util.StrUtil;
import com.hmdp.dto.Result;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * 文件上传控制器
 * 支持图片上传（用于博客配图、头像等）
 */
@RestController
@RequestMapping("/upload")
public class UploadController {

    /** 上传目录 */
    private static final String UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/";

    /**
     * 上传图片
     * @param file 图片文件
     * @return 图片访问URL
     */
    @PostMapping("/blog")
    public Result uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.fail("文件不能为空");
        }

        try {
            // 创建上传目录
            File dir = new File(UPLOAD_DIR);
            if (!dir.exists()) dir.mkdirs();

            // 生成唯一文件名
            String originalName = file.getOriginalFilename();
            String suffix = StrUtil.subAfter(originalName, ".", true);
            String fileName = UUID.randomUUID().toString(true) + "." + suffix;

            // 保存文件
            File destFile = new File(dir, fileName);
            file.transferTo(destFile);

            // 返回访问URL
            String url = "/uploads/" + fileName;
            return Result.ok(url);
        } catch (IOException e) {
            return Result.fail("上传失败：" + e.getMessage());
        }
    }
}
