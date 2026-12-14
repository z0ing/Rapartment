package com.rapartment.ai.service;

import com.rapartment.common.exception.LeaseException;
import com.rapartment.common.result.ResultCodeEnum;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 按后缀选解析器，把对象存储里的字节变成一段可送进模型的纯文本。
 * 纯函数、无状态、不落库：抽取结果随时能从原件重算，存下来等于同一份内容存两遍；
 * 真要持久化的是 b7 的审核中间态，那属 contract_review。
 */
@Component
public class ContractTextExtractor {

    private static final Logger log = LoggerFactory.getLogger(ContractTextExtractor.class);

    public String extract(String ext, byte[] content) {
        String text;
        try {
            text = switch (ext) {
                case "docx" -> docx(content);
                case "pdf" -> pdf(content);
                case "md", "txt" -> new String(content, StandardCharsets.UTF_8);
                // 白名单在上传口就把别的后缀挡了，走到这里说明库里的行与字节对不上
                default -> throw new LeaseException(ResultCodeEnum.FILE_TYPE_NOT_SUPPORTED);
            };
        } catch (LeaseException e) {
            throw e;
        } catch (Exception e) {
            // 损坏的包、加口令的 pdf 都落这里；原因进日志，响应只给 706
            log.error("正文抽取失败 ext={} bytes={}", ext, content.length, e);
            throw new LeaseException(ResultCodeEnum.FILE_EXTRACT_ERROR);
        }
        if (text == null || text.isBlank()) {
            // 扫描件 pdf 只有图没有文字层，POI 读空文档也是空串——喂给模型等于让它编
            log.warn("抽取结果为空 ext={} bytes={}", ext, content.length);
            throw new LeaseException(ResultCodeEnum.FILE_EXTRACT_ERROR);
        }
        return text;
    }

    private String docx(byte[] content) throws IOException {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(content));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    private String pdf(byte[] content) throws IOException {
        try (PDDocument document = Loader.loadPDF(content)) {
            return new PDFTextStripper().getText(document);
        }
    }
}
