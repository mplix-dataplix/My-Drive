package com.example.file_management.controller;
//import java.net.URLEncoder;
//import java.nio.charset.StandardCharsets;
import com.example.file_management.model.FileUpload;
import com.example.file_management.service.FileService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Controller
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

@GetMapping("/download/{uploadId}")
public ResponseEntity<Resource> downloadFile(@PathVariable Long uploadId,HttpSession session) {

    Long userId=(Long)session.getAttribute("userId");
    if (userId==null) {
        return ResponseEntity.status(401).build();
    }

    try {
        Resource resource=fileService.downloadFile(uploadId,userId);
        String filename=resource.getFilename();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"" + filename + "\"")
                .body(resource);

    } catch (IOException e) {
        return ResponseEntity.notFound().build();
    }
}

@PostMapping("/api/upload")
@ResponseBody
public ResponseEntity<Map<String, String>> uploadAsync(@RequestParam("file") MultipartFile file,@RequestParam(defaultValue = "") String parentKey,
@RequestParam(required = false) String newFolderId,
                                                       HttpSession session, HttpServletRequest request) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) return ResponseEntity.status(401).build();

    try {
        String folderId = (newFolderId == null || newFolderId.isBlank())
                ? null : UUID.fromString(newFolderId).toString();   // rejects anything that isn't a UUID
        fileService.uploadToLocation(file, userId, request.getRemoteAddr(), parentKey, folderId);
        return ResponseEntity.ok(Map.of("status", "ok"));
    } catch (IOException | IllegalArgumentException e) {
        String msg = e.getMessage() == null ? "Upload failed" : e.getMessage();
        return ResponseEntity.badRequest().body(Map.of("error", msg));
    }
}

@PostMapping("/delete/{uploadId}")
public String deleteFile(@PathVariable Long uploadId,HttpSession session,RedirectAttributes redirectAttributes) {
    Long userId=(Long)session.getAttribute("userId");
    if(userId==null) {
        return "redirect:/login";
    }
    try {
        boolean deleted=fileService.deleteFile(uploadId, userId);
        if(deleted) {
            redirectAttributes.addFlashAttribute("success","File deleted successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error","File not found or access denied."
            );
        }

    } catch (IOException e) {
        redirectAttributes.addFlashAttribute("error","Could not delete file: " + e.getMessage());
    }

    return "redirect:/dashboard";
}

@PostMapping("/delete-folder/{folderId}")
public String deleteFolder(
        @PathVariable String folderId,
        @RequestParam(defaultValue = "") String path,
        HttpSession session,
        RedirectAttributes redirectAttributes) {

    Long userId = (Long) session.getAttribute("userId");

    if (userId == null) {
        return "redirect:/login";
    }

    try {
        int deleted = fileService.deleteFolder(
                folderId, userId, path);

        if (deleted > 0) {
            redirectAttributes.addFlashAttribute(
                    "success",
                    "Folder deleted (" + deleted + " file(s) removed)."
            );
        } else {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Folder not found or access denied."
            );
        }

    } catch (IOException e) {
        redirectAttributes.addFlashAttribute(
                "error",
                "Could not delete folder: " + e.getMessage()
        );
    }

    return "redirect:/dashboard";
}

 
   
    @GetMapping("/files")
    public String showFiles(HttpSession session,Model model) {
        Long userId=(Long) session.getAttribute("userId");
        if (userId==null) {
            return "redirect:/login";
        }
        List<FileUpload> files=fileService.getUserFiles(userId);
        model.addAttribute("files", files);
        return "files";
    }

    @GetMapping("/download-folder/{folderId}")
public ResponseEntity<byte[]> downloadFolder(@PathVariable String folderId,
                                             @RequestParam(defaultValue = "") String path,
                                             HttpSession session) {
    Long userId = (Long) session.getAttribute("userId");
    if (userId == null) return ResponseEntity.status(401).build();
    try {
        byte[] zip = fileService.downloadFolderAsZip(folderId, userId, path);
        String name = path.isBlank() ? "uploaded-folder" : path.substring(path.lastIndexOf('/') + 1);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(zip.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + ".zip\"")
                .body(zip);
    } catch (IOException e) {
        return ResponseEntity.notFound().build();
    }
}
}
