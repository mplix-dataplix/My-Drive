package com.example.file_management.model;
import java.time.LocalDateTime;
public class FolderRow {

    private final String name;
    private final boolean directory;
    private final FileUpload file;    
    private final String key;       
    private final String parentKey;    
    private final String trail;        
    private int fileCount;
    private long size;
    private LocalDateTime uploadTime;
    private String ipAddress;

    private FolderRow(String name,boolean directory,FileUpload file,String key,String parentKey,String trail) {
        this.name=name;
        this.directory=directory;
        this.file=file;
        this.key=key;
        this.parentKey=parentKey;
        this.trail=trail;
    }

    public static FolderRow directory(String name,String key,String parentKey,String trail) {
        return new FolderRow(name,true,null,key,parentKey,trail);
    }

    public static FolderRow file(FileUpload file,String parentKey,String trail) {
        return new FolderRow(file.getFileName(),false,file,null,parentKey,trail);
    }

    public void accumulate(FileUpload f) {
        fileCount++;
        if(f.getFileSize()!=null)
             size+=f.getFileSize();
        if(f.getUploadTime()!=null && (uploadTime==null||f.getUploadTime().isAfter(uploadTime))) {
            uploadTime=f.getUploadTime();
        }
        if(ipAddress==null) 
            ipAddress=f.getIpAddress();
    }

    public String getName() 
    {
         return name; 
        
        }


    public boolean isDirectory() { 
        return directory; 
    }
    public FileUpload getFile() {
         return file; 
        }
    public String getKey() { 
        return key; 
    
    }
    public String getParentKey()
    
    {
         return parentKey; 

    }
    public String getTrail() 
    {
         return trail;
         }
    public int getFileCount() 
    {
         return fileCount;
         }

    public long getSize() { 
        return size;
     }
    public LocalDateTime getUploadTime() {
         return uploadTime;
         }
    public String getIpAddress() { 
        return ipAddress; 
    }
}