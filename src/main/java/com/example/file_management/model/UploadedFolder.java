package com.example.file_management.model;

import java.util.List;

public class UploadedFolder {

    private String folderId;
    private String folderName;
    private List<FileUpload> files;

    public UploadedFolder() {
    }

    public UploadedFolder(String folderId,String folderName,List<FileUpload> files) {

        this.folderId=folderId;
        this.folderName=folderName;
        this.files=files;
    }

    public String getFolderId() {
        return folderId;
    }
    public String getFolderName() {
        return folderName;
    }
     public List<FileUpload> getFiles() {
        return files;
    }

    
    public void setFolderId(String folderId) {
        this.folderId=folderId;
    }

    public void setFolderName(String folderName) {
        this.folderName=folderName;
    }

    public void setFiles(List<FileUpload> files) {
        this.files=files;
    }
}