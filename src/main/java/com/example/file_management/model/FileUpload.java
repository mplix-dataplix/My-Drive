
package com.example.file_management.model;

import java.time.LocalDateTime;

public class FileUpload {

    private Long uploadId;
    private Long userId;
    private String fileName;
    private String storedFileName;
    private String filePath;
    private String relativePath;
    private Long fileSize;
    private String fileType;
    private LocalDateTime uploadTime;
    private String ipAddress;
    private String folderId;

    public FileUpload() {
    }


    public Long getUploadId() {
        return uploadId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getFileName() {
        return fileName;
    }

     public String getFilePath() {
        return filePath;
    }

     public String getFileType() {
        return fileType;
    }

     public String getStoredFileName() {
        return storedFileName;
    }
    public LocalDateTime getUploadTime() {
        return uploadTime;
    }

    public String getRelativePath() {
            return relativePath;
        }

    public Long getFileSize() {
        return fileSize;
    }

     public String getFolderId() {
    return folderId;
}

    public String getIpAddress() {
        return ipAddress;
    }
    public void setUploadId(Long uploadId) {
        this.uploadId=uploadId;
    }

    public void setUserId(Long userId) {
        this.userId=userId;
    }


    public void setFileName(String fileName) {
        this.fileName=fileName;
    }
    public void setStoredFileName(String storedFileName) {
        this.storedFileName=storedFileName;
    }

    public void setFilePath(String filePath) {
        this.filePath=filePath;
    }

    public void setRelativePath(String relativePath) {
        this.relativePath=relativePath;
    }
    
    public void setFileSize(Long fileSize) {
        this.fileSize=fileSize;
    }
    public void setFileType(String fileType) {
        this.fileType=fileType;
    }
    public void setUploadTime(LocalDateTime uploadTime) {
        this.uploadTime = uploadTime;
    }
   

public void setFolderId(String folderId) {
    this.folderId=folderId;
}


    public void setIpAddress(String ipAddress) {
        this.ipAddress=ipAddress;
    }
}
