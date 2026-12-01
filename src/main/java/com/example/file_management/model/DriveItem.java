package com.example.file_management.model;
import java.time.LocalDateTime;
import java.util.List;

public class DriveItem {

    private boolean folder;
    private String name;
    private Long size;
    private String fileType;
    private LocalDateTime uploadTime;
    private String ipAddress;
    private Long uploadId;          
    private String folderId;        
    private int fileCount;          
    private List<FolderRow> rows;   

    public static DriveItem forFile(FileUpload f) {
        DriveItem item=new DriveItem();
        item.folder=false;
        item.name=f.getFileName();
        item.size=f.getFileSize();
        item.fileType=f.getFileType();
        item.uploadTime=f.getUploadTime();
        item.ipAddress=f.getIpAddress();
        item.uploadId=f.getUploadId();
        return item;
    }

    public boolean isFolder()
    { 
        return folder;
    }

    public String getName() 
    { 
        return name; 
    
    }
    public Long getSize() { 
        return size; 
    }
    public String getFileType() 
    { return fileType; 

    }
    public LocalDateTime getUploadTime() {
         return uploadTime; 
        }
    public String getIpAddress() {
         return ipAddress; 
        }
    public Long getUploadId() { 
        return uploadId;
     }
    public String getFolderId() 
    { return folderId; 

    }
    public int getFileCount() { 
        return fileCount;
     }
    public List<FolderRow> getRows() 
    { return rows; 

    }

    public void setFolder(boolean folder)
     { 
        this.folder=folder;
     }
    public void setName(String name) {
         this.name=name;
         }
    public void setSize(Long size) {
         this.size=size; 
        }
    public void setFileType(String fileType)
     { 
        this.fileType=fileType;
   
    }
    public void setUploadTime(LocalDateTime uploadTime)
     { 
        this.uploadTime=uploadTime;
     }
    public void setIpAddress(String ipAddress) 
    { 
        this.ipAddress=ipAddress;

     }
    public void setUploadId(Long uploadId) {
         this.uploadId=uploadId;
         }
    public void setFolderId(String folderId) 
    { 
        this.folderId=folderId; 
    
    }

    public void setFileCount(int fileCount) {
         this.fileCount=fileCount;
        
    }
    public void setRows(List<FolderRow> rows) 
    { 
        this.rows=rows; 
    }
}