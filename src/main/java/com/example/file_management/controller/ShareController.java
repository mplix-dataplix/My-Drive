package com.example.file_management.controller;

import com.example.file_management.model.Share;
import com.example.file_management.service.FileService;
import com.example.file_management.service.ShareService;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Controller
public class ShareController {

    private final ShareService shareService;
    private final FileService fileService;

    public ShareController(ShareService shareService, FileService fileService) {
        this.shareService = shareService;
        this.fileService = fileService;
    }

    @PostMapping("/share/file/{uploadId}")
    public String shareFile(@PathVariable Long uploadId,@RequestParam(required=false) Long recipientId,HttpSession session,RedirectAttributes ra) 
    {
        Long userId=(Long) session.getAttribute("userId");
        if(userId==null) 
            return "redirect:/login";

        flash(ra,shareService.shareFile(userId,recipientId,uploadId),"File shared successfully");
        return "redirect:/dashboard";
    }

    @PostMapping("/share/folder/{folderId}")
    public String shareFolder(@PathVariable String folderId, @RequestParam(defaultValue = "") String path, @RequestParam(required = false) Long recipientId,HttpSession session, RedirectAttributes ra) {
        Long userId=(Long)session.getAttribute("userId");
        if(userId==null) 
            return "redirect:/login";

        flash(ra,shareService.shareFolder(userId,recipientId,folderId,path),"Folder shared successfully");
        return "redirect:/dashboard";
    }

    @PostMapping("/share/revoke/{shareId}")
    public String revoke(@PathVariable Long shareId,HttpSession session,RedirectAttributes ra) 
    {
        Long userId=(Long) session.getAttribute("userId");
        if(userId==null) 
            return "redirect:/login";

        if(shareService.revoke(shareId, userId))
             ra.addFlashAttribute("success","Access removed");
        else 
            ra.addFlashAttribute("error","Share not found");
        return "redirect:/shared";
    }

    @GetMapping("/shared")
    public String showShared(HttpSession session, Model model) {
        Long userId=(Long) session.getAttribute("userId");
        if(userId==null) 
            return "redirect:/login";

        model.addAttribute("username", session.getAttribute("username"));
        model.addAttribute("received", shareService.received(userId));
        model.addAttribute("sent", shareService.sent(userId));
        return "shared";
    }

    @GetMapping("/shared/download/{shareId}")
    public ResponseEntity<Resource> download(@PathVariable Long shareId, HttpSession session) {
        Long userId=(Long) session.getAttribute("userId");
        if (userId==null) 
            return ResponseEntity.status(401).build();

        Share share=shareService.findReceived(shareId,userId);
        if(share==null) 
            return ResponseEntity.notFound().build();

        try {
            Resource body;
            String name;
            if (share.isFolder()) {
                body=new ByteArrayResource(fileService.downloadFolderAsZip(share.getFolderId(),share.getOwnerId(),share.getSubPath()));
                name=share.getItemName()+ ".zip";
            } else {
                body=fileService.downloadFile(share.getUploadId(),share.getOwnerId());
                name=share.getItemName();
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                    .body(body);
        } 
        catch (IOException e) 
        {
            return ResponseEntity.notFound().build();
        }
    }

    private static void flash(RedirectAttributes ra,String error, String successMessage) {
        if(error==null) 
            ra.addFlashAttribute("success",successMessage);
        else 
            ra.addFlashAttribute("error",error);
    }
}