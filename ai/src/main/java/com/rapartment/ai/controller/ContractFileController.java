package com.rapartment.ai.controller;

import com.rapartment.ai.service.ContractFileService;
import com.rapartment.common.result.Result;
import com.rapartment.model.entity.ContractFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/ai/contract")
public class ContractFileController {

    @Autowired
    private ContractFileService contractFileService;

    /** 合同审核页左侧列表：最近 20 条登记，不暴露桶内对象枚举 */
    @GetMapping("list")
    public Result<List<ContractFile>> list() {
        return Result.ok(contractFileService.listRecent());
    }

    /** b5④ 入口： multipart 上传，返回登记行。审核链后面几步都拿这里的 id 说话 */
    @PostMapping("upload")
    public Result<ContractFile> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(contractFileService.upload(file));
    }

    /** 回读，证明「落库」不是只写在日志里；原件字节不在这条链上开放下载 */
    @GetMapping("{id}")
    public Result<ContractFile> detail(@PathVariable Long id) {
        return Result.ok(contractFileService.requireById(id));
    }

    /** b5⑤：服务端带着密钥从私有桶取回原件，抽成正文返回。抽取结果不落库，随时能重算 */
    @GetMapping("{id}/text")
    public Result<String> text(@PathVariable Long id) {
        return Result.ok(contractFileService.extractText(id));
    }
}
