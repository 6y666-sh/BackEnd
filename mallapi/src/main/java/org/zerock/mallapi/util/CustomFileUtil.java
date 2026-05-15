package org.zerock.mallapi.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import net.coobird.thumbnailator.Thumbnails;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;

@Component
@Log4j2
@RequiredArgsConstructor
public class CustomFileUtil {

  @Value("${org.zerock.upload.path}")
  private String uploadPath;

  @PostConstruct
  public void init() {
    File tempFolder = new File(uploadPath);

    if (tempFolder.exists() == false) {
      tempFolder.mkdir();
    }

    uploadPath = tempFolder.getAbsolutePath();

    log.info("-------------------------------------");
    log.info("Upload Path: " + uploadPath);
  }

  public List<String> saveFiles(List<MultipartFile> files) throws RuntimeException {

    if (files == null || files.isEmpty()) {
      return null;
    }

    List<String> uploadNames = new ArrayList<>();

    for (MultipartFile multipartFile : files) {

      // 파일명이 비어있는 경우 건너뜀
      if (multipartFile.getOriginalFilename() == null || multipartFile.getOriginalFilename().isEmpty()) {
        continue;
      }

      String savedName = UUID.randomUUID().toString() + "_" + multipartFile.getOriginalFilename();
      Path savePath = Paths.get(uploadPath, savedName);

      try {
        // 1. 원본 파일 복사
        Files.copy(multipartFile.getInputStream(), savePath);

        String contentType = multipartFile.getContentType();

        // 2. 이미지 파일인 경우에만 썸네일 생성 시도
        if (contentType != null && contentType.startsWith("image")) {

          // .ico 파일 등 Thumbnailator가 지원하지 않는 포맷을 위해 try-catch로 감싸기
          try {
            Path thumbnailPath = Paths.get(uploadPath, "s_" + savedName);

            Thumbnails.of(savePath.toFile())
                .size(200, 200)
                .toFile(thumbnailPath.toFile());
          } catch (Exception e) {
            // 썸네일 생성 실패 시 로그만 남기고 에러를 던지지 않음 (500 에러 방지)
            log.warn("Could not create thumbnail for " + savedName + " : " + e.getMessage());
          }
        }

        uploadNames.add(savedName);
      } catch (IOException e) {
        log.error("File copy error: " + e.getMessage());
        throw new RuntimeException("FILE_COPY_ERROR: " + e.getMessage());
      }
    } // end for
    return uploadNames;
  }

  public ResponseEntity<Resource> getFile(String fileName) {

    Resource resource = new FileSystemResource(uploadPath + File.separator + fileName);

    if (!resource.exists()) {
      resource = new FileSystemResource(uploadPath + File.separator + "default.png");
    }

    HttpHeaders headers = new HttpHeaders();

    try {
      headers.add("Content-Type", Files.probeContentType(resource.getFile().toPath()));
    } catch (Exception e) {
      return ResponseEntity.internalServerError().build();
    }
    return ResponseEntity.ok().headers(headers).body(resource);
  }

  public void deleteFiles(List<String> fileNames) {

    if (fileNames == null || fileNames.isEmpty()) {
      return;
    }

    fileNames.forEach(fileName -> {
      String thumbnailFileName = "s_" + fileName;
      Path thumbnailPath = Paths.get(uploadPath, thumbnailFileName);
      Path filePath = Paths.get(uploadPath, fileName);

      try {
        Files.deleteIfExists(filePath);
        Files.deleteIfExists(thumbnailPath);
      } catch (IOException e) {
        log.error("File delete error: " + e.getMessage());
        // 삭제 실패는 런타임 예외를 던지지 않고 로그만 남기는 것이 전체 프로세스 유지에 유리할 수 있음
      }
    });
  }
}